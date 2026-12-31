# Manual release acceptance

Use [routine local checks](CHECKS.md) first, then choose manual checks for the
behavior actually changed. The scenario catalog below is **not a requirement to
retest all of Minecraft before every release**. Automated fixtures are not
gameplay proof, and unperformed checks must not be described as passed.
Do not weaken assertions or change expected behavior to obtain a pass without
explicit owner approval and justification.

## Proportionate scope

### v1.3.0 — selected single-player and multiplayer hat checks passed; publication held

**Red & White Hat addition — 2026-12-31:** added after the selected smoke checks
below. Those earlier results do not cover the hat or its updated updater/runtime.
**First hat import: FAIL.** The tester's startup log reports a missing
`kubejs:red_white_hat` lookup in `StartupEvents.init`: that hook precedes item
registration in pinned KubeJS. The renderer now registers in `postInit`.
The lifecycle fixture reproduces the original failure in Node and pinned Rhino.
Do not use the first hat test ZIP for further acceptance.

**Corrected hat import: single-player PASS, reported by the tester.** The final
approved export uses matching third-person hand transforms: translation
`[0, 3, -0.5]`, scale `[0.5, 0.5, 0.5]`. The tester explicitly confirmed head
scale `[1.1, 1.1, 1.1]`, with translation `[0, 10, 0]`; that scale is retained.
The final supplied ground display uses translation `[0, 1.75, 0]` and scale
`[0.5, 0.5, 0.5]`. Geometry, textures and other display contexts are unchanged.
The reports do not identify individual checklist steps, so they are not evidence
that every crafting, slot, effect, removal or display scenario was exercised.
Natural seasonal heatstroke and reconnect/restart gameplay are not claimed
passed. Earlier release qualifications predate the final model;
rebuild and requalify the updated candidate before publication.

**Disposable hat server: installation/startup PASS.** The tester explicitly
accepted the EULA and authorized a new localhost-only server with a 12 GiB
maximum heap. The matching client has 270 verified payloads; the fresh dedicated
server has 216, with the exact candidate receipt, ledger and NeoForge platform
verified. The server reached `Done`, its listener was verified as
`127.0.0.1:25566` only, and both KubeJS logs contain zero errors. Other mod/resource
startup errors remain in `latest.log`; this is not a clean-log or universal
compatibility claim. Online authentication stays enabled, RCON/query are off,
and existing instances/worlds are untouched.

**Multiplayer result: PASS, reported by the tester.** The tester confirmed the
disposable server works, then supplied only the final ground-size/height
adjustment above. This is a bounded multiplayer pass, not a claim that every
checklist step was performed. The final ground appearance was not independently
retested; its geometry, recipe, worn/held transforms and protection logic are
unchanged from the successful trial.

The requested sequence is single-player testing first, then a separate disposable
multiplayer server after the single-player result. No publication or existing
installation/world change is authorized by candidate preparation.

Changed-area scope: both new gameplay scripts (ore processing and anvil
repair/rename deposit/refund), generator rate, ClientSort, bearing components,
AE2 Utility's JEI/AE2 interactions, and DH 3.5.0 rendering/LOD delivery.
Check startup errors, item/components/XP preservation, normal and shift-click
operations, save/reopen, and matching client/server behavior as applicable.
**Single-player result — 2026-12-30:** the corrected candidate's anvil behavior
and the checklist checks selected by the tester work, as reported after testing.
This is a bounded single-player pass, not a claim that every listed scenario or
mod interaction was exercised. Dedicated results and limits are recorded below.
New startup scripts require a full restart. Automated regressions and candidate
artifact qualification are separate gates.

**Initial anvil trial: FAIL — 2026-12-30.** Inserting a wooden hoe triggered
a client `Container click` crash in the repair script's server-side check.
KubeJS exposes `player.level` as an object, so invoking `player.level()` threw
a repeated TypeError. The log reports an 8 GiB maximum heap and no
OutOfMemoryError; extra RAM is not a fix. Refund-side identification now uses
native `ServerPlayer` identity. Node and pinned-Rhino fixtures model the mapped
property and cover the reported hoe operation. The corrected-client retest
**PASSED**, as reported by the tester. Do not use the initial test ZIP for
further acceptance.

**Disposable server trial:** setup and local startup are authorized after that
single-player result. The tester selected a 12 GiB maximum heap and explicitly
accepted the Minecraft EULA. Use the same corrected candidate, a new world,
loopback-only networking and online authentication; no live server or world is
in scope. Dedicated installation and startup **PASSED**: the exact corrected
candidate's 212 payloads and native NeoForge platform verified, the server reached
`Done`, and its loopback-only listener was checked. KubeJS startup and server
scripts each reported zero errors/warnings. Other mod/resource compatibility
errors remain in the startup log; startup success is not a clean-log or universal
compatibility claim. Initial client join **FAILED**: NeoForge rejected the server's
`create:andesite_encased_large_cogwheel` item key, absent from the client's item
registry. Shared mod JARs and relevant common configs/startup scripts match.
After a full client restart, direct multiplayer
join **PASSED** and the tester confirmed the tuff-iron crushing route in JEI.
That viewer check does not claim an actual crushing-machine run. The first
client's frozen startup snapshot already lacked the cogwheel item, and its
retained registration callbacks had not completed. Three subsequent isolated
startups (two traced, one fresh without tracing) had matching client/server
item and block key sets. The original trigger was not reproduced or proven;
the successful restart is a workaround, not a claimed permanent fix. No
speculative dependency or gameplay changes were made for this mismatch.
Dedicated anvil gameplay and save/stop/restart/rejoin are not claimed passed.

The tester considers the performed single-player checks, successful dedicated
join and JEI tuff-iron crushing check sufficient for this release's gameplay
scope. Remaining listed scenarios were not performed and are not additional
blanket release gates. Keep the known startup issue disclosed in the
[player guidance](../docs/players/pack-fixes.md#joining-a-server).
Publication is explicitly held until the coordinated live-server update;
final source review, committed-source assembly and artifact verification remain
required. No tag, push, upload or live-server operation is authorized yet.

### v1.2.9 client startup hotfix — 2026-12-27

The owner requested publication after testing the local workaround on their
Windows Prism client: main menu reached, unchanged server joined, and JEI's
configuration button worked. The original failure was MezzConfig GUI 0.5.5
dereferencing a null mod event bus during native-config discovery; the later
Iris/Sodium config-registration crash was secondary.

The hotfix disables that discovery in default and personal client GUI settings,
preserving unrelated values. Saved personal preferences take precedence over
defaults, so both locations must be covered. The matching updater adds only the
bounded boolean-merge format; exact automatic preservation/creation, idempotence,
invalid-input refusal and dedicated-role exclusion are regression-tested.
No dependency versions, role graphs, recipes or server files change from 1.2.8.
The published 1.2.8 descriptor is admitted without retiring earlier starts.

The local game test is not a completed published-updater delivery test, nor
exhaustive gameplay coverage. Routine checks and offline repeat/export
qualification remain required. Map/waypoint and DH-notification runtime checks
are not claimed passed by this workaround test.

### v1.2.8 publication decision — 2026-12-27

The owner explicitly approved publishing v1.2.8 to stable on GitHub with the
client map/GUI additions, client DH updater policy and already-reviewed
**Launch anyway** updater revision. Pre-release in-game checks for these changes
are **DEFERRED** in favor of the owner's post-publication live test and follow-up
fixes if needed. Automated regressions and release artifact qualification remain
required; this decision does not claim runtime success or authorize this agent
to operate live instances/worlds. Dedicated mod payloads remain unchanged.
DH 3.5.0 and AE2 Utility are excluded; the owner will track them separately.

For repository/build and updater-entry changes, the useful core is:

1. Run the portable automated regression command and independently verify the
   final source/build/export. Retain dependency, source, notice and payload pins.
2. If setup/entry delivery changed, do one fresh installation and normal launch/
   singleplayer smoke check using disposable data.
3. If updating changed, exercise a representative supported update and check
   personal settings plus opening the existing disposable test world.
4. If dedicated delivery changed, install/start a local disposable server, join,
   save/stop/restart and reconnect. Operator EULA/Java/memory choices stay explicit.

Choose extra checks when the corresponding code, gameplay content, platform or
support promise changes, or when a reproducible problem warrants them. In
particular, these are **not routine requirements for unchanged features**:

- Replaying every historical release/entry tool or testing unsupported operating
  systems after documentation/build-only changes.
- Exhaustively testing unchanged mods, rendering, recipes and world generation.
- Repeatedly checking exact placed-block persistence when no world-saving or
  migration code changed. A normal existing-world reopen is enough for the
  representative update smoke test; this is not a world-storage test suite.
- Repeating extra whole-pack/network previews when payloads/locators are unchanged
  and the affected installed roles have already been verified.
- Multi-client load/public-hosting tests for a one-client local server setup
  check that changes no multiplayer implementation.

Failure injection and backup/restore rehearsals can be useful, but are not
automatic prerequisites for unrelated cleanup. Keep the normal coherent-backup
requirement for actual server updates. A backup procedure's existence is not
proof of restore success, and a restart is not a restore trial.
All persistent update/recovery/consent safeguards and automated tests remain.
Live operations, publication and changes to test expectations still need their
separate approvals.

## Owner decisions — cleanup and upcoming updater release

**Approved 2026-12-27:** the sole developer/operator accepted the performed basic
smoke checks and explicitly deferred the remaining extended checks for this
cleanup and the upcoming release. The owner also requested that irrelevant
manual repetition not be treated as a testing requirement in the first place.
Each unperformed catalog area is recorded separately below. “Not required to
repeat” explains scope; **DEFERRED** records that no new manual result is claimed.
These decisions do not waive review for later changes to the affected behavior.

| Area | Decision and reason | Limitation / revisit when |
| --- | --- | --- |
| Other predecessor releases and historical entry/assembler/generator routes | **DEFERRED; not required to replay unchanged paths.** One real Windows v1.2 → v1.2.7 route passed and exact admission fixtures remain. | Other real routes remain unverified; test if changing/retiring them or investigating a relevant failure. Support declarations remain intact. |
| Remaining launcher choices: offline Play, Not now, dismissed previews, disabled checking and stable/testing separation | **DEFERRED.** Normal launch/update/local-edit flows passed; existing backend/controller fixtures remain mandatory. | Not every actual UI/process combination was run. Revisit affected flows when their code/protocol changes. |
| Controlled OS/process interruption and actual recovery/maintenance-failure trials | **DEFERRED.** Owner accepts the bounded smoke scope; automatic negative/recovery tests remain. | No real crash-recovery certification. Revisit when transaction/recovery behavior changes or a related issue is reproduced. |
| Detailed JEI/coconut/processing gameplay checks | **DEFERRED; not required for unchanged content.** Their scripts and tests remain unchanged by this cleanup. | Visible/in-game behavior not exhaustively rechecked; test when those customizations change. |
| Remaining CEI/metrics/fresh shader/glow/tuning defaults and effective dedicated-world rules | **DEFERRED for untested portions.** Actual client options/settings preservation passed; policy/default code was not otherwise changed. | Untested defaults/rules are not claimed runtime-verified. Revisit when policy/ownership/defaults change. |
| Rendering/Distant Horizons, pressure plates, VeinMiner, AE2/new-terrain and broad mod compatibility | **DEFERRED; not required to retest unchanged mods.** Installed dependency bytes remain pinned originals. | World entry is not exhaustive compatibility proof. Revisit changed content or reproducible symptoms; no Azimuth fork is approved. |
| Repeated placed-block/terrain persistence and multi-client/public-hosting trials | **DEFERRED for additional scenarios; not a routine gate for unchanged saving/network code.** The performed one-world/local-client checks already passed. | No stress, universal persistence, migration or public-hosting guarantee. Revisit actual storage/network changes. |
| Real backup cancellation, insufficient-space and failed/incomplete-copy refusal | **DEFERRED.** Owner accepts relying on the retained procedure/automated safety coverage rather than extra failure-injection rehearsals now. | Real failure modes remain unperformed; revisit backup changes or relevant incidents. |
| Coherent backup plus actual dedicated-server update | **DEFERRED.** Only the owner's server is operated; fresh server smoke passed and no dedicated update behavior changed. | No dedicated update/backup pass is claimed. Keep the normal required backup/consent gate on real updates. |
| Restore into a separate directory, start/join and saved-state inspection | **DEFERRED.** Not required to finish unrelated repository/updater-entry cleanup. | Restore has not been proven. Revisit changed recovery procedures or owner-requested recovery validation. |
| Optional stock-packwiz slices and full published-source-map preview | **DEFERRED; not a routine extra gate for unchanged payloads.** Actual client and server installs independently matched their published manifests. | These named probes were not rerun; revisit locators/provider/installer/graph changes or download failures. |
| Other operating systems | **DEFERRED; outside the current verified Windows scope.** | Do not claim other-OS certification; test when adding such support. |
| Hosted CI | **NOT PART OF THE SELECTED WORKFLOW.** Owner chose checked-in portable local checks only; the unpushed/unexecuted GitHub Actions workflow is removed. | No hosted result is claimed. Adding remote automation requires separate owner review; no local tests were removed. |

No deferred item is silently a prerequisite “before the next release”; revisit
it on the conditions above or a separate owner decision. Still build/verify the
actual new release identity and get explicit publication approval. Current
local comparison artifacts must not replace the already published v1.2.7.

## Optional scenario catalog

Select relevant scenarios using the scope above. Unchecked boxes below denote
unperformed/uncompleted full scenarios, not additional blanket blockers; see
the explicit decisions and bounded actual results.

## Safety and recording

- [ ] Obtain owner authorization for the specific disposable trial. Record candidate
  tag/commit and artifact SHA-256, predecessor identities, OS, Java, Prism/loader,
  client/server versions, operator and date. Verify artifacts before use.
- [ ] Use only new external disposable Prism instances, server directories, admin
  tools and backup destinations. No live installation, live world, credentials or
  public server. Continuing-world trials require separately authorized copies;
  retain untouched originals. Never upload worlds, personal paths or raw logs.
- [ ] Record each row as **PASS**, **FAIL**, **PENDING** (not run/blocked, with reason),
  or **DEFERRED** (explicit owner decision, reason and follow-up). Link sanitized
  evidence; do not turn unchecked boxes into inferred passes. Record each OS and
  supported route separately; a result on one does not certify the others.

## Client and server

- [ ] Import the exact client archive into disposable Prism; select Java 21 and
  confirm loader, hooks, fresh defaults and companion UI. Start to the menu and
  enter a disposable singleplayer world; exercise save, exit and restart.
- [ ] Install/start a disposable dedicated server using the documented route.
  Operator handles EULA/Java/memory explicitly; updater must not accept the EULA
  or start/restart it. Join with the matching client, exercise play together,
  disconnect/rejoin, save, stop and restart. Record client/server errors.
- [ ] Exercise each declared predecessor in both roles, including required entry
  refresh and retained older assembler/generator routes where applicable.
  Verify existing settings and authorized copied-world continuity; unsupported,
  mixed or damaged installs must refuse, not be “fixed” by deleting receipts.
- [ ] Check verified offline Play, Not now, dismissed preview and disabled checking:
  no implicit update or preparation; test actual UI and process behavior.
  Confirm stable/testing separation without redirecting a real user's channel.
- [ ] Exercise actual launcher/loader deployment and parent/child maintenance,
  including controlled OS/process interruption on disposable copies. Verify
  preimages, stopped-tool confirmation, retained journals/backups and explicit
  recovery; never blind retry, auto-restore, or clear pending state to force Play.

## Gameplay-sensitive behavior

- [ ] Verify visible JEI hides/labels, category boundaries and reload behavior;
   verify coconut-milk recipes and affected processing recipes in-game and on
   the dedicated server. Use [pack fixes](../docs/players/pack-fixes.md) and
  [pack sources](../pack/README.md) for intended behavior, not fixture success alone.
- [ ] Check enforced CEI/metrics values, fresh-only shader/glow/tuning defaults,
  and preservation of personal options, shader/resource-pack choices, solo seed
  and operator settings across updates. Confirm effective dedicated-world setting.
- [ ] Exercise rendering/Distant Horizons, pressure plates, VeinMiner enchantment
  gates and ordinary AE2 generation in **new disposable terrain**. Confirm existing
  copied terrain is not regenerated. Record actual observations; do not claim
  exhaustive mod compatibility from this sample.

## Stopped-server backup and restore

- [ ] Stop the disposable server and all writers. Review exact server/world/source/
  destination paths and capacity; provide explicit session-local consent.
  Check cancellation, insufficient space and failed/incomplete-copy refusal
  without mutation. Never simulate these failures on live data.
- [ ] Make a coherent backup covering the configured world plus required server
  state, verify completeness and hashes, then perform the authorized update.
  Preserve backup evidence; no automatic restart.
- [ ] Restore into a **different new disposable directory**, verify against backup
  bytes and start that restored server. Join, inspect known saved state and stop
  cleanly. Backup creation alone is not restore or continuing-world evidence.

## Additional non-runtime acceptance

- [ ] Run optional online stock-packwiz slices (`--network-probes`) and the complete
  published `ReleaseProbe` with the exact 438-row source map and Prism context
  described in [CHECKS.md](CHECKS.md#optional-full-published-pack-preview).
  Neither runs Minecraft or substitutes for the manual trials above.
- [ ] Record historical entry-refresh/assembler/generator execution and other-OS
  checks explicitly if still unperformed. Do not retire a supported route because
  a fixture does not cover it.

## Current acceptance status

**Selected basic smoke scope complete — 2026-12-27.** Fresh local setup and
singleplayer entry passed; the Windows client v1.2 → published v1.2.7 update,
settings/world preservation and reopen passed; dedicated install/start/join,
save/clean stop, same-world restart/rejoin and visible placed-block continuity
passed. The disposable server is now stopped with exit 0 and no game listener.
These are the bounded trials detailed below, not a pass for every checkbox.
Remaining extended checks are individually owner-deferred above; hosted CI was
removed in favor of the portable local suite. The manual scope decision is
resolved. Final post-retirement local automated validation passed: 78 Python tests,
Java/Node/Rhino probes, independent assembly verification and repeat/export-rebuild
qualification of all 21 assets. Task 12 is complete within this approved scope;
this does not turn deferred scenarios into passed tests.

**Latest result, 2026-12-27: PASS for fresh local-test setup installation,
launch and singleplayer world entry.** Owner reports “Works.” Read-only
inspection confirms both bundled bootstrap and companion remain the qualified
`9831f9…` runtime, matching scoped source `aec32f…`, no active bootstrap-generation
override, both normal PowerShell hooks enabled, all 257 installed published pack
payloads exact, and no pending install/active handoff. The log corroborates
integrated-server startup, player entry and server stop without the earlier
duplicate-registration crash. No Azimuth edit or variant was needed.

The checking preference is now **true**, unlike the prepared local-test ZIP.
This does not undo the verified local-runtime result for this launch, but a
subsequent online Pre-Load can replace it with the older published companion.
Keep checking off for continued local-runtime trials and recheck selected hashes.
Only one game log/world-session is present for this fresh-install trial;
save/reopen/repeated-launch behavior is not independently established by that
log. Actual update and dedicated-server evidence comes from the separate trials
below; this single trial alone is not complete manual acceptance.

**Latest follow-up, 2026-12-27: PASS for restored original pack payloads with
the new local updater and both direct hooks.** The owner confirms that the
installed pack is displayed as v1.2.7, ordinary launch is allowed, and the test
world loads. The pack version label does not identify the companion build.
This uses the previously verified 257 published payloads, including untouched
Azimuth, and the locally installed qualified new companion/source. No Azimuth
variant is justified or approved on this evidence. The initial local-setup crash
is not reproduced by this retest; its cause remains unexplained, not proven fixed.
This does not establish fresh source-built bootstrap acceptance, repeated-launch
reliability, actual updates or dedicated-server operation.

### Fresh source-built setup trial prepared — 2026-12-27

Built the current candidate snapshot
`cceb7cb08ca5afe21d092e59200da812bd42e60c8c2a083616254ce629f3b20e`
with the documented offline assembler; independent stage verification passed,
retaining 257 client / 207 server payload identities. The canonical
`Prism-Setup.zip` remains
`05413916c000a06a5ab60fa52c0dc9ed421c6f603ad15b88c5a0b101ce8ad807`,
with the same qualified new bootstrap/companion and corresponding source.

Prepared a **separate local-only derivative**, `Prism-Fresh-Local-Test.zip`,
SHA-256 `5c0b4a8a484bc71ce04e943c48bc87c2710c0304a33ba702bad7490617279b21`.
It adds only `.minecraft/.mca/companion/preferences.mca` with checking off,
updates the local-test instructions and rebinds the setup provenance file list.
All other member bytes, including both hooks, bootstrap, companion, source and
launcher defaults, are identical to the independently verified canonical setup.
No dependency, receipt/recovery guard or production checking default was changed.
This derivative is **not a release asset and must not be published**.

Checking is off so the normal published channel cannot replace the local new
companion before the trial. Explicit Install still resolves the original published
v1.2.7 target and uses its accepted maintenance tool through normal consent.
The trial therefore tests a fresh source-built bootstrap/companion entry with
the unchanged published pack, not unpublished-target installation/update,
automatic bootstrap refresh, other platforms or complete release acceptance.
No existing instance was changed in preparation.

Owner trial now **PASS for installation/launch/world entry**, with actual local
tool/source selection verified as recorded above. Save/reopen/repeated-launch
coverage is not separately established. Checking was enabled during the trial;
the new bundled runtime/source remained selected on the observed launch, but
subsequent launch attribution requires checking that selection again.
External evidence basename: `mca-fresh-setup-20261227/`, containing the source
snapshot, verified stage, local derivative, derivation script and `LOCAL-TEST.json`.

### Continuing-update trial — v1.2 to v1.2.7

The owner supplied an existing v1.2 client as a possible starting installation.
Read-only inspection with the new qualified runtime confirms COMPLETE, eligible
ordinary Play, and exact installed predecessor descriptor
`6d89c5b5ada4a49c9121ec8c845c873080ec1c14ceff44049cf4f5c7d98e21f0`.
Its envelope is
`42a3b81dc878e7f9aee42ec7d754da56d3849e2e3c044f93ae6106572b37ed1c`.
The published v1.2.7 target explicitly admits this predecessor. No pending
installation, legacy pending marker or active handoff was found.

After explicit confirmation that Prism was closed, preparation of a separate
disposable copy was authorized. Original worlds, screenshots, logs and external
instance cache are excluded; no original installation/world is updated or
launched. The copy will retain original pack/launcher/settings bytes, with only
its display name, matching new local companion/source and checking preference
changed for the trial. Existing direct hooks remain, not a bootstrap migration.
Checking starts off so a new synthetic test world can be created at v1.2 before
the owner explicitly checks/previews/accepts the normal published v1.2.7 update.
The new local companion drives the UI; accepted maintenance uses the exact
published target's tool, not an invented unpublished release.

Preparation verification **PASS**: copied and hash-checked 3,005 selected files
(476,740,630 bytes); selected original files remain unchanged. In the copy, only
the companion, matching scoped source and instance display name differ from
the copied source. Checking was already off and remains off. Java/memory/JVM/
hook choices and completion receipt are byte-preserved. The new runtime observes
the relocated copy as COMPLETE, Play eligible, with the same exact v1.2 identity;
no receipt was rewritten to force admission. No original world was copied.

Old-world creation **PASS**: the owner reports completion, and the log corroborates
v1.2 world entry, server stop and full game exit. With Prism/Java stopped, the
new runtime still observes COMPLETE/Play eligible at the original v1.2 identity.
Captured and hash-verified an external baseline/backup of the one newly created
disposable world (**72 files, 26,058,990 bytes**), **633 configuration files**,
options, launcher settings/metadata, installed receipt and ledger. Existing
original worlds are not involved. Baseline is `PRE-UPDATE.json` plus `pre-update/`
under the same external evidence directory.

Actual update and menu launch **PASS — 2026-12-27**. The owner accepted the normal
v1.2.7 update and reports reaching the main menu. The log records game exit with
no integrated-world startup in this post-update session. With all writers stopped,
the new runtime observes COMPLETE/Play eligible at exact published v1.2.7
descriptor `4771dc822f41a30b15e96d8013b4c45180c7ba0a1c7770fe36aa25c0669dada5`
and envelope `11873cc441f149ecc67961c15a5fc06aa93dd69d068d27593619e9991c096973`.
All 257 published client payloads match; no pending install or active handoff.
The local companion/source remain the qualified `9831f9…` / `aec32f…` pair.

Stopped post-update comparison **PASS**: all 72 world files remain byte-identical,
with none added/missing; `options.txt` is byte-identical. Instance setting changes
are only launcher play-time counters. Three of the 633 existing config files
changed bytes (`fabric/indigo-renderer.properties`, `iris.properties`,
`zfastnoise.mixin.properties`), but all their non-comment property keys/values
remain identical. Java/memory/JVM/hook choices and shader/resource-pack selections
are preserved. Evidence is retained as `POST-UPDATE.json`.

The original installation remains at v1.2, with all selected source files still
matching the initial copy baseline except launcher `mmc-pack.json`. Its component
versions are unchanged; versus the pre-update test metadata, only LWJGL's cached
`cachedVolatile` field differs. No source update or manual metadata restoration
was performed. Do not claim byte-unchanged launcher caches across normal Prism use.

Updated-world reopen and visible placed-block/settings continuity **PASS —
2026-12-27**: in response to the requested same-world/block/settings check, the
owner reports “Works.” Read-only log inspection corroborates integrated-server
startup, player entry, server stop and full game exit after the completed update,
without the earlier duplicate-registration/FATAL crash.
This completes the **Windows client v1.2 → published v1.2.7** continuing-update
smoke trial with the new local companion/direct hooks, original pack payloads,
synthetic test world and the target's published maintenance tool. It does not
certify every predecessor, other OS, interrupted updates, bootstrap migration,
an unpublished target or dedicated-server/restore behavior. No remaining row
is implicitly passed or deferred. Dedicated-server acceptance remains pending,
including explicit EULA consent before starting a disposable local server.
Baseline evidence and retained
original entry pair stay external under `mca-update-trial-20261227/`.
No publication, source dependency change, receipt fabrication or marker deletion
is authorized or needed.

### Disposable local dedicated-server trial — 2026-12-27

The owner explicitly authorized acceptance of Minecraft's EULA for a new
disposable local test server, not for any existing/live/public server.
Prepared new disjoint admin-tool, empty server and private workspace directories
under external evidence basename `mca-server-trial-20261227/`.
The qualified local `Server-Setup.zip`
(`05514c782e5a76e068b4d2aa9e33d3231ca3f0d318f98c767361c00968bb0305`)
and its new updater/source pairing were verified before extraction.

Installation uses the documented interactive `ServerEntry` with exact published
v1.2.7/envelope pin, not an unpublished target or fabricated installed state.
The operator selected Java 21 with `-Xms1G -Xmx4G -XX:+UseG1GC` and a fresh
`run.bat`; confirmation tokens are sent only after checking the exact dedicated
target/empty-root preview. Updater installation must not accept EULA or start
the game. After verified completion, the operator will separately set the
authorized EULA and restrict the Minecraft listener to `127.0.0.1:25585` before
manual startup. No live world, backup restoration, firewall change or public
server is involved.

Installation **PASS**: the normal entry verified exact published v1.2.7 dedicated
identity through the accepted parent/child path. All **207 dedicated payloads**
match, with no pending/handoff. The updater left EULA absent and did not start or
create a world. Operator separately applied the owner's EULA consent and
loopback-only Minecraft listener settings, retaining installer-enforced required
properties; RCON/query remain disabled. The selected JVM is 1–4 GiB G1 on the
same pinned Java 21.

Manual startup is underway through the installed Java/JVM/NeoForge argument
files with `nogui`. Private authenticated Windows-pipe console control is outside
the server and has no HTTP/admin network endpoint; it can list, save or stop only
this child process.

Actual dedicated startup **PASS**: server reached `Done` on Minecraft 1.21.1 /
NeoForge 21.1.266 with original published payloads. OS inspection confirms the
Minecraft TCP listener at `127.0.0.1:25585`; Sable's same-port UDP socket is also
loopback-bound. A separate ephemeral wildcard UDP socket was observed and is
not classified here as a public game listener or proof of all mod networking
behavior. RCON/query remain disabled. No firewall or hosting settings changed.
Matching-client initial join/play/disconnect **PASS**: owner reports success
after the requested recognizable-block placement, corroborated by server join
and disconnect entries. On explicit owner request, operator sent `save-all flush`
and `stop`; the log confirms successful save and shutdown, and the Java process
exited **0**. The installation still observes COMPLETE at exact published v1.2.7.
Retained the same world/`level.dat` and recorded hashes for **100 stopped world
files** in external `BEFORE-RESTART.json`; no reset, restore or world replacement.

Manual restart of that same server/world **PASS**: the new Java process reached
`Done`, loaded the same configured `world`, and OS inspection again confirms
Minecraft TCP only at `127.0.0.1:25585`. Client reconnect/placed-block continuity
**PASS**: the owner reports success after the requested reconnect/check, and the
log corroborates the second join/disconnect. Operator then saved/flushed and
stopped the server again: exit **0**, all dimensions saved, Java process gone
and no Minecraft listener left on 25585. Final state remains COMPLETE at exact
published v1.2.7, all 207 payloads still match, with no pending/handoff.

Final local result: `SERVER-RESULT.json` under the same external evidence
basename. Retained the disposable world and private diagnostics; nothing was
deleted or published. This passes the selected one-client local dedicated
smoke trial, not dedicated predecessor updates, multi-client load testing,
interruption/failure injection, coherent backup/restore or other platforms.
This is not a coherent backup/restore trial or server update acceptance.
Private install/console/control evidence
stays external; raw logs, process/control secrets and personal paths are not
tracked or published.

**2026-12-20: fresh client launch FAIL; remaining checks PENDING.**
The owner tested the locally assembled `Prism-Setup.zip` from task 12's first
repeat stage (SHA-256
`774630d3f004503a2e0f36d24e41fb5fd83ed9eb9d6a5b2c35ba2ad1b6b3e5f2`).
They confirmed a fresh import with no added/copied mods; the only changes were
explicit Java selection and 12288 MiB memory. The supplied client log records
Windows 11, Temurin 21.0.13+9, Minecraft 1.21.1, NeoForge 21.1.266 and Create
6.0.10. Prism version and independent imported-archive hash confirmation have
not been recorded.

Launch fails before the menu with `IllegalStateException: Duplicate client
extensions registration for create:cardboard_helmet`, through Registrate
1.3.0+67's `ItemBuilder` / `OneTimeEventReceiver`. This establishes the immediate
failure, not its underlying cause. Loader and Create versions match repository
pins. That original attempt did not establish successful singleplayer, update or
dedicated-server operation; later modified-instance results are recorded below.
Raw logs and personal instance/account paths are not retained here.

Read-only follow-up verifies all **246 installed mod payloads** against the tracked
client SHA-512 inventory: none missing, changed or extra. Create and Azimuth match
their exact pins. Azimuth 1.4.10 contains an unconditional
`azimuth.mixins.json:fix.RegistrateOTERFix` injection into the failing Registrate
listener-registration path; it is a diagnostic suspect, not a confirmed cause.
Bits'n'Bobs 2.3.5 requires Azimuth >=1.4.6, so simply removing the library is not
a valid complete-pack fix.

The owner subsequently authorized edits to their disposable test instance.
Only `fix.RegistrateOTERFix` was removed from Azimuth's mixin list for diagnosis;
all other JAR members remained identical, with original bytes retained externally.
Diagnostic JAR SHA-256:
`53326014109435f7ab0af5d6182306aa45993aaa049882b1114ef6f4a36e291a`.
With updater hooks disabled, the owner reports reaching the menu and entering a
singleplayer world. Read-only log inspection corroborates integrated server start,
player entry, chunk saves and server stop. This is a **PASS for that modified
diagnostic menu/world-start smoke test only**, not acceptance of unchanged shipped
files, updater-enabled launch, world reopen, update, dedicated server or broad gameplay.
The original unmodified launch failure remains open; no tracked dependency pin
or pack JAR has been changed to disguise it.

The owner explicitly approved an unreleased **Launch anyway** option for local
client payload changes, preserving interrupted-update/recovery safeguards, for the
next release. Source/build/provenance work is implemented: the full routine suite
passes (78 Python tests plus Java/Node/Rhino probes), and repeat/export-rebuild
qualification reproduces all 21 assets. Synthetic results remain separate from
real UI acceptance. A locally built companion with matching scoped source was
installed in the authorized disposable instance while Prism was closed, using
both direct hooks to avoid published bootstrap refresh. Read-only inspection
confirms the new warning is eligible for the Azimuth edit and both commands match.
**Owner follow-up, 2026-12-21: PASS for local updater-enabled launch and
singleplayer world loading.** After installation of this local companion and
restoration of both direct hooks, the owner reports “Launches and the world
loads fine.” This is the modified-Azimuth/local-updater smoke test, not acceptance
of an unchanged fresh distribution or the published bootstrap-refresh route.
Warning cancellation/repeat-launch behavior, actual updates, dedicated-server
use and broad gameplay checks are not established by this report.
No live instance, installed receipt, world, dependency pin or hosted asset was
changed by that deployment. This approval is neither publication permission
nor a deferral of the remaining acceptance checklist.

### GitHub deployment comparison — 2026-12-21

At the owner's request, paused the proposed Azimuth patch variant and compared
against the current live GitHub release, **v1.2.7**. No variant/dependency change
was approved or made. Freshly downloaded public assets match both GitHub API
digests and retained baseline pins:

- `Prism-Setup.zip`: `d8e84204e68a1a3108ae6ff34944192bb34a66c5287927945dd2219f3aacfb1f`
- `release-files.zip`: `77aff6e03a05356c6514b72de545fea70a760e0733c201e326b57341de022716`
- `target.mca`: `4771dc822f41a30b15e96d8013b4c45180c7ba0a1c7770fe36aa25c0669dada5`
- `SHA256SUMS`: `168349ed36e9c8be2f4094e939e7521ccb21637ce1ecc98c1cbaf53feb8e06f0`

All **246 installed mod payloads** match that published manifest except the known
diagnostic Azimuth edit; its retained pre-edit backup matches the published bytes
exactly. No missing or extra mod JARs. Azimuth 1.4.10, Create 6.0.10 and Bits'n'Bobs
2.3.5 are the published versions, not cleanup upgrades. The installed receipt
binds the exact published v1.2.7 envelope and descriptor, not the locally rebuilt
comparison target.

The initially tested local setup versus the live published ZIP has identical
`instance.cfg`, `mmc-pack.json`, PowerShell entry script, channel selection and
companion JAR (the original `70483d…` runtime). Minecraft 1.21.1 / NeoForge
21.1.266 are identical. Besides updated guides/source/provenance/base source hash,
its bootstrap JAR differs: local `70483d…` versus published
`bcf1eee32ab518214e5b0a30532c6f6feb0884167107a9e14c23cd91f10850c8`.
The `EntryBootstrap` classes themselves match; other classes bundled in that
older published bootstrap differ. This is a real setup difference, not proven
causation or a reason to dismiss the owner's known-working deployed release.

**2026-12-26: PASS for the untouched GitHub setup's installation/launch/world-entry
smoke test on the same machine.** The owner imported that exact published ZIP
as another disposable instance and installed/launched it. Read-only inspection
finds all **257 installed payloads** byte-identical to the published client
manifest, including original Azimuth; no missing payload or extra mod JAR.
Installed identity binds the published v1.2.7 target, with neither pending install
nor active handoff. Both published hooks remain enabled, using Temurin
21.0.13+9 and the same relevant Java/memory settings as the retained original
failed-test settings.

The log records integrated-server startup, player world entry and server stop.
The duplicate cardboard-helmet registration crash and FATAL entries are absent
from this launch. Other resource/recipe/tag/JEI plugin errors are present;
world-entry success does not certify those features or an error-free pack.
World reopen, repeated-launch reliability, actual updates and dedicated-server
operation are not established by this result.

This successful original-Azimuth baseline means a patched Azimuth variant is
not currently justified. The original local-setup crash remains unexplained;
the rebuilt bootstrap is a known difference, not proven causation. Further
controlled comparison should restore the original Azimuth in the edited local
test before deciding whether any dependency modification is needed.
On 2026-12-26, after owner authorization and confirmation that Prism/Java were
stopped, restored the exact published Azimuth in that local test. It matches the
successful GitHub baseline's JAR (SHA-256
`e9f56d10a6ae56c8d02d2e9e1668c7b70d545d8e20cf4972f0710e9b01989d8a`).
All **257 payloads** there now match published v1.2.7. The qualified new local
companion/source and both direct hooks remain unchanged; the removed diagnostic
variant is retained externally under `mca-azimuth-restore-20261226/`.
No world, settings, installed receipt or tracked dependency was changed.
On 2026-12-27 the owner reports **PASS** for ordinary launch and test-world loading
with that restored original Azimuth and the new local updater/direct hooks.
Public comparison inputs are retained externally under the non-private basename
`mca-github-deployment-comparison/`; no raw instance logs/account data are exported.

The performed installation/update/singleplayer/local-server scope and the
owner-approved individual deferrals above are the current acceptance decision.
The original unreproduced startup failure remains documented, not claimed fixed.
Other routes/platforms are not accepted merely because this smoke scope passed.
Automated synthetic/loopback and repeat/export-rebuild checks do not establish
runtime compatibility.

Authorization must still precede any additional disposable runtime/world/restore
trial; an authorization is not a result. Full remote availability is not certified
by retained pins. No acceptance record grants publication or live-operation approval.
