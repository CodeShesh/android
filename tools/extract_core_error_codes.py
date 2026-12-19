import re
import sys
from pathlib import Path

TEST_ATTRIBUTE = re.compile(r"#\[cfg\(test\)\]")


def scan(text):
    i, n = 0, len(text)
    while i < n:
        c = text[i]
        if text.startswith("//", i):
            end = text.find("\n", i)
            end = n if end < 0 else end
            yield ("comment", i, end)
            i = end
        elif text.startswith("/*", i):
            depth, j = 1, i + 2
            while j < n and depth:
                if text.startswith("/*", j):
                    depth, j = depth + 1, j + 2
                elif text.startswith("*/", j):
                    depth, j = depth - 1, j + 2
                else:
                    j += 1
            yield ("comment", i, j)
            i = j
        elif raw := re.match(r'b?r(#*)"', text[i:i + 300]):
            if i and (text[i - 1].isalnum() or text[i - 1] == "_"):
                yield ("code", i, i + 1)
                i += 1
                continue
            closing = '"' + raw.group(1)
            end = text.find(closing, i + raw.end())
            end = n if end < 0 else end + len(closing)
            yield ("string", i, end)
            i = end
        elif c == '"' or (c == "b" and text.startswith('b"', i) and not (i and (text[i - 1].isalnum() or text[i - 1] == "_"))):
            j = i + (2 if c == "b" else 1)
            while j < n and text[j] != '"':
                j += 2 if text[j] == "\\" else 1
            yield ("string", i, j + 1)
            i = j + 1
        elif c == "'":
            char = re.match(r"'(\\(x[0-9a-fA-F]{2}|u\{[0-9a-fA-F]+\}|.)|[^\\'])'", text[i:i + 16])
            if char:
                yield ("string", i, i + char.end())
                i += char.end()
            else:
                yield ("code", i, i + 1)
                i += 1
        else:
            yield ("code", i, i + 1)
            i += 1


def blank_non_code(text):
    out = list(text)
    for kind, start, end in scan(text):
        if kind != "code":
            for k in range(start, end):
                if out[k] != "\n":
                    out[k] = " "
    return "".join(out)


def strip_test_items(text):
    masked = blank_non_code(text)
    cuts = []
    for match in TEST_ATTRIBUTE.finditer(masked):
        depth, j = 0, match.end()
        while j < len(masked):
            ch = masked[j]
            if ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    j += 1
                    break
            elif ch == ";" and depth == 0:
                j += 1
                break
            j += 1
        cuts.append((match.start(), j))
    out = list(text)
    for start, end in cuts:
        for k in range(start, end):
            if out[k] != "\n":
                out[k] = " "
    return "".join(out)


def without_comments(text):
    out = list(text)
    for kind, start, end in scan(text):
        if kind == "comment":
            for k in range(start, end):
                if out[k] != "\n":
                    out[k] = " "
    return "".join(out)


def production_sources(crates):
    for crate in ("shesh-core", "shesh-ffi"):
        for path in sorted((Path(crates) / crate / "src").rglob("*.rs")):
            if path.parent.name == "bin":
                continue
            yield path, without_comments(strip_test_items(path.read_text(encoding="utf-8")))


CODE = r'"([a-z][a-z0-9]*(?:_[a-z0-9]+)*)"'
RETURN_FORMS = [
    rf"CoreError::new\(\s*{CODE}",
    rf"\bErr\(\s*{CODE}",
    rf"\.ok_or\(\s*{CODE}",
    rf"\.ok_or_else\(\s*\|\|\s*{CODE}",
    rf"\.map_err\(\s*\|_\|\s*{CODE}",
    rf"\.map_err\(\s*\|_\|\s*CoreError::new\(\s*{CODE}",
    rf"\berrors\.push\(\s*{CODE}",
    rf"ApiErr::Detail\(\s*{CODE}",
    rf"\brun_failure\([^)]*?Some\(\s*{CODE}",
    rf"\b\w*Err\w*::\w+(?:\([^)]*\))?(?:\s*\|\s*\w*Err\w*::\w+(?:\([^)]*\))?)*\s*=>\s*{CODE}",
    rf"\bconst\s+\w+_ERR\s*:\s*&(?:'static\s+)?str\s*=\s*{CODE}",
    rf"\bconst\s+DENIED_\w+\s*:\s*&(?:'static\s+)?str\s*=\s*{CODE}",
]
WIRE_BLOCK = re.compile(r"const\s+(\w+)\s*:\s*Wire\s*=\s*Wire\s*\{(.*?)\};", re.S)
WIRE_CODE = re.compile(rf"\b\w+_code\s*:\s*{CODE}")
CLIENT_WIRE = "ANDROID"


def extract(crates):
    found = {}
    for path, text in production_sources(crates):
        where = path.relative_to(crates).as_posix()
        for pattern in RETURN_FORMS:
            for match in re.finditer(pattern, text):
                found.setdefault(match.group(1), where)
        for block in WIRE_BLOCK.finditer(text):
            if block.group(1) == CLIENT_WIRE:
                for match in WIRE_CODE.finditer(block.group(2)):
                    found.setdefault(match.group(1), where)
    return found


def main():
    if len(sys.argv) != 3:
        raise SystemExit("usage: extract_core_error_codes.py <CodeShesh/core checkout> <codeshesh-android repo>")
    crates = Path(sys.argv[1]) / "crates"
    target = Path(sys.argv[2]) / "app/src/test/resources/core-error-codes.txt"
    found = extract(crates)
    if "wrong_password" not in found:
        raise SystemExit(f"no error codes found under {crates}")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text("".join(f"{code}\n" for code in sorted(found)), encoding="utf-8", newline="\n")
    for code in sorted(found):
        print(f"{code:40} {found[code]}")
    print(f"{len(found)} codes written to {target}")


if __name__ == "__main__":
    main()
