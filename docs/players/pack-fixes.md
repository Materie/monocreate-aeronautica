# Pack fixes

## Gameplay and quality of life — 1.3.0

Update both client and server and fully restart; `/reload` alone cannot load
the tool-repair and hat startup scripts. Server administrators need the matching new
Server-Setup tools and the normal stopped-server backup before updating.

### Red & White Hat

Craft the hat with four leather:

```text
 L
LLL
```

Wear it in the Curios head accessory slot or its cosmetic column, alongside
your helmet. It blocks Ecliptic Seasons heatstroke while worn, with no armor
or fire-resistance bonus. Carrying it is not enough, and putting it on does not
remove heatstroke you already have.

### Ore processing

Registered Seamless Ores variants gain missing crushing, smelting and blasting
routes where their source ore already has one. Cooking routes also enable
Create's lava-fan bulk processing. Existing routes, yields, chances, cooking
experience and source-recipe stone byproducts are preserved; tuff ores use the
appropriate deepslate source. Zinc cooking already covered by tags is not
duplicated. Mining, Fortune, Silk Touch and world generation are unchanged.
The fix prevents future processing losses; it cannot recover consumed items.

### Tool repairs and renaming

Supported tools are vanilla tools, Ironworks standard tools and paxels, and
Deeper and Darker resonarium/warden tools. Only their valid existing repair
materials are accepted.

| Tool | Whole materials for a nominal full repair | Matching nuggets |
| --- | --- | --- |
| Pickaxe | 2 | 18 |
| Axe | 2 | 18 |
| Sword | 2 | 14 |
| Paxel | 3 | 27 |
| Shovel | 1 | 5 |
| Hoe | 1 | 9 |

Only enough material for the actual damage is consumed. Durability rounds down
once per operation, so repairing a batch can waste less than one-at-a-time use.
Nuggets work for iron, gold, copper, brass, bronze and steel where the matching
ingot is a valid repair material. No diamond fragments or new nugget items.

Covered material repairs and renaming/clearing names on any item require one
level, refunded after successful pickup: the net XP cost is zero, but survival
players at zero levels cannot take the output. The anvil displays a one-level
cost. Previewing/canceling does not grant XP. Enchantments, names unless changed,
components and existing prior-work data are preserved; covered operations do
not increase prior-work penalties. Armor, unlisted tools, item-to-item repairs,
enchantment application/merging and normal anvil breakage remain unchanged.

### Generators and new mods

Create Cobblestone's mechanical generators produce RPM × 0.03 blocks/second
at 20 TPS for cobblestone, stone, basalt, limestone and scoria (7.68 at 256 RPM).
Other settings stay unchanged; custom generator types may override the rate.

Linear Bearing 1.3.5 and Linear Bearings Fix 1.0.3 add Create components.
ClientSort 3.89.2 adds client-side sorting/restocking/bulk transfers; middle-click
sorts by default. Keep its special-container exclusions and choose personal
keybinds/settings as needed. AE2 Utility 1.8.1 improves JEI ingredient transfer
and pattern encoding with AE2; optional addon-dependent features are not
promised, and its old built-in recipe tree is not included.
Distant Horizons is updated to 3.5.0 on both sides; other rendering dependencies
and the policy disabling its client update checker remain unchanged.

### Joining a server

If joining reports an unknown registry key such as
`create:andesite_encased_large_cogwheel`, fully quit Minecraft and relaunch it
before reconnecting. This resolved one observed failure with matching client
and server mod files; the underlying cause remains unresolved. If it persists,
keep both logs and check that both sides have been updated.

The managed script list below applies to this release as well as the
earlier customizations. Personal KubeJS files are not directory-wide managed.

## Copper Pot JEI label — 1.2.6

Original Materie/AI-assisted workaround, 2026-12-08; scoped MIT.

The client supplies the obsolete translation key used by Miner's Delight 1.4.5
as **Copper Pot Cooking**. Farmer's Delight's normal **Cooking** label is left
alone. No recipes, workstation behavior or categories are removed or merged.
English fallback is provided; no new non-English translations are claimed.

The separate label source is bundled into the existing managed client script.
Only that script and its client graph pins change from 1.2.5. Server graphs,
dependencies, updater/source, both setup bundles and admin tools remain identical.
No server upgrade or manual tool refresh is needed. See the original source in
`jei-label-fixes/` inside the pack source archive for reproduction and retirement.
Automated checks passed; visible JEI acceptance awaits the owner's live test.

## JEI cleanup hotfix — 1.2.5

Original Materie/AI-assisted correction, 2026-12-08; scoped MIT.

The 1.2.4 client filter stopped on a recipe-type interface wrapper that did not
expose Java's `Object.equals`. It now compares stable type identifiers instead.
The selected Rhino regression fixture reproduces that precise failure and checks
the corrected script against all 1,044 reviewed pairs and safety cases.

Only the client display script changes. Server graphs, dependencies, the coconut
recipe, updater/source and both setup bundles remain unchanged from 1.2.4.
Existing clients can take the normal update; server admins do not need another
server patch or tool refresh for this hotfix. In-game confirmation is still pending.

## Original 1.2.4 recipe fixes

Original Materie/AI-assisted guidance, 2026-12-07; scoped MIT.
Upstream dependency licenses remain separate.

The client JEI script hides eligible duplicate recipe displays without removing
the underlying recipes. Its 1,044 reviewed hide/keep pairs preserve shapeless
crafting and distinct processing routes. Missing counterparts are left visible.
Disabled foods and existing viewer filtering can reduce the visible change.

The shared server recipe script corrects the coconut pressing output to
`crabbersdelight:coconut_milk`: two coconuts produce 500 mB directly. It retains
the original recipe ID and does not add Hearth & Harvest, bottles or byproducts.

KubeJS 2101.7.2-build.381 and Rhino 2101.2.7-build.85 are installed in both roles.
Better Advanced Tooltips 2101.1.0-build.5 and the JEI script are client-only.
All three dependencies use hash-pinned unchanged official Modrinth downloads;
their binaries are not bundled in these release archives.

Only these exact script destinations are managed:

- `kubejs/client_scripts/monocreate_jei_cleanup.js` — client only.
- `kubejs/server_scripts/monocreate_coconut_milk.js` — both roles.
- `kubejs/server_scripts/monocreate_seamless_ores.js` — both roles, added in 1.3.0.
- `kubejs/startup_scripts/monocreate_tool_repairs.js` — both roles, added in 1.3.0.
- `kubejs/startup_scripts/monocreate_red_white_hat.js` and
  `kubejs/server_scripts/monocreate_hat_recipe.js` — both roles.
- `kubejs/assets/kubejs/models/item/red_white_hat_model.json` and
  `kubejs/assets/kubejs/textures/item/hat_texture_red.png` — both roles.

Personal KubeJS files are preserved. An occupied or edited managed payload refuses
updates rather than silently overwriting it. Keep diagnostics and follow the
normal maintenance/recovery instructions rather than deleting receipts.

The updater retains the 1.2.3 completed-client relocation fix. Fresh setup
bundles contain the rebuilt updater and matching source. Existing corrected
client bootstrap imports refresh that pair before pack preview when checking is
enabled. Server administrators should use the new external Server-Setup tool
bundle; the normal coherent backup and manual restart requirements remain.

Original pack source and its MIT license are in `pack-customization-source.zip`
and `sources/pack-customization-source.zip` inside `release-files.zip`.
Exact dependency identifiers, hashes, upstream source URLs and license scopes
are recorded there in `jei-cleanup/dependencies.json` and the provenance documents.
KubeJS is LGPL-3.0-only, Rhino MPL-2.0, and Better Advanced Tooltips MIT.
The original local MIT notice cannot relicense those dependencies or other mods.
Inherited component/tool notices and matching sources remain included unchanged.

Build, actual Rhino-engine fixtures, scoped stock-packwiz install/update/refusal/
backup checks and read-only role previews are distinct from gameplay acceptance.
The performed gameplay checks and their limits are recorded in the
[release acceptance record](https://github.com/Materie/monocreate-aeronautica/blob/main/release/ACCEPTANCE.md).
No live installation, server restart or world edit is authorized by this guide.
