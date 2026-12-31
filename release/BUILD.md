# Complete source builds

Normal entry point: `release/assemble.py`. It does not publish, install a pack,
launch a tool/game/server, modify Git, or operate a world. Historical assemblers
remain available for historical reproduction; do not use them for new releases.
Independent reproducibility qualification is documented below.

## Inputs and snapshot selection

Edit `release/release.json` **before** taking a snapshot: enclosing release,
display name, stable/testing preset and updater version are centralized there.
The current candidate identity is `v1.3.0`; never replace the published `v1.2.7`
comparison baseline. Future candidates need their
own reviewed identity. Historical role names/versions remain intentionally
unchanged, independently of the enclosing release.

The current updater source additionally contains the owner-approved v1.2.8
local-file **Launch anyway** warning. Its newly pinned runtime/source are not the
published v1.2.7 updater. Builds are not byte-exact historical updater
reproduction or uploadable replacements for v1.2.7.
The v1.2.9 hotfix also adds a narrowly confined `mezz-ini` boolean merge for the
MezzConfig GUI default/personal client files, disabling native-config discovery
without replacing unrelated GUI preferences. No dependency versions change.
The exact published v1.2.8 and v1.2.9 descriptors are admitted as direct starts.
Version 1.3.0 additionally admits the exact gameplay scripts and four hat payloads in
`PracticalUpdate.java`, with a freshly pinned runtime and corresponding source.
No dependency or pack version change is needed to compile/test the updater locally:
`python -B updater/build.py --jdk "<JDK 21>" --output "<NEW external directory>"`.
Do not drop that JAR into a bootstrap-managed entry without pairing source/pins;
the published bootstrap can reject or refresh it. Local instance trials need a
separately reviewed disposable direct-hook setup, not overwritten published assets.

The file also pins Python **3.14.2**, its **1.3.1.zlib-ng** ZIP compressor, and
Temurin **21.0.13+9**, including vendor/runtime/compiler strings. A mismatched
toolchain fails rather than silently producing different archives. Node/Git
versions for the separate routine command are documented in [CHECKS.md](CHECKS.md).
The JDK is supplied by the operator, not downloaded or executed from a release.

After any reviewed pack-definition/index changes, regenerate the browsable inventory:
`python -B release/mod_list.py`, then `python -B release/mod_list.py --check`.
Assembly refuses a snapshot with a missing/stale root `MODLIST.md`. Generation
uses indexed packwiz TOML without downloading binaries; no separate manifest or
JSON output is maintained.

Choose exactly one source mode (all paths below are external):

```text
python -B release/assemble.py snapshot --revision "<commit>" --output "<NEW source-snapshot.zip>"
python -B release/assemble.py snapshot --candidate --output "<NEW source-snapshot.zip>"
```

The first reads **only committed bytes** via Git archive, not working-copy
changes. The second explicitly freezes pending public tracked **and untracked**
files selected by the existing export rules/ignores. This supports review before
committing without changing the real index or creating a commit. Review the
candidate's member list; it is not permission to export private untracked work.
Working-copy deletions are omitted even before staging; snapshot selection does
not modify the Git index. Committed snapshots still use only that commit's bytes.
Symlinks, unsafe/aliased paths, unknown export roots and private/local guidance
are refused/excluded according to the existing boundaries.

Both produce one canonical ZIP with `snapshot.json` (mode, parent commit, file
hashes) and `source/`. The printed SHA-256 identifies **all selected bytes**, not
a claim that a dirty tree equals its parent commit. CRLF is normalized to LF.
Retain this ZIP and its hash for a build/independent rebuild. Subsequent edits
cannot change it. Build runs the **snapshot's own builder and template helpers**
in disposable external staging, not today's working-copy code paired with an old
source archive. A commit missing the new complete source/builder is not buildable.

An exported `delivery-source.zip` can also be frozen without Git. Extract it to a
new external directory, then run **its own** builder:

```text
python -B "<extracted source>/release/assemble.py" snapshot --source-archive "<delivery-source.zip>" --sha256 "<delivery archive hash>" --output "<NEW export-snapshot.zip>"
```

This mode requires the archive's exact SHA-256, rejects excluded/non-canonical
members, and records exported-source provenance rather than inventing a commit.
Use the printed snapshot hash with the normal acquire/build commands. The
export deliberately omits input `SHA256SUMS`; assembly regenerates it, so this
does not remove a build input or alter any release asset.

## Acquire, then assemble offline

Use the printed snapshot hash in both commands:

```text
python -B release/assemble.py acquire --snapshot "<source-snapshot.zip>" --sha256 "<hash>" --cache "<external build cache>"
python -B release/assemble.py build --snapshot "<source-snapshot.zip>" --sha256 "<hash>" --cache "<external build cache>" --jdk "<pinned JDK directory>" --output "<NEW external stage>"
```

Acquisition downloads only the **14 shipped external inputs** pinned in
`release/inputs/cache.json`: two stock packwiz tools from the exact checksum-bound
public tool bundle and twelve exact corresponding-component source archives from
their existing hosted release URLs. The cache is flat, named by SHA-256. Existing
corrupt files fail; no silent repair, overwrite, authentication or mirroring.
Build only reads and verifies these inputs; its Python and JDK compilation have
no download step. No predecessor archive, target, graph or configuration belongs
in this build cache. New outputs must be outside the checkout and must not exist.
Failed stages are retained evidence; choose a new path rather than overwriting.

Official mod/loader payloads are **references**, not shipped bodies and not inputs
to ZIP assembly. The runtime still installs the complete graphs through stock
packwiz. Each metafile retains its exact download hash, URL/provider IDs and
role membership. `release/inputs/payloads.json` supplements those definitions with
reviewed SHA-256/size/locator pins required by the updater descriptor. It is keyed
by the **whole metafile's SHA-256**; changing metadata cannot accidentally reuse
another dependency's pin. Missing or unused pins fail. Baseline pins were imported
from the verified published baseline. The three v1.2.8 client QoL additions
are recorded in `release/client_qol.py`: their SHA-256/sizes were measured only
after verifying the exact Modrinth artifacts against their pinned SHA-512 hashes.
ClientSort's exact client-only addition and verified artifact identity are recorded
in `release/client_sort.py`, using the existing Cloth Config without upgrading it.
`release/linear_bearings.py` records Linear Bearing 1.3.5 and Linear Bearings Fix
1.0.3 in both roles, with artifact identities verified against Modrinth SHA-512.
`release/dh_ae2.py` binds the exact both-role DH 3.4.0-to-3.5.0 replacement
and AE2 Utility 1.8.1 addition, also verified against official Modrinth SHA-512.
Baseline gates admit only these exact dependency deltas and reviewed policy
rules; every other pre-existing dependency payload remains unchanged.
`release/gameplay_scripts.py` binds the two exact both-role script additions
and their expanded corresponding-source scope. The shared generator-output
policy is bound by `release/cobblestone_tuning.py`.
`release/red_white_hat.py` binds the four exact both-role hat payloads and their
scoped sources, including the original PNG bytes without text normalization.
They are not proof that every remote payload is still downloadable.

`curseforge:<project>:<file>` stays a provider metadata locator, never a guessed
CDN URL or a bundled mirror. For optional full-payload verification, acquire the
original bytes through the official metadata download route documented in
[CHECKS.md](CHECKS.md#optional-full-published-pack-preview), verify all descriptor
SHA-256/sizes and metafile hashes, and supply the explicit source map. Neither
assembly nor this task claims a full payload acquisition/install.

## Source ownership and compatibility

- Pack graphs/configuration/policy come only from `pack/`; generated scripts must
  equal their authored templates and each role must have complete index/payload
  closure. [Pack ownership](../pack/README.md) is unchanged.
- `release/inputs/protocol.json` holds the existing wire contract, shared
  legal/tool/source roots and pinned loader identity, **not role graphs** or
  current release hashes. All role rows, dependencies, file lists, current
  release-member sizes/hashes, graph manifest and checksums are derived.
- `release/inputs/compatibility.json` separately binds supported old identities
  to their exact old descriptor hashes. Construction does not read old pack
  contents. The current reconstruction keeps the published starts; a new
  identity also admits exact published v1.2.7, v1.2.8 and v1.2.9. No start or
  older entry route is retired. Existing entry-refresh artifacts remain at their
  original locations.
- `release/inputs/instance.cfg` and `mmc-pack.json` are the exact published
  launcher defaults/hooks/platform metadata. No personal settings or instances
  are exported. `prism-provenance.json` preserves historical authorship, while
  its current member hash list/status are generated.
- The updater and fresh bootstrap are rebuilt from the same exported LF source.
  The v1.2.8 client-only local-file launch warning is the approved runtime
  change; bootstrap protocol, hooks, update consent, checking preference,
  settings/recovery rules and stock tools remain unchanged. Runtime hash and Java source hashes must
  match `updater/PROVENANCE.json`. No automatic provenance repinning is provided.
- Sources/notices retain their original scopes. Hosted runtime references still
  require the twelve exact matching source archives and notices in the release;
  full repository source does not replace scoped GPL/MPL corresponding source.

The one-shot `release/import_build_inputs.py --cache "<baseline cache>"`
documents the import of these missing text inputs. It verifies both full pinned
inventories, copies no graphs or binary bodies, and refuses an existing `inputs/`.
It is **not** a normal refresh command or permission to regenerate expectations.
Regression tests compare its in-memory result to the imported records.

## Outputs and verification

The new stage contains:

- `release-assets/`: the same **21 asset names** as v1.2.7, including complete
  release ZIP, fresh Prism/server setup, source/notices/tools, target, envelope,
  channel and `SHA256SUMS`.
- `candidate/`: expanded complete `release-files.zip`.
- `repository/`: identified LF source with the newly generated checksum list;
  full repository archive deliberately excludes `SHA256SUMS` as before.
- `updater-source/`, `build/`: exported corresponding source and compilation.
- `BUILD-REPORT.json`: snapshot/file/asset identities and explicit acceptance
  limits. It is inspection evidence, **not publication approval**.

`delivery-source.zip` retains the checkout-context `MODLIST.md`.
`release-files.zip` contains a freshly rendered `MODLIST.md` identifying this
build's release and linking to its bundled role definitions. Its README links
directly to that inventory. This adds documentation only: no new top-level release
asset, installed pack payload, dependency or descriptor graph.
Historical assemblers retain their historical document membership and are not the
current mod-list delivery workflow.

Canonical player guides live in `docs/players/`, with shared guarantees/licensing
in `docs/reference/`. Root public paths remain short redirects. Complete assembly
includes the explicit guide set in the release and setup bundles; Prism's entry
provenance hashes its copies. Setup instructions embed the full canonical install
guide. Contributor/maintainer docs remain source-only, linked online from player
entry points. See [export boundaries](README.md#current-export-boundaries).

```text
python -B release/verify_assembly.py --stage "<stage>" --cache "<baseline regression cache>"
python -B release/check.py --cache "<baseline regression cache>" --jdk "<pinned JDK directory>"
```

The first command is the bounded v1.2.7-baseline comparison gate for this release,
not a generic future gameplay-change approval. It checks the fixed baseline
asset inventory, unchanged baseline installed identities/provider definitions,
the exact dependency/script deltas and settings rules documented above,
complete descriptor reachability, all bundled hashes, setup hooks/source pairing
and exact corresponding sources. `test_assembly.py` is mandatory in the routine
suite, builds with only the fourteen cache objects (no predecessor archives), and
executes the newly built bootstrap over loopback.

Additional direct checks bind top-level/nested runtime, source and metadata,
require archive membership to match the baseline plus exported role source,
and require every exported graph member to appear in the descriptor. These do
not use `BUILD-REPORT.json` as an oracle. Negative fixtures live in
`release/tests/test_verification.py` and are discovered by routine local checks.
The historical verifier entry points refuse optimized Python even when imported;
shared archive path checks use explicit failures that survive `-O` and `-OO`.
`verify_contract.py` additionally checks the role graphs directly without
importing the builder or its graph helper: index/member and pack/index hashes,
installed manifests, metafile-to-descriptor locators, exact descriptor edges,
role boundaries, closure and bundled hashes/sizes. Source scopes are compared
with the pinned baseline, source bytes with the full export, and setup/tool
members with their canonical release counterparts.

## Full offline reproducibility qualification

Separate from the faster routine command:

```text
python -B release/qualify.py --snapshot "<source-snapshot.zip>" --sha256 "<snapshot hash>" --cache "<14-object build cache>" --baseline-cache "<baseline regression cache>" --jdk "<pinned JDK>" --output "<NEW external qualification directory>"
```

This builds the identified snapshot twice, independently verifies both stages,
and requires identical SHA-256 inventories for **every** stage file. It then
extracts the first stage's source export outside the checkout, uses the exported
builder to snapshot that archive without Git, rebuilds and verifies it, and
requires identical files again except for explicitly checked snapshot provenance
in `BUILD-REPORT.json`. All 21 release assets must be byte-exact. Differences
fail; they are not normalized away. Output evidence is `QUALIFICATION.json`.
The three builds are intentionally not added to every push/PR.

The routine local command still mandates one complete build, independently corrupted archive
fixtures, source/export checks, and `AssemblyProbe.java`. The latter exercises
the generated full descriptor topology and all bundled bytes through the public
resolver for both roles, replacing all 472 external bodies/hash/size fields
explicitly with tiny original test fixtures. It checks every declared predecessor,
wrong pins and unsupported starts; the unmodified target must refuse unavailable
official payloads. The existing synthetic update/recovery suite also runs against
the generated release's exact predecessor declarations. None of these results is
proof of full official-payload acquisition or actual installation.

Expected differences versus published v1.2.7:

- The 24 body-to-reference conversions and sorted/repinned indexes; all baseline
  payloads except the exact DH replacement remain unchanged. The candidate has
   270 client and 216 server payloads, including the gameplay and hat additions.
- Descriptor role IDs/order/virtual external paths are derived anew; all original
  official identities except DH remain, plus the hosted references and exact
  reviewed additions.
  Graph manifest, target/envelope/channel bindings and release checksums change.
- Full source and pack-customization source archives reflect current source/docs;
   the scoped pack source allowlist adds the gameplay scripts, hat assets and their
   documentation/tests. Updater runtime and corresponding source stay paired.
  Verification binds the eight reviewed production Java changes: controller,
  window, installed state, tool-maintenance gate, Prism entry, config policy,
  TOML helper and exact payload-path admission.
- Fresh bootstrap JAR is the current source-built companion, rather than an old
  inherited JAR with historical unrelated classes. Its matching source is bundled.
  Existing hooks/launcher metadata are byte-exact; the bootstrap transport fixture
  tests the newly built code. Existing entries are not rewritten.
- Stale inherited documents now use their canonical current source:
  release maintenance/tuning text, Prism pack-fixes text, and server pack-fixes,
  entry-refresh and successor text. Provenance member hashes are freshly correct,
  preserving authorship. ZIP
  serialization of the unchanged tool bundle is canonical, not inherited.

Mod/settings/gameplay changes are documented in `pack/README.md` and
`docs/players/pack-fixes.md`; client and server must update together. Full remote-payload
verification and actual Prism/game/server/continuing-world trials remain separate
from automated packaging proof. See [ACCEPTANCE.md](ACCEPTANCE.md) for recorded
passes, owner-approved scope and unperformed/deferred scenarios. The owner chose
portable local checks, not hosted CI; see [CHECKS.md](CHECKS.md).
