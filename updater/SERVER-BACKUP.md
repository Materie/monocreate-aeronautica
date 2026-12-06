# Coherent stopped-server backup

Original Materie/AI-assisted implementation and documentation, 2026-12-05–06; MIT
(see LICENSE). No upstream implementation or resources copied.

`ServerBackup.Gate` is the reusable local backup service. `ServerEntry` constructs
a `Request` from actual local paths and session-local shutdown/path confirmation,
both defaulting to Cancel/unconfirmed; see SERVER-ENTRY.md. The service itself
provides no UI and never stops, starts or restarts a server.

The service derives `level-name` from `server.properties` (Java properties parsing,
default `world`), requires confirmed world roots to cover it, and recursively copies
the **entire server directory**, including all ordinary/modded nested dimensions,
configs, private/admin settings, mods, packwiz ledger, updater state, loader libraries
and launch/JVM files. Explicit confirmed external world/dimension roots and external
launch/tool inputs are added and deduplicated. The caller must enumerate any
mod-specific external roots; automatic arbitrary mod config discovery is not claimed.
An unsupported link/junction refuses the operation rather than silently skipping data.

Destination must already exist, outside and disjoint from every source root and
caller-declared public output root. Do not put backup storage or public staging in
the server tree: the full-tree copy intentionally has no silent exclusion list.
The only explicit omissions are zero-byte `.mca/install/update.lock` and
`.mca/maintenance/session.lock`, which Windows cannot read while held by the
backend and B parent respectively. Both paths are recorded in the private
inventory; nonempty/nonfile lock paths refuse. Locks are recreated, not restored.
All other updater state, active handoff evidence and logs remain in the backup.
Progress is written outside server/source roots, avoiding self-induced source drift.
No old backup is deleted. Preflight sums file sizes and requires an extra max(16 MiB,
1%) reserve; capacity is checked again per file. Large installations require space
for the full installation plus world, not only changed files.

Each unique timestamp/UUID directory is marked incomplete until successful copy,
saved-file size/SHA-256 verification and a second complete source inventory all pass.
Cancellation and failure retain partial private evidence and block mutation.
Inventory and hashing progress name the current file; copy events report bytes
completed and total. `Files.copy` cancellation is between files; hashing checks it
per MiB. Shutdown is trusted-admin confirmation, not an atomic snapshot/process lock.
Any writer must remain stopped; observed changes refuse completion.

`InstallState.apply` itself requires this gate on **every** dedicated update,
including same-target updates, before pending mutation/installer/policy work.
The adapter supplies `serverBackup()`; `PackwizAdapter` forwards it. A missing gate
refuses even if `beforeMutation` is overridden. Fresh installs need no world backup.
The existing small affected-file backup is retained; its `coherent-backup.txt`
points privately to the completed full backup and inventory digest.

## Recovery

Every completed backup includes `RESTORE.txt`, `COMPLETE.mca` and
`PRIVATE-INVENTORY.tsv`. Root/path columns are URL-safe base64 UTF-8; directories,
empty folders, file sizes, modification times and SHA-256s are recorded. Keep these
private: encoding is **not** anonymization. Never export backups or inventories.

Stop all writers. Preserve later changes elsewhere. Verify the complete marker,
inventory digest and every saved file. Move current source roots aside privately,
then restore **all mapped roots together** from `files/root-N`, never merge an old
world with later files or a different installation. External single files also
have root mappings. Verify state/ledger, actual JVM/16 GB choices and admin settings
before manually starting. The caller must preserve any later private recovery
pointer before replacing a source tree.
An active handoff lease in a restored snapshot is historical: never replay its
request. Stop all tools and use explicit `ToolMaintenance.recoverHandoff` before
a new preview/acceptance; backend pending still requires independent verification.

No automatic rollback/restore, ACL/owner/host/service/JDK restoration or undo of
later world changes is provided. Basic file attributes are copied; permissions and
environment must be reviewed on the recovery host. A same-disk copy is not disaster
protection. No real-world copy/full-size restore is established by synthetic tests.
