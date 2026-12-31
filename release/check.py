#!/usr/bin/env python3
"""Routine regression entry point. Never publishes or touches a live installation."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
BASELINES = (("v1.2.7", ROOT / "release/baseline-v1.2.7.sha256",
              "168349ed36e9c8be2f4094e939e7521ccb21637ce1ecc98c1cbaf53feb8e06f0"),
             ("v1.2.6", ROOT / "release/baseline-v1.2.6.sha256",
              "76929275bd1cb735381fdfc0c1d2f6a9e5f0cd8480b16ff762b2092700ee0643"))


def run(args, *, cwd=ROOT, env=None):
    print("+ " + " ".join(map(str, args)), flush=True)
    subprocess.run(list(map(str, args)), cwd=cwd, env=env, check=True)


def external(path, label):
    path = Path(path).resolve(strict=True)
    if path == ROOT or path.is_relative_to(ROOT):
        raise ValueError(f"{label} must be outside the checkout")
    return path


def verified_assets(cache):
    for tag, lock, digest in BASELINES:
        directory = cache / tag
        raw = (directory / "SHA256SUMS").read_bytes()
        if hashlib.sha256(raw).hexdigest() != digest:
            raise ValueError(f"{tag}: published checksum file pin mismatch")
        pins = dict((n, h) for h, n in (line.split("  ", 1) for line in lock.read_text().splitlines()))
        published = dict((n, h) for h, n in (line.split("  ", 1) for line in raw.decode().splitlines()))
        if pins != published or {p.name for p in directory.iterdir()} != set(pins) | {"SHA256SUMS"}:
            raise ValueError(f"{tag}: asset inventory mismatch")
        for name, digest in pins.items():
            if hashlib.sha256((directory / name).read_bytes()).hexdigest() != digest:
                raise ValueError(f"{tag}: checksum mismatch: {name}")


def fixture_inputs(cache, fetch=False):
    """Acquire only named, pinned public test dependencies; never repair corrupt inputs."""
    pins = json.loads((ROOT / "release/check-inputs.json").read_text())
    directory = cache / "test-inputs"
    if directory.is_symlink():
        raise ValueError("Test-input cache must not be a symlink")
    paths = []
    for pin in pins:
        path = directory / pin["name"]
        if path.is_symlink():
            raise ValueError(f"Test input must not be a symlink: {path.name}")
        if not path.exists():
            if not fetch:
                raise ValueError(f"Missing test input: {path.name}; use --fetch-test-inputs or acquire release/check-inputs.json URLs")
            directory.mkdir(exist_ok=True)
            # Own temporary file only; a failed download never becomes a cached input.
            with tempfile.TemporaryDirectory(prefix="acquire-", dir=directory) as temp:
                acquired = Path(temp) / "input.part"
                with urllib.request.urlopen(pin["url"], timeout=60) as source, acquired.open("xb") as dest:
                    if not source.url.startswith("https://"):
                        raise ValueError("Test-input download redirected away from HTTPS")
                    size = 0
                    while chunk := source.read(65536):
                        size += len(chunk)
                        if size > 64 * 1024 * 1024:
                            raise ValueError("Test input exceeds 64 MiB limit")
                        dest.write(chunk)
                if hashlib.sha256(acquired.read_bytes()).hexdigest() != pin["sha256"]:
                    raise ValueError(f"Downloaded test-input checksum mismatch: {path.name}")
                # Exclusive creation also avoids overwriting concurrent acquisition/user files.
                with path.open("xb") as dest:
                    dest.write(acquired.read_bytes())
        if hashlib.sha256(path.read_bytes()).hexdigest() != pin["sha256"]:
            raise ValueError(f"Cached test-input checksum mismatch: {path.name}; not overwritten")
        paths.append(path)
    return paths


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", default=os.environ.get("MCA_BASELINE_CACHE"))
    parser.add_argument("--jdk", default=os.environ.get("MCA_TEST_JDK"))
    parser.add_argument("--network-probes", action="store_true",
                        help="also run stock packwiz client/server slices (downloads dependencies)")
    parser.add_argument("--fetch-test-inputs", action="store_true",
                        help="acquire missing pinned Rhino/test-library JARs into the external cache")
    parser.add_argument("--release-source-map", type=Path,
                        help="optional complete exact external-asset TSV for full ReleaseProbe")
    parser.add_argument("--prism", type=Path, help="Prism executable context for the optional full preview (never launched)")
    args = parser.parse_args()
    if sys.version_info < (3, 11) or not __debug__ or os.environ.get("PYTHONOPTIMIZE"):
        parser.error("Python 3.11+ without -O/PYTHONOPTIMIZE is required")
    if not args.cache or not args.jdk:
        parser.error("--cache/MCA_BASELINE_CACHE and --jdk/MCA_TEST_JDK are required; see release/CHECKS.md")
    if bool(args.release_source_map) != bool(args.prism):
        parser.error("--release-source-map and --prism must be supplied together")
    cache = external(args.cache, "Baseline cache")
    jdk = Path(args.jdk).resolve(strict=True)
    suffix = ".exe" if os.name == "nt" else ""
    java, javac = (jdk / "bin" / (n + suffix) for n in ("java", "javac"))
    version = subprocess.check_output([javac, "-version"], stderr=subprocess.STDOUT, text=True)
    if not version.startswith("javac 21."):
        raise ValueError("JDK 21 required, got " + version.strip())
    node = shutil.which("node")
    if not node:
        raise ValueError("Node 24+ is required on PATH")
    node_version = subprocess.check_output([node, "--version"], text=True).strip()
    if int(node_version.lstrip("v").split(".")[0]) < 24:
        raise ValueError("Node 24+ required, got " + node_version)
    run(["git", "--version"])
    run([java, "-version"])
    print(f"Python {sys.version.split()[0]}; Node {node_version}", flush=True)
    run([sys.executable, "-B", ROOT / "release/mod_list.py", "--check"])
    verified_assets(cache)
    run([sys.executable, "-B", ROOT / "release/pack_source.py", "--cache", cache])
    engines = fixture_inputs(cache, args.fetch_test_inputs)
    # All test subprocesses (including nested Python/Java tests) inherit external temp.
    with tempfile.TemporaryDirectory(prefix="routine-", dir=cache) as work:
        work = Path(work)
        env = dict(os.environ, TEMP=str(work), TMP=str(work), TMPDIR=str(work),
                   PYTHONDONTWRITEBYTECODE="1", MCA_BASELINE_CACHE=str(cache), MCA_TEST_JDK=str(jdk))
        def command(*parts):
            run(parts, env=env)
        for suite in ("pack/jei-cleanup/tests", "pack/jei-label-fixes/tests", "release/tests"):
            command(sys.executable, "-B", "-m", "unittest", "discover", "-s", suite, "-v")
        sys.path.insert(0, str(ROOT / "release"))
        import build
        # Export LF source before building: do not test only the published binary.
        source = work / "updater-source"
        for name, raw in build.component_source(build.source_tree(), "updater").items():
            dest = source / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(raw)
        command(sys.executable, "-B", source / "build.py", "--jdk", jdk, "--output", work / "build")
        jar = work / "build/updater.jar"
        candidate = work / "candidate"
        for name, raw in build.members((cache / "v1.2.7/release-files.zip").read_bytes()).items():
            dest = candidate / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(raw)
        script = candidate / "client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js"
        command(node, "pack/recipe-fixes/tests/recipe.cjs")
        command(node, "pack/recipe-fixes/tests/seamless.cjs")
        command(node, "pack/tool-repairs/tests/repair.cjs")
        command(node, "pack/hats/tests/hat.cjs")
        command(node, "pack/jei-cleanup/tests/viewer.cjs", script, "pack/jei-cleanup/hide-pairs.tsv")
        command(node, "pack/jei-label-fixes/tests/label.cjs", "pack/jei-label-fixes/client-script.js", script)
        classes = work / "classes"
        classes.mkdir()
        sources = [*ROOT.glob("updater/tests/*.java"),
                   *ROOT.glob("release/*Probe.java"),
                   *ROOT.glob("release/tests/*Probe.java"),
                   ROOT / "pack/jei-cleanup/tests/ManagedScriptTest.java",
                   ROOT / "pack/jei-cleanup/tests/PackwizScriptTest.java"]
        command(javac, "--release", "21", "-encoding", "UTF-8", "-cp", jar, "-d", classes, *sources)
        def probe(name, *inputs):
            command(java, f"-Djava.io.tmpdir={work}", "-cp", os.pathsep.join(map(str, (classes, jar))),
                    "dev.materie.monocreate.setup." + name, *inputs)
        probe("CompanionDiscoveryTest")
        probe("CompanionVersionTest")
        probe("ManagedScriptTest", work / "managed")
        probe("SafetyProbe", work / "safety")
        probe("LocalLaunchProbe", work / "local-launch")
        probe("BackendProbe", work / "backend", candidate / "envelope.mca")
        engine_cp = os.pathsep.join(map(str, engines))
        command(javac, "--release", "21", "-encoding", "UTF-8", "-cp", engine_cp, "-d", classes,
                ROOT / "pack/jei-cleanup/tests/RhinoViewerTest.java",
                ROOT / "pack/recipe-fixes/tests/RhinoRecipeTest.java",
                ROOT / "pack/recipe-fixes/tests/RhinoSeamlessTest.java",
                ROOT / "pack/tool-repairs/tests/RhinoRepairTest.java",
                ROOT / "pack/hats/tests/RhinoHatTest.java")
        for name, inputs in (
            ("RhinoViewerTest", (script, ROOT / "pack/jei-cleanup/hide-pairs.tsv")),
            ("RhinoRecipeTest", (ROOT / "pack/recipe-fixes",)),
            ("RhinoSeamlessTest", (ROOT / "pack/recipe-fixes",)),
            ("RhinoRepairTest", (ROOT / "pack/tool-repairs",)),
            ("RhinoHatTest", (ROOT / "pack/hats",)),
        ):
            command(java, f"-Djava.io.tmpdir={work}", "-cp", str(classes) + os.pathsep + engine_cp, name, *inputs)
        # BootstrapProbe needs only release-assets, not a generated inventory oracle.
        stage = work / "inspection"
        shutil.copytree(cache / "v1.2.7", stage / "release-assets")
        probe("BootstrapProbe", stage, cache / "v1.2.6", work / "bootstrap", "v1.2.7")
        if args.network_probes:
            for role, extra in (("client-integrated", ()), ("dedicated-server", ("server",))):
                # Exercise the current source scripts, not the immutable 1.2.7
                # graphs retained above for historical backend/bootstrap probes.
                probe("PackwizScriptTest", ROOT / "pack" / role, candidate / "tools", work / role, *extra)
        if args.release_source_map:
            probe("ReleaseProbe", candidate, external(args.release_source_map, "Release source map"),
                  work / "full-preview", args.prism.resolve(strict=True), "v1.2.7", "v1.2.6")
        print("PASS routine checks. NOT full runtime acceptance. See release/CHECKS.md for coverage gaps.")
        if not args.network_probes:
            print("NOT RUN: stock packwiz network slices (use --network-probes).")
        if not args.release_source_map:
            print("NOT RUN: full published ReleaseProbe (use --release-source-map and --prism); synthetic backend coverage ran.")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        sys.exit(1)
