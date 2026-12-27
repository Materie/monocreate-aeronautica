#!/usr/bin/env python3
"""Offline repeat/export rebuild qualification. No publication or installation."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys

import assemble
from verify import unzip
from verify_assembly import verify


def require(value, message):
    if not value:
        raise ValueError(message)


def inventory(root):
    return {p.relative_to(root).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest()
            for p in root.rglob("*") if p.is_file()}


def compare(left, right, label):
    changed = sorted(n for n in left.keys() | right.keys() if left.get(n) != right.get(n))
    require(not changed, label + ": " + ", ".join(changed))


def qualify(snapshot, digest, cache, baseline, jdk, output):
    require(__debug__ and not os.environ.get("PYTHONOPTIMIZE"), "Optimized Python is unsupported")
    output = assemble.new_external(output)
    tree, _ = assemble.load_snapshot(snapshot, digest)
    output.mkdir(parents=True)
    def command(*parts):
        subprocess.run([sys.executable, "-B", *map(str, parts)], check=True, cwd=output)
    stages = [output / n for n in ("repeat-a", "repeat-b", "export-rebuild")]
    # Always execute the identified snapshot's own code, not an ambient checkout.
    source = output / "snapshot-source"
    assemble.write_tree(source, tree)
    builder = source / "release/assemble.py"
    for stage in stages[:2]:
        command(builder, "build", "--snapshot", snapshot, "--sha256", digest,
                "--cache", cache, "--jdk", jdk, "--output", stage)
        verify(stage, baseline)
    first = inventory(stages[0])
    compare(first, inventory(stages[1]), "Repeat build differs")
    archive = stages[0] / "release-assets/delivery-source.zip"
    archive_hash = hashlib.sha256(archive.read_bytes()).hexdigest()
    exported = output / "exported-source"
    # Independent archive parser, no extraction into an existing checkout.
    assemble.write_tree(exported, unzip(archive.read_bytes()))
    require(not (exported / ".git").exists(), "Export must not borrow Git metadata")
    export_snapshot = output / "export-snapshot.zip"
    command(exported / "release/assemble.py", "snapshot", "--source-archive", archive,
            "--sha256", archive_hash, "--output", export_snapshot)
    export_hash = hashlib.sha256(export_snapshot.read_bytes()).hexdigest()
    command(exported / "release/assemble.py", "build", "--snapshot", export_snapshot,
            "--sha256", export_hash, "--cache", cache, "--jdk", jdk, "--output", stages[2])
    verify(stages[2], baseline)
    rebuilt = inventory(stages[2])
    # Export provenance differs by design; every other stage file must be exact.
    compare({n: h for n, h in first.items() if n != "BUILD-REPORT.json"},
            {n: h for n, h in rebuilt.items() if n != "BUILD-REPORT.json"}, "Export rebuild differs")
    reports = [json.loads((stage / "BUILD-REPORT.json").read_bytes()) for stage in (stages[0], stages[2])]
    require(reports[1]["snapshot"]["mode"] == "exported-source", "Wrong exported snapshot mode")
    require(reports[1]["snapshot"]["source_archive_sha256"] == archive_hash, "Export source binding mismatch")
    require(reports[1]["source_files"] == {n: h for n, h in reports[0]["source_files"].items()
                                         if n != "SHA256SUMS"}, "Export source inventory differs")
    for report in reports:
        for key in ("snapshot", "snapshot_sha256", "source_files"):
            report.pop(key)
    require(reports[0] == reports[1], "Unexpected report difference")
    result = {
        "snapshot_sha256": digest, "export_archive_sha256": archive_hash,
        "export_snapshot_sha256": export_hash, "identical_repeat_stage_files": len(first),
        "identical_export_stage_files_excluding_provenance_report": len(first) - 1,
        "release_assets": inventory(stages[0] / "release-assets"),
        "report_difference": "Only snapshot identity/provenance and omitted input SHA256SUMS record",
        "runtime_acceptance": "Not claimed", "publication": "Not performed"}
    (output / "QUALIFICATION.json").write_text(json.dumps(result, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print(json.dumps(result, indent=2, sort_keys=True))
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--snapshot", required=True, type=Path)
    parser.add_argument("--sha256", required=True)
    parser.add_argument("--cache", required=True, type=Path, help="14-object shipped build cache")
    parser.add_argument("--baseline-cache", required=True, type=Path)
    parser.add_argument("--jdk", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    qualify(args.snapshot.resolve(), args.sha256, args.cache.resolve(), args.baseline_cache.resolve(),
            args.jdk.resolve(), args.output)


if __name__ == "__main__":
    main()
