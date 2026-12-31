#!/usr/bin/env python3
"""Import/check the fixed pack baseline; not a release builder or installer."""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path, PurePosixPath
import re
import sys
import tomllib

from build import inspect, members, safe
from check import verified_assets
import client_qol
import client_sort
import linear_bearings
import dh_ae2
import client_startup
import cobblestone_tuning
import gameplay_scripts
import red_white_hat

ROOT = Path(__file__).resolve().parents[1]
ROLES = ("client-integrated", "dedicated-server")
SCRIPT = "kubejs/client_scripts/monocreate_jei_cleanup.js"
RECIPE = "kubejs/server_scripts/monocreate_coconut_milk.js"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_tree(root):
    require(root.is_dir() and not root.is_symlink(), "Missing/linked source directory")
    result = {}
    for path in root.rglob("*"):
        require(not path.is_symlink(), "Source symlink refused")
        if path.is_file():
            name = path.relative_to(root).as_posix()
            safe(name)
            result[name] = path.read_bytes()
    return result


def generated_scripts():
    spec = importlib.util.spec_from_file_location("pack_cleanup", ROOT / "pack/jei-cleanup/build.py")
    cleanup = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(cleanup)
    recipe = (ROOT / "pack/recipe-fixes/monocreate_coconut_milk.js").read_text(encoding="utf-8").encode()
    label = (ROOT / "pack/jei-label-fixes/client-script.js").read_text(encoding="utf-8").encode()
    return {
        "client-integrated/" + SCRIPT: cleanup.render_script() + b"\n" + label,
        **{role + "/" + RECIPE: recipe for role in ROLES},
        **{role + "/" + name: raw for role in ROLES
            for name, raw in gameplay_scripts.definitions(ROOT).items()},
        **{role + "/" + name: raw for role in ROLES
           for name, raw in red_white_hat.definitions(ROOT).items()},
    }


def hosted_assets():
    hosted = json.loads((ROOT / "HOSTED-COMPONENTS.json").read_bytes())
    return [asset for repo in hosted["repositories"].values() for asset in repo["assets"].values()]


def reference(name, raw):
    matches = [a for a in hosted_assets() if a["sha256"] == sha(raw) and a["bytes"] == len(raw)]
    require(len(matches) == 1, "Missing/ambiguous hosted component: " + name)
    asset = matches[0]
    require(asset["url"].startswith("https://github.com/Materie/"), "Unreviewed component host")
    # Keep the installed filename, not necessarily the hosted asset filename.
    return (f'# Exact separately hosted component; retain its scoped notices and matching source.\n'
            f'name = {json.dumps(PurePosixPath(name).stem)}\n'
            f'filename = {json.dumps(PurePosixPath(name).name)}\nside = "both"\n\n'
            f'[download]\nhash-format = "sha256"\nhash = "{sha(raw)}"\n'
            f'mode = "url"\nurl = {json.dumps(asset["url"])}\n').encode()


def binary_meta_name(name):
    return str(PurePosixPath(name).with_suffix(".pw.toml"))


def refreshed(tree):
    """Refresh only existing index entries; never discover/admit new dependencies."""
    result = dict(tree)
    entries = tomllib.loads(tree["index.toml"].decode())["files"]
    index = 'hash-format = "sha256"\n'
    for entry in sorted(entries, key=lambda entry: entry["file"]):
        name = entry["file"]
        require(set(entry) == {"file", "hash", "metafile"}, "Unknown index fields")
        require(name in tree, "Missing indexed source: " + name)
        index += (f'\n[[files]]\nfile = {json.dumps(name)}\nhash = "{sha(tree[name])}"\n'
                  f'metafile = {str(entry["metafile"]).lower()}\n')
    result["index.toml"] = index.encode()
    pack = tree["pack.toml"].decode()
    old_hash = tomllib.loads(pack)["index"]["hash"]
    require(pack.count(f'hash = "{old_hash}"') == 1, "Ambiguous pack index pin")
    result["pack.toml"] = pack.replace(f'hash = "{old_hash}"', f'hash = "{sha(index.encode())}"').encode()
    return result


def graph(tree):
    """Independently resolve installed paths/hash identities from packwiz metadata."""
    pack = tomllib.loads(tree["pack.toml"].decode())
    require(pack["index"]["file"] == "index.toml" and pack["index"]["hash-format"] == "sha256",
            "Unsupported pack index")
    require(sha(tree["index.toml"]) == pack["index"]["hash"], "Pack/index hash mismatch")
    index = tomllib.loads(tree["index.toml"].decode())
    require(index["hash-format"] == "sha256", "Unsupported index hash")
    indexed, payload = set(), {}
    for entry in index["files"]:
        name = entry["file"]
        safe(name)
        require(name not in indexed, "Duplicate index member: " + name)
        indexed.add(name)
        require(name in tree and sha(tree[name]) == entry["hash"], "Index member mismatch: " + name)
        if entry["metafile"]:
            require(name.endswith(".pw.toml"), "Unexpected metafile name")
            meta = tomllib.loads(tree[name].decode())
            safe(meta["filename"])
            require("/" not in meta["filename"], "Nested payload filename")
            dest = str(PurePosixPath(name).parent / meta["filename"])
            download = meta["download"]
            fmt, digest = download["hash-format"], download["hash"]
            require(fmt in ("sha1", "sha256", "sha512"), "Unsupported download hash")
            require(re.fullmatch("[0-9a-f]{" + str({"sha1": 40, "sha256": 64, "sha512": 128}[fmt]) + "}", digest),
                    "Invalid download digest")
            mode = download.get("mode", "url")
            if mode == "url":
                require(download["url"].startswith("https://"), "Non-HTTPS download")
            else:
                require(mode == "metadata:curseforge" and "curseforge" in meta.get("update", {}),
                        "Unknown metadata download mode")
        else:
            require(not name.endswith(".pw.toml"), "Unmarked metafile")
            dest, fmt, digest = name, "sha256", sha(tree[name])
        require(dest not in payload, "Duplicate installed payload: " + dest)
        payload[dest] = (fmt, digest)
    require(set(tree) == indexed | {"pack.toml", "index.toml", "payloads.tsv"}, "Unindexed source files")
    rows = {}
    for line in tree["payloads.tsv"].decode().splitlines():
        name, fmt, digest = line.split("\t")
        safe(name)
        require(name not in rows, "Duplicate payload row")
        rows[name] = (fmt.lower().replace("-", ""), digest)
    require(rows == payload, "Payload manifest/graph mismatch")
    inspect(tree)
    return pack, payload


def baseline(cache):
    # Check both complete pinned inventories before reading any graph/body.
    verified_assets(cache)
    archive = members((cache / "v1.2.7/release-files.zip").read_bytes())
    for role in ROLES:
        graph({n.removeprefix(role + "/"): raw for n, raw in archive.items() if n.startswith(role + "/")})
    return archive


def import_baseline(cache):
    archive = baseline(cache)
    output = {}
    for role in ROLES:
        prefix = role + "/"
        tree = {n.removeprefix(prefix): raw for n, raw in archive.items() if n.startswith(prefix)}
        entries = tomllib.loads(tree["index.toml"].decode())["files"]
        for entry in entries:
            name = entry["file"]
            if name.endswith((".jar", ".zip")):
                meta_name = binary_meta_name(name)
                require(meta_name not in tree, "Component metadata path collision")
                tree[meta_name] = reference(name, tree.pop(name))
                entry.update(file=meta_name, metafile=True, hash=sha(tree[meta_name]))
        # A temporary index supplies the original entries to the deterministic refresher.
        tree["index.toml"] = ('hash-format = "sha256"\n' + "".join(
            f'\n[[files]]\nfile = {json.dumps(e["file"])}\nhash = "{e["hash"]}"\n'
            f'metafile = {str(e["metafile"]).lower()}\n' for e in entries)).encode()
        tree = refreshed(tree)
        graph(tree)
        output.update({prefix + n: raw for n, raw in tree.items()})
    output["selected-policy.mca"] = archive["selected-policy.mca"]
    require(all(output[n] == raw for n, raw in generated_scripts().items()
                if n.split("/", 1)[1] not in gameplay_scripts.SCRIPTS
                and n.split("/", 1)[1] not in red_white_hat.FILES), "Customization rendering drift")
    inspect(output)
    # Import is deliberately one-shot and cannot overwrite a previous/user import.
    targets = [ROOT / "pack" / role for role in ROLES] + [ROOT / "pack/selected-policy.mca"]
    require(not any(p.exists() for p in targets), "Import destination already exists")
    for name, raw in output.items():
        path = ROOT / "pack" / name
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open("xb") as dest:
            dest.write(raw)


def compare(cache):
    archive = baseline(cache)
    components = 0
    for role in ROLES:
        prefix = role + "/"
        old = {n.removeprefix(prefix): raw for n, raw in archive.items() if n.startswith(prefix)}
        current = read_tree(ROOT / "pack" / role)
        # Remove only exact reviewed additions before checking every baseline byte.
        additions = red_white_hat.definitions() | gameplay_scripts.definitions() | linear_bearings.definitions() | (
            {n: raw for n, raw in dh_ae2.definitions().items() if n != dh_ae2.DH_PATH}) | (
            client_qol.definitions() | client_sort.definitions()
            if role == "client-integrated" else {})
        added_rows = red_white_hat.payload_rows() + gameplay_scripts.payload_rows() + linear_bearings.payload_rows() + dh_ae2.payload_rows()[1:] + (
            client_qol.payload_rows() + client_sort.payload_rows()
            if role == "client-integrated" else [])
        for name, raw in additions.items():
            label = "Reviewed client addition changed: " if role == "client-integrated" else "Reviewed server addition changed: "
            require(current.get(name) == raw, label + name)
        require(current == refreshed(current), role + ": index refresh drift")
        comparison = dict(current)
        require(current.get(dh_ae2.DH_PATH) == dh_ae2.definitions()[dh_ae2.DH_PATH],
                "Reviewed DH upgrade changed")
        require(old.get(dh_ae2.DH_PATH) == dh_ae2.OLD_DH_DEFINITION,
                "Unexpected DH baseline definition")
        comparison[dh_ae2.DH_PATH] = dh_ae2.OLD_DH_DEFINITION
        rows = comparison["payloads.tsv"].splitlines(keepends=True)
        new_dh_row = dh_ae2.payload_rows()[0]
        require(rows.count(new_dh_row) == 1 and dh_ae2.OLD_DH_ROW not in rows,
                "Missing/duplicate reviewed DH replacement")
        rows[rows.index(new_dh_row)] = dh_ae2.OLD_DH_ROW
        comparison["payloads.tsv"] = b"".join(rows)
        for name in additions:
            del comparison[name]
        if additions:
            entries = tomllib.loads(comparison["index.toml"].decode())["files"]
            comparison["index.toml"] = ('hash-format = "sha256"\n' + "".join(
                f'\n[[files]]\nfile = {json.dumps(e["file"])}\nhash = "{e["hash"]}"\n'
                f'metafile = {str(e["metafile"]).lower()}\n'
                for e in entries if e["file"] not in additions)).encode()
            rows = comparison["payloads.tsv"].splitlines(keepends=True)
            for row in added_rows:
                require(rows.count(row) == 1, "Missing/duplicate reviewed payload")
                rows.remove(row)
            comparison["payloads.tsv"] = b"".join(rows)
            comparison = refreshed(comparison)
        graph(current)
        current = comparison
        old_pack, old_payload = graph(old)
        pack, payload = graph(current)
        require(payload == old_payload, role + ": installed payload identities changed")
        # Only index pin changes in pack.toml; preserve historical labels/versions too.
        expected_pack = old["pack.toml"].replace(
            old_pack["index"]["hash"].encode(), pack["index"]["hash"].encode())
        require(current["pack.toml"] == expected_pack, role + ": unexplained pack serialization delta")
        old_pack["index"]["hash"] = pack["index"]["hash"]
        require(old_pack == pack, role + ": pack metadata changed")
        require(current["payloads.tsv"] == old["payloads.tsv"], role + ": payload serialization changed")
        expected_names = set(old)
        for name, raw in old.items():
            if name.endswith((".jar", ".zip")):
                meta_name = binary_meta_name(name)
                expected_names.remove(name)
                expected_names.add(meta_name)
                require(current.get(meta_name) == reference(name, raw), "Hosted reference changed: " + name)
                components += 1
            elif name not in ("pack.toml", "index.toml"):
                require(current.get(name) == raw, "Baseline source changed: " + prefix + name)
        require(set(current) == expected_names, role + ": graph membership changed")
        # Preserve all index entry fields and order-insensitive membership except conversions.
        expected_entries = tomllib.loads(old["index.toml"].decode())["files"]
        for entry in expected_entries:
            if entry["file"].endswith((".jar", ".zip")):
                entry["file"] = binary_meta_name(entry["file"])
                entry["metafile"] = True
                entry["hash"] = sha(current[entry["file"]])
        require(sorted(expected_entries, key=lambda e: e["file"]) ==
                tomllib.loads(current["index.toml"].decode())["files"], role + ": unexplained index delta")
        require(current == refreshed(current), role + ": index refresh drift")
        print(f"PASS {role}: {len(current)} baseline source files, {len(payload)} unchanged baseline payload "
              f"identities; {len(additions)} exact reviewed additions")
    for name, raw in generated_scripts().items():
        require((ROOT / "pack" / name).read_bytes() == raw, "Generated script drift: " + name)
    expected_policy = archive["selected-policy.mca"].replace(
        b"profile=selected-tuning-v1\n",
        b"profile=selected-tuning-v1\n" + cobblestone_tuning.POLICY_ADDITION
        + client_startup.POLICY_ADDITION + client_qol.POLICY_ADDITION)
    require((ROOT / "pack/selected-policy.mca").read_bytes() == expected_policy,
            "Selected settings policy changed")
    # Independently bind corresponding source archives to their already tracked hosted pins.
    for name, raw in archive.items():
        if name.startswith("sources/") and name not in ("sources/updater-source.zip", "sources/pack-customization-source.zip"):
            require(any(a["sha256"] == sha(raw) and a["bytes"] == len(raw) for a in hosted_assets()),
                    "Missing matching source obligation pin: " + name)
    print(f"PASS baseline comparison: {components} bundled occurrences replaced by exact hosted references; "
             "only exact gameplay/hat payloads, client QoL, Linear Bearing and AE2 Utility additions, DH 3.5.0 upgrade, DH policy, client startup workaround and cobblestone output tuning admitted; all other baseline content unchanged")


def refresh():
    scripts = generated_scripts()
    outputs = {}
    for role in ROLES:
        directory = ROOT / "pack" / role
        tree = read_tree(directory)
        for name, raw in scripts.items():
            if name.startswith(role + "/"):
                tree[name.removeprefix(role + "/")] = raw
        tree = refreshed(tree)
        # Payload identities are intentionally not automatically repinned.
        graph(tree)
        outputs[directory] = tree
    # Validate both roles before modifying either.
    for directory, tree in outputs.items():
        for name, raw in tree.items():
            if (directory / name).read_bytes() != raw:
                (directory / name).write_bytes(raw)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path)
    parser.add_argument("--import-baseline", action="store_true", help="one-shot import; refuses existing destinations")
    parser.add_argument("--refresh", action="store_true", help="render scripts and refresh existing index pins")
    args = parser.parse_args()
    require(__debug__ and not sys.flags.optimize, "Optimized Python is not supported")
    require(not (args.refresh and args.import_baseline), "Choose one operation")
    if args.refresh:
        refresh()
    else:
        require(args.cache is not None, "--cache is required")
        cache = args.cache.resolve(strict=True)
        require(not cache.is_relative_to(ROOT), "Cache must be external")
        if args.import_baseline:
            import_baseline(cache)
        compare(cache)


if __name__ == "__main__":
    main()
