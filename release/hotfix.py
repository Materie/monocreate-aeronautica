"""Original Materie/AI-assisted 1.2.5 client-only assembler, 2026-12-08; MIT.
Offline export only. No updater rebuild, installation, game launch or publication.
"""
import argparse
import importlib.util
import json
from pathlib import Path
import re

import build as core

TAG = "v1.2.5"
BASE = "v1.2.4"
SCRIPT = "client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js"
NEW_SOURCE = ("release/hotfix.py", "release/verify_hotfix.py", "release/baseline-v1.2.4.sha256")
CHANGED_ASSETS = {"PACK-FIXES.md", "RELEASE-NOTES.md", "release-files.zip",
                  "target.mca", "envelope.mca", "channel.mca",
                  "pack-customization-source.zip", "delivery-source.zip", "SHA256SUMS"}


def assemble(base_dir, output, *, tag=TAG, base=BASE, baseline_lock=None,
             script=None, extra_source=NEW_SOURCE):
    output = output.resolve()
    if output.exists() or output == core.ROOT or output.is_relative_to(core.ROOT):
        raise ValueError("Choose a NEW external output directory")
    assets = {}
    for line in (baseline_lock or core.HERE / "baseline-v1.2.4.sha256").read_text(encoding="ascii").splitlines():
        expected, name = line.split("  ", 1)
        raw = (base_dir / name).read_bytes()
        if core.sha(raw) != expected:
            raise ValueError("Wrong baseline asset: " + name)
        assets[name] = raw
    if core.fields(assets["channel.mca"])["release"] != base:
        raise ValueError("Wrong baseline release")
    before_assets = dict(assets)
    before_assets["SHA256SUMS"] = (base_dir / "SHA256SUMS").read_bytes()
    core.EXTRA_SOURCE += extra_source
    tree = core.source_tree()
    spec = importlib.util.spec_from_file_location("viewer_overlay", core.ROOT / "pack/jei-cleanup/build.py")
    overlay = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(overlay)
    if script is None:
        script = overlay.render_script()
    content = core.members(assets["release-files.zip"])
    before = dict(content)
    old_hash, new_hash = core.sha(content[SCRIPT]), core.sha(script)
    if old_hash == new_hash:
        raise ValueError("No client script change")
    content[SCRIPT] = script
    index_path = "client-integrated/index.toml"
    old = f'file = "{overlay.SCRIPT}"\nhash = "{old_hash}"'.encode()
    new = f'file = "{overlay.SCRIPT}"\nhash = "{new_hash}"'.encode()
    if content[index_path].count(old) != 1:
        raise ValueError("Unexpected viewer index entry")
    content[index_path] = content[index_path].replace(old, new)
    manifest_path = "client-integrated/payloads.tsv"
    old = f"{overlay.SCRIPT}\tSHA-256\t{old_hash}\n".encode()
    new = f"{overlay.SCRIPT}\tSHA-256\t{new_hash}\n".encode()
    if content[manifest_path].count(old) != 1:
        raise ValueError("Unexpected viewer payload pin")
    content[manifest_path] = content[manifest_path].replace(old, new)
    pack_path = "client-integrated/pack.toml"
    pack = content[pack_path]
    old_index_hash = core.sha(before[index_path])
    old = f'hash = "{old_index_hash}"'.encode()
    if pack.count(old) != 1:
        raise ValueError("Unexpected pack index pin")
    pack = pack.replace(old, f'hash = "{core.sha(content[index_path])}"'.encode())
    content[pack_path] = re.sub(rb'^version = ".*"$', f'version = "{tag}"'.encode(), pack, count=1, flags=re.M)
    expected = {SCRIPT, index_path, manifest_path, pack_path}
    graph_delta = {n for n in content if n.startswith(("client-integrated/", "dedicated-server/"))
                   and content[n] != before[n]}
    if graph_delta != expected:
        raise ValueError("Unexpected graph delta")
    for name, raw in tree.items():
        if "/" not in name and name.endswith((".md", ".txt", ".json")):
            content[name] = raw
    pack_source = {n.removeprefix("pack/"): raw for n, raw in tree.items() if n.startswith("pack/")}
    pack_source_zip = core.archive(pack_source)
    content["sources/pack-customization-source.zip"] = pack_source_zip
    paths = sorted(n for n in content if n.startswith(("client-integrated/", "dedicated-server/")))
    content["graph-files.tsv"] = "".join(f"{n}\tSHA-256\t{core.sha(content[n])}\n" for n in paths).encode()
    target = core.fields(before["target.mca"])
    target["release"] = tag
    for key, value in list(target.items()):
        if key.startswith("asset."):
            row = value.split("|")
            if row[5] == "release":
                row[1], row[4] = core.sha(content[row[0]]), str(len(content[row[0]]))
                target[key] = "|".join(row)
    content["target.mca"] = core.wire("MCA-TARGET-1", target)
    envelope = core.fields(before["envelope.mca"])
    starts = envelope["starts"].split(",")
    if base not in starts:
        starts.append(base)
    envelope.update(release=tag, display="MonoCreate Aeronautica " + tag.removeprefix("v"),
                    starts=",".join(starts),
                    **{"start." + base: core.sha(before["target.mca"]),
                       "descriptor-sha256": core.sha(content["target.mca"])})
    content["envelope.mca"] = core.wire("MCA-ENVELOPE-1", envelope)
    for name, raw in before.items():
        if (name.startswith(("dedicated-server/", "tools/", "tool-notices/", "sources/"))
                and name != "sources/pack-customization-source.zip") or name in ("updater.jar", "selected-policy.mca"):
            if content[name] != raw:
                raise ValueError("Immutable baseline member changed: " + name)
    assets.update({
        "PACK-FIXES.md": tree["PACK-FIXES.md"], "RELEASE-NOTES.md": tree["RELEASE-NOTES.md"],
        "pack-customization-source.zip": pack_source_zip,
        "release-files.zip": core.archive(content),
        "target.mca": content["target.mca"], "envelope.mca": content["envelope.mca"],
        "channel.mca": core.wire("MCA-CHANNEL-1", {"pack": "monocreate-aeronautica",
            "channel": "stable", "release": tag,
            "envelope-sha256": core.sha(content["envelope.mca"])}),
        "delivery-source.zip": core.archive({n: raw for n, raw in tree.items() if n != "SHA256SUMS"})})
    assets["SHA256SUMS"] = "".join(f"{core.sha(raw)}  {n}\n" for n, raw in sorted(assets.items())).encode()
    tree["SHA256SUMS"] = assets["SHA256SUMS"]
    for name in set(assets) - CHANGED_ASSETS:
        if assets[name] != before_assets[name]:
            raise ValueError("Immutable baseline asset changed: " + name)
    core.inspect(assets)
    output.mkdir(parents=True, exist_ok=False)
    for folder, files in (("candidate", content), ("release-assets", assets), ("repository", tree)):
        for name, raw in files.items():
            p = output / folder / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(raw)
    proposal = {"release": tag, "baseline": base, "destination": "Materie/monocreate-aeronautica",
        "source_files": {n: core.sha(raw) for n, raw in sorted(tree.items())},
        "source_archive_members": sorted(n for n in tree if n != "SHA256SUMS"),
        "release_assets": {n: {"sha256": core.sha(raw), "bytes": len(raw)} for n, raw in sorted(assets.items())},
        "candidate_members": {n: core.sha(raw) for n, raw in sorted(content.items())},
        "graph_changed_files": sorted(graph_delta),
        "updater_and_server": "Byte-identical to " + base + "; no tool/admin bundle replacement",
        "runtime_acceptance": "Owner live test pending", "publication": "Not performed by this builder"}
    (output / "PUBLICATION-ALLOWLIST.json").write_bytes(core.js(proposal))
    print(json.dumps({"stage": str(output), "assets": len(assets), "source_files": len(tree),
                      "client_script_sha256": new_hash, "server_and_updater_unchanged": True}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-assets", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    assemble(args.base_assets, args.output)
