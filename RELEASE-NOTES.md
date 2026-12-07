# 1.2.4 — Recipe fixes and cleaner JEI

## Added

- KubeJS support and its required dependencies on client and server for pack
  customization; JEI cleanup remains client-only.

## Changed

- Reduce duplicate JEI crafting and crushing entries, especially from Create: Food,
  while keeping the simpler crafting entries and distinct automation routes visible.
  Recipes themselves remain available and unchanged by the display cleanup.

## Fixed

- Fix Create pressing two Crabber's Delight coconuts into 500 mB of coconut milk
  directly, without glass bottles or an additional food mod.

## Updating

Both client and server should update for the coconut-milk correction. Clients
with the corrected bootstrap can enable update checking and launch normally;
there is no need to reinstall or replace an existing instance.

Server administrators should extract this release's `Server-Setup.zip` into a
new tool directory **outside the server folder**, then use its updater to update
the existing managed server with the usual stopped-server confirmation and backup.
Older admin tools may refuse the new managed script paths; do not bypass that check.

No world migration or regeneration is performed. Automated and scoped installer
checks passed; full in-game acceptance remains pending the owner's live test.
