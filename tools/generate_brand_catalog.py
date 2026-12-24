import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG_NS = "{http://www.w3.org/2000/svg}"
NUMBER = re.compile(r"[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
SEPARATORS = re.compile(r"[\s,]*")
ARC_SEGMENT = re.compile(r"([Aa])([^MmLlHhVvCcSsQqTtAaZz]*)")
ALLOWED_CHILDREN = {SVG_NS + "style", SVG_NS + "title", SVG_NS + "path"}
HEX_COLOUR = re.compile(r"#[0-9a-fA-F]{6}")
SQUARE_BOX = re.compile(r"0 0 (\d+(?:\.\d+)?) (\d+(?:\.\d+)?)")
BOX_SIZE = 24
ASSETS = Path("app") / "src" / "main" / "assets" / "brands"
ICONS = "simple-icons.txt"
COLOURS = "colours.txt"
FULL_COLOUR = "full-colour.txt"
COLOUR_TABLE = Path("tools") / "brand-colours.json"
DRAWINGS = Path("tools") / "brand-art"
COLOUR_FIELDS = {"hex", "inkOnLight", "inkOnDark"}
PATH_ATTRIBUTES = {"d", "fill"}
RECT_ATTRIBUTES = {"x", "y", "width", "height", "fill"}
NO_FLAG = "-"


def bundled_slugs(brands_js: str) -> list[str]:
    block = re.search(r"const BUNDLED_BRANDS = \[(.*?)\];", brands_js, re.S)
    if not block:
        sys.exit("BUNDLED_BRANDS not found in brands.js")
    return re.findall(r'"([^"]+)"', block.group(1))


def explicit_arcs(d: str) -> str:
    def rewrite(match: re.Match) -> str:
        args, pos, out = match.group(2), 0, []
        while True:
            pos = SEPARATORS.match(args, pos).end()
            if pos >= len(args):
                return match.group(1) + " ".join(out)
            for kind in ("n", "n", "n", "f", "f", "n", "n"):
                pos = SEPARATORS.match(args, pos).end()
                if kind == "f":
                    if args[pos:pos + 1] not in ("0", "1"):
                        sys.exit(f"bad arc flag in {match.group(0)[:60]}")
                    out.append(args[pos])
                    pos += 1
                else:
                    number = NUMBER.match(args, pos)
                    if not number:
                        sys.exit(f"bad arc number in {match.group(0)[:60]}")
                    out.append(number.group(0))
                    pos = number.end()

    return ARC_SEGMENT.sub(lambda m: rewrite(m) + " ", d).replace("  ", " ").strip()


def path_data(svg_file: Path) -> str:
    root = ET.fromstring(svg_file.read_text(encoding="utf-8-sig"))
    if root.get("viewBox") != "0 0 24 24":
        sys.exit(f"{svg_file.name}: unexpected viewBox {root.get('viewBox')}")
    children = list(root)
    unexpected = [c.tag for c in children if c.tag not in ALLOWED_CHILDREN]
    paths = [c for c in children if c.tag == SVG_NS + "path"]
    if unexpected or len(paths) != 1:
        sys.exit(f"{svg_file.name}: expected one path, got {len(paths)} and {unexpected}")
    path = paths[0]
    extra = set(path.attrib) - {"d"}
    if extra:
        sys.exit(f"{svg_file.name}: path has attributes {extra}")
    d = " ".join(path.get("d", "").split())
    if not d or "\t" in d:
        sys.exit(f"{svg_file.name}: empty or tabbed path")
    return explicit_arcs(d)


def icon_lines(desktop: Path) -> list[str]:
    slugs = bundled_slugs((desktop / "ui" / "brands.js").read_text(encoding="utf-8"))
    brand_dir = desktop / "ui" / "assets" / "brands"
    files = {p.stem for p in brand_dir.glob("*.svg")}
    if len(set(slugs)) != len(slugs):
        sys.exit("duplicate slugs in BUNDLED_BRANDS")
    if files != set(slugs):
        sys.exit(f"brands.js and assets differ: only in list {sorted(set(slugs) - files)[:10]}, only in assets {sorted(files - set(slugs))[:10]}")
    return [f"{slug}\t{path_data(brand_dir / (slug + '.svg'))}\n" for slug in slugs]


def slugs_of(lines: list[str]) -> list[str]:
    return [line.split("\t", 1)[0] for line in lines]


def colour(value: object, where: str) -> str:
    if not isinstance(value, str) or not HEX_COLOUR.fullmatch(value):
        sys.exit(f"{where}: colour {value!r} is not #RRGGBB")
    return value[1:].lower()


def colour_lines(slugs: list[str], table: dict, drawn: set[str]) -> list[str]:
    unknown = sorted(set(table) - set(slugs) - drawn)
    if unknown:
        sys.exit(f"{COLOUR_TABLE.name}: no logo for {unknown[:10]}")
    lines = []
    for slug in slugs:
        entry = table.get(slug)
        if entry is None:
            continue
        if not isinstance(entry, dict) or set(entry) != COLOUR_FIELDS:
            sys.exit(f"{COLOUR_TABLE.name}: {slug} must hold exactly {sorted(COLOUR_FIELDS)}")
        if not isinstance(entry["inkOnLight"], bool) or not isinstance(entry["inkOnDark"], bool):
            sys.exit(f"{COLOUR_TABLE.name}: {slug} has a flag that is not true or false")
        flag = ("L" if entry["inkOnLight"] else "") + ("D" if entry["inkOnDark"] else "")
        lines.append(f"{slug}\t{colour(entry['hex'], slug)}\t{flag or NO_FLAG}\n")
    return lines


def decimal(value: float) -> str:
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return "0" if text in ("", "-0") else text


def rect_path(x: float, y: float, width: float, height: float, scale: float) -> str:
    wide, high = decimal(width * scale), decimal(height * scale)
    return f"M{decimal(x * scale)} {decimal(y * scale)}h{wide}v{high}h-{wide}z"


def drawing_layers(svg_file: Path) -> list[tuple[str, str]]:
    name = svg_file.name
    root = ET.fromstring(svg_file.read_text(encoding="utf-8-sig"))
    if root.tag != SVG_NS + "svg" or set(root.attrib) != {"viewBox"}:
        sys.exit(f"{name}: the svg element may carry only a viewBox, got {sorted(root.attrib)}")
    box = SQUARE_BOX.fullmatch(root.get("viewBox"))
    if not box or box.group(1) != box.group(2) or float(box.group(1)) <= 0:
        sys.exit(f"{name}: the viewBox must be 0 0 N N, got {root.get('viewBox')}")
    side = float(box.group(1))
    layers = []
    for child in root:
        if child.tag == SVG_NS + "path" and set(child.attrib) == PATH_ATTRIBUTES:
            if side != BOX_SIZE:
                sys.exit(f"{name}: a path needs a viewBox of {BOX_SIZE}")
            d = " ".join(child.get("d").split())
            if not d:
                sys.exit(f"{name}: empty path")
            layers.append((colour(child.get("fill"), name), explicit_arcs(d)))
        elif child.tag == SVG_NS + "rect" and set(child.attrib) == RECT_ATTRIBUTES:
            try:
                x, y, width, height = (float(child.get(key)) for key in ("x", "y", "width", "height"))
            except ValueError:
                sys.exit(f"{name}: a rect has a size that is not a number")
            if width <= 0 or height <= 0:
                sys.exit(f"{name}: a rect has no area")
            layers.append((colour(child.get("fill"), name), rect_path(x, y, width, height, BOX_SIZE / side)))
        else:
            sys.exit(f"{name}: only path (d, fill) and rect (x, y, width, height, fill) are allowed, got {child.tag.replace(SVG_NS, '')} {sorted(child.attrib)}")
    if not layers:
        sys.exit(f"{name}: nothing to draw")
    return layers


def full_colour_lines(drawings: Path) -> list[str]:
    lines = []
    for svg_file in sorted(drawings.glob("*.svg"), key=lambda p: p.stem):
        layers = "".join(f"\t{fill}\t{d}" for fill, d in drawing_layers(svg_file))
        lines.append(f"{svg_file.stem}{layers}\n")
    return lines


def colour_table(android: Path) -> dict:
    table = json.loads((android / COLOUR_TABLE).read_text(encoding="utf-8"))
    if not isinstance(table, dict):
        sys.exit(f"{COLOUR_TABLE.name}: expected an object keyed by logo name")
    return table


def write(out: Path, lines: list[str]) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8", newline="\n") as fh:
        fh.writelines(lines)
    print(f"{len(lines)} lines, {out.stat().st_size} bytes -> {out}")


def main() -> None:
    if len(sys.argv) != 3:
        sys.exit("usage: generate_brand_catalog.py <CodeShesh/desktop checkout> <codeshesh-android checkout>")
    desktop = Path(sys.argv[1])
    android = Path(sys.argv[2])
    icons = icon_lines(desktop)
    full_colour = full_colour_lines(android / DRAWINGS)
    colours = colour_lines(slugs_of(icons), colour_table(android), set(slugs_of(full_colour)))
    write(android / ASSETS / ICONS, icons)
    write(android / ASSETS / COLOURS, colours)
    write(android / ASSETS / FULL_COLOUR, full_colour)
    print(f"{len(icons) - len(colours)} icons without a colour are drawn in the text colour")


if __name__ == "__main__":
    main()
