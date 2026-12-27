# Companion controller API

Original local Materie/AI-assisted work, 2026-12-05; MIT within this updater.
No copied upstream implementation/resources. This is an integration reference,
not a claim of hosted discovery, GUI, Prism or platform acceptance.

## UI boundary (task 09)

Construct `CompanionController` with the canonical game root, trusted `Discovery`,
`Backend`, and an asynchronous executor. Call `start()` once when the companion
opens. Poll immutable `view()` on the UI's own refresh/event schedule; no view
callbacks run under controller locks. Public methods are synchronized. Do not
run worker jobs on the UI event thread or infer launch permission from Play's
visibility. `play()`/`notNow()` re-observe the guarded state; `CONTINUE` is the
single terminal continuation decision. The Prism adapter still must verify that
the correct platform can be used this launch (task 10). `close()` means CLOSED,
never continuation. Closed/continued sessions ignore further events.

`View` includes checking preference, buttons, phase, installed exact identity/
release ID, offered exact identity/release ID, required-key preview, message
and full maintenance outcome/log/recovery information. Installed version is the
recorded release ID, not an invented historical display label. A trusted channel
chooses the normal newer offer; the controller does not sort arbitrary versions
or expose a downgrade/browser/pinning route. Shared continuity rejects changed
bytes for a reused installed release identity.

Both version cards use release IDs (for example `v1.2.6`), not the envelope's
full pack display name. Accepting an update consumes its preview/consent while
retaining the accepted target in the available-version card throughout APPLYING.
That visible target does not enable another update or allow consent reuse.

Original error-label correction, Materie/AI-assisted, 2026-12-07; MIT:
only EMPTY is labelled "Not installed". UNKNOWN instead says "Installation could
not be verified"; other identity-less interrupted states say "Installation
incomplete". A blocked non-empty state's reason remains visible even when checking
is disabled or discovery fails. An unreadable receipt is not a fresh-install offer.

- Missing preference defaults ON. `.mca/companion/preferences.mca` is independent
  of installed/pending/handoff records. Strict ASCII wire:
  `MCA-COMPANION-1\nchecking=true\n` (or false). It contains no target or consent.
  Explicit toggles atomically replace only that file. Unknown/malformed records
  are preserved, checking is OFF for the session, with a visible diagnostic.
  Failed persistence still changes this session's preference and explicitly warns.
- Disabled startup and ordinary Play invoke no discovery, preview, policy or tool
  path. Enabled startup checks immediately; complete installation retains Play.
  `checking(false)` invalidates pending generations, offer and consent preview;
  `checking(true)` starts a new check immediately and persists for later launches.
- `check()` retries only when enabled. Fresh `preview()` without an offer is an
  explicit Install-target request even with automatic checks off; it does NOT
  enable checking or grant consent. Fresh never has Play. GitHub/offline failure
  is a status warning, not a complete-pack Play blocker.
- Discovery uses CHECKING, then VERIFYING as soon as the channel returns a release.
  During VERIFYING, `offeredVersion` is the discovered release ID for early feedback,
  but `offered` remains null: compatibility and all release assets are still being
  verified. No Update/consent is available yet; eligible Play remains available.
  Disable/Play/close invalidate this informational candidate just like other reads.
  Verification failure clears it and shows the failure instead of an install offer.
- New verified offer shows installed/offered versions and Update now/Not now. Update now
  calls `preview()` for a read-only exact-target plan. Display all preview
  required-key deltas, operation IDs, affected files, target/plan, pinned tool
  and required Minecraft/NeoForge/Java versions;
  explain that payload/platform changes belong to this target. No policy on Play.
- `consent(preview.token(), true)` is a separate confirmation of that exact preview
  and stopped game/updater processes. A checkbox, Update-now preview action, old
  token or generic Yes is not consent. Consent is session-local and one-use.
  A failure clears the plan; retry needs discovery/preview/consent again.
  `dismissPreview()` cancels review and invalidates its token without changing
  checking or rediscovering. Disable or Play also dismisses without applying it.
- Not now continues unchanged and leaves no release pin; next enabled launch
  asks again. Play during reads invalidates results; no late reopening/mutation.
  Close invalidates reads and queued operations. A *running accepted* backend may
  finish within its bounded timeout, retaining its state/logs; close never starts
  the game, rolls back or pretends to cancel already authorized mutation.
  Controls other than Close are disabled during APPLYING.

Generation checks occur before discovery, before resolve/preview and after read
completion. In-flight reads may finish after disable/Play/close; their results
are disregarded, not magically unsent HTTP requests. The eventual transport must
itself enforce timeouts, origin/redirect bounds and approved endpoints.

## Production integration

### Unreleased local-file launch warning

Ordinary `play()` and `notNow()` remain strict. `View.localChanges()` offers a
separate warning only when a completed client receipt and all non-payload checks
are valid, no update/recovery/handoff is pending, and owned payload files differ
or are missing. `launchAnyway(digest)` re-observes and requires the exact warning's
file digest before continuing; it does not prepare/apply an update or rewrite
receipts. Closing/cancelling does not consent. The entry receives `launchConsent()`
only after that explicit action and separately enforces the platform and
two-hook one-launch approval. A locally modified installation remains ineligible
for automatic update admission until original owned files are restored.

`Backend` wires `ReleaseTarget.resolve`, the trusted read-only `Preparation`,
`Prepared.accept`, `ToolMaintenance.launch/observe` and validated completion.
It resolves the moving offer once. Parent maintenance revalidates only accepted
release/envelope bytes; no rediscovery/latest substitution. A successful outcome
and re-observed COMPLETE exact target are both required for auto-continuation.
Failure retains guarded old Play only where genuinely eligible.

The stable/GUI entry supplies fixed trusted source/capabilities, instance Java,
bounded timeout and Preparation (shared policy/context/start/PackwizAdapter plus
the actual platform adapter). The versioned executable dispatches
`maintenance-child <request>` to the **same** configured `Backend.child`, then
exits nonzero on exception. This reuses task 07's code-source/hash/binding and
task 06's application verification; no target-selected plugins or default-success
platform adapter. Packaging/actual executable dispatch belongs to tasks 10/11,
not the legacy PracticalUpdate manifest. No hosted source/endpoint is invented.

Only read-only verification/staging is allowed before consent; installed files/
tools/loader/configs and policy are not changed. The core may stream pinned
assets during verification; disabled/ordinary Play has no such calls. No recovery
marker is cleared by the controller. Use the explicit maintenance/backend manual
recovery procedures. Server consumers use task 14, not this client-only controller.
