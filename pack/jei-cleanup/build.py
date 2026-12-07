"""Original Materie/AI-assisted packwiz overlay builder, 2026-12-07; MIT.

No downloads, live installation, game launch or publication. Only creates a NEW
external stage from the exact published baseline. No new updater target is implied.
"""
import argparse
import csv
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import tomllib
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
SCRIPT = "kubejs/client_scripts/monocreate_jei_cleanup.js"
RECIPE_SCRIPT = "kubejs/server_scripts/monocreate_coconut_milk.js"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def reviewed_pairs(path=None):
    with (path or HERE / "hide-pairs.tsv").open(encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f, delimiter="\t"))
    if len(rows) != 1044:
        raise ValueError("Expected exactly 1,044 reviewed pairs; re-audit before changing this selection")
    hides, keeps, pairs = set(), set(), []
    for row in rows:
        category, hide, keep = (row[key] for key in ("category", "hide_recipe", "keep_recipe"))
        if category not in ("minecraft:crafting", "create:crushing"):
            raise ValueError("Unreviewed recipe category")
        if any(not re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", value) for value in (hide, keep)):
            raise ValueError("Invalid or wildcard recipe ID")
        if hide == keep or hide in hides:
            raise ValueError("Duplicate/self hide")
        if any(not re.fullmatch("[a-f0-9]{64}", row[key])
               for key in ("hide_resource_sha256", "keep_resource_sha256")):
            raise ValueError("Missing original audit resource fingerprint")
        hides.add(hide)
        keeps.add(keep)
        pairs.append([category, hide, keep])
    if hides & keeps:
        raise ValueError("A retained recipe would also be hidden")
    return pairs


def render_script():
    template = (HERE / "client-script.js.in").read_text(encoding="utf-8")
    marker = "/* MCA_REVIEWED_PAIRS */ []"
    if template.count(marker) != 1:
        raise ValueError("Script insertion marker changed")
    return template.replace(marker, json.dumps(reviewed_pairs(), indent=2)).encode("utf-8")


def safe_name(name):
    path = PurePosixPath(name)
    if (path.is_absolute() or "\\" in name or ":" in name or
            any(part in ("", ".", "..") for part in name.split("/"))):
        raise ValueError("Unsafe archive name")
    return path


def metafile(dep):
    return (f'# Original dependency reference; upstream {dep["license"]} applies to the official JAR.\n'
            f'name = {json.dumps(dep["slug"])}\nfilename = {json.dumps(dep["filename"])}\nside = "{dep["side"]}"\n\n'
            f'[download]\nhash-format = "sha512"\nhash = "{dep["sha512"]}"\n'
            f'mode = "url"\nurl = "{dep["url"]}"\n\n[update.modrinth]\n'
            f'mod-id = "{dep["project_id"]}"\nversion = "{dep["version_id"]}"\n').encode()


def build(base_archive, output):
    lock = json.loads((HERE / "dependencies.json").read_text())
    if sha(base_archive.read_bytes()) != lock["baseline"]["sha256"]:
        raise ValueError("Not the pinned published v1.2.3 baseline")
    output = output.resolve()
    if output == REPO or output.is_relative_to(REPO) or output.exists():
        raise ValueError("Choose a NEW staging directory outside this repository")
    # Validate every input before creating the stage.
    members = {}
    with zipfile.ZipFile(base_archive) as z:
        if len(z.namelist()) != len(set(z.namelist())):
            raise ValueError("Duplicate archive paths")
        for info in z.infolist():
            name = info.filename
            if info.is_dir():
                continue
            safe_name(name)
            if info.external_attr >> 16 & 0o170000 == 0o120000:
                raise ValueError("Archive links refused")
            if name.startswith(("client-integrated/", "dedicated-server/")):
                members[name] = z.read(info)
    for role in ("client-integrated", "dedicated-server"):
        pack = tomllib.loads(members[f"{role}/pack.toml"].decode())
        indexraw = members[f"{role}/index.toml"]
        if sha(indexraw) != pack["index"]["hash"]:
            raise ValueError("Baseline index pin mismatch")
        for entry in tomllib.loads(indexraw.decode())["files"]:
            if sha(members[f"{role}/{entry['file']}"]) != entry["hash"]:
                raise ValueError("Baseline graph member hash mismatch")
    baseline = dict(members)
    recipe_raw = (HERE.parent / "recipe-fixes" / "monocreate_coconut_milk.js").read_text(encoding="utf-8").encode("utf-8")
    viewer_raw = render_script()
    expected = []
    for role in ("client-integrated", "dedicated-server"):
        prefix = role + "/"
        deps = [dep for dep in lock["dependencies"]
                if role == "client-integrated" or dep["side"] == "both"]
        additions = {RECIPE_SCRIPT: recipe_raw}
        if role == "client-integrated":
            additions[SCRIPT] = viewer_raw
        for dep in deps:
            additions[f'mods/{dep["slug"]}.pw.toml'] = metafile(dep)
        if any(prefix + name in members for name in additions):
            raise ValueError("New path unexpectedly occupied in selected baseline")
        index = members[prefix + "index.toml"].decode()
        payloads = members[prefix + "payloads.tsv"].decode().splitlines()
        for name, raw in sorted(additions.items()):
            members[prefix + name] = raw
            index += (f'\n[[files]]\nfile = "{name}"\nhash = "{sha(raw)}"\n'
                      f'metafile = {"true" if name.endswith(".pw.toml") else "false"}\n')
            if not name.endswith(".pw.toml"):
                payloads.append(f"{name}\tSHA-256\t{sha(raw)}")
        for dep in deps:
            payloads.append(f'mods/{dep["filename"]}\tSHA-512\t{dep["sha512"]}')
        members[prefix + "index.toml"] = index.encode()
        members[prefix + "payloads.tsv"] = ("\n".join(sorted(payloads)) + "\n").encode()
        pack = members[prefix + "pack.toml"].decode()
        old_hash = tomllib.loads(pack)["index"]["hash"]
        pack = pack.replace(f'hash = "{old_hash}"', f'hash = "{sha(index.encode())}"', 1)
        # Unpublished graphs only, NOT a public release identity/descriptor.
        pack = re.sub(r'^version = ".*"$', 'version = "v1.2.3-pack-fixes-unpublished"', pack, count=1, flags=re.M)
        members[prefix + "pack.toml"] = pack.encode()
        expected.extend([prefix + p for p in additions] +
                        [prefix + "index.toml", prefix + "pack.toml", prefix + "payloads.tsv"])
    changed = sorted(name for name in members if members[name] != baseline.get(name))
    if changed != sorted(expected):
        raise ValueError("Unexpected graph delta")
    output.mkdir(parents=True, exist_ok=False)
    for name, raw in sorted(members.items()):
        target = output / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(raw)
    result = {"baseline": lock["baseline"], "changed_paths": changed,
               "hide_pairs": len(reviewed_pairs()), "script_sha256": sha(viewer_raw),
               "recipe_script_sha256": sha(recipe_raw),
               "dedicated_server": "KubeJS, Rhino and exact coconut recipe script added",
              "status": "Staged packwiz graphs only; no new release target/envelope or installation",
              "runtime_acceptance": "Not established by this builder"}
    (output / "STAGE.json").write_text(json.dumps(result, indent=2) + "\n")
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-archive", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(build(args.base_archive, args.output), indent=2))
