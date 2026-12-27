/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Bounded versioned-tool handoff. No discovery, GUI, stock self-update or rollback.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class ToolMaintenance {
    private ToolMaintenance() {}
    public static final int STABLE_PROTOCOL = 1, HANDOFF_PROTOCOL = 1;
    public static final String DIR = ".mca/maintenance", ACTIVE = DIR + "/active.mca";
    public enum Mode { ACCEPTED_UPDATE, CHECK_DISABLED, OFFLINE_PLAY, POSTPONE }
    /** Created by the controller only after session-local consent and stopped confirmation. */
    public record Approved(InstallState.Accepted accepted, ReleaseTarget.Source source,
            ReleaseTarget.Capabilities capabilities, Path java, Duration timeout, boolean stopped) {}
    @FunctionalInterface public interface Approval { Approved get() throws Exception; }
    /** Trusted child integration re-observes/previews the baseline; no target-selected class names. */
    @FunctionalInterface public interface Prepare {
        InstallState.Prepared prepare(Path root, ReleaseTarget.CompleteTarget target,
                Map<String, String> binding) throws Exception;
    }
    public record Outcome(boolean completed, boolean play, boolean retry, String stage, String reason,
            Path log, String tool, String attempt, InstallState.Observation state) {}
    private static void require(boolean yes, String message) throws IOException {
        if (!yes) throw new IOException(message);
    }
    private static Path file(Path root, String name) throws IOException {
        ReleaseTarget.safePath(name);
        return PracticalUpdate.path(root, name);
    }
    private static byte[] bounded(Path p) throws IOException {
        require(Files.size(p) <= 262144, "Handoff document size limit");
        return Files.readAllBytes(p);
    }
    private static byte[] wire(String magic, Map<String, String> values) {
        StringBuilder s = new StringBuilder(magic + "\n");
        new TreeMap<>(values).forEach((k,v) -> s.append(k).append('=').append(v).append('\n'));
        return s.toString().getBytes(StandardCharsets.US_ASCII);
    }
    private static String encode(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    private static String decode(String s) throws IOException {
        try {
            String value = new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
            require(encode(value).equals(s), "Invalid handoff string"); return value;
        } catch (IllegalArgumentException e) { throw new IOException("Invalid handoff string", e); }
    }
    private static void create(Path p, byte[] raw) throws IOException {
        Files.createDirectories(p.getParent()); Files.write(p, raw, StandardOpenOption.CREATE_NEW);
    }
    private static FileChannel channel(Path root) throws IOException {
        Path p = file(root, DIR + "/session.lock"); Files.createDirectories(p.getParent());
        return FileChannel.open(p, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }
    /** Controllers MUST use this Play gate, not a remembered success or the backend alone. */
    public static InstallState.Observation observe(Path root) {
        InstallState.Observation state = InstallState.observe(root);
        try {
            if (!Files.exists(file(root.toRealPath(), ACTIVE))) return state;
        } catch (Exception ignored) { /* Unreadable lease is not a Play grant. */ }
        return new InstallState.Observation(InstallState.Status.UNKNOWN, state.installed(), false, false,
                "Unresolved tool handoff; close updater processes, inspect retained attempt/log, then recoverHandoff",
                state.backup());
    }
    /** Deliberately separate from ordinary Play and update admission. */
    public static InstallState.LocalChanges localChanges(Path root) {
        try {
            if (Files.exists(file(root.toRealPath(), ACTIVE))) return null;
            return InstallState.localChanges(root);
        } catch (Exception e) {
            return null;
        }
    }
    /** No restoration/commit/pending cleanup. Explicit stopped-tools acknowledgement after orphan/failure. */
    public static InstallState.Observation recoverHandoff(Path input, boolean toolsStopped) throws Exception {
        Path root = input.toRealPath();
        require(toolsStopped, "Close all companion/updater processes and confirm first");
        try (var c = channel(root); var lock = c.tryLock()) {
            require(lock != null, "Tool handoff still active");
            Files.deleteIfExists(file(root, ACTIVE));
            return InstallState.observe(root);
        }
    }
    private static ReleaseTarget.Asset updater(ReleaseTarget.CompleteTarget t) throws IOException {
        var a = t.assets().get(t.metadata().get("updater"));
        require(a != null && a.kind().equals("updater") && a.role().equals("shared"), "Missing pinned updater");
        require(a.size() <= 64L * 1024 * 1024, "Updater size limit");
        return a;
    }
    public static String toolName(ReleaseTarget.CompleteTarget t) throws IOException {
        return ".mca/tools/updater-" + t.envelope().value("updater") + "-" + updater(t).hash() + ".jar";
    }
    private static void verifyTool(Path p, ReleaseTarget.Asset a) throws IOException {
        try (var in = Files.newInputStream(p)) { ReleaseTarget.verifyAsset(a, in); }
    }
    /** One fixed accepted asset only; no latest lookup. Existing names are verified, never overwritten. */
    public static Path acquire(Path input, ReleaseTarget.CompleteTarget t, ReleaseTarget.Source source)
            throws Exception {
        Path root = input.toRealPath(), destination = file(root, toolName(t));
        var a = updater(t);
        if (Files.exists(destination)) { verifyTool(destination, a); return destination; }
        Files.createDirectories(destination.getParent());
        Path partial = file(root, ".mca/tools/partial-" + UUID.randomUUID() + ".part");
        // Retain failed partials as evidence; they are never executable-selected.
        try (var in = source.openAsset(t.identity().release(), a);
             var out = Files.newOutputStream(partial, StandardOpenOption.CREATE_NEW)) {
            byte[] buf = new byte[65536]; long count = 0; int n;
            while ((n = in.read(buf)) != -1) {
                count += n; require(count <= a.size(), "Tool exceeds pinned size");
                out.write(buf, 0, n);
            }
            require(count == a.size(), "Interrupted/truncated tool acquisition");
        }
        verifyTool(partial, a);
        // No REPLACE_EXISTING: a failed/racing publication cannot overwrite retained tools.
        Files.move(partial, destination);
        verifyTool(destination, a); return destination;
    }
    private static ReleaseTarget.CompleteTarget revalidate(ReleaseTarget.CompleteTarget t,
            ReleaseTarget.Capabilities caps, ReleaseTarget.Source source) throws Exception {
        var next = ReleaseTarget.resolve(new ReleaseTarget.Offer("accepted", t.identity().release(),
                t.identity().envelopeHash()), t.identity().role(), caps, source);
        require(next.identity().equals(t.identity()), "Accepted target changed"); return next;
    }
    private static String failure(String stage, Exception e) {
        return "Tool maintenance failed at " + stage + ": " + e.getMessage()
                + ". Retain previous tools and logs. Close tools and inspect state; recover an unresolved"
                + " handoff before a new preview/consent. Do not blindly retry after possible mutation."
                + " Manual route: " + ReleaseTarget.GUIDE;
    }
    /**
     * Lazy approval is NEVER evaluated on disabled checking/offline Play/postponement.
     * This method never discovers a release. Callers must not do discovery before routing those modes.
     */
    public static Outcome launch(Path input, Mode mode, Approval approval) {
        Path root = input; String stage = "route", tool = "unknown", attempt = "unknown";
        String versions = "Installed updater build=unknown; required updater build=unknown";
        Path log = null; Process child = null; boolean active = false, stopped = true;
        try {
            root = input.toRealPath();
            if (mode != Mode.ACCEPTED_UPDATE) {
                var state = observe(root);
                return new Outcome(false, state.play(), state.safeRetry(), stage,
                        "No discovery, acquisition or child launch for " + mode, null, tool, attempt, state);
            }
            try (var c = channel(root); var lock = c.tryLock()) {
                require(lock != null, "Another maintenance entry is running");
                require(!Files.exists(file(root, ACTIVE)), "Unresolved earlier handoff");
                stage = "compatibility";
                Approved a = approval.get();
                require(a.stopped(), "Stop game/server and explicitly confirm");
                var accepted = a.accepted(); var target = accepted.target();
                require(root.equals(accepted.root()), "Accepted installation root changed");
                tool = toolName(target);
                versions = "Stable protocol installed=" + STABLE_PROTOCOL + " required=" + target.envelope().value("stable-min")
                        + "; updater build installed=unknown required=" + target.envelope().value("updater")
                        + "; handoff protocol installed=" + HANDOFF_PROTOCOL + " required=" + target.envelope().value("updater-protocol")
                        + "; stable Java installed=" + Runtime.version().feature() + " required=" + target.envelope().value("java-min")
                        + "; child Java version=unknown until child validation"
                        + "; bootstrap supported=" + a.capabilities().bootstrapVersions() + " required=" + target.envelope().value("bootstrap")
                        + "; installer supported=" + a.capabilities().installerVersions() + " required=" + target.envelope().value("installer");
                require(Integer.parseInt(target.envelope().value("stable-min")) <= STABLE_PROTOCOL,
                        "Stable protocol installed=" + STABLE_PROTOCOL + " required=" + target.envelope().value("stable-min"));
                require(Integer.parseInt(target.envelope().value("updater-protocol")) == HANDOFF_PROTOCOL,
                        "Handoff protocol installed=" + HANDOFF_PROTOCOL + " required=" + target.envelope().value("updater-protocol"));
                target.envelope().compatible(a.capabilities(), target.identity().role());
                require(Runtime.version().feature() >= Integer.parseInt(target.envelope().value("java-min")),
                        "Stable entry JVM too old");
                require(a.timeout() != null && !a.timeout().isNegative() && !a.timeout().isZero()
                        && a.timeout().compareTo(Duration.ofHours(24)) <= 0, "Invalid bounded child timeout");
                var b = ReleaseTarget.parse(accepted.binding(), "MCA-BINDING-1");
                attempt = b.get("attempt"); tool = toolName(target);
                revalidate(target, a.capabilities(), a.source());
                stage = "acquire";
                Path jar = acquire(root, target, a.source());
                stage = "handoff";
                Path request = file(root, DIR + "/attempt-" + UUID.randomUUID());
                Files.createDirectory(request);
                log = request.resolve("child.log");
                create(request.resolve("binding.mca"), accepted.binding());
                create(request.resolve("envelope.mca"), target.envelope().bytes());
                create(request.resolve("target.mca"), target.descriptor());
                create(request.resolve("request.mca"), wire("MCA-TOOL-REQUEST-1", Map.of(
                        "root", encode(root.toString()), "parent", Long.toString(ProcessHandle.current().pid()),
                        "parent-start", ProcessHandle.current().info().startInstant().orElseThrow().toString(),
                        "tool", tool, "binding", ReleaseTarget.sha256(accepted.binding()), "protocol", "1")));
                create(file(root, ACTIVE), wire("MCA-TOOL-ACTIVE-1", Map.of("request", encode(request.toString()))));
                active = true;
                verifyTool(jar, updater(target));
                stage = "start";
                // Instance-selected Java is a trusted caller argument, never an offer-selected executable.
                child = new ProcessBuilder(a.java().toString(), "-jar", jar.toString(),
                        "maintenance-child", request.toString()).directory(root.toFile())
                        .redirectErrorStream(true).redirectOutput(log.toFile()).start();
                stage = "wait";
                if (!child.waitFor(a.timeout().toMillis(), TimeUnit.MILLISECONDS))
                    throw new IOException("Updater timed out; inspect pending/backup before retry");
                require(child.exitValue() == 0, "Updater exited " + child.exitValue());
                stage = "completion";
                revalidate(target, a.capabilities(), a.source());
                verifyTool(jar, updater(target));
                require(Arrays.equals(bounded(request.resolve("binding.mca")), accepted.binding()),
                        "Handoff binding changed during child execution");
                InstallState.verifyCompletion(root, target, accepted.binding(), bounded(request.resolve("completion.mca")));
                Files.delete(file(root, ACTIVE)); active = false;
                var state = observe(root);
                return new Outcome(true, state.play(), false, "complete", "Exact accepted commit verified",
                        log, tool, attempt, state);
            } finally {
                if (child != null && child.isAlive()) {
                    // Kill the cooperative child and its packwiz descendants, never unrelated game processes.
                    var descendants = child.descendants().toList();
                    descendants.forEach(ProcessHandle::destroyForcibly); child.destroyForcibly();
                    stopped = child.waitFor(10, TimeUnit.SECONDS);
                    for (var p : descendants) stopped &= !p.isAlive();
                }
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            var state = observe(root);
            // ACTIVE deliberately remains even after child exit: failures require explicit recovery.
            return new Outcome(false, !active && stopped && state.play(), !active && stopped && state.safeRetry(),
                    stage, failure(stage, e) + ". " + versions, log, tool, attempt, state);
        }
    }
    private static void parent(Map<String, String> r) throws Exception {
        var p = ProcessHandle.of(Long.parseLong(r.get("parent")));
        require(p.isPresent() && p.get().isAlive() && p.get().info().startInstant().orElseThrow().toString()
                .equals(r.get("parent-start")), "Stable parent exited or identity changed");
    }
    /** Child entry integration. Source/preparer/capabilities are trusted code, not request-selected. */
    public static void child(Path input, ReleaseTarget.Capabilities caps, ReleaseTarget.Source source,
            Prepare prepare) throws Exception {
        Path request = input.toRealPath();
        var r = ReleaseTarget.parse(bounded(request.resolve("request.mca")), "MCA-TOOL-REQUEST-1");
        require(r.keySet().equals(Set.of("root", "parent", "parent-start", "tool", "binding", "protocol"))
                && r.get("protocol").equals("1"), "Unsupported handoff fields/protocol");
        Path root = Path.of(decode(r.get("root"))).toRealPath();
        require(request.getParent().equals(file(root, DIR + "/path-probe").getParent().toRealPath())
                && request.getFileName().toString().matches("attempt-[a-f0-9-]{36}"), "Request outside instance");
        var active = ReleaseTarget.parse(bounded(file(root, ACTIVE)), "MCA-TOOL-ACTIVE-1");
        require(active.equals(Map.of("request", encode(request.toString()))), "Inactive/replayed handoff");
        require(!Files.exists(request.resolve("completion.mca")), "Pre-existing completion");
        create(request.resolve("child-started.mca"), wire("MCA-CHILD-1",
                Map.of("pid", Long.toString(ProcessHandle.current().pid()))));
        parent(r);
        // Cooperative watchdog; parent loss halts rather than leaving an unattended updater.
        // InstallState's pending/backup remains authoritative after any possible mutation.
        Thread watcher = new Thread(() -> {
            try {
                while (true) { Thread.sleep(250); parent(r); }
            } catch (InterruptedException finished) {
                return;
            } catch (Exception lost) {
                ProcessHandle.current().descendants().forEach(ProcessHandle::destroyForcibly);
                Runtime.getRuntime().halt(75);
            }
        }, "maintenance-parent-watch");
        watcher.setDaemon(true); watcher.start();
        try {
            byte[] binding = bounded(request.resolve("binding.mca"));
            require(ReleaseTarget.sha256(binding).equals(r.get("binding")), "Changed handoff bytes");
            var b = ReleaseTarget.parse(binding, "MCA-BINDING-1");
            var target = ReleaseTarget.resolve(new ReleaseTarget.Offer("accepted", b.get("release"),
                    b.get("envelope-sha256")), b.get("role"), caps, source);
            require(Runtime.version().feature() >= Integer.parseInt(target.envelope().value("java-min")),
                    "Child JVM is below the required Java version");
            require(target.envelope().value("updater-protocol").equals(Integer.toString(HANDOFF_PROTOCOL)),
                    "Child handoff protocol is unsupported");
            require(Arrays.equals(target.envelope().bytes(), bounded(request.resolve("envelope.mca")))
                    && Arrays.equals(target.descriptor(), bounded(request.resolve("target.mca"))), "Changed frozen target");
            require(r.get("tool").equals(toolName(target)), "Wrong tool filename");
            Path own = Path.of(ToolMaintenance.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            require(own.equals(file(root, r.get("tool")).toRealPath()), "Child did not run the pinned versioned JAR");
            verifyTool(own, updater(target));
            var prepared = prepare.prepare(root, target, Map.copyOf(b));
            var accepted = prepared.accept(b.get("attempt"));
            ReleaseTarget.verifyBinding(binding, accepted.binding());
            parent(r);
            var result = InstallState.apply(accepted, true, null);
            require(result.mutation() == InstallState.Mutation.VERIFIED && result.stage().equals("complete"),
                    result.reason() + "; " + result.manualAction());
            parent(r);
            create(request.resolve("completion.mca"), InstallState.completion(accepted));
        } finally {
            // The child entry must exit after this method; never reuse this VM for other work.
            watcher.interrupt();
        }
    }
}
