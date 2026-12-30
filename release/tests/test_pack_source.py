"""Pack source closure, authored/generated ownership and fixed-baseline guards."""
import os
from pathlib import Path
import sys
import tempfile
import tomllib
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import pack_source as source
import client_qol
import client_sort
import linear_bearings
import client_startup


class PackSourceTests(unittest.TestCase):
    def setUp(self):
        self.tree = source.read_tree(source.ROOT / "pack/client-integrated")

    def test_both_roles_closed_and_refresh_is_idempotent(self):
        for role in source.ROLES:
            tree = source.read_tree(source.ROOT / "pack" / role)
            source.graph(tree)
            self.assertEqual(tree, source.refreshed(tree))
            self.assertFalse(any(n.endswith((".jar", ".zip")) for n in tree))
            rows = tree["payloads.tsv"].decode().splitlines()
            self.assertEqual(rows, sorted(rows), "Canonical installed payload order")

    def test_exact_client_qol_additions_and_policy(self):
        server = source.read_tree(source.ROOT / "pack/dedicated-server")
        for name, raw in client_qol.definitions().items():
            self.assertEqual(self.tree[name], raw)
            self.assertNotIn(name, server)
            self.assertEqual(tomllib.loads(raw.decode())["side"], "client")
        policy = (source.ROOT / "pack/selected-policy.mca").read_bytes()
        self.assertEqual(policy.count(client_qol.POLICY_ADDITION), 1)
        self.assertEqual(policy.count(client_startup.POLICY_ADDITION), 1)
        self.assertEqual(tomllib.loads(client_startup.SETTINGS.decode()), {
            "integrations": {"enableNativeConfigDiscovery": False}})
        self.assertEqual(client_startup.PATHS, (
            "config/mezz_config_gui/client/default/mezz_config_gui.ini",
            "config/mezz_config_gui/client/mezz_config_gui.ini"))
        self.assertEqual(tomllib.loads(client_qol.DH_SETTINGS.decode()), {
            "client": {"advanced": {"autoUpdater": {
                "enableAutoUpdater": False, "enableSilentUpdates": False}}}})
        for role in source.ROLES:
            tree = source.read_tree(source.ROOT / "pack" / role)
            self.assertIn(b'DistantHorizons-3.4.0-', tree["mods/distanthorizons.pw.toml"])
            self.assertFalse(any("ae2utility" in n for n in tree))

    def test_generated_scripts_match_authored_sources(self):
        for name, raw in source.generated_scripts().items():
            self.assertEqual(raw, (source.ROOT / "pack" / name).read_bytes(), name)

    def test_exact_clientsort_client_only_and_descriptor_pin(self):
        name, raw = next(iter(client_sort.definitions().items()))
        self.assertEqual(self.tree[name], raw)
        meta = tomllib.loads(raw.decode())
        self.assertEqual(meta["side"], "client")
        self.assertEqual(meta["filename"], "clientsort-neoforge-3.89.2+1.21.1.jar")
        self.assertEqual(meta["update"]["modrinth"], {
            "mod-id": "K0AkAin6", "version": "2c4hM8Ut"})
        self.assertEqual(meta["download"]["hash-format"], "sha512")
        self.assertEqual(meta["download"]["hash"], client_sort.SHA512)
        server = source.read_tree(source.ROOT / "pack/dedicated-server")
        self.assertNotIn(name, server)
        self.assertFalse(any(b"clientsort" in raw for raw in server.values()))
        self.assertEqual(self.tree["payloads.tsv"].splitlines(keepends=True).count(
            client_sort.payload_rows()[0]), 1)
        import json
        pins = json.loads((source.ROOT / "release/inputs/payloads.json").read_bytes())
        self.assertEqual({key: pins[key] for key in client_sort.binary_inputs()},
                         client_sort.binary_inputs())
        for role in source.ROLES:
            cloth = tomllib.loads((source.ROOT / "pack" / role /
                                  "mods/cloth-config.pw.toml").read_text())
            self.assertEqual(cloth["filename"], "cloth-config-15.0.140-neoforge.jar")
        self.assertNotIn(b"clientsort", (source.ROOT / "pack/selected-policy.mca").read_bytes())

    def test_damaged_index_and_payload_are_refused(self):
        for name in ("index.toml", "payloads.tsv", source.SCRIPT):
            with self.subTest(name=name), self.assertRaises(ValueError):
                source.graph({**self.tree, name: self.tree[name] + b"\n# damage"})

    def test_exact_linear_bearings_in_both_roles_and_descriptor_pins(self):
        import json
        pins = json.loads((source.ROOT / "release/inputs/payloads.json").read_bytes())
        self.assertEqual({key: pins[key] for key in linear_bearings.binary_inputs()},
                         linear_bearings.binary_inputs())
        for role in source.ROLES:
            tree = source.read_tree(source.ROOT / "pack" / role)
            for name, raw in linear_bearings.definitions().items():
                self.assertEqual(tree[name], raw)
                meta = tomllib.loads(raw.decode())
                self.assertEqual(meta["side"], "both")
                self.assertEqual(meta["download"]["hash-format"], "sha512")
                self.assertIn(meta["update"]["modrinth"], [
                    {"mod-id": "ZTwCjE7O", "version": "8SJdnoXS"},
                    {"mod-id": "xLxyRluH", "version": "MQ6XuOMQ"}])
            for row in linear_bearings.payload_rows():
                self.assertEqual(tree["payloads.tsv"].splitlines(keepends=True).count(row), 1)

    def test_unindexed_and_missing_members_refused(self):
        with self.assertRaises(ValueError):
            source.graph({**self.tree, "config/unreviewed.toml": b"x"})
        del self.tree[source.SCRIPT]
        with self.assertRaises(ValueError):
            source.graph(self.tree)

    def test_rehashed_metadata_does_not_hide_payload_change(self):
        name = "mods/kubejs.pw.toml"
        digest = tomllib.loads(self.tree[name].decode())["download"]["hash"]
        changed = ("0" if digest[0] != "0" else "1") + digest[1:]
        self.tree[name] = self.tree[name].replace(digest.encode(), changed.encode())
        with self.assertRaisesRegex(ValueError, "Payload manifest/graph mismatch"):
            source.graph(source.refreshed(self.tree))

    def test_duplicate_installed_payload_refused(self):
        index = self.tree["index.toml"].decode()
        name = "mods/kubejs.pw.toml"
        alias = "mods/duplicate.pw.toml"
        self.tree[alias] = self.tree[name]
        self.tree["index.toml"] = (index + f'\n[[files]]\nfile = "{alias}"\n'
                                  f'hash = "{source.sha(self.tree[alias])}"\nmetafile = true\n').encode()
        with self.assertRaises(ValueError):
            source.graph(source.refreshed(self.tree))

    def test_component_references_have_exact_hosted_runtime_and_source_pins(self):
        assets = source.hosted_assets()
        for role in source.ROLES:
            tree = source.read_tree(source.ROOT / "pack" / role)
            for name, raw in tree.items():
                if name.endswith(".pw.toml") and b"Exact separately hosted component;" in raw:
                    meta = tomllib.loads(raw.decode())
                    self.assertTrue(any(a["url"] == meta["download"]["url"] and
                                        a["sha256"] == meta["download"]["hash"] for a in assets))


@unittest.skipUnless(os.environ.get("MCA_BASELINE_CACHE"), "requires pinned external baseline cache")
class BaselineComparisonTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.cache = Path(os.environ["MCA_BASELINE_CACHE"])
        cls.archive = source.baseline(cls.cache)

    def test_baseline_and_import_overwrite_refusal(self):
        with patch.object(source, "baseline", return_value=self.archive):
            source.compare(self.cache)
            with self.assertRaisesRegex(ValueError, "already exists"):
                source.import_baseline(self.cache)

    def test_changed_provider_id_is_refused_even_with_valid_closure(self):
        original = source.read_tree
        def changed(path):
            tree = original(path)
            if path.name == "client-integrated":
                name = "mods/kubejs.pw.toml"
                tree[name] = tree[name].replace(b'version = "', b'version = "changed-', 1)
                tree = source.refreshed(tree)
                source.graph(tree)  # Pin-consistent serialization is insufficient.
            return tree
        with patch.object(source, "baseline", return_value=self.archive), \
                patch.object(source, "read_tree", side_effect=changed), \
                self.assertRaisesRegex(ValueError, "Baseline source changed"):
            source.compare(self.cache)

    def test_changed_qol_provider_is_refused_even_with_valid_closure(self):
        original = source.read_tree
        def changed(path):
            tree = original(path)
            if path.name == "client-integrated":
                name = "mods/xaeros-minimap.pw.toml"
                tree[name] = tree[name].replace(b'irjR7dHk', b'other-id')
                tree = source.refreshed(tree)
                source.graph(tree)
            return tree
        with patch.object(source, "baseline", return_value=self.archive), \
                patch.object(source, "read_tree", side_effect=changed), \
                self.assertRaisesRegex(ValueError, "Reviewed client addition changed"):
            source.compare(self.cache)

    def test_policy_drift_is_refused(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root / "pack").mkdir()
            (root / "pack/selected-policy.mca").write_bytes(b"changed policy")
            trees = {role: source.read_tree(source.ROOT / "pack" / role) for role in source.ROLES}
            # Supply exact graph/script inputs, changing only the settings policy.
            for name, raw in source.generated_scripts().items():
                path = root / "pack" / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(raw)
            assets = source.hosted_assets()
            scripts = source.generated_scripts()
            with patch.object(source, "ROOT", root), \
                    patch.object(source, "baseline", return_value=self.archive), \
                    patch.object(source, "read_tree", side_effect=lambda p: trees[p.name]), \
                    patch.object(source, "hosted_assets", return_value=assets), \
                    patch.object(source, "generated_scripts", return_value=scripts), \
                    self.assertRaisesRegex(ValueError, "settings policy changed"):
                source.compare(self.cache)

    def test_changed_linear_bearing_provider_is_refused_in_either_role(self):
        original = source.read_tree
        for role in source.ROLES:
            with self.subTest(role=role):
                def changed(path):
                    tree = original(path)
                    if path.name == role:
                        name = "mods/linear-bearing.pw.toml"
                        tree[name] = tree[name].replace(b"8SJdnoXS", b"other-id")
                        tree = source.refreshed(tree)
                        source.graph(tree)
                    return tree
                with patch.object(source, "baseline", return_value=self.archive), \
                        patch.object(source, "read_tree", side_effect=changed), \
                        self.assertRaisesRegex(ValueError, "Reviewed .* addition changed"):
                    source.compare(self.cache)

    def test_changed_clientsort_provider_is_refused_even_with_valid_closure(self):
        original = source.read_tree
        def changed(path):
            tree = original(path)
            if path.name == "client-integrated":
                name = "mods/clientsort.pw.toml"
                tree[name] = tree[name].replace(b"2c4hM8Ut", b"other-id")
                tree = source.refreshed(tree)
                source.graph(tree)
            return tree
        with patch.object(source, "baseline", return_value=self.archive), \
                patch.object(source, "read_tree", side_effect=changed), \
                self.assertRaisesRegex(ValueError, "Reviewed client addition changed"):
            source.compare(self.cache)


if __name__ == "__main__":
    unittest.main()
