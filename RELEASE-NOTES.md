# 1.2.7 — Clearer patcher feedback

## Fixed

- Show a discovered release immediately, then explain that compatibility and
  release-file verification are still in progress. Update is enabled only after
  verification succeeds; unchanged Play remains available where eligible.
- Keep the target version visible while installing an accepted update.
- Use matching short release IDs, such as `v1.2.6` and `v1.2.7`, in both version cards.

## Updating

**Patcher-only fixes.** With startup checking enabled, current bootstrap-based
Prism instances pick up the new patcher when launched normally. No reinstall,
reimport or manual JAR replacement is needed. Disabled checking also disables
automatic patcher refresh; enable it and relaunch if necessary.

Mods, recipes, settings, launcher hooks and client/server payloads are unchanged
from 1.2.6. Existing servers need no upgrade. Fresh setup bundles include the
matching rebuilt patcher and source. Older installations without the current
bootstrap still need their documented entry-refresh procedure.

The underlying release downloads and verification are unchanged; this improves
feedback, not download speed. Validation covers automated controller regressions,
packaging, matching-source rebuild and the bootstrap update path, not live gameplay.
