# Manual Windows server setup/update

Original Materie/AI-assisted implementation and documentation, 2026-12-06; MIT
within this updater's LICENSE. No upstream code/resources or private server inputs.

## Entry

Run `update-server.cmd` beside the reviewed `updater.jar` in an extracted setup
bundle, OUTSIDE the server directory. It uses `JAVA_HOME\bin\java.exe`, otherwise
`java.exe` from PATH. Windows and suitable Java 21+ are required.
For syntax without network/inspection: `update-server.cmd --help`.

The interactive entry asks for:

- An existing **empty new** or verified managed dedicated-server directory.
  Legacy, unknown, mixed and unresolved handoff states refuse; no automatic adoption.
- An existing private workspace directory outside the server, backup storage and
  declared public export roots. Each run creates a unique retained workspace.
- Stable/testing discovery (resolved ONCE), or an exact published tag and its
  trusted envelope SHA-256. All later preparation/handoff uses that fixed identity.
- One root-local Windows launch `.bat`/`.cmd`; default `run.bat`. Existing launch
  wrappers must satisfy the bounded platform contract; they are not reset.
- Fresh setup: explicit operator JVM/memory arguments, with NO automatic memory
  default. Existing JVM/16 GB/custom argument/EULA choices remain unchanged.
- Managed update: private existing backup destination, derived configured world,
  additional world/dimension roots, external launch/tool inputs and public output
  roots that must not contain backups. Entire server + confirmed external roots
  are backed up. The admin must identify mod-specific external roots explicitly.

The shared configuration policy currently requires the configured world inside
the server root with a supported relative path. External configured worlds refuse
for explicit policy review, rather than silently updating the wrong config.
External supplemental world/dimension roots remain supported for full backup.
Fresh setup requires an empty root (except its own `.mca` attempt/tool state);
it refuses any existing world, server.properties or other unregistered files,
not a private-world import or reset.

## Preview, consent and execution

Before running any installer the entry stages/verifies the frozen target and
shows identity, plan hash, required tool, platform, launch file, backup/world/
external/public paths, operations, affected files and required-key deltas.
Staging downloads are not installer execution. No server installation changes or
tool acquisition happen on preview alone.

Each run requires **PATHS**, **STOPPED**, then **INSTALL** or **UPDATE**, matching
the displayed action exactly. Blank/EOF/wrong text is Cancel. No `--yes` or
persistent consent. Keep the server and all other writers stopped throughout.
This is trusted-admin confirmation, not service/process exclusion.

Accepted operations use shared `ToolMaintenance` B: acquire the exact hashed
versioned updater, launch its bounded child, re-create and compare the plan/
baseline, run shared `InstallState`, then independently verify exact completion
in the parent. Paths/options are recorded privately under `.mca/admin/sessions/`;
their full digest is preview-bound. These files contain NO shutdown/consent grant.
The child runs only through the validated live-parent handoff. It never needs
Prism. There is no second updater, graph resolver or configuration engine.

Every update (even same target) completes `ServerBackup.Gate` before pending/
loader/payload/config mutation. Fresh setup without a world does not invent a full
world backup. Stock packwiz remains the only payload installer; dedicated loader
installation uses only the pinned official NeoForge installer in installer mode.
Installer dependency downloads need network; normal accepted operation is not an
offline promise. No EULA acceptance, server/game stop/start/restart, service
management or automatic rollback is performed.

Backup progress is written to the PRIVATE external workspace and displayed by
the parent, not appended to files being backed up. Held zero-byte cooperative
backend/handoff locks are explicitly omitted by the backup service; nonempty/
nonfile lock paths refuse. See SERVER-BACKUP.md.

## Results and manual recovery

Result output includes completion/refusal, installed identity/state, attempt,
handoff log, matching affected-file backup/events/RESTORE guide and completed
coherent backup location/inventory digest when present. Fresh operations have no
coherent backup. Failed partial copies remain at the previewed backup destination
with INCOMPLETE/FAILURE evidence; they are NOT restore-ready snapshots.

The server remains stopped on **every** outcome. After verified success, manually
check identity, effective required settings/resources, Java/memory/launch choices
and EULA before starting the selected launch file yourself.

Unsupported stable-entry/Java/protocol/tool changes use the **SERVER** section of
the bundled `MAINTENANCE.txt`, not client Prism replacement paths. The builder
provides that guide both beside and inside the updater JAR. No approved hosted
maintenance bundle is currently asserted. Retain the server/world and diagnostics;
only an exact reviewed tool-replacement allowlist may be applied manually.

On failure, do not start or blindly rerun. Preserve workspace, handoff log and
all backups. Stop all tools/writers. Follow the affected backup's RESTORE.txt
(including the server-platform supplemental inventory), or restore the completed
coherent world + matching installation together using its RESTORE.txt. Do not mix
snapshots, merge old world files into later data or delete unknown extras.
After verified manual restoration/untouched-state checks, use the documented
local commands:

```text
update-server.cmd --status "<server directory>"
update-server.cmd --recover "<server directory>"
```

Status is read-only and offline. Recover requires **STOPPED**, then **RECOVER**;
it refuses mixed/unknown backend states without clearing the handoff. It only
acknowledges a verified unchanged/restored or completed installation and its
resolved handoff, using `InstallState.observe`/`acknowledgeRecovery` and
`ToolMaintenance.recoverHandoff`. No files are restored. See INSTALL-STATE.md /
TOOL-MAINTENANCE.md for the underlying checks.
An active lease copied into a full backup is historical: never replay its request.
No operator memory setting or EULA choice is repaired automatically.

No public target is created/hosted by this entry. Complete release binding/export,
actual installers/startup/gameplay/backup acceptance and publication remain
separate validation/approval gates. Optional private adoption/migration is not
implemented here and is not a prerequisite for general fresh setup.
