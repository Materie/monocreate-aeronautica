"""Canonical documentation, local links and bundle guide mappings."""
import json
from pathlib import Path
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import doc_links
from verify_assembly import CURRENT_DOCUMENTS, SETUP_DOCUMENTS


class DocumentationTests(unittest.TestCase):
    def test_source_links(self):
        files = doc_links.source_files()
        doc_links.check(files, files)

    def test_missing_targets_and_anchors_refuse(self):
        for text in ("[guide](missing.md)", "[guide](guide.md#missing)"):
            with self.subTest(text=text), self.assertRaises(ValueError):
                doc_links.check({"README.md": text.encode(), "guide.md": b"# Existing\n"})
        doc_links.check({"README.md": b"[guide](guide.md#existing)",
                         "guide.md": b"# Existing\n"})

    def test_guide_mapping_is_exact_and_self_contained(self):
        files = doc_links.source_files()
        rules = json.loads(files["release/export-rules.json"])
        self.assertEqual(set(rules["current_documents"]), CURRENT_DOCUMENTS)
        self.assertEqual(CURRENT_DOCUMENTS | set(rules["setup_document_roots"]), SETUP_DOCUMENTS)
        self.assertFalse(any(n.startswith("docs/maintainers/") for n in CURRENT_DOCUMENTS))
        doc_links.check({n: files[n] for n in SETUP_DOCUMENTS}, files)

    def test_updater_documentation_provenance(self):
        import hashlib
        files = doc_links.source_files()
        provenance = json.loads(files["updater/PROVENANCE.json"])
        # documentation_adaptation records an earlier transformation, not final
        # current bytes (several docs evolved again before the published baseline).
        for name, digest in provenance["documentation_current_sha256"].items():
            self.assertEqual(digest, hashlib.sha256(
                files["updater/" + name].replace(b"\r\n", b"\n")).hexdigest(), name)


if __name__ == "__main__":
    unittest.main()
