/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Pure supplied-byte policy/preview library. No filesystem, network or execution.
 * Reuses the original local MIT bounded RequiredToml/RequiredProperties editors.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ConfigPolicy {
    private ConfigPolicy() {}
    public static final String OPERATION = "config-policy-v1";
    public static final String CEI = "config/create_enchantment_industry-server.toml";
    public static final String SOLO_SEED = "defaultconfigs/create_enchantment_industry-server.toml";
    private static final int MAX_BYTES = 1048576;
    @FunctionalInterface public interface Snapshot {
        /** Null means observed absence, not an unreadable file. Throw on read failure. */
        byte[] read(String relativePath) throws IOException;
    }
    public record Context(String role, boolean fresh, String worldRoot) {
        public Context {
            if (!Set.of(ReleaseTarget.CLIENT, ReleaseTarget.SERVER).contains(role))
                throw new IllegalArgumentException("Unknown configuration role");
            if (role.equals(ReleaseTarget.CLIENT) && worldRoot != null
                    || role.equals(ReleaseTarget.SERVER) && !fresh && worldRoot == null
                    || fresh && worldRoot != null)
                throw new IllegalArgumentException("Existing dedicated requires explicit world root; client never edits worlds");
        }
    }
    public record Delta(String file, String key, Object before, Object after, String ownership) {}
    public static final class Plan {
        private final Map<String, String> observed;
        private final Map<String, byte[]> outputs;
        private final List<Delta> deltas;
        private final String digest;
        private Plan(Map<String, String> observed, Map<String, byte[]> outputs,
                List<Delta> deltas, String header) {
            this.observed = Collections.unmodifiableMap(new TreeMap<>(observed));
            this.outputs = copy(outputs);
            this.deltas = List.copyOf(deltas);
            StringBuilder binding = new StringBuilder(header);
            this.observed.forEach((p, h) -> binding.append("read.").append(b64(p)).append('=').append(h).append('\n'));
            this.outputs.forEach((p, b) -> binding.append("write.").append(b64(p)).append('=').append(hash(b)).append('\n'));
            digest = ReleaseTarget.sha256(binding.toString().getBytes(StandardCharsets.US_ASCII));
        }
        public Map<String, String> observed() { return observed; }
        /** Changed files only. Null postimage is explicit retirement. Defensive byte copies. */
        public Map<String, byte[]> outputs() { return copy(outputs); }
        public List<Delta> deltas() { return deltas; }
        public String digest() { return digest; }
        /** Backend must call under lock before any mutation; changed effective-location absence also refuses. */
        public void revalidate(Snapshot snapshot) throws IOException {
            for (var row : observed.entrySet()) {
                byte[] raw;
                try { raw = bounded(snapshot.read(row.getKey())); }
                catch (IOException e) { throw refusal(row.getKey(), "*", e.getMessage()); }
                if (!row.getValue().equals(hash(raw)))
                    throw refusal(row.getKey(), "*", "Preview input changed; prepare a new preview and obtain acceptance");
            }
        }
    }
    private static Map<String, byte[]> copy(Map<String, byte[]> source) {
        Map<String, byte[]> result = new TreeMap<>();
        source.forEach((p, b) -> result.put(p, b == null ? null : b.clone()));
        return Collections.unmodifiableMap(result);
    }
    private static String hash(byte[] b) { return b == null ? "absent" : ReleaseTarget.sha256(b); }
    private static String b64(String s) { return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    private static final class PolicyRefusal extends IOException {
        PolicyRefusal(String message) { super(message); }
    }
    private static IOException refusal(String file, String key, String why) {
        return new PolicyRefusal(file + " [" + key + "]: " + why
                + ". No policy files written; preserve the original, correct/review this named document while stopped, then preview again.");
    }
    private static void require(boolean ok, String why) throws IOException {
        if (!ok) throw refusal("policy.mca", "*", why);
    }
    private static byte[] bounded(byte[] b) throws IOException {
        if (b != null && b.length > MAX_BYTES) throw new IOException("Configuration exceeds 1 MiB bound");
        return b == null ? null : b.clone();
    }
    private static byte[] decode(String value) throws IOException {
        if (value.equals("-")) return null;
        try {
            byte[] b = Base64.getUrlDecoder().decode(value);
            require(Base64.getUrlEncoder().withoutPadding().encodeToString(b).equals(value), "Noncanonical policy base64");
            return bounded(b);
        } catch (IllegalArgumentException e) { throw refusal("policy.mca", "*", "Invalid policy base64"); }
    }
    private record Rule(String role, String mode, String path, String format,
            byte[] desired, byte[] retired, Set<String> known) {}
    public static final class Policy {
        private final byte[] bytes;
        private final List<Rule> rules;
        private final boolean tuning;
        private Policy(byte[] bytes, List<Rule> rules, boolean tuning) {
            this.bytes = bytes.clone(); this.rules = List.copyOf(rules); this.tuning = tuning;
        }
        public String digest() { return ReleaseTarget.sha256(bytes); }
    }
    /** Strict schema 1; target producer supplies the entire cumulative rule set, not a migration chain. */
    public static Policy parse(byte[] bytes) throws IOException {
        var m = ReleaseTarget.parse(bytes, "MCA-POLICY-1");
        require(Set.of("selected-v1", PostReleaseSettings.PROFILE).contains(m.getOrDefault("profile", "")),
                "Unsupported/missing policy profile");
        List<Rule> rules = new ArrayList<>();
        Set<String> paths = new HashSet<>();
        for (var row : new TreeMap<>(m).entrySet()) {
            if (row.getKey().equals("profile")) continue;
            require(row.getKey().matches("file\\.[a-z0-9][a-z0-9.-]{0,90}"), "Unknown policy field: " + row.getKey());
            String[] v = row.getValue().split("\\|", -1);
            require(v.length == 7, "Policy file rule needs seven fields");
            require(Set.of("shared", ReleaseTarget.CLIENT, ReleaseTarget.SERVER).contains(v[0]), "Unknown rule role");
            require(Set.of("mixed", "owned", "seed", "retire").contains(v[1]), "Unknown policy mode");
            ReleaseTarget.safePath(v[2]);
            require(v[2].startsWith("config/") || v[2].startsWith("defaultconfigs/"), "Additional rules confined to config/defaultconfigs");
            require(!reserved(v[2]), "Additional rule overlaps selected or protected configuration: " + v[2]);
            require(paths.add(v[2].toLowerCase(Locale.ROOT)), "Duplicate/aliased policy destination");
            for (String p : paths)
                require(p.equals(v[2].toLowerCase(Locale.ROOT)) || !p.startsWith(v[2].toLowerCase(Locale.ROOT) + "/")
                        && !v[2].toLowerCase(Locale.ROOT).startsWith(p + "/"), "File/directory policy alias");
            require(Set.of("toml", "properties", "bytes", "mezz-ini").contains(v[3]), "Unknown policy format");
            byte[] desired = decode(v[4]), retired = decode(v[5]);
            if (v[3].equals("mezz-ini")) {
                require(v[1].equals("mixed") && retired == null, "MezzConfig INI supports boolean merge only");
                require(Set.of("config/mezz_config_gui/client/default/mezz_config_gui.ini",
                        "config/mezz_config_gui/client/mezz_config_gui.ini").contains(v[2])
                        && v[0].equals(ReleaseTarget.CLIENT), "MezzConfig INI confined to client GUI settings");
                require(values(desired, v[3]).equals(Map.of("integrations.enableNativeConfigDiscovery", false)),
                        "MezzConfig INI policy only disables native config discovery");
            }
            Set<String> known = new HashSet<>();
            if (!v[6].equals("-")) for (String h : v[6].split(",", -1))
                require(h.matches("[0-9a-f]{64}") && known.add(h), "Invalid/duplicate known preimage");
            require(v[1].equals("retire") == (desired == null), "Retire requires absent target; all other modes require target bytes");
            require(v[1].equals("mixed") || retired == null, "Only mixed mode retires keys");
            require(!v[1].equals("mixed") || !v[3].equals("bytes") && known.isEmpty(), "Mixed mode needs text format, not file hashes");
            require(!v[1].equals("seed") || known.isEmpty(), "Seeds never replace observed bytes");
            if (desired != null && !v[3].equals("bytes")) values(desired, v[3]);
            if (v[1].equals("mixed")) {
                Map<String, ?> wanted = values(desired, v[3]), removed = values(retired, v[3]);
                require(Collections.disjoint(wanted.keySet(), removed.keySet()), "Key both required and retired");
            }
            rules.add(new Rule(v[0], v[1], v[2], v[3], desired, retired, Set.copyOf(known)));
        }
        return new Policy(bytes, rules, PostReleaseSettings.PROFILE.equals(m.get("profile")));
    }
    private static boolean reserved(String p) {
        String n = p.toLowerCase(Locale.ROOT);
        return Set.of(CEI, SOLO_SEED, "config/artifacts/items.toml", "config/moonlight-common.toml",
                "config/ae2-common.toml", "config/fml.toml", "config/monocreate-villages.properties",
                "config/monocreate-dungeons.properties", "config/monocreate-meteorites.properties",
                "config/monocreate-wandering-traders.json", "config/monocreate-trade-offset.properties",
                "config/iris.properties")
                .stream().anyMatch(s -> s.equals(n) || s.startsWith(n + "/") || n.startsWith(s + "/"))
                || n.equals(PostReleaseSettings.VEINMINER.toLowerCase(Locale.ROOT));
    }
    public static Plan preview(ReleaseTarget.CompleteTarget target, byte[] bytes, Context context,
            Snapshot snapshot) throws IOException {
        require(target.identity().role().equals(context.role()), "Policy role differs from exact target");
        require("1".equals(target.envelope().value("policy-schema")), "Unsupported target policy schema");
        require(target.envelope().operations(target.identity().role()).contains(OPERATION),
                "Target must declare " + OPERATION);
        ReleaseTarget.Asset asset = target.assets().get(target.metadata().get("policy"));
        ReleaseTarget.verifyAsset(asset, new ByteArrayInputStream(bytes));
        Policy policy = parse(bytes);
        require(!policy.tuning || target.envelope().operations(context.role()).contains(PostReleaseSettings.OPERATION),
                "Tuning profile requires " + PostReleaseSettings.OPERATION);
        return preview(policy, context, snapshot, target.identity().descriptorHash());
    }
    // Package-private fixture seam; production callers use verified CompleteTarget above.
    static Plan preview(Policy policy, Context context, Snapshot snapshot, String targetDigest) throws IOException {
        if (context.worldRoot() != null) ReleaseTarget.safePath(context.worldRoot());
        Builder b = new Builder(snapshot);
        b.edit("config/artifacts/items.toml", "toml", "mixed", RequiredToml::artifacts);
        b.edit("config/moonlight-common.toml", "toml", "mixed", RequiredToml::moonlight);
        b.edit("config/ae2-common.toml", "toml", "mixed",
                raw -> RequiredToml.requiredConsumer(raw, RequiredToml.AE2, false));
        String cei = CEI;
        if (context.worldRoot() != null) {
            String override = context.worldRoot() + "/serverconfig/create_enchantment_industry-server.toml";
            ReleaseTarget.safePath(override);
            if (b.read(override) != null) cei = override;
        }
        b.edit(cei, "toml", "mixed", ConfigPolicy::cei);
        if (context.role().equals(ReleaseTarget.CLIENT)) {
            b.edit(SOLO_SEED, "bytes", "seed", raw -> raw == null ? cei(null) : raw);
            if (context.fresh())
                b.edit("config/iris.properties", "bytes", "seed", raw -> raw == null
                        ? RequiredProperties.transform(null, Map.of("enableShaders", "false")) : raw);
            b.edit("options.txt", "options", "mixed", raw ->
                    RequiredOptions.defaults(raw, policy.tuning && context.fresh()));
        }
        for (var helper : RequiredProperties.Helper.values()) {
            if (policy.tuning && helper == RequiredProperties.Helper.METEORITES) continue;
            b.edit(helper.path, "properties", "mixed", raw -> RequiredProperties.helperTransform(raw, helper));
        }
        if (policy.tuning)
            b.edit(PostReleaseSettings.VEINMINER, "bytes", "mixed", PostReleaseSettings::noMetrics);
        b.edit("config/fml.toml", "toml", "mixed", raw -> RequiredToml.fml(raw, "fresh-integrated"));
        if (context.role().equals(ReleaseTarget.SERVER))
            b.edit("server.properties", "server-properties", "operator-seed", raw -> {
                if (context.fresh() && raw == null)
                    return RequiredProperties.transform(null, Map.of("generate-structures", "true",
                            "function-permission-level", "2"), RequiredProperties.Encoding.SERVER_UTF8_THEN_LATIN1);
                if (context.fresh() && raw != null) {
                    String structures = RequiredProperties.values(raw, RequiredProperties.Encoding.SERVER_UTF8_THEN_LATIN1)
                            .get("generate-structures");
                    if (structures != null && !structures.equals("true"))
                        throw new IOException("Fresh creation generate-structures must be true; explicit operator disposition required");
                }
                return RequiredProperties.dedicated(raw, false);
            });
        for (Rule r : policy.rules) {
            if (!r.role.equals("shared") && !r.role.equals(context.role())) continue;
            b.edit(r.path, r.format, r.mode, raw -> switch (r.mode) {
                case "seed" -> raw == null ? r.desired : raw;
                case "mixed" -> mixed(raw, r.desired, r.retired, r.format);
                default -> {
                    if (Arrays.equals(raw, r.desired)) yield raw;
                    if (raw != null && !r.known.contains(hash(raw)))
                        throw new IOException("Unknown owned preimage; do not overwrite/remove personal edits");
                    yield r.desired;
                }
            });
        }
        return new Plan(b.observed, b.outputs, b.deltas, "MCA-POLICY-PREVIEW-1\npolicy=" + policy.digest()
                + "\ntarget=" + targetDigest + "\nrole=" + context.role() + "\nfresh=" + context.fresh()
                + "\nworld=" + (context.worldRoot() == null ? "-" : b64(context.worldRoot())) + "\n");
    }
    private static byte[] cei(byte[] raw) throws IOException {
        Map<String, Object> existing = RequiredToml.consumerValues(raw == null ? new byte[0] : raw);
        for (var row : RequiredToml.CEI_EFFECTIVE.entrySet()) {
            String old = row.getKey().substring("kinetics.".length());
            if (existing.containsKey(old) && !Objects.equals(existing.get(old), row.getValue()))
                throw new IOException("Conflicting obsolete CEI key: " + old + "; review manually, do not silently delete");
        }
        return RequiredToml.requiredConsumer(raw, RequiredToml.CEI_EFFECTIVE, false);
    }
    @FunctionalInterface private interface Edit { byte[] apply(byte[] raw) throws IOException; }
    private static final class Builder {
        final Snapshot snapshot;
        final Map<String, String> observed = new TreeMap<>();
        final Map<String, byte[]> originals = new HashMap<>(), outputs = new TreeMap<>();
        final Set<String> edited = new HashSet<>(), foldedReads = new HashSet<>();
        final List<Delta> deltas = new ArrayList<>();
        Builder(Snapshot snapshot) { this.snapshot = snapshot; }
        byte[] read(String p) throws IOException {
            if (!observed.containsKey(p)) {
                ReleaseTarget.safePath(p);
                String folded = p.toLowerCase(Locale.ROOT);
                if (foldedReads.stream().anyMatch(s -> s.equals(folded) || s.startsWith(folded + "/")
                        || folded.startsWith(s + "/")))
                    throw refusal(p, "*", "Configuration path aliases another observation");
                foldedReads.add(folded);
                byte[] raw;
                try { raw = bounded(snapshot.read(p)); }
                catch (IOException e) { throw refusal(p, "*", e.getMessage()); }
                originals.put(p, raw); observed.put(p, hash(raw));
            }
            byte[] raw = originals.get(p);
            return raw == null ? null : raw.clone();
        }
        void edit(String p, String format, String ownership, Edit edit) throws IOException {
            try {
                if (!edited.add(p.toLowerCase(Locale.ROOT)))
                    throw refusal(p, "*", "Configuration has multiple policy writers");
                byte[] before = read(p), after = bounded(edit.apply(before == null ? null : before.clone()));
                if (Arrays.equals(before, after)) return;
                outputs.put(p, after);
                if (!Set.of("mixed", "operator-seed").contains(ownership) || format.equals("bytes")) {
                    deltas.add(new Delta(p, "*", before == null ? null : hash(before),
                            after == null ? null : hash(after), ownership));
                } else {
                    var old = values(before, format); var next = values(after, format);
                    Set<String> keys = new TreeSet<>(old.keySet()); keys.addAll(next.keySet());
                    for (String key : keys)
                        if (!Objects.equals(old.get(key), next.get(key)))
                            deltas.add(new Delta(p, key, old.get(key), next.get(key), ownership));
                }
            } catch (IOException e) {
                if (e instanceof PolicyRefusal) throw e;
                throw refusal(p, "*", e.getMessage());
            }
        }
    }
    private static Map<String, ?> values(byte[] raw, String format) throws IOException {
        if (raw == null) return Map.of();
        return switch (format) {
            case "toml" -> RequiredToml.consumerValues(raw);
            case "mezz-ini" -> RequiredToml.mezzIniValues(raw);
            case "properties" -> RequiredProperties.values(raw);
            case "server-properties" -> RequiredProperties.values(raw, RequiredProperties.Encoding.SERVER_UTF8_THEN_LATIN1);
            case "options" -> RequiredOptions.values(raw);
            default -> throw new IOException("Not an editable text format");
        };
    }
    /** Retirement identifies decoded keys after full parser validation, not regex replacement. */
    private static byte[] remove(byte[] raw, Map<String, ?> retired, String format) throws IOException {
        Map<String, ?> before = values(raw, format);
        for (var row : retired.entrySet())
            if (before.containsKey(row.getKey()) && !Objects.equals(before.get(row.getKey()), row.getValue()))
                throw new IOException("Unknown retired key preimage: " + row.getKey());
        if (raw == null || Collections.disjoint(before.keySet(), retired.keySet())) return raw;
        String text = new String(raw, StandardCharsets.UTF_8), section = "";
        StringBuilder out = new StringBuilder();
        for (String line : text.split("(?<=\\n)", -1)) {
            String body = line.strip();
            String key = null;
            int comment = -1;
            if (format.equals("toml")) {
                if (body.startsWith("[")) section = body.substring(1, body.indexOf(']'));
                else if (!body.isEmpty() && !body.startsWith("#")) {
                    String local = body.substring(0, body.indexOf('=')).strip();
                    key = section.isEmpty() ? local : section + "." + local;
                    comment = commentAt(line);
                }
            } else {
                var one = RequiredProperties.values(line.getBytes(StandardCharsets.UTF_8));
                if (!one.isEmpty()) key = one.keySet().iterator().next();
            }
            if (key == null || !retired.containsKey(key)) out.append(line);
            else if (comment >= 0) out.append(line.substring(comment));
            else if (line.endsWith("\r\n")) out.append("\r\n");
            else if (line.endsWith("\n")) out.append('\n');
        }
        byte[] result = out.toString().getBytes(StandardCharsets.UTF_8);
        Map<String, Object> expected = new TreeMap<>(before);
        retired.keySet().forEach(expected::remove);
        if (!values(result, format).equals(expected)) throw new IOException("Retired-key preservation mismatch");
        return result;
    }
    private static int commentAt(String line) {
        char quote = 0; boolean escaped = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (c == '\\' && quote == '"') escaped = true;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '#') return i;
        }
        return -1;
    }
    private static byte[] mixed(byte[] raw, byte[] desired, byte[] retired, String format) throws IOException {
        Map<String, ?> wanted = values(desired, format), removed = values(retired, format);
        if (format.equals("mezz-ini")) {
            Map<String, Object> required = new TreeMap<>();
            wanted.forEach(required::put);
            return RequiredToml.requiredMezzIni(raw, required);
        }
        byte[] input = remove(raw, removed, format);
        if (format.equals("properties")) {
            Map<String, String> strings = new TreeMap<>();
            wanted.forEach((k, v) -> strings.put(k, (String) v));
            return RequiredProperties.transform(input, strings);
        }
        // Existing local TOML editor inserts table members only; handle declared
        // root-key insertions at the beginning, never accidentally inside last table.
        Map<String, Object> required = new TreeMap<>();
        wanted.forEach(required::put);
        var old = values(input, format);
        StringBuilder prefix = new StringBuilder();
        String eol = input != null && new String(input, StandardCharsets.UTF_8).contains("\r\n") ? "\r\n" : "\n";
        for (var row : new TreeMap<>(wanted).entrySet())
            if (!row.getKey().contains(".") && !old.containsKey(row.getKey())) {
                prefix.append(row.getKey()).append('=').append(encode(row.getValue())).append(eol);
            }
        byte[] withRoots = input == null ? new byte[0] : input;
        if (!prefix.isEmpty()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(prefix.toString().getBytes(StandardCharsets.UTF_8)); out.write(withRoots);
            withRoots = out.toByteArray();
        }
        return RequiredToml.requiredConsumer(withRoots, required, false);
    }
    private static String encode(Object value) {
        if (value instanceof String s)
            return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                    .replace("\r", "\\r").replace("\t", "\\t").replace("\b", "\\b").replace("\f", "\\f") + "\"";
        if (value instanceof List<?> l) return "[" + String.join(",", l.stream().map(ConfigPolicy::encode).toList()) + "]";
        return value.toString();
    }
}
