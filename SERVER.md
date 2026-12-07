# Server setup and updates

For 1.2.4, extract the new `Server-Setup.zip` into a new admin-tool directory
**outside your server folder**. Stop the server and other writers, then run that
bundle's `update-server.cmd` against the existing managed server. The new tool
understands the two exact managed KubeJS script paths; older tools may safely
refuse them. Do not disable verification or delete installation receipts.

Review the update and coherent-backup plan before accepting. Keep backups and
diagnostics. The updater does not accept the EULA or start/restart the server;
verify success and restart manually. No world migration or regeneration is required.

For fresh setup, use a new empty server directory and explicitly choose suitable
Java 21 JVM/memory settings. See [the server entry guide](updater/SERVER-ENTRY.md)
for commands and [this version's notes](RELEASE-NOTES.md) for the two recipe changes.

## Historical 1.2 guidance

The retained notes below describe the older 1.2 tuning/entry-refresh transition,
not the 1.2.4 admin-tool refresh. Do not apply the old hash-pinned refresh script
to a newer entry.

### MonoCreate Aeronautica 1.2

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document.
Publisher/support: Materie, contact@materie.dev.

CTOV and the Villages integration are unchanged. This release removes Zombie
Awareness and MonoCreate Meteorites. New terrain uses ordinary AE2 meteorite
placement: no protected centre or guaranteed introductory meteor. Existing
terrain/worlds are not regenerated; obsolete helper configuration is left alone.
CoroUtil remains required by What Are They Up To.

Adds Dio's Pressure Plates 1.0.1 and Dio's Lib 9.7.38 (compatible beta).
Updates VeinMiner and its enchantment addon to 2.14.1 and Distant Horizons to
3.4.0. VeinMiner metrics are disabled; unrelated settings and enchantment gates
are preserved.

Clients add Fusion 1.3.17 and Seamless Glowing Ores 9.1.0, glow-only, matching
retained Seamless Ores 5.1.0. Fresh clients enable the glow pack. Existing users
can enable it in Resource Packs; their selection is not reset. BetterF3's pack
layout is seeded only when its config is absent.

Fresh Prism imports use Java 21, ZGC and an 8192 MiB maximum / 1024 MiB minimum
heap. Select an installed Java 21 in Prism before first launch. Existing instance
Java arguments and memory choices are preserved, not automatically upgraded.

## Existing v1.1 installations

Refresh the launch/admin entry BEFORE updating; see ENTRY-REFRESH.md and the
Entry-Refresh.zip package. Old entries safely refuse the new tuning policy.
Do not disable checks, replace receipts, clear pending state, or extract a fresh
setup over an existing installation. The exact internal rc3 predecessor used by
v1.1 is supported; other older targets must first complete their supported route.
The normal updater retains its affected-file backups and stopped-server coherent
backup requirements. Entry refresh is a separate manual maintenance step.

## Validation boundary

Packaging, matching-source rebuild, role graphs, settings-policy preservation,
entry-refresh fixtures and updater discovery are checked offline. The earlier
v1.1 client/server acceptance remains evidence for unchanged behavior, not proof
of this release's new integrations. Owner local launch and singleplayer acceptance
is pending at preparation time. No new dedicated-server runtime trial, exhaustive
gameplay certification, actual full-world restore or live-world migration is claimed.
In particular DH/rendering, pressure plates, VeinMiner gameplay and new-terrain AE2
generation are not certified merely by a successful launch.

Dependencies use unchanged official downloads, not bundled dependency JARs or
textures. Existing scoped notices and matching component/tool sources remain.
Sensor Lamp's separate review is unchanged. MIT covers original pack work only.

# Refresh a v1.1 updater entry

Original Materie/AI-assisted guidance and script, 2026-12-06; MIT.

Download Entry-Refresh.zip from the same 1.2 release and verify it against that
release's SHA256SUMS. Extract it into a separate folder, NOT over an instance.
Stop Minecraft/server AND this installation's companion and maintenance tools.
Keep them stopped during refresh. This is an explicit maintenance operation,
not automatic updater self-update and not an installation repair.

In Windows PowerShell, run the extracted script using ONE of:

```powershell
.\Refresh-Entry.ps1 -Role Client -EntryDirectory "<instance>\.minecraft\.mca\entry" -Stopped
.\Refresh-Entry.ps1 -Role Server -EntryDirectory "<separate server admin tools folder>" -Stopped
```

Use Prism's instance-folder command to locate the correct instance. Client entry
contains companion.jar and updater-source.zip. Server entry is the external
folder containing update-server.cmd, updater.jar and updater-source.zip, NOT the
server's mods folder or managed .mca history.

The script accepts only the exact released v1.1 updater/source pair (or the exact
already refreshed pair), validates its bundled replacement hashes, and backs up
both old files to a uniquely named directory inside the entry. It changes only
those two files. Keep the reported backup. Unknown, missing, mixed or modified
entries refuse before replacement. Do not bypass this refusal.

Hooks, channels, instance.cfg, Java/memory settings, worlds, configs, receipts,
pending markers and server launch/EULA settings stay unchanged. Fresh-only ZGC/
8 GiB defaults therefore do not overwrite an existing instance's choices.

If replacement fails, keep everything stopped. Restore BOTH original files from
the reported backup directory to their original names before retrying or playing.
No automatic rollback or exclusion of other processes is promised; -Stopped is
your confirmation, not a process lock. Do not clear failed/pending update state.

After successful refresh, launch the SAME Prism instance. Enable checking if
disabled, review Update now and consent to the ordinary update. Server admins
use the refreshed update-server.cmd with their usual target/workspace/backup
arguments; stable is the default. The server stays stopped until manually started.
If this entry uses the testing channel, it remains on testing: do not expect the
stable release without a separately reviewed channel decision.

See updater/SERVER-ENTRY.md and SERVER-BACKUP.md in updater-source.zip for commands and stopped-server backup requirements. No automatic start or EULA acceptance.
