# Maintainer workflows

- [Complete source builds](../../release/BUILD.md): canonical snapshot, acquisition,
  offline assembly, independent verification and repeat/export-rebuild qualification.
- [Routine local checks](../../release/CHECKS.md): pinned public inputs, commands,
  coverage and explicit test limits.
- [Manual acceptance](../../release/ACCEPTANCE.md): changed-area smoke scope,
  actual results and explicit owner deferrals; not an exhaustive every-release checklist.
- [Changelog and publication workflow](releasing.md).
- [Pack source ownership](../../pack/README.md) and [updater build](../../updater/README.md).
- [Export boundaries](../../release/README.md#current-export-boundaries),
  [license/source scopes](../reference/licenses.md) and
  [behavior guarantees](../reference/guarantees.md).

Focused build/check/acceptance documents stay beside their code under `release/`;
they are not duplicated here. Historical assemblers are reproduction tools only,
not the normal release workflow or standing publication authority.
