# 1.2.9 — Client startup hotfix

## Fixed

- Fix the client startup crash introduced in 1.2.8 by disabling MezzConfig GUI's
  automatic discovery of other mods' native configs. JEI's in-game configuration
  remains available.
- Apply the workaround to pack defaults and saved GUI preferences, preserving
  unrelated settings. Native-config discovery stays disabled while this
  compatibility workaround is required.

## Updating

**Client-only hotfix; no server patch is needed.** Accept the update through the
normal pack updater. No manual config edit or mod replacement is required.

Mod versions, maps, recipes, server files and Distant Horizons' update policy
are unchanged from 1.2.8.

The owner verified that the local workaround reaches the main menu, joins the
unchanged server and opens JEI's configuration screen. Automated delivery and
policy regression results are recorded separately; this is not a claim of
exhaustive gameplay testing.
