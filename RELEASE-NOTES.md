# 1.2.3 — Client installer rename fix

This patch fixes the client installer losing track of an installed pack after
renaming its instance. No server update is needed.

## Changes

- Fix completed instances appearing uninstalled after their folder is renamed,
  moved or copied.
- Show a verification error instead of “Not installed” when installation state
  cannot be verified.
- Preserve installed-file verification and interrupted-update recovery safeguards.
- Leave all mods, settings and server files unchanged from 1.2.2.
