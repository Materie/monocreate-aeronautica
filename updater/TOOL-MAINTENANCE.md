# Versioned updater maintenance API

Original local Materie/AI-assisted work, 2026-12-05; MIT within this updater.
No upstream implementation/resources. No network adapter, Prism hook or GUI here.

`ToolMaintenance` is the stable B mechanism; it shares `ReleaseTarget` and
`InstallState`, not another installer. No discovery/latest/stock self-update.
The launch entry/controller calls this API; the legacy CLI remains legacy.
Onboarding entry packages the stable entry and trusted `.mca/MAINTENANCE.txt`.

## Parent/controller

- Use `ToolMaintenance.observe(root)` for Play. It wraps backend observation and
  refuses Play/retry while a durable unresolved handoff exists. Do not call the
  backend Play gate alone or rely on remembered success.
- Route disabled checking, offline Play and postponement through `launch` with
  the corresponding `Mode`. Its lazy `Approval` is never evaluated. The controller
  must route before discovery; no code here can undo earlier caller requests.
- For accepted Install/Update only, supply `Approved` with `Prepared.accept` from
  the exact preview, trusted fixed-release source/capabilities, instance-selected
  Java executable, explicit stopped confirmation and a bounded positive timeout
  (at most 24 hours). Choose the operational timeout in the consumer; no infinite
  child wait. This consent is session-local, not a persistent checking preference.
- The current stable JVM is checked before acquisition. The actual selected child
  JVM checks compatibility again. An unsuitable/missing child Java fails safely.
- Exact target is re-resolved against accepted envelope identity before and after
  handoff. Only its pinned updater is acquired; streams are size-bounded (64 MiB
  maximum updater). Existing versioned names must verify, never be replaced.
  Failed partials are retained but never selected for execution.
- `.mca/maintenance/session.lock` serializes entries. A fresh UUID attempt contains
  exact binding/envelope/descriptor/request, child log and fresh completion.
  `.mca/maintenance/active.mca` blocks Play after parent loss, child failure, timeout
  or invalid completion. It is cleared automatically ONLY on validated success.
- Child command is an argument vector:
  `<instance-java> -jar <pinned-versioned-jar> maintenance-child <request-directory>`.
  No shell interpolation or target-selected executable/main class.
- Success needs exit 0, unchanged accepted target/tool/binding, completion binding,
  matching installed receipt hash/attempt/plan and a re-observed COMPLETE target
  with no pending. Exit 0, old complete state or completion interchange alone fail.
- `Outcome` carries stage/reason, exact tool filename/hash, attempt, log, backend
  state and guarded Play/retry. Errors name the bundled manual route. Preserve
  preferences: this API never reads/writes checking preferences, personal files,
  Prism/account settings or worlds.

## Trusted client/server child integration

The versioned updater's trusted entry handles `maintenance-child` by invoking
`ToolMaintenance.child(request, caps, source, prepare)`, then exiting the JVM
(nonzero on exception). Do not reuse the child VM. Source/configuration and
`Prepare` are supplied by trusted consumer code, NOT reflection/class names or
commands from the request. Source must retain target/schema origin/redirect/trust bounds.
There is deliberately no default successful platform/server-backup adapter.

The child rejects stale completion/replayed requests, validates the parent PID and
start instant, frozen target/binding and its actual code-source JAR hash/path.
`Prepare` re-observes baseline and reconstructs the exact preview/context/start
using trusted integration state. Compare the returned acceptance byte-for-byte
before apply. It must NOT prompt for a different target or silently change plan.
The binding map supplies original role/root/action/plan/baseline/attempt, not new
consent. An altered baseline/context/adapter fails before pack mutation.

A cooperative daemon checks parent life every 250 ms and halts child/descendants
on loss; pending/backup records govern any possible mutation. Timeout/interrupt
attempts bounded forced child/descendant termination. No claim of game-process
exclusion, cancellation rollback, OS sandbox, adversarial process protection or
atomic commit. The durable active record is needed even if death occurs before
backend pending exists. Child completion can exist after commit without parent
acknowledgement; do not turn that into an automatic Play grant.

## Recovery/manual exception

On any unresolved handoff, close all companion/updater/installer processes,
inspect retained attempt/log plus backend observation/backup, then explicitly call
`recoverHandoff(root, true)`. This removes only the active pointer under the
maintenance lock, not attempts/tools/installed identity or pending. The boolean is
explicit operator stopped-tools confirmation, NOT an inferred process detector.
An orphan child may not hold the parent lock; confirmation is essential.
Backend pending cleanup remains separate `InstallState.acknowledgeRecovery` after
verified restore/commit; there is no automatic rollback or automatic acceptance.

`MAINTENANCE.txt` is the complete bundled trusted manual exception. Unsupported
stable/schema/JVM/protocol/packwiz/operations stop before mutation with shared
compatibility diagnostics. Specific maintenance bundle identities, hook fields
and hosted origin remain release/onboarding tasks, not fabricated URLs here.
Retain old complete Play when postponed; an unresolved handoff must first be
explicitly reconciled. Runtime Prism/hosting acceptance belongs to later gates.
