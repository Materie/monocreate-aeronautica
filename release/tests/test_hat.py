"""Hat source/graph pins, model transforms and narrow baseline exceptions."""
import hashlib
import json
import os
from pathlib import Path
import struct
import sys
import tempfile
import tomllib
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import build
import pack_source
import red_white_hat as hat

ROOT = build.ROOT


class HatTests(unittest.TestCase):
    def test_exact_payload_membership_and_scoped_sources(self):
        names = {
            "kubejs/startup_scripts/monocreate_red_white_hat.js",
            "kubejs/server_scripts/monocreate_hat_recipe.js",
            "kubejs/assets/kubejs/models/item/red_white_hat_model.json",
            "kubejs/assets/kubejs/textures/item/hat_texture_red.png",
        }
        self.assertEqual(set(hat.FILES), names)
        self.assertTrue(hat.SOURCE_ADDITIONS <= set(build.export_rules()["pack_source"]))
        for role in pack_source.ROLES:
            tree = pack_source.read_tree(ROOT / "pack" / role)
            entries = {e["file"]: e for e in tomllib.loads(tree["index.toml"].decode())["files"]}
            for name, raw in hat.definitions().items():
                self.assertEqual(tree[name], raw)
                self.assertEqual(entries[name], {"file": name, "hash": pack_source.sha(raw), "metafile": False})
            for row in hat.payload_rows():
                self.assertEqual(tree["payloads.tsv"].splitlines(keepends=True).count(row), 1)

    def test_model_preserves_supplied_blockbench_display_settings(self):
        model = json.loads((ROOT / "pack/hats/red_white_hat_model.json").read_bytes())
        self.assertEqual(model["display"], {
            "thirdperson_righthand": {"rotation": [40, 0, 0], "translation": [0, 3, -0.5], "scale": [0.5]*3},
            "thirdperson_lefthand": {"rotation": [40, 0, 0], "translation": [0, 3, -0.5], "scale": [0.5]*3},
            "ground": {"translation": [0, 1.75, 0], "scale": [0.5]*3},
            "gui": {"rotation": [31, -134, 0], "translation": [0, 2.5, 0], "scale": [0.5]*3},
            "head": {"translation": [0, 10, 0], "scale": [1.1]*3},
            "fixed": {"rotation": [-90, 0, 0], "translation": [0, 0, -5.5], "scale": [0.8]*3},
        })
        self.assertEqual(model["textures"], {"0": "kubejs:item/hat_texture_red", "particle": "kubejs:item/hat_texture_red"})
        self.assertEqual(len(model["elements"]), 13)
        self.assertEqual(model["texture_size"], [45, 38])
        raw = (ROOT / "pack/hats/hat_texture_red.png").read_bytes()
        self.assertEqual(raw[:8], b"\x89PNG\r\n\x1a\n")
        self.assertEqual(struct.unpack(">II", raw[16:24]), (45, 38))
        self.assertEqual(hashlib.sha256(raw).hexdigest(),
                         "15d06bc6305197a74a4a7316951877fe8a7cc7e2a9ab0209d546a7ff785b4114")

    def test_each_authored_payload_drift_refused(self):
        for changed in hat.FILES:
            with self.subTest(path=changed), tempfile.TemporaryDirectory() as d:
                root = Path(d)
                for name, raw in hat.definitions().items():
                    path = root / "pack" / hat.FILES[name][0]
                    path.parent.mkdir(parents=True, exist_ok=True)
                    path.write_bytes(raw + (b"changed" if name == changed else b""))
                with self.assertRaisesRegex(ValueError, "Reviewed hat payload changed"):
                    hat.definitions(root)

    @unittest.skipUnless(os.environ.get("MCA_BASELINE_CACHE"), "set MCA_BASELINE_CACHE for exact baseline refusal checks")
    def test_each_role_payload_drift_refused_by_baseline_gate(self):
        for role in pack_source.ROLES:
            for changed in hat.FILES:
                tree = pack_source.read_tree(ROOT / "pack" / role)
                tree[changed] += b"changed"
                original = pack_source.read_tree
                with self.subTest(role=role, path=changed), patch.object(
                        pack_source, "read_tree",
                        side_effect=lambda path: tree if path == ROOT / "pack" / role else original(path)):
                    with self.assertRaisesRegex(ValueError, "Reviewed .* addition changed"):
                        pack_source.compare(Path(os.environ["MCA_BASELINE_CACHE"]))
