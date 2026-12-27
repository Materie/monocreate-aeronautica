# Contributing safely

## Boundaries and review

- Inspect the checkout and preserve unrelated changes, including untracked work.
  Keep changes scoped; do not casually move or delete historical support files.
- Preserve pinned dependencies, gameplay, settings ownership, supported client/server
  update routes, stable/testing separation, licenses, notices and corresponding source.
  Dependency upgrades and retirement of old update methods need separate owner review.
- **Each substantive removal of coverage, weakening of assertions, or change to
  expected behavior requires explicit owner approval with justification.**
  Adding tests and behavior-preserving test maintenance do not automatically need
  that approval. Do not bypass checks to obtain a pass.
- These instructions do not authorize publication, repository-settings changes,
  live installation, world operations, or deletion of someone else's work.

## Development and baseline checks

Use Python 3.11+, a local JDK 21 and Node for the existing offline checks.
Use `python -B` to avoid bytecode caches and never use `python -O` with verifiers:
their assertions are part of the checks. Some checks require exact published
assets and pinned third-party tools; verify their checksums before execution.

Routine regression command (requires the public baseline cache):

```text
python -B release/check.py --cache "<external cache>" --jdk "<JDK 21 directory>"
```

See [routine checks](release/CHECKS.md) for exact inputs, coverage and acceptance
boundaries. Add `--fetch-test-inputs` once to acquire pinned test-only libraries.
The same guide documents [portable local reproduction](release/CHECKS.md#portable-local-reproduction)
and public input acquisition. Keep [manual acceptance](release/ACCEPTANCE.md)
separate from automated passes.
Checks and pinned input/acquisition instructions are kept in source so another
maintainer or machine can run the same suite. No GitHub Actions workflow is
shipped; adding hosted automation needs separate owner review. Do not reduce
the local suite merely because checks are not hosted.
Smaller development checks:

```text
python -B -m unittest discover -s pack/jei-cleanup/tests -v
python -B -m unittest discover -s pack/jei-label-fixes/tests -v
node pack/recipe-fixes/tests/recipe.cjs
```

Start with the [maintainer workflows](docs/maintainers/README.md).
See [release checks](release/README.md), [updater build guidance](updater/README.md)
and [pack source guidance](pack/README.md) for component-specific prerequisites.
The [behavior guarantees](docs/reference/guarantees.md) and routine check guide
identify preserved routes, verified inputs and unperformed acceptance checks.
An automated fixture pass is not evidence of actual game/server or continuing-world acceptance.
Choose additional manual tests for changed behavior rather than replaying every
unchanged mod, historical route or block-persistence scenario. Keep unperformed
results/deferrals explicit; do not remove automated coverage to shorten the work.

Keep installations, worlds, downloaded dependencies, caches and generated output
outside this repository. Use new disposable external staging directories, never
live instances. Do not commit credentials, logs, personal paths or private fixtures.
Ignore rules are safeguards, not permission to keep an installation here; there
are deliberately no blanket ZIP/JAR/TOML/data ignores that could conceal required
metadata, fixtures, notices or corresponding source.

## Local guidance, planning and line endings

`AGENTS.md` (at any depth) and `.local-notes/` are ignored local aids, not tracked
contributor policy. Only `AGENTS.md` is currently designated as local AI guidance;
confirm additional filenames with the owner before adding ignore rules.
Local planning is temporary. Put durable behavior requirements in maintained
tracked documentation and tests, not historical decision archives or local notes.
The cleanup tracker and task documents are also temporary, non-private execution
evidence, not permanent project policy.

`.gitattributes` selects LF for text, including PowerShell, and CRLF working
copies for Windows `.cmd`/`.bat` launchers. Do not mass-normalize existing files.
Existing working copies may retain older endings; byte-exact updater reproduction
currently requires the verified exported LF source described in the baseline.

**Hygiene rules alone do not define packaging.** Follow the explicit
[export boundaries](release/README.md#current-export-boundaries); contributor and
planning files are not player documents. Do not assemble or publish on assumptions
about root files or Git ignores.
