"""Original Materie/AI-assisted standalone updater builder, 2026-12-02; MIT.
No downloads, game/installer execution or live installation. Requires a local JDK.
"""
import argparse
from pathlib import Path
import subprocess
import zipfile

SOURCES = ("PracticalUpdate.java", "ServerAdoption.java", "RequiredToml.java", "RequiredProperties.java",
           "ReleaseTarget.java", "ConfigPolicy.java", "RequiredOptions.java", "InstallState.java", "PackwizAdapter.java",
              "ToolMaintenance.java", "CompanionController.java", "CompanionWindow.java", "PrismPlatform.java",
                  "ReleaseTransport.java", "PrismOnboarding.java", "ServerBackup.java", "ServerPlatform.java", "ServerEntry.java",
                   "PostReleaseSettings.java", "EntryBootstrap.java")
MANIFEST = b"Manifest-Version: 1.0\r\nMain-Class: dev.materie.monocreate.setup.PrismOnboarding\r\n\r\n"


def archive(path, files):
    with zipfile.ZipFile(path, "x") as out:
        for name, raw in sorted(files.items()):
            info = zipfile.ZipInfo(name, (2026, 12, 1, 0, 0, 0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            out.writestr(info, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jdk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    here = Path(__file__).resolve().parent
    output = args.output.resolve()
    # Never allow output into the source tree or overwrite an existing directory.
    if output == here or output.is_relative_to(here):
        raise ValueError("Choose a new output directory outside the source tree")
    compiler = args.jdk / "bin" / ("javac.exe" if (args.jdk / "bin/javac.exe").exists() else "javac")
    if not compiler.is_file():
        raise ValueError("A local JDK with javac is required")
    output.mkdir(parents=True, exist_ok=False)
    classes = output / "classes"
    classes.mkdir()
    subprocess.run([str(compiler), "--release", "21", "-encoding", "UTF-8", "-d", str(classes),
                    *[str(here / name) for name in SOURCES]], check=True)
    files = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    files["LICENSE"] = (here / "LICENSE").read_bytes()
    files["MAINTENANCE.txt"] = (here / "MAINTENANCE.txt").read_bytes()
    files["META-INF/MANIFEST.MF"] = MANIFEST
    files["entry-bootstrap-protocol.mca"] = b"MCA-BOOTSTRAP-1\nprotocol=1\n"
    archive(output / "updater.jar", files)
    (output / "MAINTENANCE.txt").write_bytes(files["MAINTENANCE.txt"])


if __name__ == "__main__":
    main()
