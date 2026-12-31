# Pack source

Original Materie/AI-assisted source, 2026-12-07.

[JEI recipe cleanup](jei-cleanup/README.md) contains the reviewed KubeJS client
rules and a reproducible packwiz overlay builder based on published v1.2.3.
[Copper Pot JEI label](jei-label-fixes/README.md) adds a client-only translation
overlay based on published v1.2.5, without changing server files or the updater.

## Complete role definitions

`client-integrated/` and `dedicated-server/` start from the verified v1.2.7 pack,
with the exact reviewed additions and DH upgrade documented below. Each role has its own complete `pack.toml`,
`index.toml`, exact dependency metafiles, scripts and `payloads.tsv`. Role
membership is explicit; do not derive server membership from a mod's `side`.
Historical pack names and versions are deliberately preserved (client v1.2.6,
server v1.2.4); these labels are not the enclosing release version.

The only representation change from the published graphs is replacing bundled
component JAR/ZIPs with `.pw.toml` references to their exact existing hosted
assets. Installed filenames, hashes and role membership are unchanged.
Indexes are sorted and repinned accordingly. Apart from the explicit DH upgrade,
pre-existing metafiles (including provider IDs/versions) and scripts remain
byte-identical; payload manifests additionally bind the reviewed new files.
There are no mod JARs or third-party dependency bodies here.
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

## v1.2.9 client startup hotfix

`selected-policy.mca` disables only
`integrations.enableNativeConfigDiscovery` in both MezzConfig GUI client files:
`config/mezz_config_gui/client/default/mezz_config_gui.ini` and
`config/mezz_config_gui/client/mezz_config_gui.ini`. The latter can override pack
defaults, so both are covered. Other GUI preferences remain player-owned.

The matching updater adds a bounded `mezz-ini` boolean merge; these files are
not TOML (their enums and ranges are unquoted). They are not whole-file managed
payloads. Missing files receive the minimal section/key; existing comments,
layout and unrelated values are preserved. Dedicated rules never read/write them.
`release/client_startup.py` binds the exact policy delta. No dependency or role
graph bytes change from v1.2.8.

The owner verified the default-file workaround reaches the main menu, joins
the unchanged server and opens JEI configuration. Map/waypoint and DH prompt
checks below remain separate; no exhaustive gameplay result is claimed.

## Client inventory operations

The client role includes ClientSort 3.89.2 for NeoForge 1.21.1, pinned from
[Modrinth](https://modrinth.com/mod/clientsort/version/2c4hM8Ut).
It adds sorting, fill-stacks, restocking matching items and bulk transfer.
The existing Cloth Config 15.0.140 satisfies its configuration dependency;
no dependency upgrade is needed. `release/client_sort.py` binds the exact
addition and descriptor inputs. The dedicated-server graph is unchanged:
client-side operations work without installing server acceleration.

Settings and keybinds remain player-owned. Upstream defaults use middle-click
to sort; right-click a trigger button to open the inventory editor.
Leave upstream container exclusions intact, especially for Create toolboxes and
specialized storage. In-game acceptance remains required for normal/double chests,
modded storage, button/keybind interaction with Mouse Tweaks and Applied Sorting,
and item-count/component preservation in single-player and on an unchanged server.

## Linear Bearing

Both roles include Create: Linear Bearing 1.3.5 and Linear Bearings Fix 1.0.3
from Modrinth for NeoForge 1.21.1. The existing Create 6.0.10, Sable 2.0.6,
Aeronautics 1.3.2 (bundling Simulated) and NeoForge 21.1.266 remain pinned.
`release/linear_bearings.py` binds the exact additions and verified artifact pins.
The pack references the official downloads rather than redistributing the JARs;
Modrinth lists Apache-2.0, while both JAR manifests say All Rights Reserved.

In-game acceptance remains required on client and dedicated server: join with
matching mods, craft/place/use and reload a linear-bearing mechanism, and check
that breaking a Bubble Gum Block drops it without a server crash.

## Editable versus generated

### Both-role gameplay scripts

`recipe-fixes/monocreate_seamless_ores.js` and
`tool-repairs/monocreate_tool_repairs.js` are authored source. Identical installed
copies in both roles are generated at their server-script and startup-script
paths respectively. `release/gameplay_scripts.py` binds their exact reviewed
SHA-256 identities and scoped source additions; source edits require explicit
review and matching pins, not automatic expectation regeneration.
The matching updater admits only these exact paths, not personal script folders.
See [player behavior](../docs/players/pack-fixes.md) and
[repair implementation](tool-repairs/README.md). Gameplay acceptance is separate.

### Red & White Hat

`hats/` holds the authored KubeJS registration, Curios head renderer, leather
recipe and supplied Blockbench model/texture. All four installed payloads are
generated identically in both roles and pinned by `release/red_white_hat.py`.
The renderer is registered only on clients during `StartupEvents.postInit`,
after item registration (`init` is too early in the pinned KubeJS build).
It uses the model's `head` transform,
and leaves every exported display setting and UV unchanged.
The existing Curios `head` slot accepts the hat, including its cosmetic column.

The item has the `eclipticseasons:heat_protective_helmets` tag, but pinned Ecliptic
Seasons 0.15.5.1 scans armor only. The startup bridge denies just
`eclipticseasons:heat_stroke` for server players wearing this exact item in an
active Curios head or cosmetic-head slot. It grants no armor or fire resistance,
does not cure an already active effect, and stops protecting immediately when
removed. Holding/carrying the hat does not protect.
See [asset provenance](hats/PROVENANCE.md) and [player instructions](../docs/players/pack-fixes.md#red--white-hat).
Run `node pack/hats/tests/hat.cjs`; pinned-Rhino and source/packaging checks are
included in the routine suite. In-game visuals and heatstroke acceptance remain
separate in the [acceptance record](../release/ACCEPTANCE.md).

### Coordinated Distant Horizons and AE2 Utility

Both roles now use Distant Horizons 3.5.0 and AE2 Utility 1.8.1 from Modrinth
for NeoForge 1.21.1. `release/dh_ae2.py` binds the exact 3.4.0-to-3.5.0
replacement, AE2 Utility addition and verified artifact identities.
The existing AE2 19.2.18, client JEI 19.70.0.469 and NeoForge 21.1.266 satisfy
AE2 Utility's declared requirements; no extra integration mods are added.
DH excludes SSRD through 1.8.6; the pack retains SSRD 1.8.7 and its existing
Iris/Sodium versions. Declared requirements are not runtime compatibility proof.

Update client and server together. The selected smoke checks do not individually
certify distant terrain rendering with/without shaders, LOD delivery, existing
DH settings/LOD data or every JEI/AE2 transfer and pattern-encoding interaction;
see the [acceptance record](../release/ACCEPTANCE.md) for scope and limits.
AE2 Utility's built-in recipe tree was removed upstream; optional
upload features requiring other addons are not promised by this pack.
The existing client-only DH updater policy remains unchanged.

### v1.2.8 client QoL delta

The client graph now adds Xaero's Minimap 26.6.0, Xaero's World Map 1.47.0
and MezzConfig GUI 0.5.5 (upstream beta), all from Modrinth for NeoForge 1.21.1.
The maps bundle XaeroLib 1.7.3. GUI 0.5.5 requires MezzConfig >=0.6.3 and uses
the existing 0.6.11; GUI 0.7.1 would require a separate library compatibility
review. Dedicated-server graph bytes and all existing dependencies are unchanged.

`selected-policy.mca` adds a client-only **mixed** TOML rule for
`config/DistantHorizons.toml`, setting
`client.advanced.autoUpdater.enableAutoUpdater` and `enableSilentUpdates` to
false on fresh installs and updates. Other DH settings remain player-owned.
Do not put the entire DH configuration into the managed payload graph.

`release/client_qol.py` records the exact reviewed additions. The baseline
comparison removes only these exact definitions/payload rows before applying
all existing baseline assertions; it permits only the exact added DH policy rule
and the separately bound v1.2.9 client startup rules.
No published baseline/checksum expectations are regenerated.

The original v1.2.8 client-only patch retained DH 3.4.0 and did not include
AE2 Utility. The coordinated changes above supersede that deferral and require
both roles to update.

Pending in-game checks: join an unchanged server, open both maps/create a
waypoint, edit JEI settings through the GUI without restarting, and confirm no
DH update prompt after updating an existing config that had checking enabled.
Automated graph/policy checks do not claim those runtime results.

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
