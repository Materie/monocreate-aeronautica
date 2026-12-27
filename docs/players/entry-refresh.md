Historical v1.2 two-file maintenance, not bootstrap migration. Use only its exact pairs.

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
