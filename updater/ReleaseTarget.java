/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Shared offline target/compatibility core. No transport, installation or process execution.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

public final class ReleaseTarget {
    private ReleaseTarget() {}
    public static final String PACK = "monocreate-aeronautica";
    public static final String CLIENT = "client-integrated", SERVER = "dedicated-server";
    public static final String GUIDE = ".mca/MAINTENANCE.txt";
    private static final int MAX_DOCUMENT = 262144, MAX_ASSETS = 4096;
    private static final Set<String> KINDS = Set.of("pack", "index", "metadata", "payload",
            "policy", "updater", "bootstrap", "installer", "loader", "source", "notice");

    public static final class Refusal extends IOException {
        public Refusal(String message) { super(message + "; retain current installation; see " + GUIDE); }
    }
    private static void require(boolean ok, String message) throws Refusal {
        if (!ok) throw new Refusal(message);
    }
    public static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static String digest(String value) throws Refusal {
        require(value.matches("[0-9a-f]{64}"), "invalid SHA-256"); return value;
    }
    private static String id(String value) throws Refusal {
        require(value.matches("[a-z0-9][a-z0-9._-]{0,95}"), "invalid identifier: " + value);
        return value;
    }
    private static int number(String value) throws Refusal {
        require(value.matches("[1-9][0-9]{0,5}"), "invalid positive version: " + value);
        return Integer.parseInt(value);
    }
    private static void role(String value) throws Refusal {
        require(Set.of(CLIENT, SERVER).contains(value), "unsupported role: " + value);
    }
    /** Strict portable relative destination, including Windows alias/device protections. */
    public static String safePath(String value) throws Refusal {
        require(value.length() <= 240 && !value.isEmpty(), "invalid destination length");
        for (String part : value.split("/", -1)) {
            require(part.matches("[A-Za-z0-9_.-]+") && !part.equals(".") && !part.equals("..")
                    && !part.endsWith(".") && part.length() <= 100, "unsafe destination: " + value);
            String stem = part.split("\\.", 2)[0].toUpperCase(Locale.ROOT);
            require(!stem.matches("CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9]"),
                    "Windows device destination: " + value);
        }
        require(!value.equalsIgnoreCase("envelope.mca") && !value.equalsIgnoreCase("target.mca"),
                "reserved metadata destination: " + value);
        return value;
    }
    private static Set<String> list(String text) throws Refusal {
        if (text.equals("-")) return Set.of();
        Set<String> result = new LinkedHashSet<>();
        for (String item : text.split(",", -1))
            require(result.add(id(item)), "duplicate list item: " + item);
        return Collections.unmodifiableSet(result);
    }
    /** ASCII key=value LF framing; exact bytes are identity, never a reserialization. */
    public static Map<String, String> parse(byte[] bytes, String magic) throws Refusal {
        require(bytes.length > 0 && bytes.length <= MAX_DOCUMENT, "document size limit");
        for (byte b : bytes) require(b == 10 || (b >= 32 && b <= 126), "non-ASCII/control byte");
        String text = new String(bytes, StandardCharsets.US_ASCII);
        require(text.startsWith(magic + "\n") && text.endsWith("\n"), "bad framing: " + magic);
        require(text.length() > magic.length() + 2, "missing document fields");
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : text.substring(magic.length() + 1, text.length() - 1).split("\n", -1)) {
            require(!line.isEmpty(), "empty field line");
            require(line.length() <= 4096, "line size limit");
            int eq = line.indexOf('=');
            require(eq > 0 && eq < line.length() - 1, "invalid field");
            String key = line.substring(0, eq), value = line.substring(eq + 1);
            require(key.matches("[a-z][a-z0-9.-]{0,127}") && value.equals(value.trim()),
                    "invalid key/whitespace");
            require(values.putIfAbsent(key, value) == null, "duplicate field: " + key);
        }
        return Map.copyOf(values);
    }
    private static String get(Map<String, String> m, String key) throws Refusal {
        require(m.containsKey(key), "missing field: " + key); return m.get(key);
    }
    private static void fields(Map<String, String> m, Set<String> keys, String prefix) throws Refusal {
        for (String key : m.keySet())
            require(keys.contains(key) || (prefix != null && key.startsWith(prefix)),
                    "unknown field: " + key);
        for (String key : keys) get(m, key);
    }
    private static void pin(byte[] bytes, String hash, String label) throws Refusal {
        require(sha256(bytes).equals(digest(hash)), "hash mismatch: " + label);
    }
    public record Capabilities(int stableProtocol, int javaFeature, Set<Integer> descriptors,
            Set<Integer> policies, Set<String> operations, Set<Integer> updaterProtocols,
            Set<String> bootstrapVersions, Set<String> installerVersions, Set<String> packFormats) {
        public Capabilities {
            descriptors = Set.copyOf(descriptors); policies = Set.copyOf(policies);
            operations = Set.copyOf(operations); updaterProtocols = Set.copyOf(updaterProtocols);
            bootstrapVersions = Set.copyOf(bootstrapVersions);
            installerVersions = Set.copyOf(installerVersions); packFormats = Set.copyOf(packFormats);
        }
    }
    /** Created only by a trusted channel adapter or explicit digest selection, NOT arbitrary URL input. */
    public record Offer(String channel, String release, String envelopeHash) {
        public Offer { Objects.requireNonNull(channel); Objects.requireNonNull(release);
            Objects.requireNonNull(envelopeHash); }
    }
    /** Adapter is confined to its approved origin/repository and fixed release namespace.
     * Implementations must bound reads, reject redirects outside trust, never resolve "latest" here.
     */
    @FunctionalInterface public interface Source {
        byte[] read(String fixedRelease, String relativeAsset) throws IOException;
        /** Production adapters stream/cache pinned payloads and allow only approved official origins.
         * "release" means fixed release namespace; an external locator never implies rehosting.
         */
        default InputStream openAsset(String fixedRelease, Asset asset) throws IOException {
            require(asset.locator.equals("release"), "external official source adapter required: " + asset.id);
            return new ByteArrayInputStream(read(fixedRelease, asset.path));
        }
    }
    public static final class Envelope {
        private final byte[] bytes;
        private final Map<String, String> m;
        private Envelope(byte[] raw) throws Refusal {
            bytes = raw.clone(); m = parse(bytes, "MCA-ENVELOPE-1");
            Set<String> keys = new HashSet<>(Set.of("pack", "release", "display", "descriptor", "descriptor-sha256",
                     "descriptor-schema", "policy-schema", "stable-min", "java-min", "updater", "updater-protocol",
                    "bootstrap", "installer", "pack-format", "operations", "starts", "guide"));
            if (m.containsKey("operations." + CLIENT) || m.containsKey("operations." + SERVER))
                keys.addAll(Set.of("operations." + CLIENT, "operations." + SERVER));
            fields(m, keys, "start.");
            require(get(m, "pack").equals(PACK), "wrong pack");
            id(get(m, "release"));
            require(get(m, "descriptor").equals("target.mca"), "unsupported descriptor locator");
            digest(get(m, "descriptor-sha256"));
            for (String k : List.of("descriptor-schema", "policy-schema", "stable-min", "java-min",
                    "updater-protocol"))
                number(get(m, k));
            for (String k : List.of("updater", "bootstrap", "installer", "pack-format")) id(get(m, k));
            list(get(m, "operations"));
            for (String r : List.of(CLIENT, SERVER))
                if (m.containsKey("operations." + r)) list(m.get("operations." + r));
            Set<String> starts = list(get(m, "starts"));
            require(!starts.isEmpty(), "no supported starts");
            for (String start : starts)
                if (!Set.of("empty", "same-target").contains(start)) digest(get(m, "start." + start));
            for (String key : m.keySet()) if (key.startsWith("start."))
                require(starts.contains(key.substring(6)) && !Set.of("empty", "same-target")
                        .contains(key.substring(6)), "undeclared starting identity");
            require(get(m, "guide").equals("bundled"), "untrusted maintenance guide");
        }
        public byte[] bytes() { return bytes.clone(); }
        public String value(String key) { return m.get(key); }
        public String hash() { return sha256(bytes); }
        /** Common plus selected-role requirements. No adapter may claim the other role. */
        public Set<String> operations(String selectedRole) throws Refusal {
            role(selectedRole);
            Set<String> result = new TreeSet<>(list(value("operations")));
            if (m.containsKey("operations." + selectedRole))
                result.addAll(list(value("operations." + selectedRole)));
            return Collections.unmodifiableSet(result);
        }
        /** Conservative legacy caller: must support both roles, not silently skip requirements. */
        public void compatible(Capabilities c) throws Refusal {
            Set<String> required = new TreeSet<>(operations(CLIENT));
            required.addAll(operations(SERVER));
            compatible(c, required);
        }
        public void compatible(Capabilities c, String selectedRole) throws Refusal {
            compatible(c, operations(selectedRole));
        }
        private void compatible(Capabilities c, Set<String> required) throws Refusal {
            require(c.stableProtocol >= number(value("stable-min")),
                    "stable protocol installed=" + c.stableProtocol + " required=" + value("stable-min"));
            require(c.javaFeature >= number(value("java-min")),
                    "Java installed=" + c.javaFeature + " required=" + value("java-min"));
            require(c.descriptors.contains(number(value("descriptor-schema"))),
                    "descriptor schema supported=" + c.descriptors + " required=" + value("descriptor-schema"));
            require(c.policies.contains(number(value("policy-schema"))),
                    "policy schema supported=" + c.policies + " required=" + value("policy-schema"));
            require(value("descriptor-schema").equals("1") && value("policy-schema").equals("1"),
                    "core implements descriptor/policy binding schema 1 only");
            require(c.updaterProtocols.contains(number(value("updater-protocol"))),
                    "updater protocol supported=" + c.updaterProtocols + " required=" + value("updater-protocol"));
            for (var pair : Map.of("bootstrap", c.bootstrapVersions,
                    "installer", c.installerVersions, "pack-format", c.packFormats).entrySet())
                require(pair.getValue().contains(value(pair.getKey())), pair.getKey()
                        + " supported=" + pair.getValue() + " required=" + value(pair.getKey()));
            require(c.operations.containsAll(required),
                    "operations supported=" + c.operations + " required=" + required);
        }
    }
    public record Asset(String id, String path, String hash, String kind, String role,
                        long size, String locator, Set<String> dependencies) {
        public Asset { dependencies = Set.copyOf(dependencies); }
    }
    public record Identity(String pack, String release, String envelopeHash,
                           String descriptorHash, String role) {}
    public record Platform(String minecraft, String neoforge, int javaMinimum) {}
    /** Immutable verified bytes. No API writes installed paths or executes these bytes. */
    public static final class CompleteTarget {
        private final Envelope envelope;
        private final byte[] descriptor;
        private final Map<String, Asset> assets;
        private final Identity identity;
        private final Map<String, String> metadata;
        private CompleteTarget(Envelope e, byte[] d, Map<String, Asset> a,
                               Map<String, String> m, String selectedRole) {
            envelope = e; descriptor = d.clone(); assets = Map.copyOf(a);
            metadata = Map.copyOf(m);
            identity = new Identity(PACK, e.value("release"), e.hash(), sha256(d), selectedRole);
        }
        public Identity identity() { return identity; }
        public Envelope envelope() { return envelope; }
        public byte[] descriptor() { return descriptor.clone(); }
        public Map<String, Asset> assets() { return assets; }
        public Map<String, String> metadata() { return metadata; }
        public Platform platform() {
            return new Platform(metadata.get("minecraft"), metadata.get("neoforge"),
                    Integer.parseInt(envelope.value("java-min")));
        }
        /** Caller must establish observed empty/installed state, not trust a UI-supplied label. */
        public void supportsStart(String declaredStart, String observedDescriptorHash) throws Refusal {
            require(list(envelope.value("starts")).contains(declaredStart),
                    "unsupported starting state: " + declaredStart);
            String expected = switch (declaredStart) {
                case "empty" -> "-";
                case "same-target" -> identity.descriptorHash;
                default -> envelope.value("start." + declaredStart);
            };
            require(expected.equals(observedDescriptorHash), "starting-state identity mismatch");
        }
    }
    public static Envelope inspect(byte[] bytes) throws Refusal { return new Envelope(bytes); }

    public static CompleteTarget resolve(Offer offer, String selectedRole, Capabilities caps,
                                         Source source) throws IOException {
        role(selectedRole); id(offer.channel); id(offer.release); digest(offer.envelopeHash);
        // One discovery result only. Subsequent reads use offer.release, not the channel.
        byte[] raw = source.read(offer.release, "envelope.mca").clone();
        pin(raw, offer.envelopeHash, "envelope");
        Envelope e = inspect(raw);
        require(e.value("release").equals(offer.release), "discovery/release mismatch");
        e.compatible(caps, selectedRole); // Before fetching an unsupported inner descriptor.
        byte[] d = source.read(offer.release, e.value("descriptor")).clone();
        pin(d, e.value("descriptor-sha256"), "descriptor");
        Map<String, String> m = parse(d, "MCA-TARGET-1");
        fields(m, Set.of("pack", "release", "minecraft", "neoforge", "java-min",
                "client-integrated", "dedicated-server", "policy", "updater", "bootstrap",
                "installer", "loader", "sources", "notices"), "asset.");
        require(get(m, "pack").equals(PACK) && get(m, "release").equals(offer.release),
                "descriptor identity mismatch");
        for (String key : List.of("minecraft", "neoforge")) id(get(m, key));
        require(get(m, "java-min").equals(e.value("java-min")), "Java envelope mismatch");
        Map<String, Asset> assets = new LinkedHashMap<>();
        Set<String> destinations = new HashSet<>();
        for (var entry : m.entrySet()) if (entry.getKey().startsWith("asset.")) {
            String name = id(entry.getKey().substring(6));
            String[] p = entry.getValue().split("\\|", -1);
            require(p.length == 7, "asset encoding: " + name);
            safePath(p[0]); digest(p[1]);
            require(KINDS.contains(p[2]), "unknown asset kind: " + p[2]);
            require(p[3].equals("shared") || p[3].equals(CLIENT) || p[3].equals(SERVER),
                    "asset role: " + name);
            require(p[4].matches("0|[1-9][0-9]{0,9}"), "asset size: " + name);
            if (p[5].startsWith("curseforge:")) {
                require(p[5].matches("curseforge:[1-9][0-9]{0,9}:[1-9][0-9]{0,9}")
                        && p[2].equals("payload")
                        && (p[3].equals("shared") ? list(e.value("operations")) : e.operations(p[3]))
                                .contains("curseforge-metadata-v1"),
                        "unsupported CurseForge metadata locator");
            } else if (!p[5].equals("release")) {
                try {
                    URI uri = URI.create(p[5]);
                    require(uri.getScheme().equals("https") && uri.getHost() != null
                            && uri.getRawUserInfo() == null && uri.getRawFragment() == null
                            && (uri.getPort() == -1 || uri.getPort() == 443)
                            && uri.normalize().equals(uri), "unsafe external asset locator");
                } catch (IllegalArgumentException | NullPointerException ex) {
                    throw new Refusal("invalid external asset locator");
                }
            }
            require(destinations.add(p[0].toLowerCase(Locale.ROOT)), "destination collision: " + p[0]);
            assets.put(name, new Asset(name, p[0], p[1], p[2], p[3], Long.parseLong(p[4]), p[5], list(p[6])));
        }
        require(!assets.isEmpty() && assets.size() <= MAX_ASSETS, "asset count limit");
        // No file/directory prefix aliases, including case-insensitive Windows aliases.
        for (String path : destinations)
            for (int slash = path.indexOf('/'); slash >= 0; slash = path.indexOf('/', slash + 1))
                require(!destinations.contains(path.substring(0, slash)), "destination prefix collision");
        for (Asset a : assets.values()) for (String dep : a.dependencies) {
            require(assets.containsKey(dep), "missing required dependency: " + dep);
            require(!a.role.equals("shared") || assets.get(dep).role.equals("shared"),
                    "shared asset depends on role-specific content: " + a.id);
        }
        Set<String> reachable = new HashSet<>();
        for (String r : List.of(CLIENT, SERVER)) {
            Asset root = asset(assets, get(m, r), "pack", r);
            Set<String> graph = new HashSet<>();
            walk(root.id, r, assets, graph, new HashSet<>());
            for (String kind : List.of("index", "metadata", "payload"))
                require(graph.stream().anyMatch(n -> assets.get(n).kind.equals(kind)),
                        "missing " + r + " required " + kind);
            reachable.addAll(graph);
        }
        for (String key : List.of("policy", "updater", "bootstrap", "installer", "loader")) {
            Asset a = asset(assets, get(m, key), key, "shared");
            if (Set.of("updater", "bootstrap", "installer").contains(key))
                require(a.id.equals(key + "-" + e.value(key)), "tool build/pin mismatch: " + key);
            if (key.equals("loader"))
                require(a.id.equals("loader-neoforge-" + get(m, "neoforge")), "loader/platform pin mismatch");
            walk(a.id, "shared", assets, reachable, new HashSet<>());
        }
        for (String key : List.of("sources", "notices")) {
            Set<String> names = list(get(m, key));
            require(!names.isEmpty(), "missing " + key);
            for (String name : names) {
                asset(assets, name, key.equals("sources") ? "source" : "notice", "shared");
                walk(name, "shared", assets, reachable, new HashSet<>());
            }
        }
        require(reachable.equals(assets.keySet()), "unreferenced asset");
        for (Asset a : assets.values()) {
            try (InputStream stream = source.openAsset(offer.release, a)) {
                verifyAsset(a, stream);
            }
        }
        return new CompleteTarget(e, d, assets, m, selectedRole);
    }
    /** Reuse before executing/installing cached bytes; verification is not a hostile-writer lock. */
    public static void verifyAsset(Asset asset, InputStream stream) throws IOException {
        MessageDigest hash;
        try { hash = MessageDigest.getInstance("SHA-256"); }
        catch (java.security.NoSuchAlgorithmException ex) { throw new AssertionError(ex); }
        byte[] buffer = new byte[65536];
        long size = 0;
        for (int n; (n = stream.read(buffer)) != -1;) {
            size += n;
            require(size <= asset.size, "size mismatch: " + asset.id);
            hash.update(buffer, 0, n);
        }
        require(size == asset.size, "size mismatch: " + asset.id);
        require(HexFormat.of().formatHex(hash.digest()).equals(asset.hash), "hash mismatch: " + asset.id);
    }
    public static void verifyContinuity(Identity previouslyKnown, Offer offered) throws Refusal {
        if (previouslyKnown.pack.equals(PACK) && previouslyKnown.release.equals(offered.release))
            require(previouslyKnown.envelopeHash.equals(offered.envelopeHash),
                    "release identity reused with changed envelope");
    }
    private static Asset asset(Map<String, Asset> assets, String name, String kind, String role)
            throws Refusal {
        Asset a = assets.get(name);
        require(a != null && a.kind.equals(kind) && a.role.equals(role),
                "missing/kind/role mismatch: " + name); return a;
    }
    private static void walk(String name, String role, Map<String, Asset> assets,
                             Set<String> visited, Set<String> active) throws Refusal {
        require(!active.contains(name), "cyclic asset dependencies: " + name);
        require(active.size() < 64, "asset dependency depth limit");
        Asset a = assets.get(name);
        require(a.role.equals("shared") || a.role.equals(role), "cross-role dependency: " + name);
        if (visited.contains(name)) return;
        active.add(name);
        for (String dep : a.dependencies) walk(dep, role, assets, visited, active);
        active.remove(name); visited.add(name);
    }
    /** Serialize binding in the same framing, before task 07 launches any child.
     * plan/baseline/state hashes bind opaque records whose semantics belong to task 06.
     */
    public static byte[] binding(CompleteTarget t, Path root, String attempt, String planHash,
                                 String baselineHash, String action) throws IOException {
        require(Files.isDirectory(root), "installation root must exist");
        require(Set.of("install", "update").contains(action), "invalid consent action");
        id(attempt); digest(planHash); digest(baselineHash);
        String root64 = Base64.getUrlEncoder().withoutPadding().encodeToString(
                root.toRealPath().toString().getBytes(StandardCharsets.UTF_8));
        Identity i = t.identity;
        return ("MCA-BINDING-1\npack=" + PACK + "\nrelease=" + i.release
                + "\nenvelope-sha256=" + i.envelopeHash + "\ndescriptor-sha256=" + i.descriptorHash
                + "\nrole=" + i.role + "\nroot-base64=" + root64 + "\nattempt=" + attempt
                + "\nplan-sha256=" + planHash + "\nbaseline-sha256=" + baselineHash
                + "\naction=" + action + "\nconsent=accepted\ncompletion-protocol=1\n")
                .getBytes(StandardCharsets.US_ASCII);
    }
    public static void verifyBinding(byte[] received, byte[] expected) throws Refusal {
        Map<String, String> r = parse(received, "MCA-BINDING-1");
        Map<String, String> e = parse(expected, "MCA-BINDING-1");
        require(r.equals(e) && Arrays.equals(received, expected), "changed/replayed acceptance binding");
    }
    /** This verifies interchange only. Caller MUST ALSO verify committed backend state (task 06). */
    public static String verifyCompletion(byte[] result, byte[] binding) throws Refusal {
        Map<String, String> m = parse(result, "MCA-COMPLETION-1");
        fields(m, Set.of("binding-sha256", "state-sha256", "status"), null);
        require(get(m, "binding-sha256").equals(sha256(binding)), "wrong completion binding");
        require(get(m, "status").equals("committed"), "uncommitted completion");
        return digest(get(m, "state-sha256"));
    }
}
