# Dedicated-server setup and updates

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document only.
No remote-server access, migration or reset is performed by this package.

Use the approved matched `update-server.cmd` and `updater.jar` beside each other,
OUTSIDE the server directory. Windows and suitable Java 21+ are required.
The command uses JAVA_HOME first, then PATH. Run `--help` for syntax.
Read updater/SERVER-ENTRY.md and updater/SERVER-BACKUP.md before acceptance.

For fresh setup, select an existing empty directory and give explicit JVM/memory
arguments. There is no automatic memory default. Unknown existing servers/worlds
are not automatically adopted or reset. Existing accepted JVM/EULA/launch choices
are preserved; the updater does not accept the EULA or start the server.

For a managed update:

- Stop the server and all writers and keep them stopped. Confirmation is not a
  service/process-exclusion system.
- Select private workspace and backup storage outside the server and public exports.
  Confirm the configured world, all additional dimensions/world roots and external
  launch/tool inputs. Undeclared mod-specific external data is not discoverable by
  a general backup promise.
- Review exact identity, operations, file/key changes, loader/launch choices,
  backup roots and capacity. Blank/wrong input cancels. PATHS, STOPPED and the
  displayed INSTALL/UPDATE action are separate session-only confirmations.
- Every accepted managed update, including same-target updates, requires a completed
  coherent stopped-server backup before loader/payload/config mutation. It covers
  the server and confirmed external roots. Preserve the matching installation,
  private configuration/operator state and world as one recovery set.

The current policy requires a supported relative configured world inside the server
root. Unsupported external configured worlds/launch wrappers/unknown states refuse.
The updater uses pinned official installers and stock packwiz, not a parallel
payload copier. It leaves the server stopped on success AND failure.

After success, verify installed identity, effective settings/resources, JVM/memory,
EULA and launch choice before manually starting. After failure, do not start or
blindly retry; follow RECOVERY-SUPPORT.md and the specific backup's RESTORE.txt.
`--status "<server>"` is offline/read-only; `--recover "<server>"` acknowledges
only verified restored/unchanged/completed state, never restores files itself.

Actual revised official-installer/startup/join, coherent backup and stopped-update
acceptance remain outstanding. Private-server retention versus reset is undecided
and is neither required nor authorized by this delivery preparation.

For this candidate use --channel testing explicitly; see TESTING-CANDIDATE.md.
