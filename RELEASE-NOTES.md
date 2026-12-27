# 1.2.8 — Client quality of life

## Added

- [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) 26.6.0 and
  [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map) 1.47.0 by xaero96,
  sourced from Modrinth. Both are client-only additions to this pack.
- MezzConfig GUI 0.5.5 (upstream beta) for editing JEI settings in game,
  using the existing MezzConfig library.

## Fixed

- Disable Distant Horizons' startup update checker and silent updates.
  The pack manages mod versions; other personal DH settings are preserved.

## Changed

- Clients with locally changed or removed pack files can explicitly choose
  **Launch anyway** after a warning. This does not repair files, accept an
  update, or bypass interrupted-update, recovery, launcher or receipt checks.

## Updating

**No server patch is needed.** Update your client through the normal pack
updater. Current bootstrap-based Prism entries also receive the matching
updater when startup checking is enabled; no manual JAR replacement is needed.
Older entries retain their documented entry-refresh route.

Dedicated-server mods, recipes and loader are unchanged. Distant Horizons
remains at 3.4.0 on both sides; its 3.5.0 upgrade and AE2 Utility (which requires
both client and server) are deferred to a later coordinated patch.

Automated regression and packaging checks passed. Pre-release in-game smoke
testing is explicitly deferred by the owner in favor of testing after
publication; no live gameplay result is claimed.
