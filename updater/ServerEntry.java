/* Original Materie/AI-assisted work, 2026-12-06. MIT; see LICENSE.
 * Manual dedicated entry. No adoption, service management or automatic server start.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/** One interactive Windows admin path; shared target/policy/packwiz/B maintenance. */
public final class ServerEntry {
    private ServerEntry() {}
    static final String SESSIONS = ".mca/admin/sessions";
    static final Path JAVA = Path.of(System.getProperty("java.home"), "bin", "java.exe");
    static void require(boolean value, String why) throws IOException {
        if (!value) throw new IOException(why);
    }
    static String encode(String s) {
        if (s.isEmpty()) return "-";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    static String decode(String s) throws IOException {
        if ("-".equals(s)) return "";
        try {
            String result = new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
            require(encode(result).equals(s), "Invalid admin context string"); return result;
        } catch (IllegalArgumentException e) { throw new IOException("Invalid admin context string", e); }
    }
    static ReleaseTarget.Capabilities capabilities() {
        return new ReleaseTarget.Capabilities(1, Runtime.version().feature(), Set.of(1), Set.of(1),
                 Set.of("payloads", ConfigPolicy.OPERATION, PostReleaseSettings.OPERATION,
                        "curseforge-metadata-v1", ServerPlatform.OPERATION),
                Set.of(1), Set.of("0.0.3"), Set.of("0.5.14"), Set.of("packwiz-1"));
    }
    /** Paths/options only, NEVER a serialized approval or shutdown confirmation. */
    record Settings(Path root, Path workspace, String channel, String launch, String freshJvm,
            Path destination, List<Path> worlds, List<Path> external, List<Path> publicRoots) {
        Settings {
            worlds = List.copyOf(worlds); external = List.copyOf(external); publicRoots = List.copyOf(publicRoots);
        }
        byte[] wire() {
            Map<String,String> m = new TreeMap<>();
            m.put("root",encode(root.toString())); m.put("workspace",encode(workspace.toString()));
            m.put("channel",channel); m.put("launch",encode(launch)); m.put("jvm",encode(freshJvm));
            m.put("destination",encode(destination == null ? "" : destination.toString()));
            list(m,"world",worlds); list(m,"external",external); list(m,"public",publicRoots);
            return PrismPlatform.wire("MCA-ADMIN-CONTEXT-1",m);
        }
        private static void list(Map<String,String> m, String prefix, List<Path> values) {
            for (int i = 0; i < values.size(); i++) m.put(prefix + "." + i, encode(values.get(i).toString()));
        }
        static Settings parse(byte[] raw) throws IOException {
            var m = new TreeMap<>(ReleaseTarget.parse(raw,"MCA-ADMIN-CONTEXT-1"));
            List<Path> worlds = paths(m,"world"), external = paths(m,"external"), publicRoots = paths(m,"public");
            require(m.keySet().equals(Set.of("root","workspace","channel","launch","jvm","destination")),
                    "Unknown admin context fields");
            String destination = decode(m.get("destination"));
            return new Settings(Path.of(decode(m.get("root"))), Path.of(decode(m.get("workspace"))),
                    m.get("channel"),decode(m.get("launch")),decode(m.get("jvm")),
                    destination.isEmpty() ? null : Path.of(destination),worlds,external,publicRoots);
        }
        private static List<Path> paths(Map<String,String> m, String prefix) throws IOException {
            List<Path> out = new ArrayList<>();
            for (int i = 0; m.containsKey(prefix + "." + i); i++) out.add(Path.of(decode(m.remove(prefix + "." + i))));
            return out;
        }
    }
    /** Same production orchestrator with package-only synthetic platform/stock seams. */
    interface Integration {
        Path stage(ReleaseTarget.CompleteTarget target) throws Exception;
        InstallState.Adapter adapter(Path root, ReleaseTarget.CompleteTarget target, Path stage,
                ServerPlatform.Context context, ServerBackup.Gate gate) throws Exception;
    }
    static Integration production(ReleaseTransport source) {
        return new Integration() {
            public Path stage(ReleaseTarget.CompleteTarget target) throws Exception { return source.stage(target); }
            public InstallState.Adapter adapter(Path root, ReleaseTarget.CompleteTarget target, Path stage,
                    ServerPlatform.Context context, ServerBackup.Gate gate) throws Exception {
                return new PackwizAdapter(stage,ServerPlatform.adapter(ServerPlatform.plan(root,target,context),gate));
            }
        };
    }
    static boolean overlap(Path a, Path b) { return a.startsWith(b) || b.startsWith(a); }
    static void validate(Settings s) throws Exception {
        require(s.root().isAbsolute() && s.root().equals(s.root().toRealPath()), "Use the canonical server root");
        PracticalUpdate.path(s.root(),SESSIONS + "/path-check");
        require(s.workspace().isAbsolute() && s.workspace().equals(s.workspace().toRealPath())
                && Files.isDirectory(s.workspace()) && !overlap(s.root(),s.workspace()), "Workspace must be outside the server");
        require(Set.of("stable","testing").contains(s.channel()), "Choose stable or testing channel");
        require(s.launch().matches("[A-Za-z0-9_-]+\\.(bat|cmd)"), "Choose one root-local .bat/.cmd launch file");
        for (Path p : s.publicRoots()) {
            Path real = p.toRealPath();
            require(!overlap(real,s.root()) && !overlap(real,s.workspace()), "Server/workspace overlaps declared public output");
        }
        if (s.destination() != null) {
            Path d = s.destination().toRealPath();
            require(Files.isDirectory(d) && !overlap(d,s.root()) && !overlap(d,s.workspace()),
                    "Backup destination must be disjoint from server and workspace");
            for (Path p : s.publicRoots()) require(!overlap(d,p.toRealPath()), "Backup overlaps public output");
        }
    }
    static InstallState.Prepared prepare(Settings s, ReleaseTarget.CompleteTarget target,
            ReleaseTarget.Source source, Integration integration, BooleanSupplier stopped,
            ServerBackup.Listener progress) throws Exception {
        validate(s);
        require(target.identity().role().equals(ReleaseTarget.SERVER), "Admin entry requires dedicated-server target");
        require(target.envelope().operations(ReleaseTarget.SERVER).contains(ServerPlatform.OPERATION),
                "Dedicated target must declare " + ServerPlatform.OPERATION);
        var observed = InstallState.observe(s.root());
        String start = PrismOnboarding.start(target,observed);
        boolean fresh = observed.status() == InstallState.Status.EMPTY;
        String world = null;
        if (!fresh) {
            Path actual = ServerBackup.configuredWorld(s.root());
            require(actual.startsWith(s.root()) && !actual.equals(s.root()),
                    "External configured world needs explicit policy support; no automatic adoption");
            world = s.root().relativize(actual).toString().replace('\\','/');
            require(s.destination() != null && s.worlds().stream().anyMatch(actual::startsWith),
                    "Confirm configured world, other dimensions and a private backup destination");
        } else {
            // Fresh means empty, not an unregistered server/world with a different name.
            // Only our own attempt/lock/tool state may exist after accepted child handoff.
            try (var entries = Files.list(s.root())) {
                require(entries.allMatch(p -> p.getFileName().toString().equals(".mca")),
                        "Fresh setup requires an empty server directory; review existing files rather than adopt/reset");
            }
        }
        Path stage = integration.stage(target);
        var loader = target.assets().get(target.metadata().get("loader"));
        require(loader != null, "Target loader pin missing");
        Path installer = s.workspace().resolve("loader-" + loader.hash() + ".jar");
        PracticalUpdate.path(s.workspace(),installer.getFileName().toString());
        if (!Files.exists(installer)) {
            try (var in = source.openAsset(target.identity().release(),loader)) { Files.copy(in,installer); }
        }
        try (var in = Files.newInputStream(installer)) { ReleaseTarget.verifyAsset(loader,in); }
        var request = new ServerBackup.Request(s.root(),s.destination(),s.worlds(),s.external(),s.publicRoots(),true);
        var gate = fresh ? null : new ServerBackup.Gate(request,stopped,
                () -> Thread.currentThread().isInterrupted(),progress);
        var context = new ServerPlatform.Context(JAVA,installer,s.launch(),s.freshJvm());
        var environment = integration.adapter(s.root(),target,stage,context,gate);
        String binding = ReleaseTarget.sha256(s.wire());
        var bound = new InstallState.Adapter() {
            public Set<String> operations() { return environment.operations(); }
            public Set<String> affected() { return environment.affected(); }
            public Set<String> externalAffected() { return environment.externalAffected(); }
            public String binding() { return binding + ":" + environment.binding(); }
            public ServerBackup.Gate serverBackup() { return environment.serverBackup(); }
            public void preflight(Path r, ReleaseTarget.CompleteTarget t) throws Exception {
                validate(s); environment.preflight(r,t);
            }
            public void beforeMutation(Path r, Path b, ReleaseTarget.CompleteTarget t, boolean u) throws Exception {
                environment.beforeMutation(r,b,t,u);
            }
            public void install(Path r, Path b, ReleaseTarget.CompleteTarget t) throws Exception { environment.install(r,b,t); }
            public void verify(Path r, ReleaseTarget.CompleteTarget t) throws Exception { environment.verify(r,t); }
        };
        var policy = target.assets().get(target.metadata().get("policy"));
        return InstallState.prepare(s.root(),target,
                Files.readAllBytes(PracticalUpdate.path(stage,ReleaseTarget.SERVER + "/payloads.tsv")),
                Files.readAllBytes(PracticalUpdate.path(stage,policy.path())),
                new ConfigPolicy.Context(ReleaseTarget.SERVER,fresh,world),capabilities(),start,source,bound);
    }
    static Path session(Path root, String attempt) throws IOException {
        require(attempt.matches("admin-[a-f0-9-]{36}"), "Invalid admin attempt");
        return PracticalUpdate.path(root,SESSIONS + "/" + attempt + ".mca");
    }
    static byte[] bounded(Path p) throws IOException {
        require(Files.size(p) <= 262144, "Admin context size limit"); return Files.readAllBytes(p);
    }
    static Settings childSettings(Path request) throws Exception {
        var r = ReleaseTarget.parse(bounded(request.resolve("request.mca")),"MCA-TOOL-REQUEST-1");
        Path root = Path.of(decode(r.get("root"))).toRealPath();
        require(request.toRealPath().getParent().equals(root.resolve(ToolMaintenance.DIR).toRealPath())
                && request.getFileName().toString().matches("attempt-[a-f0-9-]{36}"), "Invalid admin handoff path");
        var b = ReleaseTarget.parse(bounded(request.resolve("binding.mca")),"MCA-BINDING-1");
        require(ReleaseTarget.SERVER.equals(b.get("role")), "Wrong admin handoff role");
        Settings s = Settings.parse(bounded(session(root,b.get("attempt"))));
        require(s.root().equals(root), "Admin context root changed"); validate(s); return s;
    }
    static void child(Path request) throws Exception {
        Settings s = childSettings(request);
        Path cache = Files.createTempDirectory(s.workspace(),"child-");
        var source = new ReleaseTransport(cache,s.channel());
        ToolMaintenance.child(request,capabilities(),source,(r,t,b) ->
                prepare(s,t,source,production(source),() -> true,progress(s.workspace())));
    }
    static ServerBackup.Listener progress(Path workspace) {
        return new ServerBackup.Listener() {
            long last;
            public void progress(ServerBackup.Progress p) {
                long now = System.nanoTime();
                if (!p.stage().equals("complete") && now - last < Duration.ofMillis(500).toNanos()) return;
                last = now;
                try {
                    Path temp = workspace.resolve("progress.part"), dest = workspace.resolve("progress.txt");
                    Files.writeString(temp,p.stage() + " " + p.copied() + "/" + p.total() + " bytes: " + p.source(),
                            StandardCharsets.UTF_8);
                    Files.move(temp,dest,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException ignored) { /* Display only; never a backup success grant. */ }
            }
        };
    }
    interface Dialog {
        String ask(String prompt) throws IOException;
        void say(String text);
        default boolean confirm(String prompt, String token) throws IOException {
            return token.equals(ask(prompt + " Type " + token + " to confirm [Cancel]: "));
        }
    }
    static void preview(Dialog io, InstallState.Prepared p, Settings s) throws IOException {
        io.say("Server: " + p.root() + "\nAction: " + p.action() + "\nExact target: " + p.target().identity()
                + "\nMinecraft " + p.target().platform().minecraft() + " / NeoForge " + p.target().platform().neoforge()
                + "\nPlan SHA-256: " + p.digest() + "\nRequired tool: " + ToolMaintenance.toolName(p.target())
                + "\nLaunch file: " + s.launch() + "\nFresh JVM arguments: " + s.freshJvm()
                + "\nBackup destination: " + s.destination() + "\nConfirmed world/dimension roots: " + s.worlds()
                + "\nExternal launch/tool inputs: " + s.external() + "\nExcluded public roots: " + s.publicRoots()
                + "\nOperations: " + new TreeSet<>(p.operations()) + "\nAffected files: " + new TreeSet<>(p.affected()));
        for (var d : p.policy().deltas()) io.say(d.file() + " [" + d.key() + "]: " + d.before() + " -> " + d.after());
        io.say("Existing JVM/memory/EULA choices are preserved. Fresh setup requires your explicit JVM choice."
                + "\nThe installer may download official libraries after acceptance. EULA is NOT accepted."
                + "\nEvery managed update requires a completed coherent backup. Backup failure prevents mutation."
                + "\nNo server stop/start/restart is performed. Keep it stopped throughout this operation.");
    }
    @FunctionalInterface interface Launch {
        ToolMaintenance.Outcome apply(InstallState.Accepted accepted) throws Exception;
    }
    static ToolMaintenance.Outcome consent(Dialog io, Settings s, InstallState.Prepared plan,
            AtomicBoolean stopped, Launch launch) throws Exception {
        preview(io,plan,s);
        if (!io.confirm("Confirm all world/dimension/external inputs and private backup/public-output paths.", "PATHS")
                || !io.confirm("Stop the server and every other writer/updater now, and keep them stopped.", "STOPPED")
                || !io.confirm("Apply ONLY the exact preview above?", plan.action().toUpperCase(Locale.ROOT))) {
            io.say("Cancelled. No installation changes; server was not started or stopped."); return null;
        }
        stopped.set(true);
        String attempt = "admin-" + UUID.randomUUID();
        Path context = session(s.root(),attempt);
        Files.createDirectories(context.getParent());
        Files.write(context,s.wire(),StandardOpenOption.CREATE_NEW);
        try { return launch.apply(plan.accept(attempt)); }
        finally { stopped.set(false); }
    }
    static void report(Dialog io, Path root, ToolMaintenance.Outcome outcome) {
        if (outcome == null) return;
        io.say((outcome.completed() ? "VERIFIED COMPLETE" : "NOT COMPLETED") + ": " + outcome.reason()
                + "\nInstalled identity: " + outcome.state().installed() + "\nObserved state: " + outcome.state().status()
                + "\nHandoff log: " + outcome.log() + "\nAttempt: " + outcome.attempt());
        try {
            // On success pending is gone, so find the exact attempt's retained backend event log.
            Path dir = PracticalUpdate.path(root,InstallState.DIR + "/path-check").getParent();
            if (Files.isDirectory(dir)) try (var paths = Files.list(dir)) {
                for (Path b : paths.filter(p -> p.getFileName().toString().startsWith("backup-")).toList()) {
                    Path log = PracticalUpdate.path(root,InstallState.DIR + "/" + b.getFileName() + "/events.log");
                    if (Files.isRegularFile(log) && Files.readString(log).startsWith("attempt=" + outcome.attempt() + "\n")) {
                        io.say("Affected-file backup/log: " + b + "\nManual recovery: " + b.resolve("RESTORE.txt"));
                        Path coherent = b.resolve("coherent-backup.txt");
                        if (Files.isRegularFile(coherent)) io.say("Coherent backup:\n" + Files.readString(coherent));
                    }
                }
            }
        } catch (IOException e) { io.say("Backup listing unavailable: " + e.getMessage() + "; preserve all .mca/install/backup-* directories."); }
        io.say("Server was NOT started, stopped or restarted. Keep all writers stopped."
                + (outcome.completed()
                ? "\nBefore MANUAL start: verify identity/required settings, Java/memory, launch file and your EULA choice."
                : "\nDo NOT start or blindly retry. Preserve logs/backups. See .mca/MAINTENANCE.txt,"
                  + " bundled SERVER-ENTRY.md / MAINTENANCE.txt, then --status / --recover after verified manual restoration.")
                + "\nA file restore cannot undo later world changes. No automatic rollback.");
    }
    static Path inputPath(Dialog io, String prompt) throws IOException {
        String value = io.ask(prompt);
        require(value != null && !value.isBlank(), "Cancelled: path required");
        return Path.of(value).toRealPath();
    }
    static List<Path> extraPaths(Dialog io, String prompt) throws IOException {
        List<Path> paths = new ArrayList<>();
        while (true) {
            String value = io.ask(prompt + " [blank = done]: ");
            if (value == null || value.isBlank()) return List.copyOf(paths);
            paths.add(Path.of(value).toRealPath());
        }
    }
    /** Explicit local diagnostics/recovery; no discovery, installer or automatic restore. */
    static int local(String mode, Path input, Dialog io) throws Exception {
        Path root = input.toRealPath();
        var state = ToolMaintenance.observe(root);
        io.say("Server: " + root + "\nInstalled identity: " + state.installed()
                + "\nObserved state: " + state.status() + "\nReason: " + state.reason()
                + "\nAffected-file recovery directory: " + state.backup());
        if (mode.equals("--status")) return 0;
        require(state.installed() == null || state.installed().role().equals(ReleaseTarget.SERVER),
                "Server recovery refuses a client installation; use its companion maintenance guidance");
        if (!io.confirm("Stop server, ALL updaters and every writer. Restore files manually first if required.", "STOPPED")
                || !io.confirm("Verify saved/restored state and acknowledge ONLY a verified unchanged or complete result?", "RECOVER")) {
            io.say("Cancelled; no recovery state changed."); return 2;
        }
        // Never turn a mixed/unknown backend into a fresh preview by merely deleting a lease.
        var backend = InstallState.observe(root);
        require(Set.of(InstallState.Status.EMPTY,InstallState.Status.COMPLETE,
                InstallState.Status.INTERRUPTED_UNCHANGED,InstallState.Status.COMMITTED_PENDING).contains(backend.status()),
                "Recovery refused: " + backend.reason() + "; follow the matching backup RESTORE.txt first");
        state = ToolMaintenance.recoverHandoff(root,true);
        if (state.status() == InstallState.Status.INTERRUPTED_UNCHANGED
                || state.status() == InstallState.Status.COMMITTED_PENDING)
            state = InstallState.acknowledgeRecovery(root);
        io.say("Verified recovery acknowledgement: " + state.status() + "\nInstalled identity: " + state.installed()
                + "\nNo files restored; no server stop/start/restart. A new preview/consent is required before updating.");
        return 0;
    }
    static int run(String[] args, Dialog io) throws Exception {
        if (args.length == 1 && args[0].equals("--help")) {
            io.say("update-server.cmd\nInteractive Windows/Java 21+ setup/update. No --yes or automatic start."
                    + "\nUse existing empty server and disjoint private workspace/backup directories."
                    + "\nSelect stable/testing or an exact release + envelope SHA-256."
                    + "\nupdate-server.cmd --status \"<server directory>\" (read-only, no network)"
                    + "\nupdate-server.cmd --recover \"<server directory>\" (explicit verified acknowledgement, NO restore)"
                    + "\nSee SERVER-ENTRY.md.");
            return 0;
        }
        if (args.length == 2 && Set.of("--status","--recover").contains(args[0]))
            return local(args[0],Path.of(args[1]),io);
        require(args.length == 0, "Run update-server.cmd without arguments, or --help");
        require(System.getProperty("os.name").startsWith("Windows") && Runtime.version().feature() >= 21,
                "Windows and suitable Java 21+ required; no changes made");
        io.say("MonoCreate Aeronautica — manual server setup/update. Default is Cancel. No private legacy adoption.");
        Path root = inputPath(io,"Existing empty or managed server directory: ");
        var observed = ToolMaintenance.observe(root);
        require(observed.status() == InstallState.Status.EMPTY || observed.status() == InstallState.Status.COMPLETE,
                "Refused: " + observed.reason());
        require(observed.installed() == null || observed.installed().role().equals(ReleaseTarget.SERVER),
                "This is not a dedicated server installation");
        io.say("Installed identity: " + observed.installed());
        Path workspace = inputPath(io,"Existing private workspace directory OUTSIDE server/backups/public outputs: ");
        require(!overlap(root,workspace), "Workspace must be disjoint from server; no staging created");
        Path work = Files.createTempDirectory(workspace,"admin-");
        String channel = io.ask("Channel stable/testing [stable]: ");
        if (channel == null || channel.isBlank()) channel = "stable";
        require(Set.of("stable","testing").contains(channel), "Unsupported channel");
        String launch = io.ask("Root-local launch file [run.bat]: ");
        if (launch == null || launch.isBlank()) launch = "run.bat";
        boolean fresh = observed.status() == InstallState.Status.EMPTY;
        String jvm = fresh ? io.ask("Fresh JVM arguments, including your chosen memory limits (required): ") : "";
        require(jvm != null && (!fresh || !jvm.isBlank()), "Fresh JVM choice required; cancelled");
        Path destination = fresh ? null : inputPath(io,"Existing PRIVATE backup destination OUTSIDE server/workspace/public outputs: ");
        List<Path> worlds = new ArrayList<>();
        if (!fresh) {
            Path configured = ServerBackup.configuredWorld(root);
            io.say("Configured world (included): " + configured); worlds.add(configured);
            worlds.addAll(extraPaths(io,"Additional world/dimension root"));
        }
        List<Path> external = extraPaths(io,"External launch/tool input requiring backup");
        List<Path> publicRoots = extraPaths(io,"Public export/output directory (must not contain backups)");
        var settings = new Settings(root,work,channel,launch,jvm,destination,worlds,external,publicRoots);
        validate(settings);
        var source = new ReleaseTransport(work,channel);
        String release = io.ask("Exact published release tag [blank = resolve channel ONCE]: ");
        ReleaseTarget.Offer offer;
        if (release == null || release.isBlank()) offer = source.latest();
        else offer = new ReleaseTarget.Offer("accepted",release,io.ask("Exact trusted envelope SHA-256: "));
        var target = ReleaseTarget.resolve(offer,ReleaseTarget.SERVER,capabilities(),source);
        AtomicBoolean stopped = new AtomicBoolean(false);
        io.say("Staging and verifying the frozen target for preview; no installer/server execution yet.");
        var plan = prepare(settings,target,source,production(source),stopped::get,progress(work));
        var outcome = consent(io,settings,plan,stopped,accepted -> {
            ScheduledExecutorService monitor = Executors.newSingleThreadScheduledExecutor(r -> {
                var t = new Thread(r,"admin-progress"); t.setDaemon(true); return t;
            });
            monitor.scheduleWithFixedDelay(new Runnable() {
                String last = "";
                public void run() {
                    try {
                        Path p = work.resolve("progress.txt");
                        if (Files.isRegularFile(p)) {
                            String next = Files.readString(p);
                            if (!next.equals(last)) { last = next; io.say("Backup: " + next); }
                        }
                    } catch (Exception ignored) {}
                }
            },0,1,TimeUnit.SECONDS);
            try {
                return ToolMaintenance.launch(root,ToolMaintenance.Mode.ACCEPTED_UPDATE,
                        () -> new ToolMaintenance.Approved(accepted,source,capabilities(),JAVA,Duration.ofHours(12),stopped.get()));
            } finally { monitor.shutdownNow(); }
        });
        report(io,root,outcome);
        return outcome == null ? 2 : outcome.completed() ? 0 : 1;
    }
    public static void main(String[] args) {
        var reader = new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));
        var io = new Dialog() {
            public String ask(String prompt) throws IOException { System.out.print(prompt); System.out.flush(); return reader.readLine(); }
            public void say(String text) { System.out.println(text); }
        };
        int code;
        try { code = run(args,io); }
        catch (Exception e) {
            io.say("Server operation refused/failed: " + e.getMessage()
                    + "\nNo server stop/start/restart performed. Preserve workspace/logs/backups."
                    + "\nIf handoff/pending exists, do not start or retry blindly; see bundled MAINTENANCE.txt and SERVER-ENTRY.md.");
            code = 1;
        }
        System.exit(code);
    }
}
