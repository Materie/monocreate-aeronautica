# 1.2.5 — JEI cleanup hotfix

## Fixed

- Fix JEI cleanup failing to hide duplicate crafting and crushing entries in
  1.2.4. An incorrect recipe-type comparison stopped the display filter before
  it could hide any recipes.

## Updating

**Client-only hotfix.** Close Minecraft, enable update checking, launch normally
and accept 1.2.5. No reinstall or manual script editing is needed.

Servers and server admin tools can remain on 1.2.4. The updater, setup bundles,
dependencies, server files and coconut-milk recipe fix are unchanged.

The reported failure is reproduced by the regression test, and the corrected
script passes the selected Rhino engine's interface-wrapper tests. In-game
confirmation remains pending the owner's live test.
