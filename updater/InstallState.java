/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Stopped-process backend. No automatic rollback or process exclusion.
 * Dedicated updates require the separate coherent-backup service.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Shared accepted-target application and observed-state contract for both entries. */
public final class InstallState {
    private InstallState() {}
    public static final String DIR = ".mca/install", INSTALLED = DIR + "/installed.mca",
            PENDING = DIR + "/pending.mca";
    public enum Status { EMPTY, COMPLETE, INTERRUPTED_UNCHANGED, COMMITTED_PENDING, MIXED, UNKNOWN }
    public enum Mutation { NONE, POSSIBLE, VERIFIED }
    public record Observation(Status status, ReleaseTarget.Identity installed, boolean play,
            boolean safeRetry, String reason, String backup) {}
    /** A launch-only warning, never completion, update admission or recovery consent. */
    public record LocalChanges(ReleaseTarget.Identity installed, String digest, List<String> paths) {
        public LocalChanges { paths = List.copyOf(paths); }
    }
    public record Result(String attempt, ReleaseTarget.Identity target, String stage, Mutation mutation,
            Observation state, String reason, String log, String backup, String manualAction) {}
    public record Progress(String attempt, ReleaseTarget.Identity target, String stage, Mutation mutation) {}
    @FunctionalInterface public interface Listener { void progress(Progress event); }
    /**
     * Trusted local adapter, NOT target-supplied code. Payloads MUST be installed by
     * pinned packwiz, never a second downloader/copier. Fixtures substitute tiny original bytes.
     * preflight is read-only; verify must prove required platform/tool/other operations.
     * affected names every additional file an operation can replace/remove.
         * dedicated updates require the task-12 coherent-backup gate via serverBackup.
     */
    public interface Adapter {
        Set<String> operations();
        Set<String> affected();
        /** Preview-bound external-state digest; re-created by trusted child preparation. */
        default String binding() { return ""; }
        /** Display-only external destinations; never resolved as game-relative files. */
        default Set<String> externalAffected() { return Set.of(); }
        void preflight(Path root, ReleaseTarget.CompleteTarget target) throws Exception;
        default ServerBackup.Gate serverBackup() { return null; }
        default void beforeMutation(Path root, Path backup, ReleaseTarget.CompleteTarget target,
                boolean update) throws Exception {}
        void install(Path root, Path backup, ReleaseTarget.CompleteTarget target) throws Exception;
        void verify(Path root, ReleaseTarget.CompleteTarget target) throws Exception;
    }
    public static final class Prepared {
        private final Path root;
        private final ReleaseTarget.CompleteTarget target;
        private final ConfigPolicy.Plan policy;
        private final Adapter adapter;
        private final Set<String> affected, operations, externalAffected;
        private final Map<String, String> payloads, before;
        private final String baseline, digest, action, adapterBinding;
        private Prepared(Path root, ReleaseTarget.CompleteTarget target, ConfigPolicy.Plan policy,
                Adapter adapter, Map<String, String> payloads, Map<String, String> before, String action) {
            this.root = root; this.target = target; this.policy = policy; this.adapter = adapter;
            this.affected = Set.copyOf(adapter.affected()); this.operations = Set.copyOf(adapter.operations());
            externalAffected = Set.copyOf(adapter.externalAffected());
            this.payloads = Map.copyOf(payloads); this.before = Map.copyOf(before); this.action = action;
            adapterBinding = adapter.binding();
            baseline = hash(wire("MCA-BASELINE-1", rows(before)));
            Map<String,String> planFields = new TreeMap<>(Map.of("baseline", baseline, "policy", policy.digest(),
                    "target", target.identity().descriptorHash(), "envelope", target.identity().envelopeHash(),
                    "role", target.identity().role(), "root", b64(root.toString()), "action", action));
            if (!adapterBinding.isEmpty()) planFields.put("adapter", adapterBinding);
            digest = hash(wire("MCA-PLAN-1", planFields));
        }
        public String digest() { return digest; }
        public String baseline() { return baseline; }
        public ConfigPolicy.Plan policy() { return policy; }
        public Path root() { return root; }
        public ReleaseTarget.CompleteTarget target() { return target; }
        public String action() { return action; }
        public Set<String> operations() { return operations; }
        /** All preview-bound preimages, including payload/state/config/adapter files. */
        public Set<String> affected() {
            Set<String> out = new TreeSet<>(before.keySet()); out.addAll(externalAffected); return Set.copyOf(out);
        }
        /** Call only after explicit session-local Install/Update consent, never from Play/check. */
        public Accepted accept(String attempt) throws IOException {
            return new Accepted(this, attempt, ReleaseTarget.binding(target, root, attempt, digest, baseline, action));
        }
    }
    public static final class Accepted {
        private final Prepared plan;
        private final String attempt;
        private final byte[] binding;
        private Accepted(Prepared p, String a, byte[] b) { plan = p; attempt = a; binding = b.clone(); }
        public byte[] binding() { return binding.clone(); }
        public ReleaseTarget.CompleteTarget target() { return plan.target; }
        public Path root() { return plan.root; }
    }
    private static void require(boolean ok, String why) throws IOException {
        if (!ok) throw new IOException(why);
    }
    private static String hash(byte[] b) { return b == null ? "absent" : ReleaseTarget.sha256(b); }
    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.US_ASCII); }
    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    private static String un64(String s) throws IOException {
        try {
            String v = new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
            require(b64(v).equals(s), "Noncanonical state string"); return v;
        } catch (IllegalArgumentException e) { throw new IOException("Invalid state string", e); }
    }
    private static Path file(Path root, String name) throws IOException {
        installedPath(name);
        return PracticalUpdate.path(root, name);
    }
    /** Installed packwiz filenames are not transport asset names: selected official
     * JAR names contain spaces, plus and brackets. Still reject Windows aliases/devices. */
    private static void installedPath(String name) throws IOException {
        require(!name.isEmpty() && name.length() <= 400, "Invalid installed path length");
        for (String part : name.split("/", -1)) {
            require(part.matches("[A-Za-z0-9_. +\\[\\]-]+") && part.length() <= 160
                    && !part.equals(".") && !part.equals("..") && !part.endsWith(".") && !part.endsWith(" ")
                    && !part.split("\\.", 2)[0].matches("(?i)(CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])"),
                    "Unsafe installed path: " + name);
        }
    }
    private static byte[] read(Path root, String name) throws IOException { return PracticalUpdate.read(file(root, name)); }
    private static byte[] wire(String magic, Map<String, String> m) {
        StringBuilder s = new StringBuilder(magic + "\n");
        new TreeMap<>(m).forEach((k,v) -> s.append(k).append('=').append(v).append('\n'));
        return bytes(s.toString());
    }
    private static Map<String, String> rows(Map<String, String> m) {
        Map<String, String> out = new TreeMap<>(); int i = 0;
        for (var e : new TreeMap<>(m).entrySet()) out.put("row." + i++, b64(e.getKey()) + "|" + e.getValue());
        return out;
    }
    private static Map<String, String> unrows(Map<String, String> m) throws IOException {
        Map<String, String> out = new TreeMap<>();
        for (int i = 0; i < m.size(); i++) {
            String value = m.get("row." + i);
            require(value != null, "Invalid state row sequence");
            String[] p = value.split("\\|", -1);
            require(p.length == 2 && (p[1].equals("absent") || p[1].matches("[0-9a-f]{64}")), "Invalid state row");
            String name = un64(p[0]); installedPath(name);
            require(out.put(name, p[1]) == null, "Duplicate state path");
        }
        aliases(out.keySet());
        return out;
    }
    private static void aliases(Collection<String> paths) throws IOException {
        Set<String> seen = new HashSet<>();
        for (String p : paths) {
            installedPath(p); String n = p.toLowerCase(Locale.ROOT);
            for (String q : seen) require(!q.equals(n) && !q.startsWith(n + "/") && !n.startsWith(q + "/"),
                    "Aliased file destinations: " + p);
            seen.add(n);
        }
    }
    private static Map<String, String> snapshot(Path root, Collection<String> names) throws IOException {
        aliases(names); Map<String, String> m = new TreeMap<>();
        for (String name : names) m.put(name, hash(read(root, name)));
        return m;
    }
    private static void matches(Path root, Map<String, String> expected) throws IOException {
        for (var e : expected.entrySet())
            require(e.getValue().equals(hash(read(root, e.getKey()))), "Observed file mismatch: " + e.getKey());
    }
    private static void put(Path root, String name, byte[] raw) throws IOException {
        Path p = file(root, name);
        if (raw == null) Files.deleteIfExists(p); else PracticalUpdate.write(p, raw);
    }
    private static void exact(Map<String, String> m, String... names) throws IOException {
        require(m.keySet().equals(Set.of(names)), "Unknown/missing state fields");
    }
    private static Map<String, String> load(Path root, String name, String magic) throws IOException {
        byte[] b = read(root, name); require(b != null, "Missing " + name);
        return ReleaseTarget.parse(b, magic);
    }
    private static String identity(ReleaseTarget.Identity i) {
        return String.join("|", i.pack(), i.release(), i.envelopeHash(), i.descriptorHash(), i.role());
    }
    private static ReleaseTarget.Identity identity(String s) throws IOException {
        String[] p = s.split("\\|", -1);
        require(p.length == 5 && p[0].equals(ReleaseTarget.PACK) && p[1].matches("[a-z0-9][a-z0-9._-]{0,95}")
                && p[2].matches("[0-9a-f]{64}") && p[3].matches("[0-9a-f]{64}")
                && Set.of(ReleaseTarget.CLIENT, ReleaseTarget.SERVER).contains(p[4]), "Invalid installed identity");
        return new ReleaseTarget.Identity(p[0], p[1], p[2], p[3], p[4]);
    }
    private record Installed(ReleaseTarget.Identity identity, String root, String attempt, Map<String, String> payloads,
            Map<String, String> checks) {}
    private static Installed installed(Path root) throws IOException {
        var m = load(root, INSTALLED, "MCA-INSTALLED-1");
        Map<String, String> fields = new TreeMap<>(m), payloadRows = new TreeMap<>(), checkRows = new TreeMap<>();
        for (String k : m.keySet()) {
            if (k.startsWith("payload.")) { payloadRows.put(k.substring(8), m.get(k)); fields.remove(k); }
            if (k.startsWith("check.")) { checkRows.put(k.substring(6), m.get(k)); fields.remove(k); }
        }
        exact(fields, "root", "identity", "attempt", "plan", "policy", "operations", "binding");
        String recordedRoot = un64(m.get("root"));
        for (String k : List.of("plan", "policy", "binding")) require(m.get(k).matches("[0-9a-f]{64}"), "Invalid completion receipt");
        require(m.get("attempt").matches("[a-z0-9][a-z0-9._-]{0,95}"), "Invalid installed attempt");
        require(m.get("operations").matches("[a-z0-9,.-]+"), "Invalid operation receipt");
        var payloads = unrows(payloadRows);
        var checks = unrows(checkRows);
        require(!payloads.isEmpty() && checks.entrySet().containsAll(payloads.entrySet()) && checks.containsKey("packwiz.json")
                && !checks.get("packwiz.json").equals("absent"), "Incomplete payload/ledger receipt");
        for (String p : payloads.keySet()) payloadPath(p);
        require(payloads.values().stream().allMatch(h -> h.matches("[0-9a-f]{64}")), "Invalid payload receipt hash");
        require(checks.keySet().stream().noneMatch(p -> p.toLowerCase(Locale.ROOT).startsWith(DIR + "/")),
                "State cannot verify itself");
        var target = identity(m.get("identity"));
        require(!payloads.containsKey(PracticalUpdate.JEI_SCRIPT)
                || target.role().equals(ReleaseTarget.CLIENT), "Installed JEI script is client-only");
        // Original client relocation fix, Materie/AI-assisted, 2026-12-07, MIT.
        // Completed Prism receipts describe installed content, not an immutable
        // filesystem address. Transactions/pending recovery remain path-bound.
        require(recordedRoot.equals(root.toString())
                || (target.role().equals(ReleaseTarget.CLIENT)
                    && checks.getOrDefault(PrismPlatform.RECEIPT, "absent").matches("[0-9a-f]{64}")),
                "Installed root association changed; only verified Prism client installations support relocation");
        require(Path.of(recordedRoot).isAbsolute(), "Invalid recorded installation root");
        return new Installed(target, recordedRoot, m.get("attempt"), payloads, checks);
    }
    private static Map<String, String> pending(Path root) throws IOException {
        var m = load(root, PENDING, "MCA-PENDING-1");
        exact(m, "root", "attempt", "target", "binding", "backup", "inventory", "phase");
        require(un64(m.get("root")).equals(root.toString()), "Pending root association changed");
        identity(m.get("target"));
        require(m.get("attempt").matches("[a-z0-9][a-z0-9._-]{0,95}")
                && m.get("binding").matches("[0-9a-f]{64}") && m.get("inventory").matches("[0-9a-f]{64}"),
                "Invalid pending binding");
        require(m.get("backup").matches("backup-[a-f0-9-]{36}")
                && Set.of("prepared", "mutating").contains(m.get("phase")), "Invalid pending recovery path/phase");
        return m;
    }
    private static Map<String, String> inventory(Path root, Map<String, String> p) throws IOException {
        String name = DIR + "/" + p.get("backup") + "/inventory.mca";
        byte[] raw = read(root, name);
        require(raw != null && hash(raw).equals(p.get("inventory")), "Backup inventory missing/changed");
        var inv = unrows(ReleaseTarget.parse(raw, "MCA-BACKUP-1"));
        require(inv.containsKey(INSTALLED) && !inv.containsKey(PENDING), "Invalid backup state boundary");
        require(Arrays.equals(read(root, DIR + "/" + p.get("backup") + "/inventory.tsv"), inventoryText(inv)),
                "Readable backup inventory missing/changed");
        for (var e : inv.entrySet()) if (!e.getValue().equals("absent"))
            require(e.getValue().equals(hash(read(root, DIR + "/" + p.get("backup") + "/files/" + e.getKey()))),
                    "Backup file missing/changed: " + e.getKey());
        return inv;
    }
    private static byte[] inventoryText(Map<String, String> inv) {
        StringBuilder text = new StringBuilder("path\tsha256-or-absent\n");
        new TreeMap<>(inv).forEach((p,h) -> text.append(p).append('\t').append(h).append('\n'));
        return bytes(text.toString());
    }
    /** Read-only. Never discovers, repairs, clears pending or applies policy on Play. */
    public static Observation observe(Path input) {
        try {
            Path root = input.toRealPath();
            Installed i = read(root, INSTALLED) == null ? null : installed(root);
            if (read(root, PENDING) != null) {
                var p = pending(root); String backup = DIR + "/" + p.get("backup");
                var inv = inventory(root, p);
                if (i != null && i.attempt.equals(p.get("attempt")) && identity(i.identity).equals(p.get("target"))
                        && load(root, INSTALLED, "MCA-INSTALLED-1").get("binding").equals(p.get("binding"))) {
                    matches(root, i.checks);
                    PrismPlatform.verifyRecovery(root, root.resolve(backup), true);
                    PrismPlatform.verifyInstalled(root, i.identity, i.root);
                    ServerPlatform.verifyRecovery(root, root.resolve(backup), true);
                    ServerPlatform.verifyInstalled(root, i.identity);
                    return new Observation(Status.COMMITTED_PENDING, i.identity, false, true,
                            "Verified commit; finish pending cleanup under lock", backup);
                }
                try {
                    matches(root, inv);
                    PrismPlatform.verifyRecovery(root, root.resolve(backup), false);
                    ServerPlatform.verifyRecovery(root, root.resolve(backup), false);
                    if (i != null) matches(root, i.checks);
                    if (i != null) PrismPlatform.verifyInstalled(root, i.identity, i.root);
                    if (i != null) ServerPlatform.verifyInstalled(root, i.identity);
                    return new Observation(Status.INTERRUPTED_UNCHANGED, i == null ? null : i.identity,
                            i != null, true, "All affected preimages verified; acknowledge before retry", backup);
                } catch (IOException changed) {
                    return new Observation(Status.MIXED, i == null ? null : i.identity, false, false,
                            changed.getMessage() + "; restore and verify every inventory row", backup);
                }
            }
            if (i != null) {
                matches(root, i.checks);
                PrismPlatform.verifyInstalled(root, i.identity, i.root);
                ServerPlatform.verifyInstalled(root, i.identity);
                return new Observation(Status.COMPLETE, i.identity, true, true, "Verified installed receipt and payloads/ledger", null);
            }
            require(read(root, "packwiz.json") == null && read(root, PracticalUpdate.STATE + "/READY.txt") == null
                    && read(root, PracticalUpdate.STATE + "/PENDING.txt") == null
                    && read(root, PracticalUpdate.STATE + "/owned.tsv") == null, "Legacy installation needs reviewed exact-baseline admission");
            for (String d : List.of("mods", "resourcepacks", "shaderpacks", "moonlight-global-datapacks")) {
                file(root, d + "/path-check");
                Path dir = root.resolve(d);
                if (Files.isDirectory(dir)) try (var entries = Files.list(dir)) {
                    require(entries.findAny().isEmpty(), "Unowned existing payload folder: " + d);
                }
            }
            return new Observation(Status.EMPTY, null, false, true, "Fresh incomplete installation", null);
        } catch (Exception e) {
            return new Observation(Status.UNKNOWN, null, false, false, e.getMessage(), null);
        }
    }
    /** Client-only escape hatch for changed/missing owned payloads after a completed
     * installation. All non-payload receipts, ledger and launcher checks remain strict.
     * Unsafe/unreadable paths and pending work never qualify. Does not write or repair. */
    public static LocalChanges localChanges(Path input) {
        try {
            Path root = input.toRealPath();
            require(read(root, PENDING) == null
                    && read(root, PracticalUpdate.STATE + "/PENDING.txt") == null, "Pending recovery");
            Installed i = installed(root);
            require(i.identity.role().equals(ReleaseTarget.CLIENT), "Client launch only");
            List<String> changed = new ArrayList<>();
            Map<String, String> observed = snapshot(root, i.checks.keySet());
            for (var e : i.checks.entrySet()) {
                if (!e.getValue().equals(observed.get(e.getKey()))) {
                    require(i.payloads.containsKey(e.getKey()), "Changed ancillary state: " + e.getKey());
                    changed.add(e.getKey());
                }
            }
            require(!changed.isEmpty(), "No local payload changes");
            PrismPlatform.verifyInstalled(root, i.identity, i.root);
            ServerPlatform.verifyInstalled(root, i.identity);
            Map<String, String> binding = new TreeMap<>(rows(observed));
            binding.put("receipt", hash(read(root, INSTALLED)));
            binding.put("root", b64(root.toString()));
            return new LocalChanges(i.identity, hash(wire("MCA-LOCAL-CHANGES-1", binding)), changed);
        } catch (Exception e) {
            return null;
        }
    }
    private static void payloadPath(String p) throws IOException {
        require(PracticalUpdate.payloadName(p), "Non-payload ownership: " + p);
        installedPath(p);
    }
    /** Actual packwiz payload manifest, pinned by the selected complete role closure.
     * Hash/size association reconciles destinations with descriptor payload assets.
     */
    private static Map<String, String> payloads(ReleaseTarget.CompleteTarget t, byte[] manifest) throws Exception {
        var candidates = t.assets().values().stream().filter(a -> a.path().equals(t.identity().role() + "/payloads.tsv")
                && a.kind().equals("metadata") && a.role().equals(t.identity().role())).toList();
        require(candidates.size() == 1, "Missing unique target-bound payload manifest");
        ReleaseTarget.verifyAsset(candidates.getFirst(), new ByteArrayInputStream(manifest));
        Map<String, String> out = new TreeMap<>();
        // Manifest may use stock SHA-1/SHA-512; match those through verified supplied bytes
        // in prepare's caller source, not by equating unlike hash algorithms.
        for (String line : new String(manifest, StandardCharsets.UTF_8).split("\n")) {
            String[] p = line.split("\t", -1);
            require(p.length == 3 && Set.of("SHA-1", "SHA-256", "SHA-512").contains(p[1]), "Invalid payload manifest");
            payloadPath(p[0]);
            require(!p[0].equals(PracticalUpdate.JEI_SCRIPT)
                    || t.identity().role().equals(ReleaseTarget.CLIENT), "JEI script is client-only");
            require(out.put(p[0], p[1] + "|" + p[2]) == null, "Duplicate payload destination");
        }
        aliases(out.keySet()); require(!out.isEmpty(), "Empty role payload manifest");
        return out;
    }
    public static Prepared prepare(Path input, ReleaseTarget.CompleteTarget t, byte[] manifest, byte[] policy,
            ConfigPolicy.Context context, ReleaseTarget.Capabilities caps, String start,
            ReleaseTarget.Source source, Adapter adapter) throws Exception {
        Path root = input.toRealPath(); file(root, INSTALLED);
        t.envelope().compatible(caps, t.identity().role());
        Observation o = observe(root);
        require(o.status == Status.EMPTY || o.status == Status.COMPLETE, o.reason);
        require(context.fresh() == (o.status == Status.EMPTY), "Fresh/existing context differs from observed state");
        if (o.installed != null) require(o.installed.role().equals(t.identity().role()), "Installed role mismatch");
        if (o.installed != null) ReleaseTarget.verifyContinuity(o.installed, new ReleaseTarget.Offer(
                "accepted", t.identity().release(), t.identity().envelopeHash()));
        t.supportsStart(start, o.installed == null ? "-" : o.installed.descriptorHash());
        Set<String> required = new HashSet<>(t.envelope().operations(t.identity().role()));
        require(required.containsAll(Set.of("payloads", ConfigPolicy.OPERATION)),
                "Target must declare payloads and config-policy-v1 operations");
        required.remove("payloads"); required.remove(ConfigPolicy.OPERATION);
        require(adapter.operations().containsAll(required), "No backend adapter for required operations: " + required);
        adapter.preflight(root, t);
        Map<String, String> pins = payloads(t, manifest), next = new TreeMap<>();
        // Every destination must match exactly one selected-role descriptor payload.
        List<ReleaseTarget.Asset> assets = new ArrayList<>(t.assets().values().stream()
                .filter(a -> a.kind().equals("payload") && a.role().equals(t.identity().role())).toList());
        Map<String, Map<String, String>> verified = new HashMap<>();
        for (var a : assets) {
            try (var in = source.openAsset(t.identity().release(), a)) {
                var sha1 = java.security.MessageDigest.getInstance("SHA-1");
                var sha256 = java.security.MessageDigest.getInstance("SHA-256");
                var sha512 = java.security.MessageDigest.getInstance("SHA-512");
                byte[] buffer = new byte[65536]; long count = 0; int n;
                while ((n = in.read(buffer)) != -1) {
                    count += n; require(count <= a.size(), "Payload size exceeds target pin");
                    sha1.update(buffer, 0, n); sha256.update(buffer, 0, n); sha512.update(buffer, 0, n);
                }
                var hex = HexFormat.of();
                var hashes = Map.of("SHA-1", hex.formatHex(sha1.digest()), "SHA-256", hex.formatHex(sha256.digest()),
                        "SHA-512", hex.formatHex(sha512.digest()));
                require(count == a.size() && hashes.get("SHA-256").equals(a.hash()), "Payload hash/size mismatch");
                verified.put(a.id(), hashes);
            }
        }
        for (var p : pins.entrySet()) {
            String[] pin = p.getValue().split("\\|");
            List<ReleaseTarget.Asset> matching = new ArrayList<>();
            for (var a : assets) if (verified.get(a.id()).get(pin[0]).equals(pin[1])) matching.add(a);
            require(matching.size() == 1, "Manifest/descriptor payload association ambiguous/missing: " + p.getKey());
            var a = matching.getFirst(); assets.remove(a); next.put(p.getKey(), a.hash());
        }
        require(assets.isEmpty(), "Descriptor payload omitted by manifest");
        Map<String, String> old = o.installed == null ? Map.of() : installed(root).payloads;
        for (String p : next.keySet()) if (!old.containsKey(p))
            require(read(root, p) == null, "New managed destination occupied: " + p);
        var config = ConfigPolicy.preview(t, policy, context, p -> read(root, p));
        Set<String> names = new TreeSet<>(old.keySet()); names.addAll(next.keySet());
        names.addAll(config.observed().keySet());
        for (String p : adapter.affected()) {
            String folded = p.toLowerCase(Locale.ROOT);
            require(!folded.startsWith(DIR + "/")
                    && List.of("mods/", "resourcepacks/", "shaderpacks/", "moonlight-global-datapacks/",
                        "config/", "defaultconfigs/", "saves/", "kubejs/").stream().noneMatch(folded::startsWith)
                    && !config.observed().containsKey(p) && !names.contains(p)
                    && !Set.of("packwiz.json", "options.txt", "server.properties").contains(folded),
                    "Adapter affected path overlaps reserved ownership: " + p);
            names.add(p);
        }
        names.add("packwiz.json"); names.add(INSTALLED);
        return new Prepared(root, t, config, adapter, next, snapshot(root, names),
                o.installed == null ? "install" : "update");
    }
    private static void emit(Listener l, Accepted a, String stage, Mutation m) {
        if (l != null) try { l.progress(new Progress(a.attempt, a.plan.target.identity(), stage, m)); }
        catch (RuntimeException ignored) { /* UI failures do not alter backend mutation classification. */ }
    }
    private static FileChannel channel(Path root) throws IOException {
        Path lock = file(root, DIR + "/update.lock"); Files.createDirectories(lock.getParent());
        return FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }
    public static Result apply(Accepted a, boolean stopped, Listener listener) {
        Prepared p = a.plan; Mutation mutation = Mutation.NONE; String stage = "preflight", backup = null;
        String log = null;
        try (var channel = channel(p.root); var lock = channel.tryLock()) {
            require(lock != null, "Another updater holds the cooperative lock");
            require(stopped, "Stop game/server and explicitly confirm before applying");
            require(p.affected.equals(p.adapter.affected()) && p.operations.equals(p.adapter.operations())
                    && p.adapterBinding.equals(p.adapter.binding())
                    && p.externalAffected.equals(p.adapter.externalAffected()),
                    "Adapter plan changed; preview and accept again");
            require(read(p.root, PENDING) == null, "Pending attempt requires verified recovery");
            ReleaseTarget.verifyBinding(a.binding, ReleaseTarget.binding(p.target, p.root, a.attempt,
                    p.digest, p.baseline, p.action));
            matches(p.root, p.before); p.policy.revalidate(n -> read(p.root, n));
            require(observe(p.root).status == (p.action.equals("install") ? Status.EMPTY : Status.COMPLETE),
                    "Installed baseline changed; preview again");
            p.adapter.preflight(p.root, p.target);
            stage = "backup"; emit(listener, a, stage, mutation);
            String id = "backup-" + UUID.randomUUID(); backup = DIR + "/" + id; log = backup + "/events.log";
            Path backupRoot = p.root.resolve(backup);
            Files.createDirectories(backupRoot);
            for (var e : p.before.entrySet()) if (!e.getValue().equals("absent")) {
                byte[] raw = read(p.root, e.getKey());
                require(hash(raw).equals(e.getValue()), "Changed during backup: " + e.getKey());
                put(backupRoot, "files/" + e.getKey(), raw);
            }
            byte[] inv = wire("MCA-BACKUP-1", rows(p.before));
            put(backupRoot, "inventory.mca", inv);
            put(backupRoot, "inventory.tsv", inventoryText(p.before));
            put(backupRoot, "RESTORE.txt", (
                    "STOP the game/server and updater. Preserve any later edits separately.\n"
                    + "Installation root: " + p.root + "\n"
                    + "Verify pending-bound inventory.mca, readable inventory.tsv and saved-file SHA-256s.\n"
                    + "For EVERY inventory.tsv row, restore files/<path> to the SAME installation root.\n"
                    + "absent means remove ONLY that exact file, preserving later edits elsewhere first.\n"
                    + "Include installed state, packwiz ledger, configs and declared tool/launcher files.\n"
                    + "Do not remove pending manually: call acknowledgeRecovery after ALL preimages match.\n"
                    + "Keep unknown extras, preferences, logs and backups. This is NOT a world backup.\n"
                    + "For a dedicated update, coherent-backup.txt points to the separate matching full backup.\n"
                    + "Use its RESTORE.txt for matching world+installation recovery; do not mix snapshots.\n"
                    + "Restoring binaries cannot undo world changes. No automatic rollback or atomicity.\n")
                    .getBytes(StandardCharsets.UTF_8));
            Files.writeString(backupRoot.resolve("events.log"), "attempt=" + a.attempt + "\n", StandardOpenOption.CREATE_NEW);
            Map<String, String> pending = new TreeMap<>(Map.of("root", b64(p.root.toString()), "attempt", a.attempt,
                    "target", identity(p.target.identity()), "binding", hash(a.binding), "backup", id,
                    "inventory", hash(inv), "phase", "prepared"));
            inventory(p.root, pending); matches(p.root, p.before);
            if (p.action.equals("update") && p.target.identity().role().equals(ReleaseTarget.SERVER)) {
                ServerBackup.Gate gate = p.adapter.serverBackup();
                require(gate != null, "Dedicated updates require the coherent stopped-server backup gate");
                ServerBackup.Receipt receipt = gate.complete(p.root);
                put(backupRoot, "coherent-backup.txt", (receipt.directory() + "\ninventory-sha256="
                        + receipt.inventoryHash() + "\n").getBytes(StandardCharsets.UTF_8));
            }
            p.adapter.beforeMutation(p.root, backupRoot, p.target, p.action.equals("update"));
            matches(p.root, p.before); p.policy.revalidate(n -> read(p.root, n));
            put(p.root, PENDING, wire("MCA-PENDING-1", pending));
            stage = "install"; pending.put("phase", "mutating");
            // Conservatively classify a crash from this point, even before backend invocation.
            mutation = Mutation.POSSIBLE;
            put(p.root, PENDING, wire("MCA-PENDING-1", pending)); emit(listener, a, stage, mutation);
            p.adapter.install(p.root, backupRoot, p.target);
            matches(p.root, p.payloads);
            Installed old = read(p.root, INSTALLED) == null ? null : installed(p.root);
            if (old != null) for (String n : old.payloads.keySet()) if (!p.payloads.containsKey(n))
                require(read(p.root, n) == null, "Retired payload still present: " + n);
            p.policy.revalidate(n -> read(p.root, n));
            stage = "policy"; emit(listener, a, stage, mutation);
            for (var e : p.policy.outputs().entrySet()) put(p.root, e.getKey(), e.getValue());
            for (var e : p.policy.outputs().entrySet())
                require(hash(read(p.root, e.getKey())).equals(hash(e.getValue())), "Policy verification failed: " + e.getKey());
            p.adapter.verify(p.root, p.target); matches(p.root, p.payloads);
            Set<String> retired = new TreeSet<>();
            if (old != null) for (String n : old.payloads.keySet()) if (!p.payloads.containsKey(n)) {
                require(read(p.root, n) == null, "Retired payload reappeared: " + n); retired.add(n);
            }
            Map<String, String> policyFinal = new TreeMap<>(p.policy.observed());
            p.policy.outputs().forEach((k,v) -> policyFinal.put(k, hash(v)));
            matches(p.root, policyFinal);
            Set<String> checked = new TreeSet<>(p.payloads.keySet()); checked.add("packwiz.json");
            checked.addAll(retired);
            checked.addAll(p.affected);
            Map<String, String> checks = snapshot(p.root, checked);
            require(!checks.get("packwiz.json").equals("absent"), "Installer did not write packwiz.json");
            stage = "commit";
            Map<String, String> receipt = new TreeMap<>(Map.of("root", b64(p.root.toString()),
                    "identity", identity(p.target.identity()), "attempt", a.attempt, "plan", p.digest,
                    "policy", p.policy.digest(), "operations", String.join(",", p.target.envelope().operations(p.target.identity().role())),
                    "binding", hash(a.binding)));
            rows(p.payloads).forEach((k,v) -> receipt.put("payload." + k, v));
            rows(checks).forEach((k,v) -> receipt.put("check." + k, v));
            put(p.root, INSTALLED, wire("MCA-INSTALLED-1", receipt));
            require(observe(p.root).status == Status.COMMITTED_PENDING, "Committed state verification failed");
            Files.delete(file(p.root, PENDING)); mutation = Mutation.VERIFIED;
            Files.writeString(backupRoot.resolve("events.log"), "committed\n", StandardOpenOption.APPEND);
            emit(listener, a, "complete", mutation);
            return new Result(a.attempt, p.target.identity(), "complete", mutation, observe(p.root),
                    "Required operations and installed payloads verified", log, backup, null);
        } catch (Exception e) {
            if (log != null) try {
                Files.writeString(file(p.root, log), "failure stage=" + stage + ": " + e + "\n", StandardOpenOption.APPEND);
            } catch (IOException ignored) {}
            return new Result(a.attempt, p.target.identity(), stage, mutation, observe(p.root), e.getMessage(),
                    log, backup, backup == null ? "Correct problem, preview and accept again"
                    : "Read " + backup + "/RESTORE.txt; use observe/acknowledgeRecovery, never blindly retry");
        }
    }
    /** Does NOT restore files. Clears pending only after verified untouched/restored preimages
     * or a fully verified attempt-bound commit. Must be an explicit recovery action. */
    public static Observation acknowledgeRecovery(Path input) throws Exception {
        Path root = input.toRealPath();
        try (var channel = channel(root); var lock = channel.tryLock()) {
            require(lock != null, "Another updater holds the cooperative lock");
            Observation o = observe(root);
            require(o.status == Status.INTERRUPTED_UNCHANGED || o.status == Status.COMMITTED_PENDING,
                    "Recovery verification refused: " + o.reason);
            Files.delete(file(root, PENDING));
            return observe(root);
        }
    }
    /** Parent must verify both the task-03 binding and current committed state. */
    public static byte[] completion(Accepted a) throws Exception {
        Path root = a.plan.root; Observation o = observe(root);
        require(o.status == Status.COMPLETE && a.plan.target.identity().equals(o.installed), "No verified completion");
        var m = load(root, INSTALLED, "MCA-INSTALLED-1");
        require(a.attempt.equals(m.get("attempt")) && a.plan.digest.equals(m.get("plan"))
                && hash(a.binding).equals(m.get("binding")), "Wrong attempt/plan completion");
        return wire("MCA-COMPLETION-1", Map.of("binding-sha256", hash(a.binding),
                 "state-sha256", hash(read(root, INSTALLED)), "status", "committed"));
    }
    /** Cross-process parent check: interchange alone or a last-good target is insufficient. */
    public static Observation verifyCompletion(Path input, ReleaseTarget.CompleteTarget target,
            byte[] binding, byte[] result) throws Exception {
        Path root = input.toRealPath();
        String stateHash = ReleaseTarget.verifyCompletion(result, binding);
        var b = ReleaseTarget.parse(binding, "MCA-BINDING-1");
        ReleaseTarget.verifyBinding(binding, ReleaseTarget.binding(target, root, b.get("attempt"),
                b.get("plan-sha256"), b.get("baseline-sha256"), b.get("action")));
        Observation o = observe(root);
        require(o.status == Status.COMPLETE && target.identity().equals(o.installed), "No complete target commit");
        require(stateHash.equals(hash(read(root, INSTALLED))), "Completion receipt bytes changed");
        var m = load(root, INSTALLED, "MCA-INSTALLED-1");
        require(m.get("attempt").equals(b.get("attempt")) && m.get("plan").equals(b.get("plan-sha256"))
                && m.get("binding").equals(hash(binding)), "Completion does not match accepted attempt/plan");
        return o;
    }
}
