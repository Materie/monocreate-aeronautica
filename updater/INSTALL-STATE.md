# Installation state and recovery API — schema 1

Original Materie/AI-assisted work, 2026-12-05; MIT for this original updater only.
No upstream implementation, fixture data or dependency rights included.

## Managed pack scripts

Original extension, 2026-12-07: payload ownership additionally admits exactly
`kubejs/client_scripts/monocreate_jei_cleanup.js`, and only in client target/installed
manifests. The additional exact path
`kubejs/server_scripts/monocreate_coconut_milk.js` is admitted in both roles for
the coconut-milk recipe correction. Version 1.3.0 also admits exactly
`kubejs/server_scripts/monocreate_seamless_ores.js` and
`kubejs/startup_scripts/monocreate_tool_repairs.js` in both roles.
The four exact hat payloads in `PracticalUpdate.HAT_PAYLOADS` are also admitted
in both roles: registration/protection/renderer startup script, recipe server
script, model JSON and original PNG texture. No asset directory is adopted.
All these paths follow the existing pinned packwiz,
preimage/collision refusal, backup, postimage verification and recovery rules.
All other KubeJS files remain
outside payload ownership. Personal scripts/configuration are preserved, not
adopted, overwritten or interpreted. An occupied unowned managed-payload destination
refuses setup/update. Trusted adapters cannot claim paths under `kubejs/`.
This does not change the v1.2.3 relocation fix. Releases carrying these scripts
must pin an updater built with this extension; the older updater refuses that
payload destination before mutation.

`InstallState` is the one shared backend for future stable child, companion and
server entries. The legacy `PracticalUpdate` CLI remains unchanged in behaviour
and is NOT a consumer; its READY-only `check` must not be used by those entries.
`PackwizAdapter` reuses its pinned stock invocation, with bootstrap self-update
disabled. No second payload installer. No real installer acceptance is claimed.

## Flow

1. Resolve one `ReleaseTarget.CompleteTarget` with approved acquisition. Call
   `prepare(root, target, pinnedRoleManifest, pinnedPolicy, context, capabilities,
   declaredStart, source, trustedAdapter)`. Source must supply exact pinned bytes,
   not latest. This is read-only. Payload hash associations are streamed and
   manifest destinations are bound by the descriptor-pinned role manifest from
   the graph producer. No generic arbitrary packwiz graph import is supported.
2. Review `Prepared.policy()` and plan/baseline digests. `accept(attempt)` is only
   for explicit session-local Install/Update consent. It produces the exact
   binding. Construction is not a GUI consent mechanism; 07/08/14 own callers.
3. `apply(accepted, stoppedConfirmation, listener)` acquires the cooperative lock,
   revalidates observed state, policy inputs and adapter plan, backs up all affected
   preimages, runs the environment backup gate, persists pending, invokes stock
   packwiz, checks payloads/retirements, applies the narrow policy, verifies required
   platform/tool operations, verifies policy postimages and ledger, commits state,
   verifies that commit and clears pending last. Exceptions return structured results.
4. `observe(root)` is read-only and never discovers/downloads/applies settings.
   Complete means payload/ledger/declared ancillary bytes match committed receipts,
   not merely files/marker presence. `completion(accepted)` requires current complete
   state with the exact attempt/target/plan. Parent must also verify handoff binding
   and state digest, not merely exit zero or the completion document.

Trusted adapter `preflight` is read-only; `affected` declares root-relative files
for tool/launcher operations; operations cannot overlap backend/config ownership.
`install` and `verify` must implement/verify all declared environment operations
and platform readiness. There is deliberately no default successful platform
implementation. Production `PackwizAdapter` verifies every staged local asset
before invoking stock packwiz and delegates platform work to that trusted adapter.
Its metadata capability denotes stock packwiz support, NOT proven hosted access.
Adapter implementations must not install payloads themselves, mutate unknown extras,
write outside declared scope, or guess a loader installation. 10/13 provide actual
platform adapters; `ServerBackup` provides the coherent stopped-server backup gate.
The backend requires `Adapter.serverBackup()` on **all dedicated updates**, even
same-target, before pending/mutation; absent/failed gates refuse independently of
any adapter `beforeMutation` override. See `SERVER-BACKUP.md` for confirmed roots,
destination, capacity, inventory and coherent restoration. `PackwizAdapter` forwards
the environment gate. The small backup's `coherent-backup.txt` records the private
full-backup location/digest after success.
Fresh server setup does not invent a world backup. Backend never starts a game/server.

The bounded `PrismPlatform` adapter binds external instance metadata through
`Adapter.binding()` in the accepted plan digest. `externalAffected()` supplies
display-only paths to consent without resolving traversal through the game-root
inventory. `PackwizAdapter` preserves both declarations. External Prism backups
and installed pins are also checked by observation/recovery; see `PRISM-PLATFORM.md`.
The bounded `ServerPlatform` adapter similarly binds actual dedicated launch,
JVM/EULA choices and the complete library baseline. Its generated-library scope
and fresh JVM seed use a supplemental hash-bound recovery inventory, sealed before
installed mutations; observation verifies it as well as installed library hashes.
See `SERVER-PLATFORM.md`. Operator JVM/EULA choices remain mutable after commit.
Other adapters retain their original empty-binding behaviour.

## Persistent records

All new installation records live under game-root `.mca/install/`; checking
preference remains separate for task 08. UTF-8 root strings/path strings are
canonical unpadded URL-base64 inside strict handoff ASCII/LF key=value framing.
Unknown/missing/duplicate fields, malformed identities, unsafe/aliased paths,
unknown schema or unreadable files refuse eligibility. Root association remains
strict for servers and non-Prism installations; the client exception below applies.
These local records are integrity/recovery references, not authenticated attestations.
Installed filenames admit the selected stock spaces/plus/brackets, unlike the
narrower transport-asset paths; traversal, controls, device names, trailing dot/space,
case/prefix aliases and symlink/reparse/special paths remain refused.

- `installed.mca` (`MCA-INSTALLED-1`): canonical root, full pack/release/envelope/
  descriptor/role identity, attempt, acceptance binding and plan/policy digests, completed operation
  IDs, numbered `payload.row.N` and `check.row.N`. Each row is base64(path)|SHA-256
  (or `absent` for additional checked removals). Payload checks plus exact ledger
  and adapter ancillary checks are re-read on observation. Policy receipts attest
  successful application; later personal config edits do not categorically block
   Play. Policy is re-evaluated at next accepted update, never applied on Play.
- `pending.mca` (`MCA-PENDING-1`): root, attempt, full target, binding digest,
  private backup name, inventory SHA-256, phase `prepared`/`mutating`. Last installed
  identity is not replaced until verification finishes. Mutation phase is conservative;
  an interrupted write or uncertain receipt blocks, never guesses success.
- `backup-UUID/inventory.mca` (`MCA-BACKUP-1`): numbered `row.N` =
  base64(path)|SHA-256 or `absent`. Includes previous installed state and exact ledger,
  affected old/new payloads, observed configuration originals and adapter files.
  `files/<path>` contains verified preimages; absent paths have no copied bytes.
  `inventory.tsv` provides verified human-readable path/hash/absence rows (no base64
  decoding needed for manual copies); `RESTORE.txt` names the same installation root.
  It, `events.log`, and stock `command.txt`/`installer.log` remain private.
  `update.lock` is cooperative only. Backups/logs are not public export material.

## Recovery and launch eligibility

Unreleased client-only exception: `localChanges(root)` returns a separate
launch-warning description for changed/missing owned payloads after a completed
installation. It never changes `observe().play()`, COMPLETE/update admission,
receipts, policy or recovery rules. Installed receipt, packwiz ledger, ancillary
files and Prism metadata must remain valid; pending current/legacy work,
unreadable/unsafe paths and server installs do not qualify. The tool-maintenance
wrapper additionally refuses unresolved handoffs.

Client relocation extension: original Materie/AI-assisted work, 2026-12-07; MIT.
A completed Prism client may be renamed, moved or copied with its whole instance.
Its absolute installed root is historical; both installed and Prism receipts must
agree on that historical root, and the platform receipt must be hash-owned by the
installed record for relocation. All existing payload/ledger/ancillary hashes and
current-instance platform checks still apply. Observation/Play rewrites no records.
A subsequent accepted update binds the new current path and writes new receipts.
This is local integrity checking, not authentication of a copied installation.
Pending records, recovery inventories, consent plans and tool handoffs remain
path-bound. Do not relocate an unfinished update; restore its original location
before using the existing reviewed recovery procedure. Dedicated-server and
non-Prism root checks are unchanged; no world or settings migration is performed.

| Observation | Play | Recovery |
| --- | --- | --- |
| EMPTY (fresh incomplete) | No | Prepare/accept Install |
| COMPLETE (verified receipt and bytes) | Yes for client; server stays stopped | Ordinary Play performs no policy/tool work |
| INTERRUPTED_UNCHANGED (all backup preimages and any previous complete checks match) | Only previous complete client | Explicit `acknowledgeRecovery`, new preview/consent; safe retry |
| COMMITTED_PENDING (exact attempt/target verified installed state, cleanup interrupted) | No until cleanup | Explicit acknowledge under lock, then verify completion |
| MIXED (affected bytes differ from preimages, no verified commit) | No | Inventory-driven manual restore, then acknowledge |
| UNKNOWN (corrupt/legacy/unowned/mismatch/unsafe) | No | Named diagnosis, reviewed verification/recovery; no automatic adoption |

Manual recovery: stop all affected processes, preserve later edits separately,
verify pending-bound inventory and saved-file SHA-256s, restore **every** inventory
preimage to the same root (including installed state and ledger), remove only exact
`absent` destinations after preserving later edits, then call `acknowledgeRecovery`.
It copies/deletes no payload/config files: it verifies the full restored baseline
or exact committed target before clearing pending under lock. Incomplete restore
or damaged backup refuses. Never manually clear pending to force launch.
Keep backups, logs, unknown extras, preferences and previous tools. This is NOT a
world backup; restoring binaries cannot undo later world changes.

Result/progress records expose attempt, target/role, stage and mutation class
NONE/POSSIBLE/VERIFIED; Result adds observed installed identity, Play/retry flags,
reason and log/backup/manual-action references. An error before mutation can keep
a known-good installation playable. A failed backend which verifiably touched
nothing supports retry; a genuinely mixed target does not support blind retry.
No automatic rollback, atomicity, security sandbox, concurrent game exclusion,
world rollback or full restore rehearsal is claimed.

Legacy READY/owned/ledger is explicitly UNKNOWN, not automatically admitted. Task
14 may add separately reviewed exact-baseline admission; this is not required for
fresh installs. Release identity continuity and declared predecessor digest/role
are checked; synthetic fixture histories are never public supported releases.
