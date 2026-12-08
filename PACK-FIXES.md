# Copper Pot JEI label — 1.2.6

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

Personal KubeJS files are preserved. An occupied or edited managed script refuses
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
Full in-game testing is deferred to the owner's live test after publication.
No agent live installation, server restart or world edit is part of this release.
