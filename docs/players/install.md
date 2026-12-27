# Installation and updates

## Requirements

- Windows and Prism Launcher 12.0.0.
- Installed 64-bit Java 21. The bootstrap detects Java but does not install it.
- Enough memory for the default 8 GiB maximum Java heap and your operating system.

## New client installation

1. Download `Prism-Setup.zip` from the
   [latest release](https://github.com/Materie/monocreate-aeronautica/releases/latest).
2. Import it into Prism as a **new instance**. Do not extract it over an existing pack.
3. Keep the instance's Pre-Load and Pre-Launch hooks enabled.
4. Launch the instance and follow the companion's installation prompts.

Prism handles your Minecraft account and game runtime normally. The bootstrap
does not change global launcher settings or install Java.

## Updating an existing client

For instances imported with the corrected bootstrap from 1.2.1 onward, enable
update checking and launch while online. The bootstrap checks for a compatible
companion update before the companion verifies the pack installation.

Review and accept pack updates in the companion. Existing settings and worlds
are preserved; do not replace the instance with a fresh setup ZIP.
Complete, verified installations can use offline Play once the required companion
has been downloaded.

**Unreleased:** if you intentionally change or remove installed pack files, the
new companion offers **Launch anyway…** with a warning for that launch only.
It leaves your files alone. Updates still require restoring the original owned
files first. Interrupted updates, damaged installation records and unresolved
recovery still block launch; do not delete records to bypass them.

Older direct-hook imports do not gain bootstrap hooks automatically. The
[v1.1 entry refresh](entry-refresh.md) updates only its exact updater/source pair;
it does **not** migrate an instance to bootstrap hooks. For bootstrap onboarding,
import a separate new instance and preserve the old one. No general in-place
bootstrap migration tool is provided. Do not delete installation records or
disable verification to force an update. See [bootstrap behavior](bootstrap.md).

## Renaming or moving an instance

The 1.2.3 companion supports renamed, moved or copied **completed** client instances.
Stop Minecraft and the updater first, and keep the whole instance folder together.
Do not rename or move an installation during an update.

If the old companion still reports no installed version after a rename, restore
the previous folder name, enable checking and launch online to receive the fix.
After the refreshed companion verifies the installation, offline Play is available
normally.

For an interrupted update, preserve logs and backups and follow
`.minecraft/.mca/MAINTENANCE.txt` in the instance. If the instance was relocated
after the interruption, restore its original location before recovery. Do not
delete pending or installed records to force a reinstall.

## Servers

The 1.2.3 client fix does not require a server update, restart or world migration.
Dedicated server maintenance remains manually initiated; see [server setup](server.md).

For version-specific changes, see
[Releases](https://github.com/Materie/monocreate-aeronautica/releases).
