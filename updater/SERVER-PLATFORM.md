# Dedicated NeoForge platform adapter

Original local Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
No upstream installer, launch scripts, metadata or dependency resources are included.
Version identifiers and the official route are compatibility facts, not a grant.

## Bounded API

`ServerPlatform.plan(root, CompleteTarget, Context)` is read-only. Windows,
Minecraft 1.21.1, target NeoForge 21.1.265 or 21.1.266, Java 21 minimum only. Fresh installation,
21.1.264 → 21.1.265, same-265, 21.1.265 → 21.1.266 and same-266 are supported implementation paths; other
transitions/custom wrappers refuse before mutation. Actual installer/launch
acceptance is separate, not established by synthetic fixtures.

Context supplies the already downloaded target-pinned official installer, local
installer JVM (the current suitable Java executable), selected root-local `.bat`/`.cmd`
launch file and explicit fresh JVM
arguments. Installer bytes/size must match `CompleteTarget`'s loader asset, whose
locator must be the exact official NeoForge Maven installer URL for that exact target.
There is no latest-version lookup or downloader in this adapter. The production
admin entry must stage via shared verified transport, confirm the actual launch
script/JVM/argument files and obtain session-local consent. No inherited runtime
permission or automatic adoption of an arbitrary directory.

Compose `ServerPlatform.adapter(plan, coherentBackupGate)` inside `PackwizAdapter`.
Declare required operation `dedicated-neoforge-v1` in the candidate envelope and
capabilities. The server entry supplies consent/wiring. Complete candidate bindings and
exports must be regenerated/reviewed for their exact source and guide bytes. Existing staged targets are not silently rewritten.
Use `InstallState.prepare/accept/apply`, never call the adapter's mutation methods
directly. Its digest binds target, root, installer JVM, complete existing library
file inventory, launch bytes/path, JVM arguments and observed EULA bytes/absence.
Preview explicitly includes the `libraries/**` generated-output scope.

Backend consent, stopped confirmation and every-update coherent backup precede
installer execution. Installer runs only `java -jar <pinned-installer>
--installServer <private-backup>/server-platform/installer-work`, with that work
directory as CWD; output is redirected to `installer.log`. It never executes a
generated run script or a game command. A 20-minute limit and interruption cleanup
terminate a still-running installer. This is not process exclusion or a sandbox;
trusted official installer code can perform its own necessary downloads.

Only `libraries/**` regular outputs are deployed. Required versioned `win_args.txt`
and NeoForge server JAR must exist; all generated library files are SHA-256 checked.
Installer-generated run scripts, default JVM arguments and EULA are never deployed.
Shared libraries may be replaced but are backed up first; old version-specific
extras are retained, not aggressively pruned.

## Launch, memory and EULA

Existing supported launch scripts contain exactly one explicit
`@libraries/net/neoforged/neoforge/21.1.264/win_args.txt` or same-265 token,
with that argument file present.
Change only that token, preserving all other bytes, JVM path, 16 GB memory,
private flags, wrapper commands and argument forwarding. Existing
`user_jvm_args.txt` is preserved byte-for-byte. Unsupported encodings,
external/custom launch wrappers or missing actual argument inputs require review,
not replacement with generic defaults. This does not prove a custom wrapper's
runtime semantics; the admin must confirm the selected file is the actual launch.

Fresh setup requires no library files, existing loader receipt, selected launch
file, standard run.bat/run.cmd or JVM argument file. The operator explicitly
supplies fresh JVM arguments; there is **no memory default**. Author an original
small Windows command referencing the chosen Java and operator argument file.
The tool **never creates/changes eula.txt, never accepts the EULA and never starts,
stops or restarts the server**. Before any manual first start, the operator must
read the Minecraft EULA and deliberately make their own choice; installation is
not acceptance. Existing EULA choice/absence must stay unchanged during operation.

## Generated-state recovery

Ordinary backend inventory covers launch script and platform receipt. The fresh
JVM seed has an explicit supplemental absence row rather than a permanent
installed hash check: operators may later change memory/JVM arguments and EULA
choice without invalidating installed identity. Both remain preview-bound during
an accepted update. An initially sealed empty supplemental inventory permits explicit
unchanged-state recovery after a normal installer-only failure. After staged
installation, before any library mutation, save every
generated destination's prior bytes/absence to `server-platform/files/` and
`inventory.mca`, then seal its hash/root in `binding.mca`. `inventory.tsv` supplies
the matching readable path/hash/absence list. Dynamic paths cannot be
known until installation, so this supplements rather than replaces shared state.
Private backup content may contain downloaded dependencies; it is not an export.

The platform receipt binds accepted descriptor/envelope/root and every deployed
library digest. `InstallState.observe` independently checks those digests for
complete/committed states and the supplemental inventory for recovery. Restoring
only launch/state rows cannot hide changed generated library files. A damaged
backup or incomplete journal blocks acknowledgement; do not blindly clear pending.

With all writers stopped, verify journal binding/inventory and saved-file hashes;
restore every ordinary inventory row AND every supplemental library/JVM-seed row. `absent`
means remove only that exact generated file (empty directories may remain).
Preserve diagnostic work/logs, unrelated extras and later edits. Verify with
`InstallState.observe`, then explicitly acknowledge recovery. An interruption
before journal sealing needs manual inspection; no automated repair is provided.
For an update, use the coherent backup's matching world+installation restore guide
when appropriate. No automatic rollback, world conversion, atomic snapshot,
service/JDK backup or undo of later gameplay.

## Manual verification/start

Success leaves the server stopped. Check exact installed identity, platform receipt,
launch token, actual Java, JVM/memory arguments and private admin settings. Resolve
EULA choice explicitly before first start; inspect the installer log if needed.
Only the operator then starts the selected preserved launch script from the server
root, adding their usual arguments. On any failure, keep stopped and follow the
named backup's recovery guide first. Actual installer output layout, supported
transition, startup/join and continued-world behavior still need authorized
runtime acceptance.


## Bounded 266 extension (2026-12-06)

Original Materie/AI-assisted work, MIT. Supported exact pairs: 264->265, same-265, 265->266, same-266; no reverse/skipped transition.
Both roles support fresh target setup. Runtime acceptance remains separate.
Existing old entries need the explicit reviewed manual entry/tool refresh before previewing a new platform pair; B does not replace stable entry.
