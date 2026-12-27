# Reproduce releases

## Normal complete-source build

Use [`assemble.py` and the build guide](BUILD.md) for new complete releases:
freeze an explicitly identified source snapshot, acquire pinned shipped inputs,
then assemble offline into a new external stage. Release inputs are centralized
in `release.json`. No predecessor ZIP supplies pack graphs or configuration.
Historical commands below remain operational for historical reproduction only.

### Retirement boundaries

Only the isolated one-off 1.2.6 assembler has been retired; it had no imports,
test callers or scoped corresponding-source membership. Its replacement is the
complete-source workflow above. No wrapper is needed for a supported entry route.

Retain the other candidates until their consumers have a verified replacement:

- `build.py` supplies shared archive/export helpers to current assembly, input
  import, pack validation and tests; it is not an obsolete standalone module.
- `patcher.py` and `verify_patcher.py` still exercise the mandatory historical
  exact-membership and changed-file regression, independently of new assembly.
- `verify.py` supplies current independent checks; its historical checks and
  `verify_hotfix.py` retain optimized-mode refusal coverage. Do not remove or
  weaken these checks merely to delete their files.
- `hotfix.py` and the remaining original builder are retained pending a bounded
  shared-helper/coverage review; neither is required for new releases. Do not
  delete their shared export checks together with their assembly entry points.
- Both overlay helpers remain scoped customization source with script/test
  consumers. The direct-hook Prism generator likewise remains scoped updater
  source and has an export regression.
- `TESTING-CANDIDATE.md` and `UPDATE-SUCCESSOR.md` remain public redirects in
  explicit player exports and descriptor notice rows; the latter also remains in
  server setup. Deleting them would change the output contract, not just remove
  duplicate prose. Notices, checksum pins, original entry-refresh artifacts and
  supported update/recovery routes are not retirement candidates without new evidence.

## Routine regression command

```text
python -B release/check.py --cache "<external cache>" --jdk "<JDK 21 directory>"
```

See [inputs, coverage and acceptance boundaries](CHECKS.md). Add
`--fetch-test-inputs` once to acquire pinned test-only libraries. The command
requires baseline packaging and actual Rhino fixtures rather than silently
skipping them. A pass is not full published-pack or live runtime acceptance.
See [portable local reproduction](CHECKS.md#portable-local-reproduction) and the
[manual acceptance checklist](ACCEPTANCE.md).

## Current export boundaries

The historical assemblers below are offline packaging tools, not the normal
complete-source build or authorization to publish. Current checkouts intentionally no
longer reproduce the historical **source/documentation archive hashes**.
Published assets, checksum pins and legal notices remain untouched.

`export-rules.json` separates three selections:

- **Full repository source:** for historical commands, Git-tracked working-copy files under the named
   repository roots (including nested `docs/`), the named root files and
   player documents. Completed planning documents are retained only in the
   owner's ignored `.planning-archive/`, not admitted to source or player exports.
    Local check scripts/tests and pinned public acquisition instructions are
    included as repository source. No hosted workflow is selected; adding one
    needs separate owner review and an explicit export-boundary change.
   Unknown root files/directories fail closed. Untracked files do not export in
   historical commands; the normal builder's explicitly selected candidate snapshot
   includes reviewed non-ignored public pending files as documented in [BUILD.md](BUILD.md).
   The historical `EXTRA_SOURCE` additions remain explicit exceptions.
- **Corresponding component source:** the explicit `pack_source` list, relative
  to `pack/`, and `updater/PROVENANCE.json`'s existing `export_allowlist`, relative
  to `updater/`. Adding repository documentation does not enlarge either bundle.
  Preserve matching source, licenses and provenance when changing these lists.
- **Player/runtime contents:** only the named `player_documents` are refreshed
  from repository documents. The initial list intentionally preserves all 18
   existing root document paths as short redirects or factual release records.
   Normal complete assembly additionally includes the explicit `current_documents`
   (canonical player/reference guides and license entry point). Setup bundles
   receive those guides plus `setup_document_roots` so local links resolve.
   Prism stores these beside its entry docs; its generated provenance hashes them.
   Maintainer/contributor guides remain source-only with online entry links.
  Existing pinned runtime, licenses, notices, recovery material, tool sources and
  explicit setup-bundle updates remain in place. Contributor/hygiene/planning
  files and arbitrary root Markdown never become player documents.

Git-ignored files (even force-tracked ones), `AGENTS.md`, `.local-notes/`, named
cache/private/staging directories, symlinks and unsafe/aliased paths cannot enter
the full source export. Component allowlists independently reject local guidance
and planning material. Do not put private data in tracked public source/docs:
ignore filtering and known-path scanning are safeguards, not a secret detector.
Working-copy CRLF is normalized to LF as before. Component source changes require
new source ZIP hashes and coherent target/bootstrap/provenance pins; no JAR hash
change is expected unless its actual build inputs change.

Boundary regressions (Python 3.11+, without `-O`):

```powershell
python -B -m unittest discover -s release/tests -v
```

For the baseline-backed smoke test, acquire the verified v1.2.6/v1.2.7 assets
using [the cache commands](CHECKS.md#public-cache-inputs),
then set `MCA_BASELINE_CACHE` to their parent and `MCA_TEST_JDK` to a Java 21 JDK.
Set `TEMP`/`TMP` to external disposable storage. With both variables set the same
command also creates a disposable Git snapshot including pending non-ignored
changes, assembles and independently verifies a candidate, compares it to v1.2.7,
and discards the staging. Without them that one test is explicitly skipped.
It does not modify the checkout/index, publish, or install anything.

## 1.2.7 — patcher feedback

Original Materie/AI-assisted offline assembler and verifier, 2026-12-08; scoped MIT.
Use published 1.2.6 as the immutable baseline:

```powershell
python -B release/patcher.py --base-assets "<downloaded v1.2.6 assets>" --jdk "<JDK 21>" --output "<NEW external staging directory>"
python -B release/verify_patcher.py --stage "<staging directory>" --base-assets "<downloaded v1.2.6 assets>"
```

`baseline-v1.2.6.sha256` pins inherited assets. Only the rebuilt updater/source,
fresh setup bundles and coherent release metadata/source exports change. Both
gameplay graphs, dependencies, policy, pack source, launcher hooks and shipped
bootstrap remain byte-identical to 1.2.6. The target admits the exact 1.2.6
predecessor. Run both public controller regressions against the packaged JAR,
rebuild from its exported source, and run `BootstrapProbe` / `ReleaseProbe` with
release `v1.2.7` and predecessor `v1.2.6`. These checks do not operate live instances.

## 1.2.6 — client-only Copper Pot JEI label

The superseded one-off complete-release assembler has been retired. Its original
source remains in Git history and the published
[v1.2.6 full source](https://github.com/Materie/monocreate-aeronautica/releases/download/v1.2.6/delivery-source.zip).
For new releases use [complete-source assembly](BUILD.md), not predecessor overlays.
The authored label, scoped corresponding source, overlay helper and all script
regressions remain maintained under `pack/jei-label-fixes/`.

Original verification work, 2026-12-08; scoped MIT under `updater/LICENSE`.
For an existing historical stage, the independent verifier remains available:

```powershell
python -B release/verify_hotfix.py --release v1.2.6 --stage "<staging directory>" --base-assets "<downloaded v1.2.5 assets>"
```

`baseline-v1.2.5.sha256` pins all inherited assets. The label overlay verifies
the original script, then appends the separate original translation source.
Only the existing managed client script and its pack/index/payload pins change;
all server files, dependencies, updater/source, setup bundles and admin tools
are inherited byte-for-byte. Source exports and coherent release metadata/notes
are refreshed. The retained hotfix assembler and independent verifier keep their
original 1.2.5 defaults.

Run the label, cleanup and actual Rhino fixtures against the assembled client
script, plus the read-only role/bootstrap probes using release v1.2.6 and
predecessor v1.2.5. Packaging validation is not in-game acceptance. No live
installation or world operation is performed.

## 1.2.5 — client-only JEI hotfix

Original hotfix assembler/verification work, 2026-12-08; scoped MIT under
`updater/LICENSE`. Use the published 1.2.4 assets as the immutable baseline:

```powershell
python -B release/hotfix.py --base-assets "<downloaded v1.2.4 assets>" --output "<NEW external staging directory>"
python -B release/verify_hotfix.py --stage "<staging directory>" --base-assets "<downloaded v1.2.4 assets>"
```

`baseline-v1.2.4.sha256` pins every inherited asset. Only the client script and
its pack/index/payload pins, corresponding pack source, and release metadata/
documentation change. The complete dedicated graph, updater/source, dependencies,
Prism/Server setup ZIPs and admin tools are copied byte-for-byte from 1.2.4.
No updater rebuild or manual tool refresh is necessary.

Output folders and exact publication allowlists follow the layout below.
The actual Rhino regression test reproduces the 1.2.4 `Object.equals` failure
with an interface-valued recipe type; the corrected script passes the same test.
Use the production role/bootstrap probes with the expected release/predecessor
arguments for 1.2.5 and 1.2.4 respectively. No live installation/world operation
is performed by this workflow.

## 1.2.4 — original combined fixes

Original Materie/AI-assisted assembler/guidance, 2026-12-07; scoped MIT under
`updater/LICENSE`. Inherited dependency licenses and corresponding-source
requirements remain separate.

The assembler is offline and never installs, launches a game, changes Git state
or publishes anything. It uses:

- Published v1.2.3 assets, verified against `baseline-v1.2.3.sha256`.
- The three unchanged official dependency downloads pinned by
  `pack/jei-cleanup/dependencies.json`, verified by SHA-256 and SHA-512.
- This repository's selected source and the existing source-export allowlist.
- Python 3.11+ and Java 21 (measured JDK: Temurin 21.0.13+9).

```powershell
python -B release/build.py --base-assets "<downloaded v1.2.3 assets>" --dependency-cache "<three official JARs>" --jdk "<JDK>" --output "<NEW external staging directory>"
python -B release/verify.py --stage "<staging directory>" --base-assets "<downloaded v1.2.3 assets>"
```

The source export is the explicit Git-tracked file set plus the assembler's
listed new source files. No untracked planning tree, private inputs, arbitrary
build directories or account/world data are exported. Inspection checks actual
nested archives and refuses private local paths, traversal and aliased entries.
Downloaded dependency JARs stay external; only official URL/hash references ship.
Existing reviewed component/tool binaries, notices and matching source are retained.
Source text is exported with Git-canonical LF endings rather than platform checkout
line endings. The updater is built from that exact exported source snapshot.

Outputs are:

- `candidate/`: complete two-role graphs, matching sources/notices and newly pinned
  target/envelope. The 1.2.3 predecessor and previously declared starts remain bound.
- `release-assets/`: the new release's artifacts and generated `SHA256SUMS`.
- `repository/`: exact source export, including the new checksums.
- `PUBLICATION-ALLOWLIST.json`: exact file/member/hash allowlist; not a release asset.
- `PRIVATE-NEW-SOURCES.tsv`: local dependency locations for offline validation;
  never publish this map or the staging parent.

Before publication, rebuild the exported updater source, independently verify
archive/member/checksum closure, and resolve/preview both roles using the actual
new target. Run the script/engine and scoped stock-packwiz tests. In-game acceptance
is separate and must be recorded explicitly.

`ReleaseProbe.java` performs actual target resolution and read-only fresh previews
with production client/server adapters, using an explicit private offline dependency
map and new synthetic paths. `BootstrapProbe.java` runs the unchanged shipped
1.2.3 bootstrap in an isolated classloader against loopback to prove activation of
the exact newly packaged companion/source pair. Compile these against the rebuilt
updater classes; neither probe launches an installer, Minecraft, or a live world.

Fresh client bundles retain the corrected bootstrap/hooks and launcher defaults
but pin the new companion/source. Fresh server bundles contain the rebuilt updater.
For continued server updates, use the new extracted admin-tool bundle outside the
server folder; old tools can refuse new script paths before tool handoff.

Use the exact new source/assets allowlists for the approved destination. Do not
overwrite older releases/tags/assets or the testing pointer. A builder result is
not publication approval. See `RELEASING.md` for the notes/approval workflow.
