"""One-shot, checksum-bound import of assembly metadata, never pack graphs.

Not a normal build step. Refuses existing destinations. Original Materie work
with AI assistance, 2026; scoped MIT, third-party records retain their scopes.
"""
import argparse
import json
from pathlib import Path
import tomllib

import build as core
import client_qol
import client_sort
import linear_bearings
import dh_ae2
from check import verified_assets


def capture(cache):
    verified_assets(cache)
    published = cache / "v1.2.7"
    content = core.members((published / "release-files.zip").read_bytes())
    target = core.fields(content["target.mca"])
    rows = {k[6:]: v.split("|") for k, v in target.items() if k.startswith("asset.")}
    by_path = {r[0]: r for r in rows.values()}
    hosted = [a for repo in json.loads((core.ROOT / "HOSTED-COMPONENTS.json").read_bytes())
              ["repositories"].values() for a in repo["assets"].values()]
    payloads = {}
    for role in core.ROLES:
        for path in (core.ROOT / "pack" / role).rglob("*.pw.toml"):
            raw = path.read_bytes().replace(b"\r\n", b"\n")
            meta = tomllib.loads(raw.decode())
            name = role + "/" + path.relative_to(core.ROOT / "pack" / role).as_posix()
            if core.sha(raw) in dh_ae2.binary_inputs():
                pin = dh_ae2.binary_inputs()[core.sha(raw)]
            elif name in by_path:
                row = rows[by_path[name][6]]
                pin = {"sha256": row[1], "bytes": int(row[4]), "locator": row[5]}
            elif core.sha(raw) in (linear_bearings.binary_inputs() | (
                    client_qol.binary_inputs() | client_sort.binary_inputs()
                    if role == "client-integrated" else {})):
                pin = (linear_bearings.binary_inputs() | client_qol.binary_inputs()
                       | client_sort.binary_inputs())[core.sha(raw)]
            else:
                matches = [a for a in hosted if a["sha256"] == meta["download"]["hash"]]
                if len(matches) != 1:
                    raise ValueError("Missing hosted identity: " + name)
                a = matches[0]
                pin = {"sha256": a["sha256"], "bytes": a["bytes"], "locator": a["url"]}
            payloads[core.sha(raw)] = pin
    # Keep protocol/root/legal structure, not current file hashes or role graphs.
    protocol = {k: v for k, v in target.items() if not k.startswith("asset.") and k != "release"}
    shared = {}
    inputs = {}
    for key, row in rows.items():
        path, digest, kind, role, size, locator, deps = row
        if role != "shared":
            continue
        shared[key] = {"path": path, "kind": kind, "deps": deps}
        if locator != "release":
            shared[key]["external"] = {"sha256": digest, "bytes": int(size), "locator": locator}
        elif path.startswith("tools/"):
            # Official unchanged tool bundle, not a predecessor graph.
            inputs[path] = {"sha256": digest, "bytes": int(size),
                            "url": "https://github.com/Materie/monocreate-aeronautica/releases/download/v1.2.7/bundled-tools.zip",
                            "archive_member": path,
                            "archive_sha256": core.sha((published / "bundled-tools.zip").read_bytes())}
        elif path.startswith("sources/") and Path(path).name not in ("updater-source.zip", "pack-customization-source.zip"):
            a, = [a for a in hosted if a["sha256"] == digest and a["bytes"] == int(size)]
            inputs[path] = dict(a)
    envelope = core.fields(content["envelope.mca"])
    compatibility = {k: v for k, v in envelope.items() if k == "starts" or k.startswith("start.")}
    compatibility["starts"] += ",v1.2.7"
    compatibility["start.v1.2.7"] = core.sha(content["target.mca"])
    envelope = {k: v for k, v in envelope.items()
                if k not in compatibility and k not in ("release", "display", "descriptor-sha256", "updater")}
    prism = core.members((published / "Prism-Setup.zip").read_bytes())
    provenance = json.loads(prism[".minecraft/.mca/entry/PROVENANCE.json"])
    provenance.pop("files")
    return {
        "payloads.json": core.js(payloads),
        "protocol.json": core.js({"target": protocol, "shared": shared, "envelope": envelope}),
        "compatibility.json": core.js(compatibility),
        "cache.json": core.js(inputs),
        "instance.cfg": prism["instance.cfg"],
        "mmc-pack.json": prism["mmc-pack.json"],
        "prism-provenance.json": core.js(provenance),
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, required=True)
    args = parser.parse_args()
    destination = core.HERE / "inputs"
    if destination.exists():
        raise ValueError("Import destination already exists")
    files = capture(args.cache)
    core.inspect(files)
    destination.mkdir()
    for name, raw in files.items():
        (destination / name).write_bytes(raw)
