/*
 * Original Materie/AI-assisted MIT, 2026-11-30. No upstream implementation.
 * Required key names/values are retained interface facts; input fixtures are local.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Bounded scalar TOML source-span editor, not a general TOML implementation. */
final class RequiredToml {
    // Interface facts: CONFIG-AUTHORITY.json (0697921fa5ce1418fc3efc8cea0424aaee2651a7d023ac3e5a418393aabcda04)
    // and REQUIRED-SETTINGS-PROVISIONING.json (a4bf842f8eb4764f68e6a5c81f80accb03d5c685bcddb998d4b66f55de7b7f37).
    // 33 loot booleans, two enabled booleans, and one numeric dropRate.
    static final Map<String, Object> ARTIFACTS = artifactsRequirements();
    static final Map<String, Object> MOONLIGHT =
        Map.of("general.global_datapacks_folder", "moonlight-global-datapacks");
    static final String FML_KEY = "dependencyOverrides.sable";
    private static Map<String, Object> artifactsRequirements() {
        Map<String, Object> result = new TreeMap<>();
        for (String item : ("antidote_vessel aqua_dashers bunny_hoppers charm_of_shrinking chorus_totem "
                + "cloud_in_a_bottle cross_necklace crystal_heart eternal_steak everlasting_beef feral_claws "
                + "fire_gauntlet flame_pendant golden_hook helium_flamingo kitty_slippers lucky_scarf "
                + "obsidian_skull onion_ring panic_necklace pocket_piston power_glove running_shoes "
                + "scarf_of_invisibility shock_pendant steadfast_spikes strider_shoes superstitious_hat "
                + "thorn_pendant vampiric_glove villager_hat warp_drive withered_bracelet").split(" "))
            result.put(item + ".generateAsLoot", false);
        result.put("everlasting_beef.enabled", false);
        result.put("eternal_steak.enabled", false);
        result.put("everlasting_beef.dropRate", 0.0);
        return Map.copyOf(result);
    }
    static final Map<String, Object> AE2 = Map.of("worldGen.spawnPressesInMeteorites", true);
    static final Map<String, Object> CEI = Map.of(
        "enchantments.blazeEnchanterMaxLevelExtension", 0L,
        "enchantments.blazeEnchanterMaxSuperEnchantLevel", 30L,
        "enchantments.blazeForgerMaxLevelExtension", 0L,
        "enchantments.ignoreEnchantmentCompatibility", false);
    // Practical runtime correction, 2026-12-01: CEIServerConfig embeds kinetics,
    // which embeds enchantments. The older root-key prototype above is retained
    // for historical tests only and is NOT the practical updater's consumer map.
    static final Map<String, Object> CEI_EFFECTIVE = Map.of(
        "kinetics.enchantments.blazeEnchanterMaxLevelExtension", 0L,
        "kinetics.enchantments.blazeEnchanterMaxSuperEnchantLevel", 30L,
        "kinetics.enchantments.blazeForgerMaxLevelExtension", 0L,
        "kinetics.enchantments.ignoreEnchantmentCompatibility", false);
    private static final String SEGMENT = "[A-Za-z0-9_-]+";
    private static final Pattern HEADER = Pattern.compile(
        "[ \\t]*\\[(" + SEGMENT + "(?:\\." + SEGMENT + ")*)][ \\t]*(?:#.*)?");
    private static final Pattern KEY = Pattern.compile(
        "[ \\t]*(" + SEGMENT + ")[ \\t]*=[ \\t]*([^#]*?)[ \\t]*(?:#.*)?");
    private static final Pattern CONSUMER_KEY = Pattern.compile(
        "[ \\t]*(" + SEGMENT + ")[ \\t]*=[ \\t]*(.*?)[ \\t]*");
    private static final Pattern INTEGER = Pattern.compile("[+-]?(?:0|[1-9][0-9]*)");
    private static final Pattern FLOAT = Pattern.compile(
        "[+-]?(?:0|[1-9][0-9]*)(?:\\.[0-9]+(?:[eE][+-]?[0-9]+)?|[eE][+-]?[0-9]+)");
    private record Span(int start, int end) {}
    private record Edit(int start, int end, String value) {}
    private final String text, eol;
    private final Map<String, Object> values = new TreeMap<>();
    private final Map<String, Span> spans = new HashMap<>();
    private final Map<String, Integer> sectionEnds = new HashMap<>();
    private final Set<String> tables = new HashSet<>();

    private RequiredToml(byte[] raw) throws IOException {
        this(raw, false);
    }
    private RequiredToml(byte[] raw, boolean consumer) throws IOException {
        this(raw, consumer, false);
    }
    private RequiredToml(byte[] raw, boolean consumer, boolean mezzIni) throws IOException {
        try { text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw)).toString(); }
        catch (java.nio.charset.CharacterCodingException bad) { throw new IOException("Invalid TOML UTF-8", bad); }
        if (text.codePoints().anyMatch(c -> (c < 32 && c != '\t' && c != '\n' && c != '\r') || c == 127)
                || text.replace("\r\n", "").indexOf('\r') >= 0)
            throw new IOException("Control character/bare CR in TOML");
        eol = text.contains("\r\n") ? "\r\n" : "\n";
        String section = "";
        int offset = 0;
        for (String line : text.split("(?<=\\n)", -1)) {
            String body = line.replaceFirst("\\r?\\n$", "");
            if (body.matches("[ \\t]*") || body.matches("[ \\t]*#.*")) { offset += line.length(); continue; }
            Matcher header = HEADER.matcher(body);
            if (header.matches()) {
                sectionEnds.put(section, offset);
                section = header.group(1);
                if (!tables.add(section)) throw new IOException("Duplicate TOML table");
                rejectValueAncestor(section);
            } else {
                String code = consumer ? withoutComment(body) : body;
                Matcher key = (consumer ? CONSUMER_KEY : KEY).matcher(code);
                if (!key.matches()) throw new IOException("Unsupported TOML statement");
                String name = (section.isEmpty() ? "" : section + ".") + key.group(1);
                rejectValueAncestor(name);
                if (tables.stream().anyMatch(t -> t.equals(name) || t.startsWith(name + ".")))
                    throw new IOException("TOML value/table conflict");
                String token = key.group(2);
                Object value = mezzIni ? mezzIniScalar(token) : consumer ? consumerScalar(token) : scalar(token);
                if (values.putIfAbsent(name, value) != null) throw new IOException("Duplicate TOML key");
                spans.put(name, new Span(offset + key.start(2), offset + key.end(2)));
            }
            offset += line.length();
        }
        sectionEnds.put(section, text.length());
    }
    /** Only single-line quoted strings and homogeneous string arrays are opt-in.
     * No quoted/dotted keys, multiline values, inline/array tables or BOM support. */
    private static String withoutComment(String line) throws IOException {
        char quote = 0;
        boolean escaped = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (c == '\\' && quote == '"') escaped = true;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '#') return line.substring(0, i);
        }
        if (quote != 0) throw new IOException("Unclosed consumer TOML string");
        return line;
    }
    private static Object consumerScalar(String token) throws IOException {
        if (token.startsWith("\"") || token.startsWith("'")) {
            int[] pos = {0};
            String value = string(token, pos);
            if (pos[0] != token.length()) throw new IOException("Trailing string syntax");
            return value;
        }
        if (token.startsWith("[")) {
            int[] pos = {1};
            List<String> result = new ArrayList<>();
            while (true) {
                spaces(token, pos);
                if (pos[0] >= token.length()) throw new IOException("Unclosed string list");
                if (token.charAt(pos[0]) == ']') {
                    if (++pos[0] != token.length()) throw new IOException("Trailing list syntax");
                    return List.copyOf(result);
                }
                result.add(string(token, pos));
                spaces(token, pos);
                if (pos[0] >= token.length()) throw new IOException("Unclosed string list");
                char c = token.charAt(pos[0]);
                if (c == ',') pos[0]++;
                else if (c != ']') throw new IOException("Missing list comma");
            }
        }
        return scalar(token);
    }
    private static void spaces(String token, int[] pos) {
        while (pos[0] < token.length() && (token.charAt(pos[0]) == ' ' || token.charAt(pos[0]) == '\t'))
            pos[0]++;
    }
    private static String string(String token, int[] pos) throws IOException {
        if (pos[0] >= token.length()) throw new IOException("Expected string");
        char quote = token.charAt(pos[0]++);
        if (quote != '"' && quote != '\'') throw new IOException("String-only list required");
        StringBuilder out = new StringBuilder();
        while (pos[0] < token.length()) {
            char c = token.charAt(pos[0]++);
            if (c == quote) return out.toString();
            if (c == '\\' && quote == '"') {
                if (pos[0] >= token.length()) throw new IOException("Incomplete string escape");
                c = token.charAt(pos[0]++);
                c = switch (c) {
                    case '"' -> '"'; case '\\' -> '\\'; case 'n' -> '\n';
                    case 'r' -> '\r'; case 't' -> '\t'; case 'b' -> '\b'; case 'f' -> '\f';
                    default -> throw new IOException("Unsupported string escape");
                };
            }
            out.append(c);
        }
        throw new IOException("Unclosed string");
    }
    static Map<String, Object> consumerValues(byte[] raw) throws IOException {
        return Map.copyOf(new RequiredToml(raw, true).values);
    }
    /** Pure supplied-byte adapters: caller binds destinations/consent/journal in StagedUpdate. */
    static byte[] artifacts(byte[] raw) throws IOException {
        return transform(raw, ARTIFACTS, false, true);
    }
    static byte[] moonlight(byte[] raw) throws IOException {
        Object old = consumerValues(raw == null ? new byte[0] : raw).get("general.global_datapacks_folder");
        if (old != null && !old.equals(MOONLIGHT.get("general.global_datapacks_folder")))
            throw new IOException("Moonlight root disposition required");
        return transform(raw, MOONLIGHT, false, true);
    }
    /** Selected Sable/ScalableLux pair needs this on BOTH roles; dedicated startup
     * reproduced the declared incompatibility in the Dec 1/2 disposable trial. */
    static byte[] fml(byte[] raw, String profile) throws IOException {
        if (!Set.of("fresh-integrated", "fresh-dedicated").contains(profile))
            throw new IOException("FML profile not selected");
        Object old = consumerValues(raw == null ? new byte[0] : raw).get(FML_KEY);
        List<String> entries = new ArrayList<>();
        if (old != null) {
            if (!(old instanceof List<?> list)) throw new IOException("FML string list required");
            for (Object entry : list) entries.add((String) entry);
        }
        if (new HashSet<>(entries).size() != entries.size()
                || entries.stream().anyMatch(s -> s.replaceFirst("^[+-]+", "").equals("scalablelux")
                    && !s.equals("-scalablelux")))
            throw new IOException("Ambiguous/conflicting Sable override");
        if (!entries.contains("-scalablelux")) entries.add("-scalablelux");
        return transform(raw, Map.of(FML_KEY, List.copyOf(entries)), false, true);
    }
    private void rejectValueAncestor(String name) throws IOException {
        for (String existing : values.keySet())
            if (existing.equals(name) || name.startsWith(existing + "."))
                throw new IOException("TOML value/table conflict");
    }
    private static Object scalar(String token) throws IOException {
        if (token.equals("true") || token.equals("false")) return Boolean.valueOf(token);
        try {
            if (INTEGER.matcher(token).matches()) return Long.valueOf(token);
            if (FLOAT.matcher(token).matches()) {
                double value = Double.parseDouble(token);
                if (Double.isFinite(value)) return value;
            }
        } catch (NumberFormatException bad) { throw new IOException("TOML numeric range", bad); }
        throw new IOException("Unsupported TOML scalar/format");
    }
    static Map<String, Object> values(byte[] raw) throws IOException { return Map.copyOf(new RequiredToml(raw).values); }
    // MezzConfig uses section/key syntax with unquoted enums and ranges, not TOML.
    // Preserve non-boolean tokens verbatim; only boolean requirements are editable.
    private static Object mezzIniScalar(String token) throws IOException {
        if (token.equals("true") || token.equals("false")) return Boolean.valueOf(token);
        if (token.isEmpty()) throw new IOException("Empty MezzConfig INI value");
        return token;
    }
    static Map<String, Object> mezzIniValues(byte[] raw) throws IOException {
        return Map.copyOf(new RequiredToml(raw, true, true).values);
    }
    static byte[] requiredMezzIni(byte[] raw, Map<String, Object> required) throws IOException {
        if (required.entrySet().stream().anyMatch(e ->
                !e.getKey().matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+") || !(e.getValue() instanceof Boolean)))
            throw new IOException("MezzConfig INI policy requires section-qualified booleans");
        return transform(raw, required, false, true, true);
    }
    static byte[] transform(byte[] raw, Map<String, Object> required, boolean cei) throws IOException {
        return transform(raw, required, cei, false);
    }
    /** Practical updater: retain supported unrelated string/list values as well. */
    static byte[] requiredConsumer(byte[] raw, Map<String, Object> required, boolean cei) throws IOException {
        return transform(raw, required, cei, true);
    }
    private static byte[] transform(byte[] raw, Map<String, Object> required, boolean cei,
            boolean consumer) throws IOException {
        return transform(raw, required, cei, consumer, false);
    }
    private static byte[] transform(byte[] raw, Map<String, Object> required, boolean cei,
            boolean consumer, boolean mezzIni) throws IOException {
        RequiredToml doc = new RequiredToml(raw == null ? new byte[0] : raw, consumer, mezzIni);
        List<Edit> edits = new ArrayList<>();
        Map<String, List<String>> inserts = new TreeMap<>();
        for (var requirement : new TreeMap<>(required).entrySet()) {
            String name = requirement.getKey();
            Object expected = requirement.getValue(), current = doc.values.get(name);
            if (current != null && !(expected instanceof List<?> && current instanceof List<?>)
                    && !expected.getClass().equals(current.getClass()))
                throw new IOException("Required setting type mismatch: " + name);
            if (cei) {
                String historicalName = "kinetics." + name;
                if (doc.values.keySet().stream().anyMatch(k -> historicalName.startsWith(k + ".")))
                    throw new IOException("Historical CEI namespace is a scalar");
                Object historical = doc.values.get(historicalName);
                if (historical != null && !historical.equals(expected))
                    throw new IOException("Conflicting historical CEI setting: " + name);
            }
            if (expected.equals(current)) continue;
            String token = encode(expected);
            Span span = doc.spans.get(name);
            if (span != null) edits.add(new Edit(span.start, span.end, token));
            else {
                int dot = name.lastIndexOf('.');
                String section = name.substring(0, dot), key = name.substring(dot + 1);
                inserts.computeIfAbsent(section, ignored -> new ArrayList<>()).add(key + "=" + token);
            }
        }
        // Missing keys are explicit plan-bound repair, never silent normalization.
        Map<Integer, StringBuilder> grouped = new TreeMap<>();
        // At EOF, extend the current table BEFORE introducing any new tables.
        // Otherwise same-offset insertions could put its missing keys in a new table.
        List<Map.Entry<String, List<String>>> orderedInserts = new ArrayList<>(inserts.entrySet());
        orderedInserts.sort(Comparator.comparing((Map.Entry<String, List<String>> entry) ->
            !doc.sectionEnds.containsKey(entry.getKey())).thenComparing(Map.Entry::getKey));
        for (var insert : orderedInserts) {
            Integer existing = doc.sectionEnds.get(insert.getKey());
            int at = existing == null ? doc.text.length() : existing;
            StringBuilder added = grouped.computeIfAbsent(at, ignored -> new StringBuilder());
            if (existing == null) added.append('[').append(insert.getKey()).append(']').append(doc.eol);
            for (String statement : insert.getValue()) added.append(statement).append(doc.eol);
        }
        for (var insert : grouped.entrySet()) {
            int at = insert.getKey();
            String prefix = at > 0 && doc.text.charAt(at - 1) != '\n' ? doc.eol : "";
            edits.add(new Edit(at, at, prefix + insert.getValue()));
        }
        edits.sort(Comparator.comparingInt(Edit::start).reversed());
        String result = doc.text;
        for (Edit edit : edits) result = result.substring(0, edit.start) + edit.value + result.substring(edit.end);
        byte[] output = result.getBytes(StandardCharsets.UTF_8);
        RequiredToml post = new RequiredToml(output, consumer, mezzIni);
        Map<String, Object> expected = new TreeMap<>(doc.values);
        expected.putAll(required);
        if (!post.values.equals(expected)) throw new IOException("Required TOML postimage/preservation mismatch");
        return output;
    }
    private static String encode(Object value) {
        if (value instanceof String s)
            return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                .replace("\r", "\\r").replace("\t", "\\t").replace("\b", "\\b").replace("\f", "\\f") + "\"";
        if (value instanceof List<?> list)
            return "[" + String.join(", ", list.stream().map(RequiredToml::encode).toList()) + "]";
        return value.toString();
    }
}
