# Routine regression checks

From the repository root:

```text
python -B release/check.py --cache "<external cache>" --jdk "<JDK 21 directory>"
```

Requires Python **3.11+**, JDK **21**, Node **24+**, and Git on PATH.
Tested with Python 3.14.2, Temurin 21.0.13+9, Node 24.12.0 and
Git 2.45.2 on Windows. Never use `-O` or `PYTHONOPTIMIZE`: existing
verifier assertions are required. Missing inputs and failed subprocesses return
nonzero; the baseline-backed packaging suite is mandatory in this command, not
silently skipped. `MCA_BASELINE_CACHE` and `MCA_TEST_JDK` can replace the flags.

## Public cache inputs

Download **all** assets for tags `v1.2.6` and `v1.2.7` from
`https://github.com/Materie/monocreate-aeronautica/releases` into
`<cache>/<tag>/<asset>`, including each tag's `SHA256SUMS`. For example:

```text
gh release download v1.2.6 --repo Materie/monocreate-aeronautica --dir "<cache>/v1.2.6"
gh release download v1.2.7 --repo Materie/monocreate-aeronautica --dir "<cache>/v1.2.7"
```

The runner verifies both checksum-file pins and every asset against
[`baseline-v1.2.7.sha256`](baseline-v1.2.7.sha256) and
[`baseline-v1.2.6.sha256`](baseline-v1.2.6.sha256) before executing tools.
Matching publisher checksums establishes consistency, not independent trust.
No private fixtures are required. Also acquire the three public test-only JARs
listed with exact URLs/SHA-256 in [`check-inputs.json`](check-inputs.json) into
`<cache>/test-inputs/<name>`. Add `--fetch-test-inputs` on the first invocation to
download missing inputs automatically. Existing corrupt inputs fail closed and
are never silently repaired. These are unchanged pinned Rhino/fastutil/Gson
fixtures, not new pack dependencies or shipped artifacts.

The command creates and removes only its own new temporary subtrees in the
external cache, retaining acquired public inputs. Child Python/Java temporary
storage is redirected there. It neither installs Minecraft nor operates a live
world. No network is needed after acquisition for the default command.

Add `--network-probes` to run both stock-packwiz synthetic slices of the current
source role graphs (not the historical v1.2.7 graph). This executes
the pinned bundled installer/bootstrap, downloads official slice dependencies,
and tests installation, updates, backups and edited-file refusal for coconut,
Seamless Ores, tool-repair and hat payloads, preserving personal startup/client files;
it never launches
Minecraft. Network failure is a failure, not a skip.

## Portable local reproduction

The owner selected **local checks only** for this single-developer public
repository. No GitHub Actions workflow, automatic push/PR execution, hosted
credential or publish step is shipped. The previously proposed workflow was
retired before any push or hosted execution. Adding hosted automation later
requires a separate owner decision; this document changes no repository settings.

The same scripts, tests, public input pins and acquisition helper stay checked
in and exported so another machine/maintainer can reproduce the suite.
Tested with Python **3.14.2**, Temurin **21.0.13+9**, Node **24.12.0** and
Git **2.45.2** on Windows. The complete reproducible builder requires its exact
[pinned toolchain](BUILD.md); ordinary routine prerequisites are listed above.
Other operating systems are not certified by these results.

In a clean checkout with those tools on PATH, use PowerShell:

```powershell
$env:MCA_BASELINE_CACHE = "<new external cache directory>"
python -B release/acquire_check_inputs.py --cache "$env:MCA_BASELINE_CACHE"
python -B release/check.py --cache "$env:MCA_BASELINE_CACHE" --jdk "$env:JAVA_HOME"
```

`JAVA_HOME` must name the JDK 21 directory. Acquisition needs public HTTPS access,
not a token, GitHub CLI login, secret or private fixture. It downloads the two
fixed-tag inventories above and test JARs, verifies every file against checked-in
SHA-256 pins (including checksum files), and refuses corrupt existing inputs.
Tag URLs may change upstream, but changed bytes fail verification; remote
inventories never regenerate expectations. Missing/download failures fail the job.
For offline reproduction, supply the same verified cache in advance and run only
the second Python command. The acquisition helper is not an alternate test command.

Use a new external cache or an already verified public cache, with disposable
external staging. Never supply live installations/worlds, credentials or private
fixtures. No artifact upload or hosted execution is needed for these commands.
The default command explicitly reports online stock-packwiz slices and full
published preview as NOT RUN. Add `--network-probes` only for the optional
delivery checks; full preview requires separately acquired exact inputs below.
An explicitly requested check fails rather than silently skipping missing inputs.

Local-only operation removes the hosted execution layer, not regression coverage:
all mandatory local tests and strict verifier assertions remain. Every substantive
coverage reduction or behavior expectation change still requires owner approval.
Public CI would add untrusted-contribution execution, public-log, resource and
third-party runner/action risks; read-only permissions alone do not eliminate
them. Do not silently reintroduce a workflow or self-hosted/live-instance access.

## Current guarantees and test boundaries

Offline documentation checks run in `release/tests/test_documentation.py`:
local Markdown targets/anchors, explicit project-main source links, exact guide
mappings, self-contained setup guides and current edited updater documentation
provenance. Older `documentation_adaptation` before/after rows describe a historical
transformation, not the final published/current bytes; `documentation_current_sha256`
pins the newly maintained docs using exported LF bytes. Current Java/runtime
pins are checked against the scoped updater provenance.
Run `python -B release/doc_links.py` for the standalone link check. It does not
claim remote link availability. Complete assembly independently requires exact
canonical guide bytes/membership in release and setup archives and checks links.

The routine local command runs `python -B release/mod_list.py --check`
before baseline checks. This read-only, offline check fails on missing/stale
`MODLIST.md`; regenerate with `python -B release/mod_list.py`. Generator tests in
`release/tests/test_mod_list.py` cover role membership independently of `side`,
missing optional metadata, deterministic ordering, duplicate/conflicting identities,
source pins, Markdown escaping, and both checkout/release contexts. Complete
assembly verifies the generated inventory in source and release archives, including
negative missing/stale fixtures. No JSON output is generated.

| Behavior | Regression evidence |
| --- | --- |
| Normal snapshot-based complete-source assembly without predecessor graphs; preserved baseline identities, scopes/hooks and freshly built bootstrap pairing | Mandatory `test_assembly.py` builds using only 14 pinned shipped cache inputs, compares with `verify_assembly.py`, and executes the newly built bootstrap over loopback; see [BUILD.md](BUILD.md) |
| Complete tracked role definitions versus independently read v1.2.7 graphs; exact provider references, payload identities, generated scripts and selected settings policy | Mandatory `release/pack_source.py --cache "<external cache>"` plus `test_pack_source.py`; only documented bundled-component-to-hosted-reference/index serialization differences allowed; see [`pack/README.md`](../pack/README.md) |
| Client/server graph, distribution membership, index/payload hash/reference closure; unchanged gameplay and predecessor declarations | Mandatory disposable assembly in [`test_exports.py`](tests/test_exports.py), invoking [`verify_patcher.py`](verify_patcher.py) against pinned v1.2.6 and comparing published v1.2.7 |
| Runtime/source pairing, source/export exclusions and unsafe archive refusal | [`test_exports.py`](tests/test_exports.py); updater is rebuilt from current exported LF source before Java tests, not merely tested from the published JAR |
| Enforced CEI, fresh-only shader defaults, existing shader/solo seed and unrelated option preservation; stale preview refusal | `policy()` in [`SafetyProbe.java`](tests/SafetyProbe.java) |
| Fresh-only tuning, effective dedicated world override, preservation of operator settings and refusal of insufficient permissions | `policy()` in [`SafetyProbe.java`](tests/SafetyProbe.java) |
| Both-role execution for every published supported predecessor identity; exact descriptor mismatch and unsupported-start refusal | `admission()` in [`BackendProbe.java`](tests/BackendProbe.java); fixed compatibility oracle checked against the pinned published envelope |
| Cross-role/missing/cyclic/unreferenced closure, tool pin and descriptor/payload hash refusal | `admission()` in [`BackendProbe.java`](tests/BackendProbe.java); public resolver, no private constructors |
| Discovery failure/cancellation, consumed consent and failed-apply feedback | [`CompanionDiscoveryTest.java`](../updater/tests/CompanionDiscoveryTest.java), [`CompanionVersionTest.java`](../updater/tests/CompanionVersionTest.java) |
| Offline verified Play, damaged-state refusal, deferred update, disabled checking, dismissed preview and stopped-process consent | `controller()` and `recovery()` in [`BackendProbe.java`](tests/BackendProbe.java); real observed synthetic backend receipts and resolved targets, no application on Play/Not now |
| Both roles: fresh/existing interruption, unchanged/mixed preimages, refused blind retry, explicit verified recovery, committed-pending cleanup, damaged journal, completion-binding and replay refusal, stale preview | `recovery()` and `stalePlan()` in [`BackendProbe.java`](tests/BackendProbe.java) |
| Launcher/loader external recovery preimages, incomplete/damaged external journals, no automatic restore; unresolved tool handoff blocks all Play routes until explicit stopped-tool recovery; fixed stable/testing separation | `externalRecovery()` and `maintenance()` in [`BackendProbe.java`](tests/BackendProbe.java) |
| Stopped-server consent/path confirmation, cancellation, insufficient space, failed-copy evidence, verified synthetic copy, withdrawn consent, overlap, omitted configured world and source drift | `backup()` in [`SafetyProbe.java`](tests/SafetyProbe.java); ordinary synthetic text files only |
| Dedicated update cannot mutate without the coherent backup gate and its session-local shutdown consent | `dedicatedGate()` and both-role recovery fixtures in [`BackendProbe.java`](tests/BackendProbe.java) |
| Bootstrap exact runtime/source activation and previous-pair retention | [`BootstrapProbe.java`](BootstrapProbe.java), over loopback |
| Managed-script path scope, read-only previews, fresh collisions, personal-file preservation | [`ManagedScriptTest.java`](../pack/jei-cleanup/tests/ManagedScriptTest.java) |
| Unreleased explicit client local-file launch warning, no implicit update or normal-Play bypass; two-hook one-launch approval, expiry/replay/stale-file refusal; pending/handoff/receipt/ledger/platform/server refusal | Mandatory [`LocalLaunchProbe.java`](tests/LocalLaunchProbe.java); original strict-Play assertions remain in `BackendProbe.java` |
| Viewer/labels/recipe/anvil event scope, refund safety and reload | Both pack Python suites, all five Node fixtures and pinned Rhino viewer/coconut/ore/repair fixtures |
| Failure propagation, optimized-Python refusal, missing/corrupt test-input refusal | [`test_check.py`](tests/test_check.py) |
| Report-independent top-level/nested pairing, exact baseline/source membership, descriptor graph coverage and identity binding; historical verifier optimized-mode refusal and archive path validation under `-O`/`-OO` | Mandatory discovery of [`test_verification.py`](tests/test_verification.py); direct checks also run in `verify_assembly.py` during complete assembly |
| Independent role index/payload/descriptor edges and provider bindings; corrupt actual new archives with repinned outer checksums; generated both-role topology and declared predecessor resolution | `verify_contract.py`, `test_verification.py`, and mandatory `test_assembly.py` / `AssemblyProbe.java`; external bodies are explicitly synthetic, not claimed official downloads |

The packaging test's generated inspection index is not an independent publication
inventory oracle. Separate pinned archives, exact graph/bundle comparisons and
negative injection assertions provide additional evidence. Expectations are never
regenerated automatically.

Full repeat-build and exported-source rebuild qualification is a separate
three-build command in [BUILD.md](BUILD.md#full-offline-reproducibility-qualification),
not an implied result of the routine command. Its comparison/refusal helpers are covered
by `test_qualification.py`. Source exports can be snapshotted without Git using
the checksum-bound `snapshot --source-archive` mode.

## Optional full published-pack preview

`ReleaseProbe.java` is always compiled. To execute its full published target and
production role previews, additionally supply:

```text
python -B release/check.py --cache "<external cache>" --jdk "<JDK 21 directory>" --release-source-map "<external exact-source TSV>" --prism "<Prism executable>"
```

The TSV is UTF-8, one `<descriptor asset path><TAB><absolute local file path>`
per external asset, no header or duplicates. Asset paths, sizes, hashes and
official locators come from the pinned v1.2.7 `target.mca` in `release-files.zip`.
Acquire original bytes from those official locators; `curseforge:<project>:<file>`
resolves through
`https://www.curseforge.com/api/v1/mods/<project>/files/<file>/download`.
The probe independently verifies **all** descriptor assets, including both roles.
The Prism executable is context only and is not launched. Missing map rows,
wrong bytes or failed previews are fatal. No credentials/private map are required
by the format, but local file paths must never be committed.

Full preview was **not run**: a complete map for the published descriptor's 438
external rows has not been assembled. It is an additional whole-distribution
acceptance check, not the only oracle for core safety: the mandatory fixtures
execute the same resolver/preparation/admission/transaction/recovery APIs with
original tiny hash-bound assets. Stock-packwiz slices remain available with
`--network-probes`; absent that flag their omission is explicit.

## Limits

Predecessor fixtures model exact installed identities using synthetic receipts
and tiny payloads; they do not install each historical full distribution or prove
continuing-world migration. Transaction fixtures use a tiny in-process adapter,
not a replacement production installer. External-journal fixtures cover verified
recovery/refusal contracts, not actual launcher/loader execution. They do not
simulate real OS/process crashes or launch the parent/child maintenance process;
bootstrap pairing is separately probed. These boundaries remain
requirements for later release/runtime acceptance, not permission to remove support.

Historical entry-refresh execution and earlier assembler/generator checks remain
unperformed. No existing support route is retired. Baseline packaging pins and
compares their inherited content, but does not execute those historical tools.
Cross-platform execution beyond Windows has not been performed.

Actual Prism/UI/game/server startup, continuing-world migration, real backup or
restore, visible JEI behavior and multiplayer acceptance are separate and have not
been performed. No fixture pass authorizes publication or a live operation.
Use the [manual acceptance checklist](ACCEPTANCE.md) to record those results.
