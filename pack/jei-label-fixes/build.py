"""Original Materie/AI-assisted client label overlay, 2026-12-08; MIT.

Offline staging only. No installation, updater rebuild or release publication.
"""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import tomllib
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
BASE_SHA256 = "d58788cc778c27c4209daa4e636b64d68827b46682f2c84f24da64f337025472"
SCRIPT_SHA256 = "b7b9ce6fd5841466f149a808326d9787e750f29be6a10bbf36882ed0f1f16c70"
SCRIPT = "kubejs/client_scripts/monocreate_jei_cleanup.js"
PREFIX = "client-integrated/"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def replace_once(raw, old, new):
    if raw.count(old) != 1:
        raise ValueError("Expected exactly one baseline pin")
    return raw.replace(old, new, 1)


def build(base_archive, output):
    raw = base_archive.read_bytes()
    if sha(raw) != BASE_SHA256:
        raise ValueError("Not the pinned published v1.2.5 release-files.zip")
    output = output.resolve()
    if output.exists() or output == REPO or output.is_relative_to(REPO):
        raise ValueError("Choose a NEW external staging directory")
    members = {}
    with zipfile.ZipFile(base_archive) as z:
        if len(z.namelist()) != len(set(z.namelist())):
            raise ValueError("Duplicate archive paths")
        for info in z.infolist():
            name = info.filename
            if info.is_dir():
                continue
            path = PurePosixPath(name)
            if (path.is_absolute() or "\\" in name or ":" in name or
                    any(p in ("", ".", "..") for p in name.split("/")) or
                    info.external_attr >> 16 & 0o170000 == 0o120000):
                raise ValueError("Unsafe archive member")
            if name.startswith(("client-integrated/", "dedicated-server/")):
                members[name] = z.read(info)
    for role in ("client-integrated", "dedicated-server"):
        pack = tomllib.loads(members[f"{role}/pack.toml"].decode())
        index = members[f"{role}/index.toml"]
        if sha(index) != pack["index"]["hash"]:
            raise ValueError("Baseline index pin mismatch")
        for entry in tomllib.loads(index.decode())["files"]:
            if sha(members[f"{role}/{entry['file']}"]) != entry["hash"]:
                raise ValueError("Baseline graph member pin mismatch")
    before = dict(members)
    old_script = members[PREFIX + SCRIPT]
    if sha(old_script) != SCRIPT_SHA256:
        raise ValueError("Baseline client script mismatch")
    label = (HERE / "client-script.js").read_text(encoding="utf-8").encode("utf-8")
    script = old_script + b"\n" + label
    members[PREFIX + SCRIPT] = script
    old_hash, new_hash = sha(old_script), sha(script)
    index_path = PREFIX + "index.toml"
    members[index_path] = replace_once(members[index_path],
        f'file = "{SCRIPT}"\nhash = "{old_hash}"'.encode(),
        f'file = "{SCRIPT}"\nhash = "{new_hash}"'.encode())
    manifest = PREFIX + "payloads.tsv"
    members[manifest] = replace_once(members[manifest],
        f"{SCRIPT}\tSHA-256\t{old_hash}\n".encode(),
        f"{SCRIPT}\tSHA-256\t{new_hash}\n".encode())
    pack_path = PREFIX + "pack.toml"
    members[pack_path] = replace_once(members[pack_path],
        f'hash = "{sha(before[index_path])}"'.encode(),
        f'hash = "{sha(members[index_path])}"'.encode())
    # This is an unpublished overlay, never a replacement for published v1.2.5.
    pack = tomllib.loads(members[pack_path].decode())
    members[pack_path] = replace_once(members[pack_path],
        f'version = "{pack["version"]}"'.encode(),
        b'version = "v1.2.5-jei-label-unpublished"')
    changed = sorted(n for n in members if members[n] != before[n])
    expected = sorted([PREFIX + SCRIPT, index_path, manifest, pack_path])
    if changed != expected:
        raise ValueError("Unexpected graph delta")
    result = {
        "baseline": "v1.2.5",
        "baseline_archive_sha256": BASE_SHA256,
        "changed_paths": changed,
        "client_script_sha256": new_hash,
        "translation_source_sha256": sha(label),
        "dedicated_server": "Byte-identical to published v1.2.5",
        "updater": "Existing exact client script path; no rebuild needed",
        "status": "Unpublished graphs only; no target/envelope/channel or installation",
        "runtime_acceptance": "Requires in-game label/reload/reconnect check",
    }
    output.mkdir(parents=True, exist_ok=False)
    for name, data in sorted(members.items()):
        target = output / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    (output / "STAGE.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-archive", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(build(args.base_archive, args.output), indent=2))
