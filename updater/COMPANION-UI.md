# Companion window integration

Original Materie/AI-assisted Java, documentation and vector artwork, 2026-12-05.
MIT within this updater; see LICENSE. No upstream UI/code/artwork copied, no
bundled fonts, libraries or external assets. Swing/AWT and logical Dialog fonts
come from the selected Java installation, not this source archive.

## Boundary and threading

Companion ui supplies a separate Swing window, not Prism's native updater. Construct
the trusted `CompanionController` off the event-dispatch thread (EDT), with a
real asynchronous backend executor. On EDT create `new CompanionWindow(controller,
completion)` and call `open()`. The window starts the controller once, and polls
its immutable View via a private daemon bridge, never on EDT. Button commands
also run on the bridge. The checking selection and exact consent token are captured
on EDT before dispatch. No second installation state machine, resolver or transport.

Completion is called once on EDT: false on close, true only after the controller
reports CONTINUE. **This is not platform/Prism launch permission.** The trusted
entry must perform client platform adapter's platform continuation gate and onboarding entry's actual
hook/exit dispatch. Do not block EDT in the completion consumer. Caller owns the
backend worker; do not interrupt a running accepted bounded operation just because
the window closes. Close cancels launch and invalidates queued controller work;
already running accepted work may finish, retaining state/logs.

## Interaction

- Fresh installations have Install, never Play. Complete installations keep Play
  during checking/preview. Offers include installed release ID and offered display
  version; exact identities are in the review and Details.
- Update now/Install request a read-only preview, not consent. The inline scrollable
  review shows every required-key delta, before/after, ownership, affected file,
  operation, target identity, plan digest, pinned tool and required platform/Java.
  Confirm stopped game/other updater processes, then explicitly Install/Update &
  continue. The confirmation starts unchecked for every new token. No default
  Enter button accepts changes. Back/Escape dismiss review; no acceptance retained.
- Checking is persistent controller state, independent of consent. Off invalidates
  choices; on checks immediately. Not now continues unchanged, without a release pin.
  Play invokes the controller's guarded local re-observation.
- Progress is honest indeterminate stage activity: checking, preview, installation/
  verification. The backend does not expose byte-level progress through this API;
  no invented percentages or transaction/rollback claim.
- Unreleased: **Launch anyway…** is separate from Play and Update. For eligible
  local payload changes/removals it opens a warning with Cancel as the default.
  Explicit confirmation permits only this launch; no repair, download, setting
  enforcement or update consent. Pending recovery and damaged receipts do not
  get this button.
- Details & recovery is read-only, includes initial observation even without a last
  outcome, full warning, log/attempt/backup and manual actions. The bundled guide
  works offline. Copy details uses the local clipboard only on explicit click;
  warn that paths may be private. No upload, URL opener, pending deletion, automatic
  restore, unsupported retry or developer flags. After correction, Check again
  requires a new preview/consent. State acknowledgement remains the reviewed
  maintenance path, not a generic "repair" button bypass.
- During installation all mutation/launch/checking controls are disabled, except
  close (and read-only details). Terminal acknowledgement precedes disposal.

High-contrast navy/teal/gold panels and an original compass/flight-path motif are
drawn locally. Text uses logical JDK fonts. Native window decorations remain for
ordinary OS movement/close, visibly titled "Launch companion". Keyboard traversal,
button focus outlines, checking/Play mnemonics, selectable wrapping review text
and outer scrolling support ordinary Windows desktop use. Consent controls stay
outside the scroll viewport so they remain visible even in the minimum-size
window. Main window starts at 860×900 logical pixels and clamps to the available desktop. No non-Windows,
screen-reader or arbitrary DPI support is claimed without testing.

## Build and validation boundary

The exported `build.py` compiles the production Java and bundles LICENSE and
offline `MAINTENANCE.txt`. The JAR main is `PrismOnboarding`, not the retained
legacy CLI. Earlier private Swing fixture/visual tests are bounded evidence;
their fixtures and screenshots are not release inputs or gameplay acceptance.
