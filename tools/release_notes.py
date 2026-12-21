import pathlib
import re
import sys

VERSION_PATTERN = re.compile(r"(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)")
LANGUAGES = ("he", "en")


class ReleaseNotesError(Exception):
    pass


def check_version(version):
    if not VERSION_PATTERN.fullmatch(version):
        raise ReleaseNotesError(f"{version!r} is not a release version: use MAJOR.MINOR.PATCH with no suffix.")


def section_lines(changelog, version):
    heading = re.compile(rf"## \[{re.escape(version)}\](?: - \d{{4}}-\d{{2}}-\d{{2}})?")
    lines = changelog.splitlines()
    starts = [index for index, line in enumerate(lines) if heading.fullmatch(line.strip())]
    if len(starts) != 1:
        raise ReleaseNotesError(f"CHANGELOG.md needs exactly one section headed ## [{version}], and has {len(starts)}.")
    body = []
    for line in lines[starts[0] + 1:]:
        if line.strip().startswith("## "):
            break
        body.append(line)
    return body


def bullets_by_language(body):
    bullets = {language: [] for language in LANGUAGES}
    current = None
    for line in body:
        stripped = line.strip()
        if stripped.startswith("### "):
            current = stripped[4:].strip()
        elif stripped.startswith("- ") and current in bullets:
            bullets[current].append(stripped[2:].strip())
    for language in LANGUAGES:
        if not bullets[language]:
            raise ReleaseNotesError(f"The section has no bullet under ### {language}.")
    return bullets


def release_notes(changelog, version):
    check_version(version)
    bullets = bullets_by_language(section_lines(changelog, version))
    hebrew = "\n".join(f"<li>{line}</li>" for line in bullets["he"])
    english = "\n".join(f"- {line}" for line in bullets["en"])
    return f'<div dir="rtl">\n\n### עברית\n\n<ul>\n{hebrew}\n</ul>\n\n</div>\n\n### English\n\n{english}\n'


def main(arguments):
    if len(arguments) not in (1, 2):
        print("Usage: release_notes.py VERSION [CHANGELOG]", file=sys.stderr)
        return 2
    path = pathlib.Path(arguments[1]) if len(arguments) == 2 else pathlib.Path(__file__).resolve().parent.parent / "CHANGELOG.md"
    try:
        notes = release_notes(path.read_text(encoding="utf-8"), arguments[0])
    except ReleaseNotesError as error:
        print(error, file=sys.stderr)
        return 1
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stdout.write(notes)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
