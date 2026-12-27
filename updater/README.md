# MonoCreate Aeronautica updater

Original Materie work with AI assistance, 2026. MIT; see LICENSE.
This pack-specific updater is delivered with the main MonoCreate Aeronautica
package, not as a separate project. Java 21 is required at runtime.

## Build from this source

No third-party libraries or network access are needed to compile the updater.
With Python 3.11+ and a JDK 21:

```
python build.py --jdk "<JDK directory>" --output "<new output directory>"
```

The output directory must not already exist. The builder compiles the twenty Java
sources with `javac --release 21`, includes LICENSE and the main-class manifest,
and writes deterministic ZIP timestamps/order. Use the same compiler as the
published artifact for byte-identical class output; different JDK builds may
produce different class bytes despite targeting Java 21.

Use the builder's explicit `SOURCES` list rather than maintaining a second manual
compiler command. It also includes `MAINTENANCE.txt` and the entry-bootstrap
protocol resource. For byte-exact reproduction use exported LF source, Python
3.14.2 and Temurin 21.0.13+9; raw Windows checkout line endings in embedded text
can change the JAR. Documentation-only edits change the source ZIP, not the runtime.

## Use with a complete pack bundle

`ReleaseTarget.java` is the shared exact-byte target/compatibility library added
2026-12-05 (original local authorship, same MIT scope). It has no network or
installation side effects. The legacy CLI below does not consume it; the companion
and versioned handoff do, as does the manual server entry. Its schema pins both
role closures and tools; compatibility does not certify policy semantics, packwiz
graph correctness, hosted availability or installed state.
The schema also preserves exact CurseForge project/file metadata locators behind
the required `curseforge-metadata-v1` capability. This pure library supplies no
network adapter: such locators are neither CDN URLs nor permission to mirror
dependencies. The default source refuses all external assets.

`ConfigPolicy.java` provides a side-effect-free, exact-policy-bound structured
preview using the bounded local editors and `RequiredOptions.java`. See
`CONFIG-POLICY.md` and `selected-policy.mca`. The selected profile covers both
roles, effective dedicated CEI settings, protected solo overrides, notes selection
and fresh-only shader defaults. The legacy CLI does not yet consume that API.
Locking, accepted-plan application, backups and recovery are implemented separately
by `InstallState.java`; see `INSTALL-STATE.md`. `PackwizAdapter.java` reuses the
pinned stock installer invocation with explicit environment/platform verification.
`ServerBackup.java` supplies the mandatory coherent stopped-server backup gate
for dedicated updates; see `SERVER-BACKUP.md`. `ServerEntry.java` constructs that
gate from explicit admin inputs. Synthetic backup tests do not establish a live world backup.
`ServerPlatform.java` provides the dedicated Windows NeoForge installer/launch
adapter and generated-library recovery inventory; see `SERVER-PLATFORM.md`.
It never accepts the EULA or starts a server. Actual installer/runtime acceptance
remain separate.
The client production entry now consumes these APIs; see PRISM-ONBOARDING.md for
fixed transport, two-hook setup, reproducible ZIP generation and recovery.
Tests use original synthetic fixtures, not actual new stock installer execution.
The dedicated production entry is `update-server.cmd` / `ServerEntry.java`; see
`SERVER-ENTRY.md` for interactive exact-target selection, default-Cancel consent,
coherent backups, stopped results and manual recovery. No private legacy adoption
or server startup is performed. The retained legacy CLI below does not consume
the new state API and is not the normal server update route.

The updater JAR alone is not an installer bundle. Normal clients import the
purpose-built Prism onboarding ZIP and launch through its two companion hooks;
there is no normal-client manual script or separate first-time JAR step. Admins
use `update-server.cmd` beside its matched `updater.jar`, with the bundled guidance.
Both entries resolve a single exact target with shared graph/policy/tool pins.
Common operations plus the selected role's platform requirements apply; see
`TARGET-SCHEMA.md`. Neither entry claims the other role's platform adapter ran.
Do not point the legacy CLI at an arbitrary packwiz URL or existing unreviewed pack.

The CLI supports `review` (read-only preview), `apply` (explicit stopped-process
consent) and `check` (setup-completion marker check). Run without arguments for
syntax. Applying required setting changes also needs `--repair`.
Fresh dedicated setup uses `--fresh-server`; a continuing dedicated server needs
an explicit `--world` and, on first adoption, a separately reviewed exact-file
private `--adopt` plan. Reports/plans are not public release inputs.

Affected files are backed up before replacement. Failures retain the reason,
installer log and pending marker. Stop and follow the named backup's RESTORE.txt
before retrying or launching. Backups are retained after success.

## Deliberate limits of the retained legacy CLI

- No automatic public update feed, automatic rollback or process monitoring.
  The operator must stop Minecraft/the server first.
- No world backup, migration or rollback. Back up a continuing world and retain
  the matching old installation before deployment.
- No atomic-transaction or concurrent-game-launch guarantee.
- The prelaunch `check` verifies completion markers, not all gameplay or a security
  boundary. Use trusted complete release bundles.
- Settings editors preserve supported unrelated settings and refuse unsupported
  syntax for manual review; they do not reset whole config trees.
- Bootstrap/installer are separate unchanged dependencies. Their licenses/notices
  and applicable readable source accompany the complete pack bundle; this source
  archive does not contain or relicense those dependencies.

## Validation scope

Earlier disposable installer results cover retained backend paths only. The
integrated companion/admin entries have offline synthetic subprocess/recovery
coverage, and exact candidate resolution/read-only preparation for both roles.
These do not establish actual hosted delivery, final Prism import/gameplay,
official installer layout, coherent real-world backup, continuing-world
compatibility, automatic world recovery or universal updater reliability.
Sensor Lamp client/join compatibility remains separate runtime acceptance.
Do not describe the updater as a world-safety system.

## Versioned tool maintenance

Original local Materie/AI-assisted additions (2026-12-05), MIT within this updater:
`ToolMaintenance.java` shares target checks and the installation backend.
See `TOOL-MAINTENANCE.md` for stable/child/controller integration and failure
recovery. `MAINTENANCE.txt` is the trusted bundled manual exception; no approved
hosted maintenance bundle exists yet. The legacy CLI does not become the new
companion or accept new state merely by containing this API.

## Companion controller

`CompanionController.java` implements the UI-independent client state machine,
instance-local checking preference, generation-based late-result invalidation,
exact-preview one-use consent and guarded continuation. See
`COMPANION-CONTROLLER.md` for companion UI UI events and the shared production
parent/child `Backend` integration. The controller itself supplies no network
transport or default-success platform adapter. `PrismOnboarding` supplies trusted
source/preparation and real bounded platform integration for the packaged entry.

`CompanionWindow.java` is the original Swing view on that controller. It includes
original vector artwork and uses only JDK logical/system fonts (none bundled).
See `COMPANION-UI.md` for threading, exact review/consent, recovery and continuation.
It is not an independently configured installer or an executable Prism entry.

`PrismPlatform.java` provides bounded client platform planning, external metadata
backup/recovery checks and a post-metadata continuation guard. See
`PRISM-PLATFORM.md` for supported pins, exact executable/phase checks and required
Pre-Load plus Pre-Launch entry wiring. It does not replace Prism, download loader
libraries or silently enable the legacy check hook as a companion.

Pack-specific tuning is summarized in TUNING.md. For older exact-pair entry refresh
see the [player procedure](https://github.com/Materie/monocreate-aeronautica/blob/main/docs/players/entry-refresh.md);
it does not install bootstrap hooks. This source archive remains self-contained
for updater builds and format contracts; the full repository has pack build guidance.
