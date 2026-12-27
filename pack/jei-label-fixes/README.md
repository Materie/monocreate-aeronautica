# Copper Pot JEI label

Original Materie/AI-assisted source, 2026-12-08; MIT under
[`../jei-cleanup/LICENSE`](../jei-cleanup/LICENSE). No upstream code is copied.

Miner's Delight 1.4.5 calls Farmer's Delight's
`TextUtils.getTranslation("jei.cooking")`, yielding
`farmersdelight.jei.cooking`. Farmer's Delight 1.3.4 instead translates
`jei.farmersdelight.cooking`. The original client script supplies the obsolete
key as **Copper Pot Cooking**, leaving the valid Cooking key alone.
The subtitle, four-input recipe subset, cup outputs and workstation are unchanged.
This is a translation-key override, not a category-specific API: any other
integration requesting the same obsolete key will receive the same label.

The pinned KubeJS 2101.7.2-build.381 exposes client-only
`ClientEvents.lang('en_us', ...)` and `LangKubeEvent.add(namespace, key, value)`.
The explicit `farmersdelight` namespace generates that mod's English language
asset. English fallback supplies the label when another language lacks this key;
no translations into other languages are claimed.

## Delivery

Keep label source separate, but append it to the **unchanged published 1.2.5
client script** at its already-managed destination:
`kubejs/client_scripts/monocreate_jei_cleanup.js`.
This intentionally refines the separate-destination plan: a new script path
would require new updater support for no gameplay benefit. Neither updater nor
server upgrade is needed. No new dependency or enabled resource pack is required.
Current complete releases render this source into the tracked role script through
`release/pack_source.py` and use the snapshot-based `release/assemble.py` workflow.

Obtain official [v1.2.5 `release-files.zip`](https://github.com/Materie/monocreate-aeronautica/releases/download/v1.2.5/release-files.zip):

```powershell
python -B pack/jei-label-fixes/build.py --base-archive "<v1.2.5 release-files.zip>" --output "<NEW external staging directory>"
python -B -m unittest discover -s pack/jei-label-fixes/tests -v
node pack/jei-label-fixes/tests/label.cjs pack/jei-label-fixes/client-script.js "<stage>/client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js"
node pack/jei-cleanup/tests/viewer.cjs "<stage>/client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js" pack/jei-cleanup/hide-pairs.tsv
```

The builder pins the official archive and original script SHA-256, checks graph
closure, and permits only the client script and its pack/index/payload pins to
change. Dedicated graph bytes remain identical. Outputs omit release descriptors:
this is not a new release or a mutation of 1.2.5. Future release assembly must
include this source, coherent target/envelope/channel pins and normal verification.
The superseded one-off 1.2.6 release assembler is available in Git history and
published 1.2.6 full source, not maintained as a current command. See
[`../../release/BUILD.md`](../../release/BUILD.md) for complete-source assembly.

## Acceptance and retirement

Automated fixtures establish script registration, exact key scope, repeatable
language events and unchanged recipe-cleanup behavior, not visible JEI acceptance.
In an isolated client check the Copper Pot tab reads **Copper Pot Cooking**,
normal Farmer's Delight remains **Cooking**, recipes and transfer behave as before,
and the label survives resource reload/reconnect. Do not use a live world merely
to complete this check.

Recheck upstream when upgrading Miner's Delight/Farmer's Delight. Remove the
workaround when the obsolete key is no longer requested. No JAR patch, server
script, world edit, commit, installation or publication is performed here.
