import pathlib
import unittest

from release_notes import ReleaseNotesError, release_notes, section_lines

CHANGELOG = """# Changelog

## [Unreleased]

### he

- שינוי שעוד לא שוחרר

### en

- A change not released yet

## [1.2.0] - 2027-01-31

### he

- תיקון ראשון
- תיקון שני

### en

- First fix
- Second fix

## [1.1.0] - 2027-01-01

### he

- ישן

### en

- Old
"""


class ReleaseNotesTest(unittest.TestCase):
    def test_takes_both_languages_of_the_requested_version_only(self):
        notes = release_notes(CHANGELOG, "1.2.0")
        self.assertIn("<li>תיקון ראשון</li>\n<li>תיקון שני</li>", notes)
        self.assertIn("- First fix\n- Second fix", notes)
        self.assertNotIn("Old", notes)
        self.assertNotIn("not released", notes)

    def test_puts_hebrew_in_a_right_to_left_block_before_english(self):
        notes = release_notes(CHANGELOG, "1.2.0")
        self.assertTrue(notes.startswith('<div dir="rtl">'))
        self.assertLess(notes.index("</div>"), notes.index("### English"))

    def test_refuses_a_version_with_no_section(self):
        with self.assertRaisesRegex(ReleaseNotesError, "has 0"):
            release_notes(CHANGELOG, "1.3.0")

    def test_refuses_a_section_named_twice(self):
        with self.assertRaisesRegex(ReleaseNotesError, "has 2"):
            release_notes(CHANGELOG + "\n## [1.1.0]\n", "1.1.0")

    def test_refuses_a_section_missing_a_language(self):
        changelog = "## [2.0.0] - 2027-02-01\n\n### he\n\n- רק עברית\n\n### en\n\n"
        with self.assertRaisesRegex(ReleaseNotesError, "### en"):
            release_notes(changelog, "2.0.0")

    def test_refuses_pre_release_and_malformed_versions(self):
        for version in ("1.2.0-beta.1", "1.2", "01.2.0", "1.2.0+5", "v1.2.0", ""):
            with self.subTest(version=version), self.assertRaisesRegex(ReleaseNotesError, "not a release version"):
                release_notes(CHANGELOG, version)

    def test_the_unreleased_section_is_never_a_release(self):
        with self.assertRaises(ReleaseNotesError):
            release_notes(CHANGELOG, "Unreleased")

    def test_the_repository_changelog_has_an_unreleased_section_in_both_languages(self):
        changelog = (pathlib.Path(__file__).resolve().parent.parent / "CHANGELOG.md").read_text(encoding="utf-8")
        headings = [line.strip() for line in section_lines(changelog, "Unreleased")]
        self.assertIn("### he", headings)
        self.assertIn("### en", headings)

    def test_an_indented_heading_still_ends_the_section_above_it(self):
        changelog = CHANGELOG.replace("## [1.1.0]", "  ## [1.1.0]")
        notes = release_notes(changelog, "1.2.0")
        self.assertNotIn("- Old", notes)


if __name__ == "__main__":
    unittest.main()
