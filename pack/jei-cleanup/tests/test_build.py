"""Original local MIT tests, 2026-12-07. No upstream test fixtures."""
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

HERE = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("overlay", HERE / "build.py")
overlay = importlib.util.module_from_spec(spec)
spec.loader.exec_module(overlay)


class BuildTests(unittest.TestCase):
    def test_selection_counts(self):
        pairs = overlay.reviewed_pairs()
        self.assertEqual(sum(p[1].startswith("createfood:") for p in pairs), 1039)
        self.assertEqual(sum(p[0] == "create:crushing" for p in pairs), 3)
        self.assertFalse(any("kelp_roll_" in p[1] or "corn_dough_" in p[1] for p in pairs))

    def test_dependency_sides(self):
        lock = json.loads((HERE / "dependencies.json").read_text())
        self.assertEqual(len(lock["dependencies"]), 3)
        for dep in lock["dependencies"]:
            raw = overlay.metafile(dep)
            expected = "client" if dep["slug"] == "better-advanced-tooltips" else "both"
            self.assertEqual(dep["side"], expected)
            self.assertIn(f'side = "{expected}"'.encode(), raw)
            self.assertIn(dep["sha512"].encode(), raw)
            self.assertIn(b'https://cdn.modrinth.com/', raw)

    def test_recipe_script_scope(self):
        raw = (HERE.parent / "recipe-fixes" / "monocreate_coconut_milk.js").read_text()
        self.assertEqual(raw.count("ServerEvents.recipes"), 1)
        self.assertNotIn("hearthandharvest:", raw)
        self.assertNotIn("RecipeViewerEvents", raw)
        self.assertEqual(overlay.RECIPE_SCRIPT, "kubejs/server_scripts/monocreate_coconut_milk.js")

    def test_template_has_only_viewer_event(self):
        raw = overlay.render_script()
        self.assertIn(b"RecipeViewerEvents.removeRecipes", raw)
        self.assertIn(b"event.removeFromCategory", raw)
        self.assertNotIn(b"ServerEvents", raw)
        self.assertNotIn(b"MCA_REVIEWED_PAIRS", raw)
        self.assertEqual(raw, overlay.render_script())

    def test_unreviewed_table_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / "pairs.tsv"
            p.write_text("category\thide_recipe\tkeep_recipe\n")
            with self.assertRaisesRegex(ValueError, "1,044"):
                overlay.reviewed_pairs(p)

    def test_wrong_archive_refused_before_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            archive, out = Path(tmp) / "fake.zip", Path(tmp) / "output"
            archive.write_bytes(b"not the selected release")
            with self.assertRaisesRegex(ValueError, "baseline"):
                overlay.build(archive, out)
            self.assertFalse(out.exists())

    def test_archive_path_safety(self):
        for name in ("../world", "/absolute", "a//b", "a/./b", "C:/world", r"a\b"):
            with self.assertRaises(ValueError):
                overlay.safe_name(name)


if __name__ == "__main__":
    unittest.main()
