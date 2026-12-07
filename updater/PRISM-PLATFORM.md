# Bounded same-instance Prism platform API

Original Materie/AI-assisted work, 2026-12-05; MIT (see LICENSE). Independently
authored logic; no Prism/NeoForge source, JSON or resources bundled here.
Identifiers and measured executable hashes are compatibility facts, not upstream
redistribution permission. Prism and NeoForge remain installed dependencies.

## Integration boundary

`PrismPlatform.plan(gameRoot, completeTarget, context)` is read-only. The trusted
entry supplies the actual Prism executable, version, hook phase and expected
instance-local Pre-Load AND post-metadata guard commands; both installed hooks
are checked before mutation. Only the measured Windows Prism 12.0.0 executable,
Minecraft 1.21.1 and the exact NeoForge pairs 264->265, same-265, 265->266 and
same-266 are recognized. The 266 extension is original local work, 2026-12-06,
MIT; offline validation is not actual launch acceptance. Reverse and skipped
transitions remain unverified and are refused.
An older stable entry cannot preview newly supported platform pairs: refresh the
entry through the reviewed manual-maintenance route before that update. The
target-pinned maintenance child does not silently replace the stable entry.
Other platforms/builds/loaders, arbitrary major upgrades, custom component patches,
disabled components, automatic Minecraft-version updates and late/manual hook
mutation require an actionable scope decision before mutation. No new import is
the routine-update fallback.

Use `adapter(plan)` as the environment for the shared `PackwizAdapter` (compose
other required tool operations as appropriate). The adapter binding is included in
`InstallState.Prepared.digest`, so the existing controller consent and B child
re-preparation bind external metadata/config preimages as well as the exact target.
Do not accept a standalone digest as user consent or call the adapter outside the
accepted-target backend. The adapter is client-only; dedicated loader work is separate.

Mutation changes only the NeoForge version token in instance `mmc-pack.json`.
Other metadata bytes and all `instance.cfg` Java/memory/JVM/preferences, personal
files, global launcher state and accounts are untouched. Paths are rooted in the
same unambiguous minecraft/.minecraft directory; linked/special paths are refused.
No payload installer, transport or replacement launcher is introduced.

## Two hooks, not recursive relaunch

The companion/update entry belongs in **Pre-Load**, not Pre-Launch. Selected Prism
has a Pre-Load step before metadata resolution; returning zero continues that
same pipeline. Nonzero errors/cancellation must propagate as nonzero, not Play.
No automatic relaunch, secondary Prism invocation, loop token or launcher replacement.
The instance-selected Java must already be suitable to run the companion: Java
validation in Prism occurs after Pre-Load. Entry/setup checks belong to onboarding.

Task 11 must wire a second, quiet **Pre-Launch** guard which calls
`verifyContinuation(gameRoot, installedIdentity)` AFTER metadata resolution, verifies
the installation through the shared backend, and exits nonzero on any mismatch.
This catches a stale platform or a pending launcher save overwriting changed
metadata. A Pre-Load success, metadata edit or installed receipt alone is NOT
permission to launch the game. Prism remains responsible for metadata resolution,
official library/loader preparation and actual selected-platform launch.
Task 19 must prove that final integrated launch; no gameplay acceptance is claimed here.

Use versioned **ConfigVersion=1.3** QSettings INI. `iniCommand` encodes a command
scalar; command arguments themselves still need the caller's explicit quoting.
Never generate an unversioned legacy INI with a QSettings-encoded command.

## Failure and manual recovery

Original relocation extension, Materie/AI-assisted, 2026-12-07; MIT: completed
client receipts retain the historical root but no longer require that it equal
the current instance location. Shared observation verifies agreement between the
two receipts and all owned hashes; this adapter verifies the current instance's
actual metadata and structure. No old-location files are accessed. Ordinary Play
does not rewrite receipts or settings. Pending recovery stays bound to its
original path; relocate only a completed, stopped installation.

Before external mutation, the backend backup receives `prism-platform/mmc-pack.json`,
`instance.cfg.reference` and `binding.mca`. Reference settings are NOT restoration
authority; do not blindly restore personal Java/memory settings. The in-game
platform receipt is written before external mutation so an interrupted write
cannot look unchanged just because the launcher file is outside the game root.
Shared observation/recovery checks the external backup and current preimage too;
restoring only ordinary game inventory rows cannot acknowledge an external change.

With game/companion stopped and Prism closed, manually restore the exact external
metadata preimage to the SAME instance AND every ordinary affected inventory row.
Then use existing explicit `acknowledgeRecovery`; it verifies, never restores.
Read the per-attempt RESTORE.txt. No automatic rollback, world copy, hostile-writer
exclusion or cross-file atomicity is promised. Cache refresh/reformatting by Prism
does not invalidate an otherwise correct installed Minecraft/NeoForge pin.

Actual client trials must use NEW named test instances in EXISTING normal Prism,
never another isolated launcher profile or account import/setup.
