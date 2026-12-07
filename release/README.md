# Reproduce the 1.2.4 release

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
