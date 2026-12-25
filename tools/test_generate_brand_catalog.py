import json
import pathlib
import tempfile
import unittest

import generate_brand_catalog as catalog

REPOSITORY = pathlib.Path(__file__).resolve().parent.parent
ASSETS = REPOSITORY / catalog.ASSETS
DRAWINGS = REPOSITORY / catalog.DRAWINGS
SVG = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}"{root}>{body}</svg>'
RED_SQUARE = '<rect x="0" y="0" width="12" height="12" fill="#FF0000"/>'
GREEN_PATH = '<path d="M0 0h24v24H0z" fill="#00ff00"/>'
OWN_COLOUR = {"hex": "#ea4335", "inkOnLight": False, "inkOnDark": False}


class DrawingTest(unittest.TestCase):
    def layers(self, body, box="0 0 24 24", root=""):
        with tempfile.TemporaryDirectory() as folder:
            svg_file = pathlib.Path(folder) / "drawing.svg"
            svg_file.write_text(SVG.format(box=box, root=root, body=body), encoding="utf-8")
            return catalog.drawing_layers(svg_file)

    def refused(self, body, box="0 0 24 24", root=""):
        with self.assertRaises(SystemExit) as stopped:
            self.layers(body, box, root)
        return str(stopped.exception.code)

    def test_a_rectangle_becomes_path_data(self):
        self.assertEqual([("ff0000", "M0 0h12v12h-12z")], self.layers(RED_SQUARE))

    def test_a_smaller_box_scales_to_the_catalog_box(self):
        self.assertEqual([("ff0000", "M0 0h24v24h-24z")], self.layers(RED_SQUARE, box="0 0 12 12"))
        self.assertEqual("M12.5217 0h11.4783v11.4783h-11.4783z", catalog.rect_path(12, 0, 11, 11, 24 / 23))

    def test_layers_keep_the_order_they_are_painted_in(self):
        self.assertEqual(
            [("00ff00", "M0 0h24v24H0z"), ("ff0000", "M0 0h12v12h-12z"), ("00ff00", "M0 0h24v24H0z")],
            self.layers(GREEN_PATH + RED_SQUARE + GREEN_PATH),
        )

    def test_a_path_gets_its_arc_flags_written_out(self):
        self.assertEqual(
            [("00ff00", "M2 2a1 1 0 0 1 1 1 z")],
            self.layers('<path d="M2 2a1 1 0 011 1z" fill="#00ff00"/>'),
        )

    def test_the_microsoft_drawing_is_four_squares_that_reach_the_edges(self):
        self.assertEqual(
            [
                ("f25022", "M0 0h11.4783v11.4783h-11.4783z"),
                ("7fba00", "M12.5217 0h11.4783v11.4783h-11.4783z"),
                ("00a1f1", "M0 12.5217h11.4783v11.4783h-11.4783z"),
                ("ffb900", "M12.5217 12.5217h11.4783v11.4783h-11.4783z"),
            ],
            catalog.drawing_layers(DRAWINGS / "microsoft.svg"),
        )

    def test_the_google_drawing_keeps_its_four_fills_in_order(self):
        layers = catalog.drawing_layers(DRAWINGS / "google.svg")
        self.assertEqual(["4285f4", "34a853", "fbbc05", "ea4335"], [fill for fill, _ in layers])
        self.assertTrue(all(d.startswith("M") and d.endswith("z") for _, d in layers))

    def test_refuses_what_it_cannot_draw(self):
        cases = {
            "a gradient": '<linearGradient id="g"/>' + GREEN_PATH,
            "a group": "<g>" + GREEN_PATH + "</g>",
            "a path without a fill": '<path d="M0 0h24v24H0z"/>',
            "a stroke": '<path d="M0 0h24v24H0z" fill="#00ff00" stroke="#000000"/>',
            "a transform": '<rect x="0" y="0" width="12" height="12" fill="#ff0000" transform="rotate(45)"/>',
            "a named colour": '<path d="M0 0h24v24H0z" fill="red"/>',
            "a short colour": '<path d="M0 0h24v24H0z" fill="#0f0"/>',
            "an empty path": '<path d="  " fill="#00ff00"/>',
            "a rectangle without area": '<rect x="0" y="0" width="0" height="12" fill="#ff0000"/>',
            "nothing": "",
        }
        for name, body in cases.items():
            with self.subTest(name):
                self.assertIn("drawing.svg", self.refused(body))

    def test_refuses_an_attribute_on_the_svg_element(self):
        for root in (' transform="scale(2)"', ' opacity="0.5"', ' fill="#000000"'):
            with self.subTest(root):
                self.assertIn("only a viewBox", self.refused(GREEN_PATH, root=root))

    def test_refuses_a_box_that_is_not_square_or_does_not_start_at_zero(self):
        for box in ("0 0 24 12", "1 1 24 24", "0 0 0 0"):
            with self.subTest(box):
                self.assertIn("viewBox", self.refused(RED_SQUARE, box=box))

    def test_refuses_a_path_in_a_box_of_another_size(self):
        self.assertIn("a path needs a viewBox of 24", self.refused(GREEN_PATH, box="0 0 23 23"))


class ColourTest(unittest.TestCase):
    def refused(self, slugs, table, drawn=frozenset()):
        with self.assertRaises(SystemExit) as stopped:
            catalog.colour_lines(slugs, table, set(drawn))
        return str(stopped.exception.code)

    def test_lines_carry_the_colour_and_the_flags_as_given(self):
        table = {
            "pale": {"hex": "#FFFC00", "inkOnLight": True, "inkOnDark": False},
            "dark": {"hex": "#181717", "inkOnLight": False, "inkOnDark": True},
            "plain": OWN_COLOUR,
            "both": {"hex": "#808080", "inkOnLight": True, "inkOnDark": True},
        }
        self.assertEqual(
            ["both\t808080\tLD\n", "dark\t181717\tD\n", "pale\tfffc00\tL\n", "plain\tea4335\t-\n"],
            catalog.colour_lines(["both", "dark", "pale", "plain"], table, set()),
        )

    def test_a_logo_without_a_table_entry_gets_no_line(self):
        self.assertEqual(["plain\tea4335\t-\n"], catalog.colour_lines(["missing", "plain"], {"plain": OWN_COLOUR}, set()))

    def test_a_drawing_may_have_a_table_entry_without_an_icon(self):
        self.assertEqual([], catalog.colour_lines([], {"drawn": OWN_COLOUR}, {"drawn"}))

    def test_refuses_a_table_entry_without_a_logo(self):
        self.assertIn("no logo for ['stray']", self.refused(["plain"], {"plain": OWN_COLOUR, "stray": OWN_COLOUR}))

    def test_refuses_a_colour_that_is_not_six_hex_digits(self):
        for bad in ("ea4335", "#ea43", "#ea4335ff", "red", None, 15352629):
            with self.subTest(bad):
                self.assertIn("is not #RRGGBB", self.refused(["plain"], {"plain": {**OWN_COLOUR, "hex": bad}}))

    def test_refuses_a_flag_that_is_not_true_or_false(self):
        for bad in ("true", 1, None):
            with self.subTest(bad):
                self.assertIn("not true or false", self.refused(["plain"], {"plain": {**OWN_COLOUR, "inkOnDark": bad}}))

    def test_refuses_fields_the_app_does_not_use(self):
        self.assertIn("must hold exactly", self.refused(["plain"], {"plain": {**OWN_COLOUR, "in": ["site"]}}))
        self.assertIn("must hold exactly", self.refused(["plain"], {"plain": {"hex": "#ea4335"}}))


class ArcTest(unittest.TestCase):
    def test_packed_arc_flags_are_written_apart(self):
        self.assertEqual("M0 0a1 1 0 0 1 1 1 2 2 0 1 0 3 3 z", catalog.explicit_arcs("M0 0a1 1 0 011 1 2 2 0 103 3z"))

    def test_a_path_without_arcs_is_left_as_it_is(self):
        self.assertEqual("M0 0h24v24H0z", catalog.explicit_arcs("M0 0h24v24H0z"))


class CommittedFilesTest(unittest.TestCase):
    def committed(self, name):
        return (ASSETS / name).read_bytes().decode("utf-8")

    def test_the_colour_and_full_colour_files_match_their_inputs(self):
        icons = self.committed(catalog.ICONS).splitlines(keepends=True)
        full_colour = catalog.full_colour_lines(DRAWINGS)
        table = json.loads((REPOSITORY / catalog.COLOUR_TABLE).read_text(encoding="utf-8"))
        colours = catalog.colour_lines(catalog.slugs_of(icons), table, set(catalog.slugs_of(full_colour)))
        self.assertEqual("".join(full_colour), self.committed(catalog.FULL_COLOUR))
        self.assertEqual("".join(colours), self.committed(catalog.COLOURS))

    def test_no_generated_line_ends_in_white_space(self):
        for name in (catalog.COLOURS, catalog.FULL_COLOUR):
            for line in self.committed(name).splitlines():
                with self.subTest(name=name, line=line[:30]):
                    self.assertEqual(line, line.rstrip())


if __name__ == "__main__":
    unittest.main()
