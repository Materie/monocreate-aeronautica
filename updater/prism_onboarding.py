"""Original Materie/AI-assisted task11 reproducible ZIP generator, 2026-12-05; MIT.
No network, launcher, game, installer execution or existing-instance export.
Run from an inspected flat source export with its build.py and pinned tool bundle.
"""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import subprocess
import sys
import zipfile

TOOLS = {
    "tools/bootstrap-0.0.3.jar": ("a8fbb24dc604278e97f4688e82d3d91a318b98efc08d5dbfcbcbcab6443d116c", 98989),
    "tools/installer-0.5.14.jar": ("c9f646908d340d84773948a9a7d98bc1dae250d35e1016dc6e2b8459760b5598", 4378828),
}
PREFIX = ".minecraft/.mca/entry/"
README = b"""MonoCreate Aeronautica - purpose-built Prism setup

PRIVATE STAGED ONBOARDING: NOT PUBLISHED OR GAMEPLAY-ACCEPTED.
Import this ZIP as a NEW instance in your existing normal Prism installation.
Never replace an old instance or copy its worlds into this setup automatically.
This bounded Windows entry supports the measured Prism 12.0.0 executable only.

Before launching, have 64-bit Java 21 installed. The PowerShell entry detects it
without requiring a manual Prism Java selection, then refreshes the pinned matching
companion/source before pack preview. It does not install Java; Prism's later
automatic Java installation cannot bootstrap the first hook. No Java, account,
global-launcher or personal JVM paths/settings are embedded in this ZIP.
Fresh instances use a 1024 MiB minimum / 8192 MiB maximum heap and ZGC.
These are instance defaults; existing instances' JVM/memory choices are preserved.
Use Prism's ordinary instance Java settings if the inherited selection is absent
or unsuitable. Do not disable either hook to bypass a stopped launch.
See BOOTSTRAP.md for tool activation/recovery and the checking preference.

Launch normally in Prism. The separate companion appears on EVERY launch.
Fresh instances offer Install, not Play. Review exact changes and confirm that
Minecraft/other updaters for this instance are stopped before accepting.
Checking defaults on and is saved per instance. Complete installations can Play
offline or postpone an update. Close cancels the launch. Successful install/update
continues only after shared state and the post-metadata platform check succeed.
No player scripts or separate first-time JAR are part of normal setup.

Discovery is intended for Materie/monocreate-aeronautica's stable GitHub release
channel, but no endpoint/publication availability is claimed for this stage.
Until the approved hosted candidate exists, a fresh Install can report unavailable.
Installed data/preferences: .minecraft/.mca/. Read-only downloaded staging:
instance-local .mca-cache/ OUTSIDE .minecraft. Retained failed staging/logs are
private diagnostics, not release inputs. No automatic rollback or world migration.

Recovery: preserve logs, pending markers, previous tools and backups. Read
.minecraft/.mca/MAINTENANCE.txt and .minecraft/.mca/entry/PRISM-ONBOARDING.md.
Required scoped third-party notices and matching readable MPL data source are
under .minecraft/.mca/entry/tool-notices/. Original updater source and build
instructions are under .minecraft/.mca/entry/updater-source.zip.
"""


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def safe(name):
    p = PurePosixPath(name)
    if (p.is_absolute() or not name or len(name) > 240 or "\\" in name or ":" in name
            or any(not re.fullmatch(r"[A-Za-z0-9_.-]{1,100}", s)
                   or s in (".", "..") or s.endswith(".") for s in name.split("/"))
            or any(s.split(".")[0].upper() in {"CON", "PRN", "AUX", "NUL",
                       *("COM" + str(n) for n in range(10)), *("LPT" + str(n) for n in range(10))}
                   for s in p.parts)):
        raise ValueError("Unsafe ZIP member: " + name)


def archive(path, files):
    folded = set()
    for n in files:
        safe(n)
        if n.casefold() in folded:
            raise ValueError("Aliased ZIP member")
        folded.add(n.casefold())
    for n in folded:
        if any(n[:i] in folded for i, c in enumerate(n) if c == "/"):
            raise ValueError("ZIP file/directory alias")
    with zipfile.ZipFile(path, "x") as out:
        for name, raw in sorted(files.items()):
            info = zipfile.ZipInfo(name, (2026, 12, 5, 0, 0, 0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            out.writestr(info, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    with zipfile.ZipFile(path) as z:
        if sorted(z.namelist()) != sorted(files) or z.testzip():
            raise ValueError("ZIP closure/CRC failed")
        if any(z.read(n) != raw for n, raw in files.items()):
            raise ValueError("ZIP byte inspection failed")


def hook(phase):
    return ('powershell.exe -NoProfile -ExecutionPolicy Bypass -File '
            '"$INST_DIR/.minecraft/.mca/entry/entry-bootstrap.ps1" -Phase ' + phase)


def ini_command(value):
    return '"' + value.replace("\\", "\\\\").replace('"', '\\"') + '"'


def source_export(source):
    provenance = json.loads((source / "PROVENANCE.json").read_text(encoding="utf-8"))
    expected = provenance["export_allowlist"]
    if len(expected) != len({n.casefold() for n in expected}):
        raise ValueError("Aliased source allowlist")
    for n in expected:
        safe(n)
        parts = [p.casefold() for p in PurePosixPath(n).parts]
        if any(p in ("agents.md", ".local-notes", "repository-tasks", "private-inputs",
                     "build", "staging", "__pycache__", ".git", ".cache", "dependency-cache")
               or p.startswith("repository-") and p.endswith(".md") for p in parts):
            raise ValueError("Local/planning source member")
    paths = list(source.rglob("*"))
    if any(p.is_symlink() for p in paths):
        raise ValueError("Source symlink")
    if sorted(p.relative_to(source).as_posix() for p in paths if p.is_file()) != sorted(expected):
        raise ValueError("Source export differs from reviewed allowlist")
    return {n: (source / n).read_bytes() for n in expected}


def generate(source, tools_path, tools_hash, jdk, output, channel="stable"):
    if channel not in ("stable", "testing"):
        raise ValueError("Choose the bounded stable/testing preset")
    if output.exists() or output == source or output.is_relative_to(source):
        raise ValueError("Choose a NEW staged output outside the source directory")
    raw = tools_path.read_bytes()
    if sha(raw) != tools_hash:
        raise ValueError("Reviewed tool/notice bundle hash mismatch")
    with zipfile.ZipFile(tools_path) as z:
        names = z.namelist()
        if len(names) != len(set(n.casefold() for n in names)) or z.testzip():
            raise ValueError("Duplicate/damaged tool bundle")
        tools = {n: z.read(n) for n in names}
    for n in tools:
        safe(n)
        if n not in TOOLS and not n.startswith("tool-notices/"):
            raise ValueError("Unexpected bundled file: " + n)
    for n, (digest, length) in TOOLS.items():
        if n not in tools or sha(tools[n]) != digest or len(tools[n]) != length:
            raise ValueError("Pinned unchanged tool mismatch: " + n)
    if "tool-notices/PROVENANCE.json" not in tools or "tool-notices/source/public_suffix_list.dat" not in tools:
        raise ValueError("Missing scoped provenance/matching MPL source")
    source_files = source_export(source)
    output.mkdir(parents=True, exist_ok=False)
    subprocess.run([sys.executable, source / "build.py", "--jdk", jdk,
                    "--output", output / "updater-build"], check=True)
    # Export only the explicit source allowlist supplied by the reviewed exporter.
    archive(output / "updater-source.zip", source_files)
    cfg = ("[General]\nConfigVersion=1.3\nInstanceType=OneSix\n"
           "name=MonoCreate Aeronautica - staged setup\n"
            "UseLatestMinecraftVersion=false\nOverrideCommands=true\n"
            "OverrideMemory=true\nMinMemAlloc=1024\nMaxMemAlloc=8192\n"
            "OverrideJavaArgs=true\nJvmArgs=-XX:+UseZGC\n"
           "PreLoadCommand=" + ini_command(hook("pre-load")) + "\n"
           "PreLaunchCommand=" + ini_command(hook("pre-launch")) + "\n").encode()
    metadata = (json.dumps({"formatVersion": 1, "components": [
        {"uid": "net.minecraft", "version": "1.21.1"},
        {"uid": "net.neoforged", "version": "21.1.265"}]}, indent=2) + "\n").encode()
    files = {
        "instance.cfg": cfg, "mmc-pack.json": metadata,
        "README-SETUP.txt": README.replace(b"stable GitHub release", channel.encode("ascii") + b" GitHub release"),
        PREFIX + "companion.jar": (output / "updater-build/updater.jar").read_bytes(),
        PREFIX + "bootstrap.jar": (output / "updater-build/updater.jar").read_bytes(),
        PREFIX + "entry-bootstrap.ps1": source_files["entry-bootstrap.ps1"],
        PREFIX + "updater-source.zip": (output / "updater-source.zip").read_bytes(),
        PREFIX + "LICENSE": source_files["LICENSE"],
        PREFIX + "channel.mca": ("MCA-ENTRY-CHANNEL-1\nchannel=" + channel + "\n").encode("ascii"),
        PREFIX + "PRISM-ONBOARDING.md": source_files["PRISM-ONBOARDING.md"],
        ".minecraft/.mca/MAINTENANCE.txt": source_files["MAINTENANCE.txt"],
    }
    files[PREFIX + "bootstrap-base.mca"] = (
        "MCA-ENTRY-BOOTSTRAP-1\njar=" + sha(files[PREFIX + "companion.jar"])
        + "\nsource=" + sha(files[PREFIX + "updater-source.zip"]) + "\n").encode("ascii")
    files.update({PREFIX + n: b for n, b in tools.items()})
    provenance_record = {
        "authorship": "Original Materie/AI-assisted generator/entry/config/README, 2026-12-05; MIT",
        "upstream": "Unchanged pinned packwiz tools; individually scoped licenses/source in tool-notices/PROVENANCE.json",
        "tool_bundle_sha256": tools_hash,
        "entry_channel": channel,
        "source_export_sha256": sha(files[PREFIX + "updater-source.zip"]),
        "files": {n: sha(b) for n, b in sorted(files.items())},
        "no_existing_instance_export": True, "no_accounts_worlds_private_planning": True,
        "status": "PRIVATE staged onboarding; no hosted/runtime/publication acceptance",
    }
    files[PREFIX + "PROVENANCE.json"] = (json.dumps(provenance_record, indent=2) + "\n").encode()
    archive(output / "Prism-Onboarding-PRIVATE.zip", files)
    (output / "ZIP-INSPECTION.json").write_text(json.dumps({
        "actual_allowlist": {n: sha(b) for n, b in sorted(files.items())},
        "zip_sha256": sha((output / "Prism-Onboarding-PRIVATE.zip").read_bytes()),
        "path_safety_and_exact_members": True,
        "prism_import_gameplay_hosting_accepted": False,
    }, indent=2) + "\n", encoding="utf-8")
    return files


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--tool-bundle", type=Path, required=True)
    p.add_argument("--tools-sha256", required=True)
    p.add_argument("--jdk", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--channel", choices=("stable", "testing"), default="stable")
    a = p.parse_args()
    generate(Path(__file__).resolve().parent, a.tool_bundle.resolve(), a.tools_sha256,
             a.jdk.resolve(), a.output.resolve(), a.channel)


if __name__ == "__main__":
    main()
