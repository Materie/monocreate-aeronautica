# Pack source

Original Materie/AI-assisted source, 2026-12-07.

[JEI recipe cleanup](jei-cleanup/README.md) contains the reviewed KubeJS client
rules and a reproducible packwiz overlay builder based on published v1.2.3.
[Copper Pot JEI label](jei-label-fixes/README.md) adds a client-only translation
overlay based on published v1.2.5, without changing server files or the updater.

## Complete role definitions

`client-integrated/` and `dedicated-server/` describe the verified v1.2.7 pack,
not a dependency refresh. Each role has its own complete `pack.toml`,
`index.toml`, exact dependency metafiles, scripts and `payloads.tsv`. Role
membership is explicit; do not derive server membership from a mod's `side`.
Historical pack names and versions are deliberately preserved (client v1.2.6,
server v1.2.4); these labels are not the enclosing release version.

The only representation change from the published graphs is replacing bundled
component JAR/ZIPs with `.pw.toml` references to their exact existing hosted
assets. Installed filenames, hashes and role membership are unchanged.
Indexes are sorted and repinned accordingly. All pre-existing metafiles
(including provider IDs/versions), scripts and payload manifests remain
byte-identical. There are no mod JARs or third-party dependency bodies here.
Separately hosted components are **not** consolidated into this repository.
Keep their exact corresponding-source assets and scoped notices pinned by
[`HOSTED-COMPONENTS.json`](../HOSTED-COMPONENTS.json) with runtime distribution;
references do not waive GPL/MPL/other obligations or grant a blanket license.
See [license/source scopes](../docs/reference/licenses.md).

`selected-policy.mca` is the exact pack-owned selected settings policy, including
the encoded BetterF3 seed bytes. Do not copy seed files into the always-managed
graph: seeding versus enforcement and operator/player ownership are significant.
Other managed defaults/ownership rules remain authored in the existing
[`ConfigPolicy.java`](../updater/ConfigPolicy.java) and its `Required*` helpers
and covered by the routine safety tests. No independent configuration files were
present in either published role graph. The historical
`updater/selected-policy.mca` is only the minimal profile fixture shipped with
the updater source; it lacks this pack's BetterF3 rule and is not the editable
full-pack policy. This is source, not an installation.

## Editable versus generated

- Root [`MODLIST.md`](../MODLIST.md) is a generated, browsable development-checkout
  inventory, not another editable manifest. After reviewed definition/index changes,
  run `python -B release/mod_list.py`; `python -B release/mod_list.py --check`
  refuses missing/stale output without writing or downloading anything.
  Only indexed mods are listed; membership comes from the explicit role indexes,
  not `side`. Missing optional metadata is marked unavailable. Markdown only;
  no JSON consumer/output is currently needed.
- Edit dependency `.pw.toml` definitions in the explicit role that owns them.
  Identical role copies are intentional; there is no shared-overlay framework.
- The editable viewer source is `jei-cleanup/client-script.js.in` plus
  `jei-cleanup/hide-pairs.tsv`; labels are authored in
  `jei-label-fixes/client-script.js`. The combined role script is generated.
- The editable recipe source is `recipe-fixes/monocreate_coconut_milk.js`.
  Both role copies are generated; do not edit them independently.
- `index.toml` hashes and the `pack.toml` index hash are generated. The other
  `pack.toml` fields and the selected settings policy are authored source.
- `payloads.tsv` pins installed bytes, not metafile bytes. It is deliberately
  **not** automatically repinned: any intended payload change needs explicit
  review and matching manifest updates. No dependency upgrades are part of this
  import.

From the repository root, with Python 3.11+:

```text
python -B release/pack_source.py --refresh
python -B release/pack_source.py --cache "<external verified cache>"
```

Refresh renders the authored scripts and deterministically repins the existing
index entries. It refuses incomplete payload closure before writing; it does not
discover/admit dependencies or automatically rewrite payload identities. To add
an intentionally reviewed file, explicitly add its index entry and payload row.
The second command independently reads the checksum-bound published baseline
and requires unchanged payloads, definitions, scripts, settings policy and role
membership, allowing only the documented bundled-to-reference conversion and
index serialization. It also checks generated-copy equality and corresponding
source pins. Baseline changes require review, not expectation regeneration.
Cache acquisition and the mandatory routine command are in
[`release/CHECKS.md`](../release/CHECKS.md).

`release/pack_source.py --import-baseline --cache "<external verified cache>"`
documents the one-shot import; it verifies both complete baseline inventories
before extraction and refuses existing destinations. It is not a normal edit
command. The original overlay builders remain for historical reproduction.
No current source reconstruction needs predecessor pack definitions; downloads
still require the exact official/component payloads referenced by the metafiles.
Normal release assembly reads these definitions through an explicitly identified
source snapshot; see [`release/BUILD.md`](../release/BUILD.md). Historical builders
remain available but are not the normal complete-source assembly command.

The full role definitions, policy and check helper belong to full repository
source exports. The historical `pack-customization-source.zip` allowlist remains
scoped to the customizations, not these dependency graphs. Generated installs,
caches and staged releases must remain external.
