# Dedicated-server setup and updates

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document.

Use Windows and suitable installed Java 21+. Extract v1.1's **Server-Setup.zip** OUTSIDE
the server directory. Keep its matched `update-server.cmd` and `updater.jar`
together; JAVA_HOME is used before PATH. Run `update-server.cmd --help` for syntax.
Use stable discovery (the default), not `--channel testing`, for normal delivery.
The v1.1 delivery channel selects the unchanged rc3 internal target; admin previews
and installed status therefore identify rc3, not 1.1.
Read SERVER-ENTRY.md and the included source's SERVER-BACKUP.md.

Fresh setup requires an existing empty target and explicit JVM/memory arguments.
There is no automatic memory default, EULA acceptance or server start.
Dedicated gameplay was tested at 6 GiB; 16 GiB preservation was a synthetic
settings fixture, not a runtime sizing recommendation.
Unknown existing servers/worlds are not automatically adopted or reset.

For every managed update, including same-target updates:
- Stop the server and all writers, and keep them stopped. Confirmation is not
  automatic process/service exclusion.
- Select private workspace and backup paths outside the server/public exports.
  Confirm the world, additional dimension/world roots and external launch/tool inputs.
- Budget space on **every involved volume** for the full coherent backup, retained
  `.mca` history, downloads and expansion, installer workspace and affected/loader
  preimages. Backup capacity checks do not reserve space for later installation.
  No automatic pruning or universal disk-full prevention is provided.
- Review the frozen identity, operations, settings and backup roots. PATHS, STOPPED
  and INSTALL/UPDATE are separate session-only confirmations; blank/wrong input cancels.
- A complete coherent stopped-server backup must precede update mutation. Keep
  world, matching installation, private settings/operator state and confirmed
  external roots together as one recovery set.

Configured worlds currently require a supported relative path inside the server.
Unsupported wrappers/external configured worlds/unknown states refuse. Mod-specific
external data must be identified by the administrator; it cannot all be auto-discovered.
Pinned official installers and stock packwiz perform installation.
Existing accepted JVM, EULA and launch choices are preserved.

The server remains stopped on success and failure. After verified success, check
identity, effective settings/resources, launch choices and EULA before manually
starting. On failure preserve diagnostics/backups and follow RECOVERY-SUPPORT.md.
`--status "<server>"` is offline/read-only; `--recover "<server>"` acknowledges
verified state but does not restore files.

Disposable dedicated startup/join/gameplay and stopped-update/backup/manual
recovery/restart passed within RELEASE-NOTES.md's scope. No production/private-world
migration, reset, remote access or full-world restore is implied by delivery.
