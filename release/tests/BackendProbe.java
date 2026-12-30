/* Original MIT synthetic backend regressions. No real pack payloads or execution.
 * Targets pass the public byte/hash/closure resolver; no private constructors.
 * Synthetic receipts model predecessor identity admission, not world migration.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import static dev.materie.monocreate.setup.SafetyProbe.*;

public final class BackendProbe {
    static final String CLIENT = ReleaseTarget.CLIENT, SERVER = ReleaseTarget.SERVER;
    // Independent compatibility oracle, reviewed published v1.2.7 identities.
    static final Map<String, String> STARTS = Map.of(
        "test-2026.12.06-rc3", "e6bb40a8053dabfa2ee29c46ccfaa1369b9ba5ab9f5fc06d6d45ba73395e8525",
        "v1.2", "6d89c5b5ada4a49c9121ec8c845c873080ec1c14ceff44049cf4f5c7d98e21f0",
        "v1.2.1", "da31fad023bb08326b433749bee5e00f033054ca4eedbb290f094902762f3087",
        "v1.2.2", "8d122b055c41fe433915536ce3079fa74a2e8bf5ba7d40ae5bedb5e0e611deca",
        "v1.2.3", "93dfb2cf637da9403f39a1d5e19259023e5c446a1307d33715474212eb57d0a2",
        "v1.2.4", "a3e290c6b2161f599779380e920afa937b149074d91197a9fe466c2ad76a7b0e",
        "v1.2.5", "9c2f8af515d0081408e9971dc6cdb9327d4099f206080b5434c58c78dbc644b7",
         "v1.2.6", "4123826ec4413f69b180ce3099bcab4d47f8fd8d3cbc6e3134759771359e3075");
    static final String V127 = "4771dc822f41a30b15e96d8013b4c45180c7ba0a1c7770fe36aa25c0669dada5";
    static final String V128 = "f1f3dbd5617246c189daf00cf7c9868adba794f603f1114dd7e19ce1bf242f9d";
    static final String V129 = "3e5abbf01480a5269b53834ae68f632142af818d1455fb8543a5a4b19730da5f";
    static final ReleaseTarget.Capabilities CAPS = new ReleaseTarget.Capabilities(
        1, 21, Set.of(1), Set.of(1), Set.of("payloads", ConfigPolicy.OPERATION),
        Set.of(1), Set.of("fixture"), Set.of("fixture"), Set.of("fixture"));
    static final byte[] POLICY = bytes("MCA-POLICY-1\nprofile=selected-v1\n");
    static String hash(byte[] raw) { return ReleaseTarget.sha256(raw); }
    static String b64(String raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes(raw));
    }
    static byte[] wire(String magic, Map<String, String> fields) {
        StringBuilder result = new StringBuilder(magic + "\n");
        new TreeMap<>(fields).forEach((key, value) -> result.append(key).append('=').append(value).append('\n'));
        return bytes(result.toString());
    }
    static void put(Path root, String path, byte[] raw) throws IOException {
        Path p = root.resolve(path);
        Files.createDirectories(p.getParent());
        Files.write(p, raw);
    }
    static final class Fixture implements ReleaseTarget.Source {
        final String release;
        final Map<String, byte[]> files = new TreeMap<>();
        final Map<String, String> descriptor = new TreeMap<>(), envelope = new TreeMap<>();
        Fixture(String release) {
            this.release = release;
            descriptor.putAll(Map.of("pack", ReleaseTarget.PACK, "release", release, "minecraft", "1.21.1",
                "neoforge", "21.1.265", "java-min", "21"));
            for (String role : List.of(CLIENT, SERVER)) {
                String prefix = role.equals(CLIENT) ? "client" : "server";
                byte[] payload = bytes("original synthetic " + role + " " + release + "\n");
                add(prefix + "-payload", role + "/synthetic.txt", "payload", role, payload, "-");
                add(prefix + "-metadata", role + "/payloads.tsv", "metadata", role,
                    bytes("mods/synthetic.jar\tSHA-256\t" + hash(payload) + "\n"), "-");
                add(prefix + "-index", role + "/index.toml", "index", role, bytes("synthetic index\n"),
                    prefix + "-metadata," + prefix + "-payload");
                add(prefix + "-pack", role + "/pack.toml", "pack", role, bytes("synthetic pack\n"), prefix + "-index");
                descriptor.put(role, prefix + "-pack");
            }
            add("policy", "selected-policy.mca", "policy", "shared", POLICY, "-");
            descriptor.put("policy", "policy");
            for (String tool : List.of("updater", "bootstrap", "installer")) {
                add(tool + "-fixture", "tools/" + tool + ".txt", tool, "shared", bytes("not executable " + tool), "-");
                descriptor.put(tool, tool + "-fixture");
            }
            add("loader-neoforge-21.1.265", "tools/loader.txt", "loader", "shared", bytes("not executable loader"), "-");
            descriptor.put("loader", "loader-neoforge-21.1.265");
            add("source", "sources/original.txt", "source", "shared", bytes("synthetic source\n"), "-");
            add("notice", "notices/original.txt", "notice", "shared", bytes("synthetic notice\n"), "-");
            descriptor.put("sources", "source"); descriptor.put("notices", "notice");
            envelope.putAll(Map.of("pack", ReleaseTarget.PACK, "release", release, "display", "Synthetic fixture",
                "descriptor", "target.mca", "descriptor-schema", "1", "policy-schema", "1",
                "stable-min", "1", "java-min", "21", "updater", "fixture", "updater-protocol", "1"));
            envelope.putAll(Map.of("bootstrap", "fixture", "installer", "fixture", "pack-format", "fixture",
                "operations", "payloads,config-policy-v1", "guide", "bundled"));
            envelope.put("starts", "empty,same-target," + String.join(",", new TreeSet<>(STARTS.keySet())));
            STARTS.forEach((name, pin) -> envelope.put("start." + name, pin));
            seal();
        }
        void add(String id, String path, String kind, String role, byte[] raw, String dependencies) {
            files.put(path, raw);
            descriptor.put("asset." + id, path + "|" + hash(raw) + "|" + kind + "|" + role + "|" + raw.length
                    + "|release|" + dependencies);
        }
        void seal() {
            files.put("target.mca", wire("MCA-TARGET-1", descriptor));
            envelope.put("descriptor-sha256", hash(files.get("target.mca")));
            files.put("envelope.mca", wire("MCA-ENVELOPE-1", envelope));
        }
        public byte[] read(String fixed, String path) throws IOException {
            require(fixed.equals(release), "Never resolve a moving release");
            byte[] result = files.get(path);
            if (result == null) throw new IOException("Missing fixture asset: " + path);
            return result.clone();
        }
        ReleaseTarget.Offer offer() { return new ReleaseTarget.Offer("stable", release, hash(files.get("envelope.mca"))); }
        ReleaseTarget.CompleteTarget resolve(String role) throws IOException {
            return ReleaseTarget.resolve(offer(), role, CAPS, this);
        }
        InstallState.Prepared prepare(Path root, String role, String start, Adapter adapter) throws Exception {
            var target = resolve(role);
            boolean fresh = InstallState.observe(root).status() == InstallState.Status.EMPTY;
            return InstallState.prepare(root, target, files.get(role + "/payloads.tsv"), POLICY,
                new ConfigPolicy.Context(role, fresh, !fresh && role.equals(SERVER) ? "world" : null),
                CAPS, start, this, adapter);
        }
    }
    /** Only original tiny fixture bytes are copied; never substitutes for production packwiz acceptance. */
    static final class Adapter implements InstallState.Adapter {
        final Fixture fixture;
        final String role;
        String fault = "";
        byte[] pending;
        ServerBackup.Gate gate;
        int calls;
        Adapter(Fixture fixture, String role) { this.fixture = fixture; this.role = role; }
        public Set<String> operations() { return Set.of(); }
        public Set<String> affected() { return Set.of(); }
        public void preflight(Path root, ReleaseTarget.CompleteTarget target) {}
        public ServerBackup.Gate serverBackup() { return gate; }
        public void install(Path root, Path backup, ReleaseTarget.CompleteTarget target) throws Exception {
            calls++;
            pending = Files.readAllBytes(root.resolve(InstallState.PENDING));
            if (fault.equals("unchanged")) throw new IOException("fixture interrupted before writes");
            put(root, "mods/synthetic.jar", fault.equals("mixed") ? bytes("partial") : fixture.files.get(role + "/synthetic.txt"));
            if (fault.equals("mixed")) throw new IOException("fixture interrupted after writes");
            put(root, "packwiz.json", bytes("{\"synthetic\":\"" + fixture.release + "\"}\n"));
        }
        public void verify(Path root, ReleaseTarget.CompleteTarget target) throws IOException {
            require(Arrays.equals(Files.readAllBytes(root.resolve("mods/synthetic.jar")),
                    fixture.files.get(role + "/synthetic.txt")), "Synthetic adapter verification");
        }
    }
    static void complete(InstallState.Result result) {
        require(result.mutation() == InstallState.Mutation.VERIFIED
                && result.state().status() == InstallState.Status.COMPLETE, "Expected completion: " + result);
    }
    static Adapter seed(Path root, String role) throws Exception {
        var old = new Fixture("synthetic-old");
        var adapter = new Adapter(old, role);
        complete(InstallState.apply(old.prepare(root, role, "empty", adapter).accept("seed"), true, null));
        return adapter;
    }
    static void identity(Path root, String role, String release, String descriptor) throws Exception {
        var receipt = new TreeMap<>(ReleaseTarget.parse(Files.readAllBytes(root.resolve(InstallState.INSTALLED)), "MCA-INSTALLED-1"));
        receipt.put("identity", String.join("|", ReleaseTarget.PACK, release, "a".repeat(64), descriptor, role));
        put(root, InstallState.INSTALLED, wire("MCA-INSTALLED-1", receipt));
        require(InstallState.observe(root).status() == InstallState.Status.COMPLETE, "Synthetic predecessor receipt");
    }
    static void admission(Path base, Path publishedEnvelope) throws Exception {
        var published = ReleaseTarget.inspect(Files.readAllBytes(publishedEnvelope));
        var starts = new TreeMap<>(STARTS);
        if (!published.value("release").equals("v1.2.7")) starts.put("v1.2.7", V127);
        if (!Set.of("v1.2.7", "v1.2.8").contains(published.value("release"))) starts.put("v1.2.8", V128);
        if (!Set.of("v1.2.7", "v1.2.8", "v1.2.9").contains(published.value("release")))
            starts.put("v1.2.9", V129);
        var expected = new TreeSet<>(starts.keySet()); expected.addAll(Set.of("empty", "same-target"));
        require(new TreeSet<>(List.of(published.value("starts").split(","))).equals(expected), "Published start inventory");
        starts.forEach((name, pin) -> require(pin.equals(published.value("start." + name)), "Published predecessor pin " + name));
        var next = new Fixture("synthetic-next");
        next.envelope.put("starts", "empty,same-target," + String.join(",", starts.keySet()));
        starts.forEach((name, pin) -> next.envelope.put("start." + name, pin));
        next.seal();
        for (String role : List.of(CLIENT, SERVER)) {
            Path root = Files.createDirectory(base.resolve(role));
            seed(root, role);
            put(root, "config/personal.txt", bytes("personal configuration\n"));
            Path world = Files.createDirectory(root.resolve("world"));
            Path backups = Files.createDirectory(base.resolve(role + "-backups"));
            for (var row : starts.entrySet()) {
                identity(root, role, row.getKey(), row.getValue());
                var adapter = new Adapter(next, role);
                require(next.prepare(root, role, row.getKey(), adapter).action().equals("update"), "Supported predecessor " + row);
                require(adapter.calls == 0, "Admission is read-only");
                if (role.equals(SERVER)) adapter.gate = new ServerBackup.Gate(
                    new ServerBackup.Request(root, backups, List.of(world), List.of(), List.of(), true),
                    () -> true, () -> false, null);
                complete(InstallState.apply(next.prepare(root, role, row.getKey(), adapter)
                    .accept("from-" + row.getKey()), true, null));
                require(Files.readString(root.resolve("config/personal.txt")).equals("personal configuration\n"),
                    "Personal settings survive every supported synthetic update");
                identity(root, role, row.getKey(), "0".repeat(64));
                refuses("starting-state identity mismatch", () -> next.prepare(root, role, row.getKey(), adapter));
            }
            identity(root, role, "unsupported", "0".repeat(64));
            refuses("unsupported starting state", () -> next.prepare(root, role, "unsupported", new Adapter(next, role)));
            require(!Files.exists(root.resolve(InstallState.PENDING)), "Refused admission cannot create pending state");
        }
        Fixture bad = new Fixture("bad");
        bad.files.put("target.mca", bytes("changed descriptor\n"));
        refuses("hash mismatch: descriptor", () -> bad.resolve(CLIENT));
        Fixture payload = new Fixture("bad-payload");
        byte[] corrupt = payload.files.get(CLIENT + "/synthetic.txt").clone();
        corrupt[0] ^= 1;
        payload.files.put(CLIENT + "/synthetic.txt", corrupt);
        refuses("hash mismatch", () -> payload.resolve(SERVER)); // Both roles' closure is verified.
        Fixture cross = new Fixture("cross-role");
        cross.descriptor.put("asset.client-index", cross.descriptor.get("asset.client-index")
                .replace("client-metadata,client-payload", "server-metadata,client-payload"));
        cross.seal();
        refuses("cross-role dependency", () -> cross.resolve(CLIENT));
        Fixture missing = new Fixture("missing-reference");
        missing.descriptor.put("asset.client-index", missing.descriptor.get("asset.client-index").replace("client-metadata", "missing"));
        missing.seal();
        refuses("missing required dependency", () -> missing.resolve(CLIENT));
        Fixture cycle = new Fixture("cycle");
        cycle.descriptor.put("asset.client-index", cycle.descriptor.get("asset.client-index").replace("client-metadata,client-payload", "client-pack"));
        cycle.seal();
        refuses("cyclic asset dependencies", () -> cycle.resolve(CLIENT));
        Fixture orphan = new Fixture("orphan");
        orphan.add("orphan", "unused.txt", "notice", "shared", bytes("unreachable"), "-");
        orphan.seal();
        refuses("unreferenced asset", () -> orphan.resolve(SERVER));
        Fixture roleMismatch = new Fixture("role-mismatch");
        roleMismatch.descriptor.put(CLIENT, "server-pack");
        roleMismatch.seal();
        refuses("missing/kind/role mismatch", () -> roleMismatch.resolve(CLIENT));
        Fixture pinMismatch = new Fixture("tool-pin");
        pinMismatch.envelope.put("updater", "other-build");
        pinMismatch.seal();
        var otherCaps = new ReleaseTarget.Capabilities(1, 21, Set.of(1), Set.of(1),
            Set.of("payloads", ConfigPolicy.OPERATION), Set.of(1), Set.of("fixture"), Set.of("fixture"), Set.of("fixture"));
        refuses("tool build/pin mismatch", () ->
            ReleaseTarget.resolve(pinMismatch.offer(), CLIENT, otherCaps, pinMismatch));
    }
    static Map<String, byte[]> snapshot(Path root) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        try (var walk = Files.walk(root)) {
            for (Path p : walk.filter(Files::isRegularFile).toList())
                files.put(root.relativize(p).toString(), Files.readAllBytes(p));
        }
        return files;
    }
    static void unchanged(Map<String, byte[]> before, Path root) throws IOException {
        var after = snapshot(root);
        require(before.keySet().equals(after.keySet()), "No file membership changes");
        before.forEach((name, raw) -> require(Arrays.equals(raw, after.get(name)), "No changed bytes: " + name));
    }
    static void controller(Path base) throws Exception {
        Path root = Files.createDirectory(base.resolve("client"));
        seed(root, CLIENT);
        var next = new Fixture("offered");
        for (String action : List.of("offline", "defer", "disabled", "preview-cancel")) {
            var before = snapshot(root);
            var queue = new ArrayDeque<Runnable>();
            int[] preparations = {0}, applications = {0}, discoveries = {0};
            var driver = new CompanionController.Driver() {
                public InstallState.Observation observe(Path p) { return ToolMaintenance.observe(p); }
                public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer offer) throws Exception { return next.resolve(CLIENT); }
                public InstallState.Prepared prepare(Path p, ReleaseTarget.CompleteTarget target) throws Exception {
                    preparations[0]++;
                    return next.prepare(p, CLIENT, "v1.2.6", new Adapter(next, CLIENT));
                }
                public ToolMaintenance.Outcome apply(Path p, InstallState.Accepted accepted, boolean stopped) {
                    applications[0]++;
                    throw new AssertionError("Play/deferral/cancel must never apply");
                }
            };
            // For the preview case the real backend must admit an exact predecessor.
            if (action.equals("preview-cancel")) {
                identity(root, CLIENT, "v1.2.6", STARTS.get("v1.2.6"));
                before = snapshot(root);
            }
            var c = new CompanionController(root, () -> {
                discoveries[0]++;
                if (action.equals("offline")) throw new IOException("synthetic offline");
                return next.offer();
            }, driver, queue::add);
            if (action.equals("disabled")) {
                c.checking(false);
                before = snapshot(root); // The preference is the only authorized write.
            }
            c.start();
            while (!queue.isEmpty()) queue.remove().run();
            if (action.equals("offline")) {
                require(c.view().message().contains("synthetic offline") && c.view().play(), "Offline verified Play");
                require(c.play(), "Offline play succeeds");
            } else if (action.equals("defer")) {
                require(c.view().update() && c.view().notNow(), "Verified offer can be deferred");
                require(c.notNow(), "Defer succeeds");
            } else if (action.equals("disabled")) {
                require(discoveries[0] == 0 && c.play(), "Disabled checking has no discovery");
            } else {
                c.preview(); queue.remove().run();
                require(c.view().preview() != null, "Real read-only backend preview");
                String token = c.view().preview().token();
                refuses("confirm stopped", () -> c.consent(token, false));
                c.dismissPreview();
                refuses("current exact-target preview", () -> c.consent(token, true));
                require(c.notNow(), "Play after dismissed preview");
            }
            require(applications[0] == 0 && preparations[0] == (action.equals("preview-cancel") ? 1 : 0),
                "No implicit preparation/application");
            unchanged(before, root);
            // Do not let the disabled preference affect subsequent independent cases.
            Files.deleteIfExists(root.resolve(CompanionController.PREFERENCES));
        }
        put(root, "mods/synthetic.jar", bytes("corrupted installed payload"));
        var broken = new CompanionController(root, () -> { throw new IOException("offline"); },
            new CompanionController.Driver() {
                public InstallState.Observation observe(Path p) { return ToolMaintenance.observe(p); }
                public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer o) { throw new AssertionError(); }
                public InstallState.Prepared prepare(Path p, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
                public ToolMaintenance.Outcome apply(Path p, InstallState.Accepted a, boolean s) { throw new AssertionError(); }
            }, Runnable::run);
        require(!broken.play() && !broken.view().play(), "Offline cannot bypass damaged installed state");
    }
    static void restorePreimages(Path root, String backup) throws Exception {
        Path saved = root.resolve(backup);
        var inventory = ReleaseTarget.parse(Files.readAllBytes(saved.resolve("inventory.mca")), "MCA-BACKUP-1");
        for (String row : inventory.values()) {
            String[] cells = row.split("\\|", -1);
            String name = new String(Base64.getUrlDecoder().decode(cells[0]), StandardCharsets.UTF_8);
            if (cells[1].equals("absent")) Files.deleteIfExists(root.resolve(name));
            else put(root, name, Files.readAllBytes(saved.resolve("files").resolve(name)));
        }
    }
    static void recovery(Path base) throws Exception {
        var next = new Fixture("recovery-next");
        for (String role : List.of(CLIENT, SERVER))
        for (boolean fresh : List.of(true, false)) for (String fault : List.of("unchanged", "mixed")) {
            Path root = Files.createDirectory(base.resolve(role + (fresh ? "-fresh-" : "-existing-") + fault));
            Path world = Files.createDirectory(root.resolve("world"));
            Path backups = Files.createDirectory(base.resolve(root.getFileName() + "-backups"));
            if (!fresh) {
                seed(root, role);
                identity(root, role, "v1.2.6", STARTS.get("v1.2.6"));
            }
            var gate = new ServerBackup.Gate(new ServerBackup.Request(root, backups, List.of(world),
                List.of(), List.of(), true), () -> true, () -> false, null);
            Adapter adapter = new Adapter(next, role); adapter.fault = fault; adapter.gate = gate;
            var prepared = next.prepare(root, role, fresh ? "empty" : "v1.2.6", adapter);
            var unconfirmed = InstallState.apply(prepared.accept("no-consent"), false, null);
            require(unconfirmed.mutation() == InstallState.Mutation.NONE && adapter.calls == 0
                    && !Files.exists(root.resolve(InstallState.PENDING)), "Explicit stopped-process consent");
            var result = InstallState.apply(prepared.accept("interrupted"), true, null);
            require(result.mutation() == InstallState.Mutation.POSSIBLE, "Conservative interrupted classification");
            var observed = InstallState.observe(root);
            if (fault.equals("mixed")) {
                require(observed.status() == InstallState.Status.MIXED && !observed.play() && !observed.safeRetry(), "Mixed state blocks Play/retry");
                refuses("Recovery verification refused", () -> InstallState.acknowledgeRecovery(root));
                refuses("restore and verify", () -> next.prepare(root, role, "v1.2.6", new Adapter(next, role)));
                require(Files.exists(root.resolve(InstallState.PENDING)), "Refusal retains recovery state");
                restorePreimages(root, result.backup()); // Explicit fixture-only restoration, never automatic backend rollback.
            }
            observed = InstallState.observe(root);
            require(observed.status() == InstallState.Status.INTERRUPTED_UNCHANGED
                    && observed.safeRetry() && observed.play() == !fresh, "Only verified preimages permit safe acknowledgement");
            refuses("acknowledge before retry", () ->
                    next.prepare(root, role, fresh ? "empty" : "v1.2.6", new Adapter(next, role)));
            var acknowledged = InstallState.acknowledgeRecovery(root);
            require(acknowledged.status() == (fresh ? InstallState.Status.EMPTY : InstallState.Status.COMPLETE), "Acknowledge only clears verified journal");
            var good = new Adapter(next, role); good.gate = gate;
            var accepted = next.prepare(root, role, fresh ? "empty" : "v1.2.6", good).accept("retry");
            complete(InstallState.apply(accepted, true, null));
            int installedCalls = good.calls;
            var replayed = InstallState.apply(accepted, true, null);
            require(replayed.mutation() == InstallState.Mutation.NONE && good.calls == installedCalls,
                "Old accepted plan cannot replay against changed installed state");
            byte[] completion = InstallState.completion(accepted);
            require(InstallState.verifyCompletion(root, next.resolve(role), accepted.binding(), completion).play(), "Attempt-bound completion");
            byte[] wrongBinding = accepted.binding(); wrongBinding[wrongBinding.length - 2] ^= 1;
            refuses("wrong completion binding", () ->
                    InstallState.verifyCompletion(root, next.resolve(role), wrongBinding, completion));
            // Recreate the precise crash window: valid commit plus the genuine transaction pending record.
            put(root, InstallState.PENDING, good.pending);
            require(InstallState.observe(root).status() == InstallState.Status.COMMITTED_PENDING
                    && !InstallState.observe(root).play(), "Committed-pending is not launch-ready");
            require(InstallState.acknowledgeRecovery(root).status() == InstallState.Status.COMPLETE, "Verify commit then finish cleanup");
            // Same target is admitted only with its exact installed descriptor.
            require(next.prepare(root, role, "same-target", new Adapter(next, role)).action().equals("update"), "Same-target admission");
            Path backup = root.resolve(result.backup());
            put(backup, "inventory.mca", bytes("damaged inventory\n"));
            put(root, InstallState.PENDING, adapter.pending);
            require(InstallState.observe(root).status() == InstallState.Status.UNKNOWN && !InstallState.observe(root).play(),
                "Damaged recovery evidence fails closed");
            refuses("Recovery verification refused", () -> InstallState.acknowledgeRecovery(root));
        }
    }
    static void dedicatedGate(Path base) throws Exception {
        Path root = Files.createDirectory(base.resolve("server"));
        Path world = Files.createDirectory(root.resolve("world"));
        put(world, "synthetic.txt", bytes("not a real world\n"));
        seed(root, SERVER);
        identity(root, SERVER, "v1.2.6", STARTS.get("v1.2.6"));
        var next = new Fixture("server-next");
        var adapter = new Adapter(next, SERVER);
        var accepted = next.prepare(root, SERVER, "v1.2.6", adapter).accept("server-update");
        var missing = InstallState.apply(accepted, true, null);
        require(missing.mutation() == InstallState.Mutation.NONE && adapter.calls == 0
                && missing.reason().contains("coherent stopped-server backup gate"), "Dedicated update cannot bypass backup");
        Path destination = Files.createDirectory(base.resolve("backups"));
        var request = new ServerBackup.Request(root, destination, List.of(world), List.of(), List.of(), true);
        adapter.gate = new ServerBackup.Gate(request, () -> false, () -> false, null);
        var unconfirmed = InstallState.apply(accepted, true, null);
        require(unconfirmed.mutation() == InstallState.Mutation.NONE && adapter.calls == 0
                && unconfirmed.reason().contains("shutdown confirmation required"), "Backup shutdown consent gates backend mutation");
        adapter.gate = new ServerBackup.Gate(request, () -> true, () -> false, null);
        complete(InstallState.apply(accepted, true, null));
        require(Files.readString(world.resolve("synthetic.txt")).equals("not a real world\n"), "No fixture world mutation");
    }
    static void stalePlan(Path base) throws Exception {
        var next = new Fixture("stale-preview");
        Path root = Files.createDirectory(base.resolve("client"));
        var adapter = new Adapter(next, CLIENT);
        var accepted = next.prepare(root, CLIENT, "empty", adapter).accept("stale-plan");
        put(root, "options.txt", bytes("music:0.8\n"));
        var result = InstallState.apply(accepted, true, null);
        require(result.mutation() == InstallState.Mutation.NONE && adapter.calls == 0
            && result.reason().contains("Observed file mismatch"), "Changed preview baseline refuses before adapter mutation");
        require(Files.readString(root.resolve("options.txt")).equals("music:0.8\n")
            && !Files.exists(root.resolve(InstallState.PENDING)), "Changed personal preimage preserved");
    }
    static void maintenance(Path base) throws Exception {
        require(ReleaseTransport.CHANNEL.equals("https://github.com/Materie/monocreate-aeronautica/releases/latest/download/channel.mca"),
            "Fixed stable discovery route");
        require(ReleaseTransport.channelURI("testing").toString().equals(
            "https://github.com/Materie/monocreate-aeronautica/releases/download/testing-channel/channel.mca"),
            "Testing remains a distinct fixed route");
        refuses("Unsupported entry channel", () -> ReleaseTransport.channelURI("arbitrary"));
        Path root = Files.createDirectory(base.resolve("client"));
        seed(root, CLIENT);
        for (var mode : List.of(ToolMaintenance.Mode.OFFLINE_PLAY, ToolMaintenance.Mode.POSTPONE,
                ToolMaintenance.Mode.CHECK_DISABLED)) {
            var before = snapshot(root);
            var outcome = ToolMaintenance.launch(root, mode, () -> {
                throw new AssertionError("Offline/deferred/disabled must not evaluate approval or acquire/launch tools");
            });
            require(outcome.play() && !outcome.completed(), "Verified unchanged Play route: " + mode);
            unchanged(before, root);
        }
        put(root, ToolMaintenance.ACTIVE, bytes("synthetic unresolved handoff\n"));
        require(!ToolMaintenance.observe(root).play(), "Active tool handoff blocks Play");
        for (var mode : List.of(ToolMaintenance.Mode.OFFLINE_PLAY, ToolMaintenance.Mode.POSTPONE,
                ToolMaintenance.Mode.CHECK_DISABLED))
            require(!ToolMaintenance.launch(root, mode, () -> { throw new AssertionError(); }).play(),
                "No mode bypasses unresolved handoff");
        refuses("confirm first", () -> ToolMaintenance.recoverHandoff(root, false));
        require(Files.exists(root.resolve(ToolMaintenance.ACTIVE)), "No unconfirmed handoff cleanup");
        require(ToolMaintenance.recoverHandoff(root, true).play(), "Explicit stopped-tool recovery verifies installed state");
        var fixture = new Fixture("acquisition");
        var target = fixture.resolve(CLIENT);
        Path tool = ToolMaintenance.acquire(root, target, fixture);
        require(Arrays.equals(Files.readAllBytes(tool), fixture.files.get("tools/updater.txt")), "Exact selected tool acquisition");
        Files.write(tool, bytes("corrupt"));
        refuses("mismatch", () -> ToolMaintenance.acquire(root, target, fixture));
        require(Files.readString(tool).equals("corrupt"), "Never overwrite a conflicting retained tool");
        put(root, "mods/synthetic.jar", bytes("damaged payload"));
        put(root, ToolMaintenance.ACTIVE, bytes("orphan"));
        require(!ToolMaintenance.recoverHandoff(root, true).play(), "Handoff cleanup never repairs or grants damaged installation Play");
    }
    static void externalRecovery(Path base) throws Exception {
        var next = new Fixture("external-recovery");
        for (String role : List.of(CLIENT, SERVER)) {
            Path instance = Files.createDirectory(base.resolve(role));
            Path root = Files.createDirectory(instance.resolve(".minecraft"));
            Path world = Files.createDirectory(root.resolve("world"));
            seed(root, role);
            identity(root, role, "v1.2.6", STARTS.get("v1.2.6"));
            var adapter = new Adapter(next, role); adapter.fault = "unchanged";
            Path backups = Files.createDirectory(base.resolve(role + "-backups"));
            adapter.gate = new ServerBackup.Gate(new ServerBackup.Request(root, backups, List.of(world),
                List.of(), List.of(), true), () -> true, () -> false, null);
            var result = InstallState.apply(next.prepare(root, role, "v1.2.6", adapter).accept("external"), true, null);
            require(result.state().status() == InstallState.Status.INTERRUPTED_UNCHANGED, "Real interrupted transaction");
            Path backup = root.resolve(result.backup());
            String journal = role.equals(CLIENT) ? "prism-platform" : "server-platform";
            Files.createDirectory(backup.resolve(journal));
            require(InstallState.observe(root).status() == InstallState.Status.MIXED, "Half-created external journal blocks recovery");
            refuses("Recovery verification refused", () -> InstallState.acknowledgeRecovery(root));
            byte[] original = role.equals(CLIENT)
                ? bytes("{\"formatVersion\":1,\"components\":[{\"uid\":\"net.minecraft\",\"version\":\"1.21.1\"},"
                    + "{\"uid\":\"net.neoforged\",\"version\":\"21.1.265\"}]}\n")
                : bytes("synthetic old loader file\n");
            Path external = role.equals(CLIENT) ? instance.resolve("mmc-pack.json") : root.resolve("libraries/synthetic.txt");
            Files.createDirectories(external.getParent()); Files.write(external, original);
            String saved = journal + (role.equals(CLIENT) ? "/mmc-pack.json" : "/files/libraries/synthetic.txt");
            put(backup, saved, original);
            if (role.equals(CLIENT)) {
                byte[] cfg = bytes("[General]\n");
                put(backup, journal + "/instance.cfg.reference", cfg);
                put(backup, journal + "/binding.mca", wire("MCA-PRISM-BACKUP-1", Map.of(
                    "root", b64(root.toRealPath().toString()), "before", hash(original), "after", "0".repeat(64),
                    "cfg", hash(cfg), "minecraft", "1.21.1", "neoforge", "21.1.265")));
            } else {
                byte[] inv = wire("MCA-SERVER-BACKUP-1", Map.of("format", "1",
                    "file.000000", b64("libraries/synthetic.txt") + "|" + hash(original)));
                put(backup, journal + "/inventory.mca", inv);
                put(backup, journal + "/binding.mca", wire("MCA-SERVER-BACKUP-BINDING-1", Map.of(
                    "root", b64(root.toRealPath().toString()), "inventory", hash(inv))));
            }
            require(InstallState.observe(root).status() == InstallState.Status.INTERRUPTED_UNCHANGED,
                "Valid matching external preimages allow recovery");
            Files.write(external, bytes("changed external state"));
            require(InstallState.observe(root).status() == InstallState.Status.MIXED, "Changed external state blocks recovery");
            refuses("Recovery verification refused", () -> InstallState.acknowledgeRecovery(root));
            require(Files.readString(external).equals("changed external state"), "No automatic external restore");
            Files.write(external, original); // Explicit fixture-only restoration.
            put(backup, saved, bytes("damaged backup"));
            require(InstallState.observe(root).status() == InstallState.Status.MIXED, "Damaged external backup blocks recovery");
            put(backup, saved, original);
            require(InstallState.acknowledgeRecovery(root).status() == InstallState.Status.COMPLETE,
                "Acknowledge only after internal and external verification");
        }
    }
    public static void main(String[] args) throws Exception {
        Path base = Files.createDirectory(Path.of(args[0]));
        admission(Files.createDirectory(base.resolve("admission")), Path.of(args[1]));
        controller(Files.createDirectory(base.resolve("controller")));
        recovery(Files.createDirectory(base.resolve("recovery")));
        dedicatedGate(Files.createDirectory(base.resolve("dedicated")));
        stalePlan(Files.createDirectory(base.resolve("stale-plan")));
        maintenance(Files.createDirectory(base.resolve("maintenance")));
        externalRecovery(Files.createDirectory(base.resolve("external")));
        System.out.println("PASS both-role predecessor/hash admission, offline/deferred Play, consent, interrupted/mixed/committed recovery and dedicated backup integration");
    }
}
