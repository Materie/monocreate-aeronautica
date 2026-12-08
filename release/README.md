# Reproduce releases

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

Original label assembler/verification work, 2026-12-08; scoped MIT under
`updater/LICENSE`. Use the published 1.2.5 assets as the immutable baseline:

```powershell
python -B release/label.py --base-assets "<downloaded v1.2.5 assets>" --output "<NEW external staging directory>"
python -B release/verify_hotfix.py --release v1.2.6 --stage "<staging directory>" --base-assets "<downloaded v1.2.5 assets>"
```

`baseline-v1.2.5.sha256` pins all inherited assets. The label overlay verifies
the original script, then appends the separate original translation source.
Only the existing managed client script and its pack/index/payload pins change;
all server files, dependencies, updater/source, setup bundles and admin tools
are inherited byte-for-byte. Source exports and coherent release metadata/notes
are refreshed. The hotfix assembler and independent verifier accept explicit
release inputs while retaining their original 1.2.5 defaults.

Run the label, cleanup and actual Rhino fixtures against the assembled client
script, plus the read-only role/bootstrap probes using release v1.2.6 and
predecessor v1.2.5. Packaging validation is not in-game acceptance. The owner
chose publication followed by their own live test; no agent live installation
or world operation is performed.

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
for this release is deliberately left to the owner's post-publication live test.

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
