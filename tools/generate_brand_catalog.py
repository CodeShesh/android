import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG_NS = "{http://www.w3.org/2000/svg}"
NUMBER = re.compile(r"[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
SEPARATORS = re.compile(r"[\s,]*")
ARC_SEGMENT = re.compile(r"([Aa])([^MmLlHhVvCcSsQqTtAaZz]*)")
ALLOWED_CHILDREN = {SVG_NS + "style", SVG_NS + "title", SVG_NS + "path"}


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


def main() -> None:
    if len(sys.argv) != 3:
        sys.exit("usage: generate_brand_catalog.py <CodeShesh/desktop checkout> <codeshesh-android checkout>")
    desktop = Path(sys.argv[1])
    android = Path(sys.argv[2])
    slugs = bundled_slugs((desktop / "ui" / "brands.js").read_text(encoding="utf-8"))
    brand_dir = desktop / "ui" / "assets" / "brands"
    files = {p.stem for p in brand_dir.glob("*.svg")}
    if len(set(slugs)) != len(slugs):
        sys.exit("duplicate slugs in BUNDLED_BRANDS")
    if files != set(slugs):
        sys.exit(f"brands.js and assets differ: only in list {sorted(set(slugs) - files)[:10]}, only in assets {sorted(files - set(slugs))[:10]}")
    lines = [f"{slug}\t{path_data(brand_dir / (slug + '.svg'))}\n" for slug in slugs]
    out = android / "app" / "src" / "main" / "assets" / "brands" / "simple-icons.txt"
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8", newline="\n") as fh:
        fh.writelines(lines)
    print(f"{len(lines)} icons, {out.stat().st_size} bytes -> {out}")


if __name__ == "__main__":
    main()
