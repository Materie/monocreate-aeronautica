#!/usr/bin/env python3
"""Normal snapshot/acquire/offline assembly entry. No publication or installation.

Original Materie work with AI assistance, 2026; scoped MIT.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import urllib.request
import zlib

import build as core
import pack_source

ROOT = core.ROOT
ENTRY = ".minecraft/.mca/entry/"


def require(value, message):
    if not value:
        raise ValueError(message)


def new_external(path):
    path = path.resolve()
    require(not path.exists() and not path.is_relative_to(ROOT),
            "Choose a NEW external output path")
    return path


def read_json(tree, name):
    return json.loads(tree["release/" + name])


def snapshot(output, revision=None, source_archive=None, digest=None):
    output = new_external(output)
    archive_digest = None
    if source_archive:
        raw = source_archive.read_bytes()
        require(digest and re.fullmatch("[0-9a-f]{64}", digest) and core.sha(raw) == digest,
                "Source archive SHA-256 mismatch")
        files = core.members(raw)
        with tempfile.TemporaryDirectory(dir=output.parent, prefix="export-source-") as temp:
            root = Path(temp)
            write_tree(root, files)
            tree = core.select_source(files, root)
        require(tree == files, "Source archive contains excluded or non-canonical files")
        mode, commit, archive_digest = "exported-source", None, digest
    elif revision:
        commit = subprocess.check_output(["git", "rev-parse", "--verify", revision + "^{commit}"],
                                         cwd=ROOT, text=True).strip()
        raw = subprocess.check_output(["git", "archive", "--format=zip", commit], cwd=ROOT)
        files = core.members(raw)
        # Apply exactly the same public-source selection to committed bytes.
        with tempfile.TemporaryDirectory(dir=output.parent, prefix="snapshot-") as temp:
            root = Path(temp)
            write_tree(root, files)
            tree = core.select_source(files, root)
        mode = "git-commit"
    else:
        commit = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
        names = core.working_source_names(include_untracked=True)
        # Reuse ignored-path treatment even for force-tracked local files.
        ignored = subprocess.run(["git", "check-ignore", "--no-index", "-z", "--stdin"],
                                 cwd=ROOT, input=("\0".join(sorted(names)) + "\0").encode(),
                                 stdout=subprocess.PIPE, check=False)
        require(ignored.returncode in (0, 1), "Cannot determine ignored source paths")
        names -= set(ignored.stdout.decode().split("\0"))
        tree = core.select_source(names, ROOT)
        mode = "explicit-working-candidate"
    info = {"mode": mode, "parent_commit": commit,
            "files": {n: core.sha(b) for n, b in sorted(tree.items())}}
    if archive_digest:
        info["source_archive_sha256"] = archive_digest
    raw = core.archive({"snapshot.json": core.js(info),
                        **{"source/" + n: b for n, b in tree.items()}})
    core.inspect({"source-snapshot.zip": raw})
    with output.open("xb") as dest:
        dest.write(raw)
    print(core.sha(raw))


def load_snapshot(path, digest):
    raw = path.read_bytes()
    require(re.fullmatch("[0-9a-f]{64}", digest) and core.sha(raw) == digest,
            "Snapshot SHA-256 mismatch")
    files = core.members(raw)
    info = json.loads(files.pop("snapshot.json"))
    require(all(n.startswith("source/") for n in files), "Unexpected snapshot member")
    tree = {n[7:]: b for n, b in files.items()}
    require(info["files"] == {n: core.sha(b) for n, b in tree.items()}, "Snapshot inventory mismatch")
    return tree, info


def write_tree(root, files):
    for name, raw in files.items():
        core.safe(name)
        path = root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(raw)


def verified(raw, pin):
    require(core.sha(raw) == pin["sha256"] and len(raw) == pin["bytes"],
            "External input checksum/size mismatch")
    return raw


def cached(cache, pin):
    path = cache / pin["sha256"]
    require(not path.is_symlink(), "Linked cache input refused")
    return verified(path.read_bytes(), pin)


def download(url, limit):
    require(url.startswith("https://"), "Only official HTTPS locators are accepted")
    with urllib.request.urlopen(url, timeout=120) as response:
        require(response.url.startswith("https://"), "Non-HTTPS redirect")
        raw = response.read(limit + 1)
    require(len(raw) <= limit, "Oversized external input")
    return raw


def acquire(tree, cache):
    require(not cache.resolve().is_relative_to(ROOT) and not cache.is_symlink(),
            "Cache must be external and not linked")
    cache.mkdir(parents=True, exist_ok=True)
    for pin in read_json(tree, "inputs/cache.json").values():
        path = cache / pin["sha256"]
        if path.exists() or path.is_symlink():
            cached(cache, pin)  # Fail closed; never repair or overwrite.
            continue
        if "archive_member" in pin:
            raw = download(pin["url"], 64 * 1024 * 1024)
            require(core.sha(raw) == pin["archive_sha256"], "Tool archive pin mismatch")
            raw = core.members(raw)[pin["archive_member"]]
        else:
            raw = download(pin["url"], pin["bytes"])
        verified(raw, pin)
        with path.open("xb") as dest:
            dest.write(raw)


def locator(meta):
    download = meta["download"]
    if download.get("mode", "url") == "url":
        return download["url"]
    require(download["mode"] == "metadata:curseforge", "Unknown provider mode")
    ids = meta["update"]["curseforge"]
    return f'curseforge:{ids["project-id"]}:{ids["file-id"]}'


def descriptor(tree, content, config):
    spec = read_json(tree, "inputs/protocol.json")
    target = dict(spec["target"], release=config["release"])
    old_updater = target["updater"]
    target["updater"] = "updater-" + config["updater"]

    def asset(key, path, kind, role="shared", deps="-", external=None):
        core.safe(path)
        if external:
            digest, size, loc = external["sha256"], external["bytes"], external["locator"]
            require(loc.startswith(("https://", "curseforge:")), "Invalid external locator")
        else:
            raw = content[path]
            digest, size, loc = core.sha(raw), len(raw), "release"
        target["asset." + key] = "|".join((path, digest, kind, role, str(size), loc, deps))

    for key, row in spec["shared"].items():
        key = target["updater"] if key == old_updater else key
        asset(key, row["path"], row["kind"], deps=row["deps"], external=row.get("external"))
    pins = read_json(tree, "inputs/payloads.json")
    used = set()
    for role, prefix in zip(core.ROLES, ("c", "s")):
        graph = {n[len(role) + 1:]: b for n, b in content.items() if n.startswith(role + "/")}
        pack_source.graph(graph)
        roots = []
        index = core.tomllib.loads(graph["index.toml"].decode())
        for number, entry in enumerate(index["files"]):
            path = role + "/" + entry["file"]
            key = f"{prefix}-file-{number:03}"
            roots.append(key)
            if entry["metafile"]:
                raw = content[path]
                meta = core.tomllib.loads(raw.decode())
                digest = core.sha(raw)
                pin = pins[digest]
                used.add(digest)
                require(locator(meta) == pin["locator"], "Provider locator differs from pin")
                # The registry binds the entire metafile (provider IDs and download
                # hash included), not just a filename or mutable project URL.
                payload = key + "-payload"
                asset(payload, f"official/{prefix}-{number:03}.bin", "payload", role, external=pin)
                asset(key, path, "metadata", role, payload)
            else:
                asset(key, path, "payload", role)
        asset(prefix + "-index", role + "/index.toml", "index", role, ",".join(roots))
        asset(prefix + "-payload-manifest", role + "/payloads.tsv", "metadata", role)
        asset(prefix + "-pack", role + "/pack.toml", "pack", role,
              f"{prefix}-index,{prefix}-payload-manifest,graph-manifest")
    require(used == set(pins), "Unused/missing pinned payload definitions")
    return core.wire("MCA-TARGET-1", target)


def check_toolchain(config, jdk):
    pin = config["toolchain"]
    require(sys.version.split()[0] == pin["python"] and zlib.ZLIB_RUNTIME_VERSION == pin["zlib"],
            "Pinned Python/zlib required")
    compiler = jdk / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    version = subprocess.check_output([compiler, "-version"], stderr=subprocess.STDOUT, text=True).strip()
    require(version == pin["javac"], "Pinned javac required")
    release = dict(line.split("=", 1) for line in (jdk / "release").read_text().splitlines() if "=" in line)
    require(release["JAVA_RUNTIME_VERSION"].strip('"') == pin["java_runtime"]
            and release["IMPLEMENTOR"].strip('"') == pin["java_implementor"], "Pinned JDK vendor/runtime required")


def release_envelope(tree, content, config):
    envelope = dict(read_json(tree, "inputs/protocol.json")["envelope"],
                    **read_json(tree, "inputs/compatibility.json"))
    # Same release reconstruction must not declare itself as a predecessor.
    if config["release"] in envelope["starts"].split(","):
        envelope["starts"] = ",".join(n for n in envelope["starts"].split(",") if n != config["release"])
        envelope.pop("start." + config["release"], None)
    envelope.update(release=config["release"], display=config["display"], updater=config["updater"],
                    **{"descriptor-sha256": core.sha(content["target.mca"])})
    return envelope


def assemble(tree, info, digest, cache, jdk, output):
    import mod_list
    mod_list.check(tree)
    output = new_external(output)
    config = read_json(tree, "release.json")
    require(config["channel"] in ("stable", "testing")
            and re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._-]*", config["release"]), "Invalid release inputs")
    check_toolchain(config, jdk)
    inputs = {n: cached(cache, p) for n, p in read_json(tree, "inputs/cache.json").items()}
    content = core.player_documents(tree)
    documentation = {n: tree[n] for n in core.export_rules()["current_documents"]}
    content.update(documentation)
    content["MODLIST.md"] = mod_list.render(tree, release=config["release"])
    content.update({n: b for n, b in tree.items() if n.startswith("tool-notices/")})
    for role in core.ROLES:
        content.update({n[5:]: b for n, b in tree.items() if n.startswith("pack/" + role + "/")})
    for n, raw in pack_source.generated_scripts().items():
        require(content[n] == raw, "Generated customization drift")
    content.update(inputs)
    content.update({
        "selected-policy.mca": tree["pack/selected-policy.mca"],
        "MAINTENANCE.txt": tree["updater/MAINTENANCE.txt"],
        "SERVER-ENTRY.md": tree["updater/SERVER-ENTRY.md"],
        "TUNING.md": tree["updater/TUNING.md"],
        "update-server.cmd": tree["updater/update-server.cmd"],
        "LICENSE-updater.txt": tree["updater/LICENSE"],
        "LICENSE-pack-customization.txt": tree["pack/jei-cleanup/LICENSE"],
    })
    output.mkdir(parents=True)
    sources = core.component_source(tree, "updater")
    write_tree(output / "updater-source", sources)
    subprocess.run([sys.executable, "-B", str(output / "updater-source/build.py"),
                    "--jdk", str(jdk), "--output", str(output / "build")], check=True)
    jar = (output / "build/updater.jar").read_bytes()
    provenance = json.loads(sources["PROVENANCE.json"])
    require(core.sha(jar) == provenance["updater_jar_sha256"], "Runtime/source provenance mismatch")
    for n, h in provenance["java_source_sha256"].items():
        require(core.sha(sources[n]) == h, "Java source provenance mismatch")
    content["updater.jar"] = jar
    content["sources/updater-source.zip"] = core.archive(sources)
    content["sources/pack-customization-source.zip"] = core.archive(core.component_source(tree, "pack"))
    paths = sorted(n for n in content if n.startswith(tuple(r + "/" for r in core.ROLES)))
    content["graph-files.tsv"] = "".join(f"{n}\tSHA-256\t{core.sha(content[n])}\n" for n in paths).encode()
    content["target.mca"] = descriptor(tree, content, config)
    envelope = release_envelope(tree, content, config)
    content["envelope.mca"] = core.wire("MCA-ENVELOPE-1", envelope)
    tools = {n: b for n, b in content.items() if n.startswith(("tools/", "tool-notices/"))}
    source_zip = content["sources/updater-source.zip"]
    prism = {"instance.cfg": tree["release/inputs/instance.cfg"],
             "mmc-pack.json": tree["release/inputs/mmc-pack.json"],
              "README-SETUP.txt": tree["docs/players/install.md"] + b"\n" + tree["RELEASE-NOTES.md"],
             ".minecraft/.mca/MAINTENANCE.txt": tree["updater/MAINTENANCE.txt"],
             ENTRY + "bootstrap.jar": jar, ENTRY + "companion.jar": jar,
             ENTRY + "updater-source.zip": source_zip,
             ENTRY + "bootstrap-base.mca": (
                 f"MCA-ENTRY-BOOTSTRAP-1\njar={core.sha(jar)}\nsource={core.sha(source_zip)}\n").encode(),
             ENTRY + "channel.mca": f'MCA-ENTRY-CHANNEL-1\nchannel={config["channel"]}\n'.encode(),
             **{ENTRY + n: b for n, b in tools.items()}}
    for n, source in {"entry-bootstrap.ps1": "updater/entry-bootstrap.ps1", "LICENSE": "updater/LICENSE",
                      "PRISM-ONBOARDING.md": "updater/PRISM-ONBOARDING.md",
                      "BOOTSTRAP.md": "BOOTSTRAP.md", "CLIENT-RELOCATION.md": "CLIENT-RELOCATION.md",
                      "PACK-FIXES.md": "PACK-FIXES.md",
                      "LICENSE-pack-customization.txt": "pack/jei-cleanup/LICENSE"}.items():
        prism[ENTRY + n] = tree[source]
    setup_documents = {**documentation, **{
        n: tree[n] for n in core.export_rules()["setup_document_roots"]}}
    prism.update({ENTRY + n: b for n, b in setup_documents.items()})
    prov = read_json(tree, "inputs/prism-provenance.json")
    prov.update(status="Source-built candidate; runtime acceptance not claimed",
                files={n: core.sha(b) for n, b in sorted(prism.items())})
    prism[ENTRY + "PROVENANCE.json"] = core.js(prov)
    server_names = ("DISTRIBUTION.md", "ENTRY-REFRESH.md", "HOSTED-COMPONENTS.json",
                    "LICENSE-RELEASE-NOTES.txt", "LICENSE-pack-customization.txt",
                    "LICENSE-updater.txt", "MAINTENANCE.txt", "PACK-FIXES.md",
                    "RECOVERY-SUPPORT.md", "RELEASE-NOTES.md", "SERVER-ENTRY.md",
                    "SERVER.md", "UPDATE-SUCCESSOR.md", "update-server.cmd", "updater.jar")
    server = {n: content[n] for n in server_names}
    server.update(setup_documents)
    server.update(tools)
    server["updater-source.zip"] = source_zip
    assets = {n: content[n] for n in (
        "BOOTSTRAP.md", "CLIENT-RELOCATION.md", "LICENSE-pack-customization.txt", "MAINTENANCE.txt",
        "PACK-FIXES.md", "RELEASE-NOTES.md", "SERVER-ENTRY.md", "STREAMS.md", "update-server.cmd",
        "updater.jar", "target.mca", "envelope.mca")}
    assets.update({
        "Prism-Setup.zip": core.archive(prism), "Server-Setup.zip": core.archive(server),
        "bundled-tools.zip": core.archive(tools),
        "updater-source.zip": source_zip,
        "pack-customization-source.zip": content["sources/pack-customization-source.zip"],
        "delivery-source.zip": core.archive({n: b for n, b in tree.items() if n != "SHA256SUMS"}),
        "release-files.zip": core.archive(content),
        "channel.mca": core.wire("MCA-CHANNEL-1", {
            "pack": envelope["pack"], "channel": config["channel"], "release": config["release"],
            "envelope-sha256": core.sha(content["envelope.mca"])})})
    assets["SHA256SUMS"] = "".join(f"{core.sha(b)}  {n}\n" for n, b in sorted(assets.items())).encode()
    core.inspect(assets)
    write_tree(output / "candidate", content)
    write_tree(output / "release-assets", assets)
    write_tree(output / "repository", {**tree, "SHA256SUMS": assets["SHA256SUMS"]})
    report = {"release": config["release"], "snapshot_sha256": digest, "snapshot": info,
              "source_files": {n: core.sha(b) for n, b in sorted(tree.items())},
              "source_archive_members": sorted(n for n in tree if n != "SHA256SUMS"),
              "candidate_members": {n: core.sha(b) for n, b in sorted(content.items())},
              "release_assets": {n: {"sha256": core.sha(b), "bytes": len(b)} for n, b in sorted(assets.items())},
              "runtime_acceptance": "Not claimed", "publication": "Not performed"}
    (output / "BUILD-REPORT.json").write_bytes(core.js(report))
    print(json.dumps({"release_assets": len(assets), "snapshot_sha256": digest}))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    snap = sub.add_parser("snapshot")
    choice = snap.add_mutually_exclusive_group(required=True)
    choice.add_argument("--revision")
    choice.add_argument("--candidate", action="store_true")
    choice.add_argument("--source-archive", type=Path,
                        help="identified delivery-source.zip; no Git checkout required")
    snap.add_argument("--sha256", help="required SHA-256 for --source-archive")
    snap.add_argument("--output", type=Path, required=True)
    for name in ("acquire", "build"):
        child = sub.add_parser(name)
        child.add_argument("--snapshot", type=Path, required=True)
        child.add_argument("--sha256", required=True)
        child.add_argument("--cache", type=Path, required=True)
        if name == "build":
            child.add_argument("--jdk", type=Path, required=True)
            child.add_argument("--output", type=Path, required=True)
            child.add_argument("--worker", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    require(__debug__ and not os.environ.get("PYTHONOPTIMIZE"), "Optimized Python is unsupported")
    if args.command == "snapshot":
        require(bool(args.sha256) == bool(args.source_archive),
                "--source-archive and --sha256 must be supplied together")
        snapshot(args.output, args.revision, args.source_archive, args.sha256)
        return
    tree, info = load_snapshot(args.snapshot, args.sha256)
    cache = args.cache.resolve()
    require(not cache.is_relative_to(ROOT) and not cache.is_symlink(), "Use an external cache")
    if args.command == "acquire":
        acquire(tree, cache)
    elif args.worker:
        require(core.select_source(tree, ROOT) == tree, "Worker source differs from identified snapshot")
        assemble(tree, info, args.sha256, cache, args.jdk.resolve(), args.output)
    else:
        # Execute the identified builder and dynamic template helpers, never arbitrary
        # working-copy code paired with a different revision's source archive.
        new_external(args.output)
        with tempfile.TemporaryDirectory(prefix="assembly-source-", dir=cache) as temp:
            source = Path(temp)
            write_tree(source, tree)
            subprocess.run([sys.executable, "-B", str(source / "release/assemble.py"),
                            "build", "--worker", "--snapshot", str(args.snapshot.resolve()),
                            "--sha256", args.sha256, "--cache", str(cache),
                            "--jdk", str(args.jdk.resolve()), "--output", str(args.output.resolve())],
                           check=True)


if __name__ == "__main__":
    main()
