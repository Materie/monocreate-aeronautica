"""Original Materie/AI-assisted 1.2.6 client-only assembler, 2026-12-08; MIT.

Offline export only. No installation, updater rebuild, Git mutation or publication.
"""
import argparse
import importlib.util
from pathlib import Path
import tempfile

import hotfix

NEW_SOURCE = (
    "release/label.py", "release/baseline-v1.2.5.sha256",
    "pack/jei-label-fixes/build.py", "pack/jei-label-fixes/client-script.js",
    "pack/jei-label-fixes/README.md", "pack/jei-label-fixes/tests/label.cjs",
    "pack/jei-label-fixes/tests/test_build.py",
)


def assemble(base_dir, output):
    spec = importlib.util.spec_from_file_location("label_overlay",
        hotfix.core.ROOT / "pack/jei-label-fixes/build.py")
    overlay = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(overlay)
    # The overlay independently verifies the v1.2.5 archive and original script,
    # and proves that only four client graph files would change.
    with tempfile.TemporaryDirectory(prefix="mca-label-overlay-", dir=output.resolve().parent) as tmp:
        stage = Path(tmp) / "graphs"
        overlay.build(base_dir / "release-files.zip", stage)
        script = (stage / "client-integrated" / overlay.SCRIPT).read_bytes()
    hotfix.assemble(base_dir, output, tag="v1.2.6", base="v1.2.5",
        baseline_lock=hotfix.core.HERE / "baseline-v1.2.5.sha256",
        script=script, extra_source=NEW_SOURCE)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-assets", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    assemble(args.base_assets, args.output)
