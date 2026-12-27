"""Offline inventory, freshness and packaging regressions with original fixtures."""
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assemble
import mod_list


def meta(name="Fixture", filename="fixture.jar", digest="1" * 64, extra="", side="both"):
    return ((f"name = {json.dumps(name)}\n" if name is not None else "")
            + f'filename = {json.dumps(filename)}\nside = "{side}"\n'
            + f'[download]\nhash-format = "sha256"\nhash = "{digest}"\n'
            + extra).encode()


def fixture(client=None, server=None, reverse=False):
    tree = {}
    for role, mods in zip(mod_list.ROLES, (client or {}, server or {})):
        entries = list(mods.items())
        if reverse:
            entries.reverse()
        index = 'hash-format = "sha256"\n' + ("" if entries else "files = []\n")
        for name, raw in entries:
            tree[f"pack/{role}/{name}"] = raw
            index += (f'\n[[files]]\nfile = "{name}"\nhash = "{mod_list.sha(raw)}"\n'
                      'metafile = true\n')
        index = index.encode()
        tree[f"pack/{role}/index.toml"] = index
        tree[f"pack/{role}/pack.toml"] = (
            '[index]\nfile = "index.toml"\nhash-format = "sha256"\n'
            f'hash = "{mod_list.sha(index)}"\n').encode()
    return tree


class ModListTests(unittest.TestCase):
    def test_role_membership_comes_from_indexes_not_side(self):
        shared = meta(side="client")
        tree = fixture({"mods/shared.pw.toml": shared,
                        "mods/client.pw.toml": meta("Client only", "client.jar")},
                       {"mods/shared.pw.toml": shared,
                        "mods/server.pw.toml": meta("Server only", "server.jar")})
        rows = {r["identity"][0]: r for r in mod_list.inventory(tree)}
        self.assertEqual(rows["fixture.jar"]["roles"], set(mod_list.ROLES))
        self.assertEqual(rows["client.jar"]["roles"], {"client-integrated"})
        self.assertEqual(rows["server.jar"]["roles"], {"dedicated-server"})
        page = mod_list.render(tree).decode()
        self.assertIn("3 distinct artifact identities (Client: 2, Server: 2)", page)
        self.assertIn("| Fixture | Client + Server |", page)
        self.assertIn("| Server only | Server |", page)

    def test_missing_optional_metadata_is_explicit(self):
        page = mod_list.render(fixture({"mods/unknown.pw.toml": meta(None)})).decode()
        self.assertIn("| Name unavailable |", page)
        self.assertIn("| Unavailable |", page)
        self.assertNotIn("https://modrinth.com/mod/", page)
        direct = meta(extra='url = "https://example.org/exact.jar"\n')
        page = mod_list.render(fixture({"mods/direct.pw.toml": direct})).decode()
        self.assertIn("Project metadata unavailable", page)
        self.assertIn("[Exact download](https://example.org/exact.jar)", page)

    def test_provider_ids_are_not_semantic_versions_or_guessed_slugs(self):
        raw = meta(extra=('[update.modrinth]\nmod-id = "Project123"\nversion = "Opaque456"\n'
                          '[update.curseforge]\nproject-id = 123\nfile-id = 456\n'))
        page = mod_list.render(fixture({"mods/provider.pw.toml": raw})).decode()
        self.assertIn("https://modrinth.com/mod/Project123/version/Opaque456", page)
        self.assertIn("https://www.curseforge.com/projects/123/files/456", page)
        self.assertIn("Semantic versions are not guessed", page)

    def test_ordering_is_deterministic_including_case_and_identity_ties(self):
        mods = {"mods/z.pw.toml": meta("zeta", "z.jar"),
                "mods/a.pw.toml": meta("Alpha", "a.jar"),
                "mods/b.pw.toml": meta("alpha", "b.jar")}
        first = mod_list.render(fixture(mods))
        self.assertEqual(first, mod_list.render(dict(reversed(list(fixture(mods, reverse=True).items())))))
        self.assertLess(first.index(b"<code>a.jar"), first.index(b"<code>b.jar"))
        self.assertLess(first.index(b"<code>b.jar"), first.index(b"<code>z.jar"))

    def test_duplicate_identity_in_one_role_is_refused(self):
        raw = meta()
        with self.assertRaisesRegex(ValueError, "duplicate artifact identity"):
            mod_list.inventory(fixture({"mods/a.pw.toml": raw, "mods/b.pw.toml": raw}))

    def test_conflicting_installed_filename_in_one_role_is_refused(self):
        for name in ("fixture.jar", "FIXTURE.jar"):
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "duplicate installed filename"):
                mod_list.inventory(fixture({"mods/a.pw.toml": meta(),
                                            "mods/b.pw.toml": meta(filename=name, digest="2" * 64)}))

    def test_different_artifacts_with_same_name_remain_separate(self):
        tree = fixture({"mods/a.pw.toml": meta()}, {"mods/a.pw.toml": meta(digest="2" * 64)})
        self.assertEqual(len(mod_list.inventory(tree)), 2)
        self.assertEqual(mod_list.render(tree).count(b"| Fixture |"), 2)

    def test_shared_identity_preserves_different_names_and_links(self):
        tree = fixture({"mods/a.pw.toml": meta("First", extra='url = "https://example.org/a"\n')},
                       {"mods/b.pw.toml": meta("Second", extra='url = "https://example.org/b"\n')})
        rows = mod_list.inventory(tree)
        self.assertEqual(len(rows), 1)
        self.assertEqual(rows[0]["names"], {"First", "Second"})
        page = mod_list.render(tree)
        self.assertIn(b"First<br>Second", page)
        self.assertIn(b"https://example.org/a", page)
        self.assertIn(b"https://example.org/b", page)

    def test_non_mod_assets_are_not_listed(self):
        tree = fixture({"mods/a.pw.toml": meta(), "shaderpacks/shader.pw.toml": meta("Shader")})
        self.assertEqual(len(mod_list.inventory(tree)), 1)
        self.assertNotIn(b"| Shader |", mod_list.render(tree))

    def test_malformed_or_unpinned_source_fails_closed(self):
        original = fixture({"mods/a.pw.toml": meta()})
        for kind in ("index-pin", "meta-pin", "missing", "unindexed", "unsafe", "bad-hash"):
            tree = dict(original)
            prefix = "pack/client-integrated/"
            if kind == "index-pin":
                tree[prefix + "index.toml"] += b"\n"
            elif kind == "meta-pin":
                tree[prefix + "mods/a.pw.toml"] += b"\n"
            elif kind == "missing":
                del tree[prefix + "mods/a.pw.toml"]
            elif kind == "unindexed":
                tree[prefix + "mods/unindexed.pw.toml"] = meta()
            elif kind == "unsafe":
                tree = fixture({"mods/a.pw.toml": meta(filename="../escape.jar")})
            else:
                tree = fixture({"mods/a.pw.toml": meta(digest="not-a-hash")})
            with self.subTest(kind=kind), self.assertRaises((ValueError, KeyError)):
                mod_list.inventory(tree)

    def test_duplicate_index_entry_is_refused(self):
        tree = fixture({"mods/a.pw.toml": meta()})
        prefix = "pack/client-integrated/"
        index = tree[prefix + "index.toml"]
        original_hash = mod_list.sha(index).encode()
        index += b"\n[[files]]" + index.split(b"[[files]]")[1]
        tree[prefix + "index.toml"] = index
        tree[prefix + "pack.toml"] = tree[prefix + "pack.toml"].replace(
            original_hash,
            mod_list.sha(index).encode())
        with self.assertRaisesRegex(ValueError, "duplicate index entry"):
            mod_list.inventory(tree)

    def test_markdown_and_urls_are_escaped(self):
        raw = meta("<script>|[x]\n`", filename="weird|`name.jar",
                   extra='url = "https://example.org/a(b).jar"\n')
        page = mod_list.render(fixture({"mods/a.pw.toml": raw})).decode()
        self.assertNotIn("<script>", page)
        self.assertIn("&lt;script&gt;", page)
        self.assertIn("weird&#124;`name.jar", page)
        self.assertIn("https://example.org/a%28b%29.jar", page)
        self.assertIsNone(mod_list.url("javascript:alert(1)"))
        self.assertIsNone(mod_list.url("https://user:secret@example.org/file"))

    def test_release_context_and_definition_links(self):
        tree = fixture({"mods/a.pw.toml": meta()})
        page = mod_list.render(tree, release="fixture-release").decode()
        self.assertIn("Release build inventory: <code>fixture-release</code>", page)
        self.assertIn("](client-integrated/mods/a.pw.toml)", page)
        self.assertNotIn("](pack/client-integrated/", page)
        self.assertNotIn("Development checkout inventory", page)

    def test_stale_source_is_refused_before_assembly_or_tool_execution(self):
        tree = fixture({"mods/a.pw.toml": meta()})
        with patch.object(assemble, "check_toolchain") as tool:
            with self.assertRaisesRegex(ValueError, "missing or stale"):
                assemble.assemble(tree, {}, "unused", None, None, None)
            tool.assert_not_called()
        tree["MODLIST.md"] = mod_list.render(tree)
        mod_list.check(tree)
        tree["MODLIST.md"] += b"manual edit"
        with self.assertRaisesRegex(ValueError, "missing or stale"):
            mod_list.check(tree)

    def test_cli_missing_fresh_and_stale_checks_do_not_write(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            files = {**fixture({"mods/a.pw.toml": meta()}),
                     "release/mod_list.py": Path(mod_list.__file__).read_bytes()}
            for name, raw in files.items():
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(raw)
            command = [sys.executable, "-B", str(root / "release/mod_list.py")]
            result = subprocess.run([*command, "--check"], capture_output=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertFalse((root / "MODLIST.md").exists())
            subprocess.run(command, check=True, capture_output=True)
            subprocess.run([*command, "--check"], check=True, capture_output=True)
            original = (root / "MODLIST.md").read_bytes()
            subprocess.run(command, check=True, capture_output=True)
            self.assertEqual((root / "MODLIST.md").read_bytes(), original)
            (root / "MODLIST.md").write_bytes(original + b"manual edit")
            result = subprocess.run([*command, "--check"], capture_output=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertEqual((root / "MODLIST.md").read_bytes(), original + b"manual edit")

    def test_checkout_inventory_is_fresh(self):
        tree = mod_list.source(mod_list.ROOT)
        tree["MODLIST.md"] = (mod_list.ROOT / "MODLIST.md").read_bytes().replace(b"\r\n", b"\n")
        mod_list.check(tree)


if __name__ == "__main__":
    unittest.main()
