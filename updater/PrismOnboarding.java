/* Original Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
 * Production client entry; no launcher/account configuration discovery or relaunch.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;

public final class PrismOnboarding {
    private PrismOnboarding() {}
    public static final String ENTRY = ".mca/entry/companion.jar";
    static final String LOCAL_LAUNCH = ".mca/companion/local-launch.mca";
    public static String hook(String phase) {
        if (!Set.of("pre-load","pre-launch").contains(phase)) throw new IllegalArgumentException("Hook phase");
        return "\"$INST_JAVA\" -cp \"$INST_DIR/.minecraft/" + ENTRY
                + "\" dev.materie.monocreate.setup.PrismOnboarding " + phase;
    }
    public static String bootstrapHook(String phase) {
        if (!Set.of("pre-load","pre-launch").contains(phase)) throw new IllegalArgumentException("Hook phase");
        return "powershell.exe -NoProfile -ExecutionPolicy Bypass -File "
                + "\"$INST_DIR/.minecraft/.mca/entry/entry-bootstrap.ps1\" -Phase " + phase;
    }
    static ReleaseTarget.Capabilities capabilities() {
        return new ReleaseTarget.Capabilities(1, Runtime.version().feature(), Set.of(1), Set.of(1),
                 Set.of("payloads", ConfigPolicy.OPERATION, PostReleaseSettings.OPERATION,
                        "curseforge-metadata-v1", PrismPlatform.OPERATION),
                Set.of(1), Set.of("0.0.3"), Set.of("0.5.14"), Set.of("packwiz-1"));
    }
    private static void require(boolean yes, String why) throws IOException {
        if (!yes) throw new IOException(why);
    }
    static Path root(Map<String,String> env) throws Exception {
        require(env.containsKey("INST_DIR") && env.containsKey("INST_JAVA"), "Run through the installed Prism hooks");
        Path instance = Path.of(env.get("INST_DIR")).toRealPath();
        Path root = instance.resolve(".minecraft").toRealPath();
        require(root.getParent().equals(instance) && !Files.exists(instance.resolve("minecraft")), "Ambiguous game root");
        PracticalUpdate.path(root, ENTRY);
        Path java = Path.of(env.get("INST_JAVA")).toRealPath();
        require(Files.isRegularFile(java) && Runtime.version().feature() >= 21, "Select a suitable Java 21+ in Prism first");
        return root;
    }
    static Path prismAncestor() throws IOException {
        var process = ProcessHandle.current().parent();
        for (int i = 0; i < 12 && process.isPresent(); i++, process = process.get().parent()) {
            var command = process.get().info().command();
            if (command.isPresent()) {
                Path p = Path.of(command.get());
                if (p.getFileName().toString().equalsIgnoreCase("prismlauncher.exe")) return p;
            }
        }
        throw new IOException("No supported Prism parent; manual game continuation is not permitted");
    }
    static String launchSession() throws IOException {
        var process = ProcessHandle.current().parent();
        for (int i = 0; i < 12 && process.isPresent(); i++, process = process.get().parent()) {
            var p = process.get();
            var command = p.info().command();
            if (command.isPresent() && Path.of(command.get()).getFileName().toString()
                    .equalsIgnoreCase("prismlauncher.exe"))
                return p.pid() + "-" + p.info().startInstant().orElseThrow(
                        () -> new IOException("Cannot identify Prism launch session")).toEpochMilli();
        }
        throw new IOException("No supported Prism launch session");
    }
    static PrismPlatform.Context context(Path prism, PrismPlatform.Phase phase) {
        boolean bootstrap = "1".equals(System.getenv("MCA_ENTRY_BOOTSTRAP"));
        return new PrismPlatform.Context(prism, "12.0.0", phase,
                bootstrap ? bootstrapHook("pre-load") : hook("pre-load"),
                bootstrap ? bootstrapHook("pre-launch") : hook("pre-launch"));
    }
    static String start(ReleaseTarget.CompleteTarget t, InstallState.Observation observed) throws IOException {
        if (observed.status() == InstallState.Status.EMPTY) return "empty";
        require(observed.status() == InstallState.Status.COMPLETE && observed.installed() != null, observed.reason());
        if (t.identity().equals(observed.installed())) return "same-target";
        String hash = observed.installed().descriptorHash();
        var m = ReleaseTarget.parse(t.envelope().bytes(), "MCA-ENVELOPE-1");
        var matches = m.entrySet().stream().filter(e -> e.getKey().startsWith("start.") && e.getValue().equals(hash)).toList();
        require(matches.size() == 1, "Target does not declare this installed predecessor; use maintenance guidance");
        return matches.getFirst().getKey().substring(6);
    }
    static InstallState.Prepared prepare(Path root, ReleaseTarget.CompleteTarget target,
            ReleaseTransport source, PrismPlatform.Context context) throws Exception {
        require(target.envelope().operations(ReleaseTarget.CLIENT).contains(PrismPlatform.OPERATION),
                "Client target must declare the Prism platform operation");
        var observed = InstallState.observe(root);
        Path stage = source.stage(target);
        var platform = PrismPlatform.adapter(PrismPlatform.plan(root, target, context));
        var adapter = new PackwizAdapter(stage, platform);
        var policy = target.assets().get(target.metadata().get("policy"));
        return InstallState.prepare(root, target,
                Files.readAllBytes(PracticalUpdate.path(stage, ReleaseTarget.CLIENT + "/payloads.tsv")),
                Files.readAllBytes(PracticalUpdate.path(stage, policy.path())),
                new ConfigPolicy.Context(ReleaseTarget.CLIENT, observed.status() == InstallState.Status.EMPTY, null),
                capabilities(), start(target, observed), source, adapter);
    }
    /** Quiet, offline, read-only post-resolution gate. No discovery/policy/install. */
    static void guard(Path root) throws Exception {
        guard(root, "", true);
    }
    /** One warning approval crosses the two Prism hooks only. A new pre-load clears it;
     * pre-launch consumes it. It never changes installed receipts or grants update consent. */
    static void approveLocalLaunch(Path root, InstallState.LocalChanges consent, String session) throws Exception {
        var current = ToolMaintenance.localChanges(root);
        require(current != null && current.equals(consent), "Local files changed since warning confirmation");
        PrismPlatform.verifyContinuation(root, current.installed());
        String raw = "MCA-LOCAL-LAUNCH-1\nfiles=" + current.digest() + "\nprism=" + session
                + "\nexpires=" + Instant.now().plus(Duration.ofMinutes(15)).toEpochMilli() + "\n";
        Path path = PracticalUpdate.path(root, LOCAL_LAUNCH);
        Files.createDirectories(path.getParent());
        Files.writeString(path, raw, StandardCharsets.US_ASCII, StandardOpenOption.CREATE_NEW);
    }
    static void guard(Path root, String session, boolean consume) throws Exception {
        var state = ToolMaintenance.observe(root);
        if (state.play() && state.installed() != null) {
            PrismPlatform.verifyContinuation(root, state.installed());
        } else {
            var changes = ToolMaintenance.localChanges(root);
            require(changes != null && !session.isEmpty(), "Launch refused: " + state.reason());
            Path path = PracticalUpdate.path(root, LOCAL_LAUNCH);
            require(Files.isRegularFile(path), "Local launch approval missing; confirm the warning again");
            require(Files.size(path) <= 1024, "Local launch approval size limit");
            var approval = ReleaseTarget.parse(Files.readAllBytes(path), "MCA-LOCAL-LAUNCH-1");
            require(approval.keySet().equals(Set.of("files", "prism", "expires"))
                    && session.equals(approval.get("prism"))
                    && changes.digest().equals(approval.get("files")), "Local launch approval no longer matches");
            long expires = Long.parseLong(approval.get("expires")), now = Instant.now().toEpochMilli();
            require(expires > now && expires <= now + Duration.ofMinutes(15).toMillis(),
                    "Local launch approval expired");
            PrismPlatform.verifyContinuation(root, changes.installed());
        }
        if (consume) Files.deleteIfExists(PracticalUpdate.path(root, LOCAL_LAUNCH));
    }
    static String channel(Path root) throws IOException {
        Path file = PracticalUpdate.path(root, ".mca/entry/channel.mca");
        require(Files.size(file) <= 128, "Entry channel size limit");
        var m = ReleaseTarget.parse(Files.readAllBytes(file),"MCA-ENTRY-CHANNEL-1");
        require(m.keySet().equals(Set.of("channel")) && Set.of("stable","testing").contains(m.get("channel")),
                "Unsupported entry channel; restore the reviewed setup/maintenance file");
        return m.get("channel");
    }
    private static CompanionController.Backend backend(Path root, Path prism, Path java) throws Exception {
        Path cache = root.getParent().resolve(".mca-cache");
        PracticalUpdate.path(root.getParent(), ".mca-cache/path-check");
        Files.createDirectories(cache);
        // Each process owns a fresh staging namespace; no unverified persistent cache selection.
        Path session = Files.createDirectory(cache.resolve("session-" + UUID.randomUUID()));
        var source = new ReleaseTransport(session,channel(root));
        return new CompanionController.Backend(capabilities(), source,
                (r,t) -> prepare(r,t,source,context(prism,PrismPlatform.Phase.PRE_LOAD)), java, Duration.ofHours(2));
    }
    static int run(String[] args) throws Exception {
        // Dedicated B child is NOT a Prism launch. Dispatch by the frozen binding,
        // then ToolMaintenance independently validates parent/request/role/target.
        if (args.length == 2 && args[0].equals("maintenance-child")) {
            var b = ReleaseTarget.parse(ServerEntry.bounded(Path.of(args[1]).resolve("binding.mca")),"MCA-BINDING-1");
            if (ReleaseTarget.SERVER.equals(b.get("role"))) { ServerEntry.child(Path.of(args[1])); return 0; }
        }
        if (args.length == 0 || !Set.of("pre-load","pre-launch","maintenance-child").contains(args[0])) {
            PracticalUpdate.main(args); return 0; // Explicit retained legacy CLI, not a companion launch.
        }
        String mode = args[0];
        require(args.length == (mode.equals("maintenance-child") ? 2 : 1), "Unexpected entry arguments");
        Path root = root(System.getenv()), prism = prismAncestor();
        var context = context(prism, mode.equals("pre-launch") ? PrismPlatform.Phase.PRE_LAUNCH : PrismPlatform.Phase.PRE_LOAD);
        PrismPlatform.verifyLaunchContext(root, context);
        if (mode.equals("pre-launch")) { guard(root, launchSession(), true); return 0; }
        Path java = Path.of(System.getenv("INST_JAVA")).toRealPath();
        var backend = backend(root, prism, java);
        if (mode.equals("maintenance-child")) { backend.child(Path.of(args[1])); return 0; }
        Files.deleteIfExists(PracticalUpdate.path(root, LOCAL_LAUNCH));
        // Discovery uses the same trusted source as resolve/child preparation.
        Path discoveryCache = Files.createTempDirectory(root.getParent().resolve(".mca-cache"), "channel-");
        var discovery = new ReleaseTransport(discoveryCache,channel(root));
        ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "companion-backend"); t.setDaemon(true); return t;
        });
        var controller = new CompanionController(root, discovery, backend, worker);
        var result = new CompletableFuture<Boolean>();
        SwingUtilities.invokeLater(() -> {
            try { new CompanionWindow(controller, result::complete).open(); }
            catch (Throwable e) { result.completeExceptionally(e); }
        });
        try {
            if (!result.get()) return 23;
            String session = launchSession();
            if (controller.launchConsent() != null) approveLocalLaunch(root, controller.launchConsent(), session);
            guard(root, session, false); return 0;
        } finally { worker.shutdown(); }
    }
    public static void main(String[] args) {
        int code;
        try { code = run(args); }
        catch (Throwable e) {
            System.err.println("MonoCreate launch stopped: " + e.getMessage()
                    + ". Preserve files/logs; see .mca/MAINTENANCE.txt. No automatic relaunch.");
            code = 1;
        }
        System.exit(code);
    }
}
