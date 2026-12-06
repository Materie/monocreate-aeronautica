/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Local stopped-server copies only; no downloader, process manager or automatic restore.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Coherent full-installation backup. Inventories contain PRIVATE absolute paths. */
public final class ServerBackup {
    private ServerBackup() {}
    public record Request(Path server, Path destination, List<Path> confirmedWorlds,
            List<Path> externalInputs, List<Path> publicRoots, boolean pathsConfirmed) {
        public Request {
            confirmedWorlds = List.copyOf(confirmedWorlds);
            externalInputs = List.copyOf(externalInputs);
            publicRoots = List.copyOf(publicRoots);
        }
    }
    public record Progress(String stage, String source, long copied, long total) {}
    @FunctionalInterface public interface Listener { void progress(Progress progress); }
    public record Receipt(Path directory, String inventoryHash, long bytes, long files) {}
    private record Entry(int root, String path, boolean directory, long size, long modified, String hash) {}
    private record Plan(List<Path> roots, List<Entry> entries, long bytes) {}
    /** Package-private fault seams; production always uses real capacity and Files.copy. */
    interface IO {
        default long usable(Path p) throws IOException { return Files.getFileStore(p).getUsableSpace(); }
        default void copy(Path from, Path to) throws IOException {
            Files.copy(from, to, StandardCopyOption.COPY_ATTRIBUTES);
        }
    }
    public static final class Gate {
        private final Request request;
        private final BooleanSupplier stopped, cancelled;
        private final Listener listener;
        private final IO io;
        public Gate(Request request, BooleanSupplier stopped, BooleanSupplier cancelled, Listener listener) {
            this(request, stopped, cancelled, listener, new IO() {});
        }
        Gate(Request request, BooleanSupplier stopped, BooleanSupplier cancelled, Listener listener, IO io) {
            this.request = request; this.stopped = stopped; this.cancelled = cancelled;
            this.listener = listener; this.io = io;
        }
        /** Confirmation suppliers must be session-local, default false, not persisted approvals. */
        public Receipt complete(Path server) throws IOException {
            check(server.toRealPath().equals(real(request.server())), "Backup gate belongs to another server");
            check(stopped.getAsBoolean(), "Server shutdown confirmation required (default Cancel)");
            Receipt receipt = copy(request, cancelled, listener, io);
            check(stopped.getAsBoolean(), "Shutdown confirmation withdrawn; do not mutate");
            return receipt;
        }
    }
    private static void check(boolean value, String why) throws IOException {
        if (!value) throw new IOException(why);
    }
    private static void cancel(BooleanSupplier cancelled) throws IOException {
        if (cancelled.getAsBoolean()) throw new IOException("Backup cancelled; server update blocked");
    }
    private static void emit(Listener listener, String stage, Path source, long copied, long total) {
        if (listener != null) listener.progress(new Progress(stage, source.toString(), copied, total));
    }
    /** Reject symlinks, junctions and resolved aliases rather than accidentally omitting their targets. */
    private static Path real(Path input) throws IOException {
        Path absolute = input.toAbsolutePath().normalize();
        Path cursor = absolute.getRoot();
        for (Path part : absolute) {
            cursor = cursor.resolve(part);
            var a = Files.readAttributes(cursor, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            check(!a.isSymbolicLink() && !a.isOther(), "Linked/special path needs explicit nonlinked input: " + cursor);
        }
        Path resolved = absolute.toRealPath();
        check(resolved.equals(absolute), "Resolved path alias refused: " + absolute);
        return resolved;
    }
    private static boolean overlap(Path a, Path b) { return a.startsWith(b) || b.startsWith(a); }
    /** Derive vanilla's actual level-name; confirmed list must also cover mod-specific external roots.
     * Full recursive server/world copies include ordinary dimensions and their modded subfolders.
     */
    public static Path configuredWorld(Path server) throws IOException {
        Path root = real(server), properties = root.resolve("server.properties");
        check(Files.isRegularFile(properties, LinkOption.NOFOLLOW_LINKS), "Missing server.properties");
        real(properties);
        Properties p = new Properties();
        try (var in = Files.newInputStream(properties)) { p.load(in); }
        String name = p.getProperty("level-name", "world");
        check(!name.isBlank(), "Empty level-name");
        return real(root.resolve(name));
    }
    private static Plan plan(Request r, BooleanSupplier cancelled, Listener listener) throws IOException {
        check(r.pathsConfirmed(), "Confirm actual world/dimension and external loader/launch roots");
        Path server = real(r.server()), destination = real(r.destination());
        check(Files.isDirectory(server) && Files.isDirectory(destination), "Server/destination must exist as directories");
        Path configured = configuredWorld(server);
        List<Path> worlds = new ArrayList<>();
        for (Path w : r.confirmedWorlds()) {
            Path path = real(w); check(Files.isDirectory(path), "World root is not a directory");
            worlds.add(path);
        }
        check(worlds.stream().anyMatch(configured::startsWith), "Confirmed worlds omit configured level-name");
        List<Path> roots = new ArrayList<>(List.of(server));
        for (Path w : worlds) addRoot(roots, w);
        for (Path input : r.externalInputs()) addRoot(roots, real(input));
        for (Path root : roots) check(!overlap(root, destination), "Backup destination overlaps source: " + root);
        for (Path p : r.publicRoots())
            check(!overlap(real(p), destination), "Backup destination overlaps public output");
        List<Entry> entries = scan(roots, server, cancelled, listener);
        long bytes = 0;
        try { for (Entry e : entries) bytes = Math.addExact(bytes, e.size); }
        catch (ArithmeticException e) { throw new IOException("Backup size overflow", e); }
        return new Plan(List.copyOf(roots), entries, bytes);
    }
    private static void addRoot(List<Path> roots, Path path) {
        if (roots.stream().anyMatch(path::startsWith)) return;
        roots.removeIf(p -> p.startsWith(path)); roots.add(path);
    }
    private static String hash(Path p, BooleanSupplier cancelled) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(p)) {
                byte[] buffer = new byte[1024 * 1024]; int n;
                while ((n = in.read(buffer)) != -1) { cancel(cancelled); digest.update(buffer, 0, n); }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static List<Path> ephemeralLocks(Path server) {
        return List.of(server.resolve(InstallState.DIR + "/update.lock"),
                server.resolve(ToolMaintenance.DIR + "/session.lock"));
    }
    private static List<Entry> scan(List<Path> roots, Path server, BooleanSupplier cancelled, Listener listener) throws IOException {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < roots.size(); i++) {
            final int index = i; Path root = roots.get(i);
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                private void add(Path p, BasicFileAttributes a) throws IOException {
                    cancel(cancelled); real(p);
                    check(a.isDirectory() || a.isRegularFile(), "Special file refused: " + p);
                    if (ephemeralLocks(server).contains(p)) {
                        check(a.isRegularFile() && a.size() == 0, "Unexpected nonempty/nonfile cooperative lock");
                        return; // Held Windows byte-range lock is not restorable state.
                    }
                    emit(listener, "inventory", p, 0, 0);
                    entries.add(new Entry(index, root.relativize(p).toString(), a.isDirectory(),
                            a.isDirectory() ? 0 : a.size(), a.lastModifiedTime().toMillis(),
                            a.isDirectory() ? "-" : hash(p, cancelled)));
                }
                public FileVisitResult preVisitDirectory(Path p, BasicFileAttributes a) throws IOException {
                    add(p, a); return FileVisitResult.CONTINUE;
                }
                public FileVisitResult visitFile(Path p, BasicFileAttributes a) throws IOException {
                    add(p, a); return FileVisitResult.CONTINUE;
                }
                public FileVisitResult visitFileFailed(Path p, IOException error) throws IOException { throw error; }
            });
        }
        entries.sort(Comparator.comparingInt(Entry::root).thenComparing(Entry::path));
        return List.copyOf(entries);
    }
    private static Path saved(Path backup, Entry e) {
        Path base = backup.resolve("files").resolve("root-" + e.root);
        return e.path.isEmpty() ? base : base.resolve(e.path);
    }
    private static List<Entry> content(List<Entry> entries) {
        // Windows can defer directory mtime updates after closed child writes.
        // Compare the complete tree and every file's bytes/size/mtime instead.
        return entries.stream().map(e -> e.directory
                ? new Entry(e.root, e.path, true, 0, 0, "-") : e).toList();
    }
    private static String encoded(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private static Receipt copy(Request request, BooleanSupplier cancelled, Listener listener, IO io) throws IOException {
        cancel(cancelled); Plan plan = plan(request, cancelled, listener);
        Path destination = real(request.destination());
        // Reserve metadata/headroom, never prune old backups. Rechecked while copying.
        long reserve = Math.max(16L * 1024 * 1024, plan.bytes / 100);
        check(io.usable(destination) >= reserve && plan.bytes <= io.usable(destination) - reserve,
                "Insufficient backup capacity; old backups are never deleted");
        cancel(cancelled);
        Path backup = destination.resolve("server-" + Instant.now().toString().replace(':', '-') + "-" + UUID.randomUUID());
        Files.createDirectory(backup);
        Files.writeString(backup.resolve("INCOMPLETE.txt"), "PRIVATE incomplete backup. Do not restore as a complete set.\n",
                StandardOpenOption.CREATE_NEW);
        long copied = 0, files = 0;
        try {
            for (Entry e : plan.entries) {
                cancel(cancelled);
                Path from = plan.roots.get(e.root).resolve(e.path), to = saved(backup, e);
                real(from);
                if (e.directory) Files.createDirectories(to);
                else {
                    check(io.usable(destination) >= reserve && e.size <= io.usable(destination) - reserve,
                            "Backup capacity exhausted");
                    Files.createDirectories(to.getParent()); io.copy(from, to);
                    check(Files.size(to) == e.size && hash(to, cancelled).equals(e.hash),
                            "Backup copy verification failed: " + from);
                    copied += e.size; files++;
                }
                emit(listener, "copy", from, copied, plan.bytes);
            }
            // A stopped server is an admin assertion, not a lock. Detect observed drift.
            Path server = real(request.server());
            List<Entry> observed = scan(plan.roots, server, cancelled, listener);
            if (!content(observed).equals(content(plan.entries))) {
                Set<Entry> before = new LinkedHashSet<>(plan.entries), after = new LinkedHashSet<>(observed);
                before.removeAll(observed); after.removeAll(plan.entries);
                throw new IOException("Source changed during backup; stop writers and retry; before="
                        + before.stream().limit(3).toList() + "; after=" + after.stream().limit(3).toList());
            }
            for (Entry e : plan.entries) if (e.directory)
                Files.setLastModifiedTime(saved(backup, e), FileTime.fromMillis(e.modified));
            StringBuilder inventory = new StringBuilder("MCA-COHERENT-BACKUP-1\n");
            for (Path lock : ephemeralLocks(server))
                inventory.append("omitted-ephemeral-lock\t").append(encoded(lock.toString())).append('\n');
            for (int i = 0; i < plan.roots.size(); i++)
                inventory.append("root\t").append(i).append('\t').append(encoded(plan.roots.get(i).toString())).append('\n');
            for (Entry e : plan.entries)
                inventory.append(e.directory ? "dir" : "file").append('\t').append(e.root).append('\t')
                        .append(encoded(e.path)).append('\t').append(e.size).append('\t').append(e.modified)
                        .append('\t').append(e.hash).append('\n');
            byte[] raw = inventory.toString().getBytes(StandardCharsets.UTF_8);
            Files.write(backup.resolve("PRIVATE-INVENTORY.tsv"), raw, StandardOpenOption.CREATE_NEW);
            Files.writeString(backup.resolve("RESTORE.txt"), RESTORE, StandardOpenOption.CREATE_NEW);
            cancel(cancelled);
            String digest = ReleaseTarget.sha256(raw);
            Files.writeString(backup.resolve("COMPLETE.mca"), "MCA-COHERENT-COMPLETE-1\ninventory-sha256=" + digest
                    + "\nbytes=" + copied + "\nfiles=" + files + "\n", StandardOpenOption.CREATE_NEW);
            Files.delete(backup.resolve("INCOMPLETE.txt"));
            emit(listener, "complete", backup, copied, plan.bytes);
            return new Receipt(backup, digest, copied, files);
        } catch (Exception e) {
            // Keep partial evidence, never delete backups or touch installation payloads.
            Files.deleteIfExists(backup.resolve("COMPLETE.mca"));
            try { Files.writeString(backup.resolve("FAILURE.txt"), e.toString(), StandardOpenOption.CREATE_NEW); }
            catch (IOException ignored) {}
            if (e instanceof IOException x) throw x;
            throw new IOException("Backup failed; server update blocked", e);
        }
    }
    private static final String RESTORE = """
            PRIVATE coherent stopped-server backup. No automatic restore or rollback.
            STOP server/updater and all writers. Keep them stopped throughout recovery.
            Preserve later world/installation edits separately before overwriting anything.
            Require COMPLETE.mca, no INCOMPLETE.txt, and the matching PRIVATE-INVENTORY.tsv SHA-256.
            Inventory root/path columns are URL-safe base64 UTF-8; root-N maps to the original absolute input.
            Verify every saved file size/SHA-256 and all directory entries before manual restoration.
            Restore ALL roots as one matching set: world/dimensions AND installation/config/admin/tool/loader/launch.
            Move the current roots aside privately, then recreate the inventory roots from files/root-N.
            Do not merge old world files into a newer world or mix backup mods with later world data.
            Overlapping roots were deduplicated; consult root mappings, including external files.
            Preserve the backup unchanged. Review OS permissions/ownership and external environment/JDK separately.
            The copy preserves file data and basic timestamps, not a universal ACL/host/service backup.
            The snapshot may include a prepared local affected-file backup, but no pending mutation.
            Only zero-byte .mca/install/update.lock and .mca/maintenance/session.lock are omitted and recorded.
            They are ephemeral OS locks, not recovery state. Nonempty/nonfile locks refuse the backup.
            A snapshot taken during tool handoff includes an active lease: do not replay that old request.
            After full restoration and stopping all tools, explicitly recoverHandoff before a new preview.
            Never restore a held OS lock. The updater recreates its cooperative lock when needed.
            Verify installation state, packwiz ledger and launcher/JVM/admin settings before manually starting.
            Restore cannot undo later world changes; same-disk copies are NOT disaster protection.
            Shutdown confirmation is trusted-admin input, not service/process exclusion or an atomic filesystem snapshot.
            """;
}
