/*
 * Original local Materie/AI-assisted work, 2026-11-30, under source/LICENSE (MIT).
 * No upstream implementation/resources incorporated; no upstream grant asserted.
 * Requirements reference: REQUIRED-SETTINGS-PROVISIONING.json
 * baseline SHA-256 a4bf842f8eb4764f68e6a5c81f80accb03d5c685bcddb998d4b66f55de7b7f37.
 * Property names/requirements are interface facts; this is not a game adapter.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/**
 * Bounded, single-natural-line Java Reader-properties editor, never a serializer.
 * Unsupported input throws before returning any output. No file I/O or consent.
 * A Reader does not specify an encoding: UTF8 is strict; SERVER_UTF8_THEN_LATIN1
 * is an explicit server decoding policy, NOT Properties.load(InputStream).
 */
final class RequiredProperties {
    static final int MAX_BYTES = 1024 * 1024;
    static final int MAX_LINES = 16384;
    enum Encoding { UTF8, SERVER_UTF8_THEN_LATIN1 }
    enum Helper {
        VILLAGES("config/monocreate-villages.properties"),
        DUNGEONS("config/monocreate-dungeons.properties"),
        METEORITES("config/monocreate-meteorites.properties");
        final String path;
        Helper(String path) { this.path = path; }
    }
    // Selected inventory 0697921fa5ce1418fc3efc8cea0424aaee2651a7d023ac3e5a418393aabcda04.
    // Initial defaults are NOT required overrides on an existing document.
    static final Map<String, String> VILLAGES_REQUIRED = Map.of(
        "center_x", "0", "center_z", "0", "radii", "500,1500,3000,6000,10000");
    static final Map<String, String> DUNGEONS_REQUIRED = Map.of(
        "center_x", "0", "center_z", "0", "small_radius", "1500",
        "medium_radius", "6000", "huge_radius", "10000");
    static final Map<String, String> METEORITES_REQUIRED = Map.of(
        "center_x", "0", "center_z", "0", "safe_radius", "500", "first_ring_radius", "1500");
    static final Map<String, String> VILLAGES_DEFAULTS = defaults(VILLAGES_REQUIRED, Map.of(
        "safe_zone_surface_depth", "16", "max_danger_keep_chance", "0.25",
        "protection_horizontal_buffer", "16", "protection_below_buffer", "8",
        "protection_above_buffer", "16", "tidal_horizontal_buffer", "64",
        "tidal_seabed_buffer", "4", "walled_max_height_difference", "6"));
    static final Map<String, String> DUNGEONS_DEFAULTS = defaults(DUNGEONS_REQUIRED, Map.of(
        "small_spacing_chunks", "125", "medium_spacing_chunks", "250",
        "air_spacing_chunks", "500", "huge_spacing_chunks", "750",
        "cross_family_buffer", "200", "scenic_min_height", "32", "scenic_keep_chance", "0.25"));
    static final Map<String, String> METEORITES_DEFAULTS = defaults(METEORITES_REQUIRED,
        Map.of("safe_buffer", "50", "outer_spacing_chunks", "96"));
    record Delta(String key, String before, String after) {}
    private record Span(int start, int end, boolean needsSeparator) {}
    private record Edit(int start, int end, String token) {}
    private final String text, eol;
    private final Charset charset;
    private final Map<String, String> values = new TreeMap<>();
    private final Map<String, Span> spans = new HashMap<>();

    private static Map<String, String> defaults(Map<String, String> required, Map<String, String> other) {
        Map<String, String> result = new TreeMap<>(required);
        result.putAll(other);
        return Map.copyOf(result);
    }
    static Map<String, String> required(Helper helper) {
        return switch (helper) {
            case VILLAGES -> VILLAGES_REQUIRED;
            case DUNGEONS -> DUNGEONS_REQUIRED;
            case METEORITES -> METEORITES_REQUIRED;
        };
    }
    static Map<String, String> defaults(Helper helper) {
        return switch (helper) {
            case VILLAGES -> VILLAGES_DEFAULTS;
            case DUNGEONS -> DUNGEONS_DEFAULTS;
            case METEORITES -> METEORITES_DEFAULTS;
        };
    }

    private static Object typed(Helper helper, String key, String value) throws IOException {
        if (key.equals("radii") || !defaults(helper).containsKey(key)) return value;
        String token = helper == Helper.DUNGEONS ? value : value.trim();
        try {
            if (key.equals("max_danger_keep_chance") || key.equals("scenic_keep_chance")) {
                token = value.trim();
                if (!token.matches("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?"))
                    throw new IOException("Unsupported helper double: " + key);
                double number = Double.parseDouble(token);
                if (!Double.isFinite(number)) throw new IOException("Nonfinite helper double: " + key);
                return number;
            }
            if (!token.matches("[+-]?[0-9]+")) throw new IOException("Invalid helper integer: " + key);
            return Integer.valueOf(token);
        } catch (NumberFormatException bad) { throw new IOException("Helper numeric range: " + key, bad); }
    }
    /** Actual supplied typed keys; village fallback keys are not invented in this map. */
    static Map<String, Object> helperValues(byte[] raw, Helper helper) throws IOException {
        if (helper == null) throw new IOException("Explicit helper required");
        Map<String, String> strings = values(raw);
        if (helper != Helper.VILLAGES && !strings.keySet().equals(defaults(helper).keySet()))
            throw new IOException("Exact helper key set required: " + helper);
        Map<String, Object> result = new TreeMap<>();
        for (var entry : strings.entrySet()) result.put(entry.getKey(), typed(helper, entry.getKey(), entry.getValue()));
        Map<String, Object> effective = new TreeMap<>();
        for (var entry : defaults(helper).entrySet())
            effective.put(entry.getKey(), typed(helper, entry.getKey(), entry.getValue()));
        effective.putAll(result);
        validateGeometry(helper, effective);
        return Map.copyOf(result);
    }
    private static long integer(Map<String, Object> values, String key) { return ((Integer) values.get(key)).longValue(); }
    private static boolean range(Map<String, Object> values, String key, long low, long high) {
        long n = integer(values, key);
        return n >= low && n <= high;
    }
    private static void validateGeometry(Helper helper, Map<String, Object> v) throws IOException {
        long x = integer(v, "center_x"), z = integer(v, "center_z");
        boolean valid;
        if (helper == Helper.DUNGEONS) {
            long small = integer(v, "small_radius"), medium = integer(v, "medium_radius"),
                huge = integer(v, "huge_radius");
            double chance = (Double) v.get("scenic_keep_chance");
            valid = Math.abs(x) <= 29000000 && Math.abs(z) <= 29000000
                && 500 <= small && small < medium && medium < huge && huge <= 1000000
                && range(v, "small_spacing_chunks", 125, 4096)
                && range(v, "medium_spacing_chunks", 250, 4096)
                && range(v, "air_spacing_chunks", 500, 4096)
                && range(v, "huge_spacing_chunks", 750, 4096)
                && range(v, "cross_family_buffer", 0, 500)
                && range(v, "scenic_min_height", 1, 512) && chance >= 0 && chance <= 1;
        } else if (helper == Helper.METEORITES) {
            long safe = integer(v, "safe_radius"), buffer = integer(v, "safe_buffer"),
                first = integer(v, "first_ring_radius");
            valid = safe >= 0 && buffer >= 0 && first - safe - buffer >= 512
                && first <= 1000000 && Math.abs(x) + first <= 29000000
                && Math.abs(z) + first <= 29000000 && range(v, "outer_spacing_chunks", 9, 4096);
        } else {
            String[] radii = ((String) v.get("radii")).split(",", -1);
            valid = radii.length == 5;
            long previous = 0;
            for (String radius : radii) {
                String token = radius.trim();
                try {
                    if (!token.matches("[+-]?[0-9]+")) throw new NumberFormatException();
                    int n = Integer.parseInt(token);
                    valid &= n > previous && n <= 30000000;
                    previous = n;
                } catch (NumberFormatException bad) { throw new IOException("Invalid village radii", bad); }
            }
            double chance = (Double) v.get("max_danger_keep_chance");
            valid &= Math.abs(x) <= 30000000 && Math.abs(z) <= 30000000
                && range(v, "protection_horizontal_buffer", 0, 32)
                && range(v, "protection_below_buffer", 0, 32)
                && range(v, "protection_above_buffer", 0, 64)
                && range(v, "tidal_horizontal_buffer", 16, 128)
                && range(v, "tidal_seabed_buffer", 0, 16)
                && range(v, "walled_max_height_difference", 0, 6)
                && range(v, "safe_zone_surface_depth", -1, 128) && chance >= 0 && chance <= 1;
        }
        if (!valid) throw new IOException("Invalid helper geometry/range: " + helper);
    }
    /**
     * Validates the entire preimage and postimage, preserving valid non-required
     * choices. Null is caller-approved absence: minimal village required keys,
     * full exact dungeon/meteor initial schemas. Existing invalid files refuse;
     * no fallback reset, registry/salt probe, terrain edit or automatic consent.
     */
    static byte[] helperTransform(byte[] raw, Helper helper) throws IOException {
        if (helper == null) throw new IOException("Explicit helper required");
        Map<String, Object> existing = raw == null ? Map.of() : helperValues(raw, helper);
        Map<String, String> wanted = raw == null && helper != Helper.VILLAGES ? defaults(helper) : required(helper);
        Map<String, String> changes = new TreeMap<>();
        for (var entry : wanted.entrySet())
            if (!Objects.equals(existing.get(entry.getKey()), typed(helper, entry.getKey(), entry.getValue())))
                changes.put(entry.getKey(), entry.getValue());
        byte[] result = transform(raw, changes);
        helperValues(result, helper);
        return result;
    }

    private RequiredProperties(byte[] raw, Encoding encoding) throws IOException {
        if (raw == null || encoding == null || raw.length > MAX_BYTES)
            throw new IOException("Explicit bounded properties bytes/encoding required");
        String decoded;
        Charset selected = StandardCharsets.UTF_8;
        try { decoded = selected.newDecoder().decode(ByteBuffer.wrap(raw)).toString(); }
        catch (CharacterCodingException invalid) {
            if (encoding != Encoding.SERVER_UTF8_THEN_LATIN1)
                throw new IOException("Invalid Reader-properties UTF-8", invalid);
            selected = StandardCharsets.ISO_8859_1;
            decoded = selected.decode(ByteBuffer.wrap(raw)).toString();
        }
        text = decoded;
        charset = selected;
        if (text.startsWith("\ufeff")) throw new IOException("Reader does not discard BOM");
        if (text.replace("\r\n", "").indexOf('\r') >= 0
                || text.chars().anyMatch(c -> (c < 32 && c != '\t' && c != '\f'
                    && c != '\r' && c != '\n') || c == 127))
            throw new IOException("Unsupported properties control/bare CR");
        eol = text.contains("\r\n") ? "\r\n" : "\n";
        int offset = 0, lines = 0;
        while (offset < text.length()) {
            if (++lines > MAX_LINES) throw new IOException("Properties line bound");
            int newline = text.indexOf('\n', offset);
            int end = newline < 0 ? text.length() : newline;
            int bodyEnd = end > offset && text.charAt(end - 1) == '\r' ? end - 1 : end;
            String body = text.substring(offset, bodyEnd);
            int start = 0;
            while (start < body.length() && whitespace(body.charAt(start))) start++;
            if (start < body.length() && body.charAt(start) != '#' && body.charAt(start) != '!') {
                int slash = body.length();
                while (slash > 0 && body.charAt(slash - 1) == '\\') slash--;
                if ((body.length() - slash) % 2 != 0)
                    throw new IOException("Properties continuation unsupported");
                int keyEnd = start;
                boolean escaped = false;
                while (keyEnd < body.length()) {
                    char c = body.charAt(keyEnd);
                    if (!escaped && (whitespace(c) || c == '=' || c == ':')) break;
                    escaped = c == '\\' && !escaped;
                    keyEnd++;
                }
                int valueStart = keyEnd;
                while (valueStart < body.length() && whitespace(body.charAt(valueStart))) valueStart++;
                if (valueStart < body.length() && (body.charAt(valueStart) == '=' || body.charAt(valueStart) == ':'))
                    valueStart++;
                while (valueStart < body.length() && whitespace(body.charAt(valueStart))) valueStart++;
                String key = unescape(body.substring(start, keyEnd));
                String value = unescape(body.substring(valueStart));
                if (values.putIfAbsent(key, value) != null)
                    throw new IOException("Duplicate decoded properties key: " + key);
                spans.put(key, new Span(offset + valueStart, bodyEnd, keyEnd == body.length()));
            }
            offset = newline < 0 ? text.length() : newline + 1;
        }
        // Independent standard-library Reader oracle; never used to serialize.
        Properties oracle = new Properties();
        try { oracle.load(new StringReader(text)); }
        catch (IllegalArgumentException bad) { throw new IOException("Malformed properties escape", bad); }
        Map<String, String> actual = new TreeMap<>();
        for (String key : oracle.stringPropertyNames()) actual.put(key, oracle.getProperty(key));
        if (!actual.equals(values)) throw new IOException("Reader-properties source mapping mismatch");
    }

    private static boolean whitespace(char c) { return c == ' ' || c == '\t' || c == '\f'; }
    private static String unescape(String token) throws IOException {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (c == '\\') {
                if (++i == token.length()) throw new IOException("Dangling escape");
                c = token.charAt(i);
                if (c == 'u') {
                    if (i + 4 >= token.length()) throw new IOException("Short Unicode escape");
                    int n = 0;
                    for (int j = 0; j < 4; j++) {
                        char hex = token.charAt(++i);
                        int digit = hex >= '0' && hex <= '9' ? hex - '0'
                            : hex >= 'a' && hex <= 'f' ? hex - 'a' + 10
                            : hex >= 'A' && hex <= 'F' ? hex - 'A' + 10 : -1;
                        if (digit < 0) throw new IOException("Invalid Unicode escape");
                        n = n * 16 + digit;
                    }
                    c = (char) n;
                    if (Character.isSurrogate(c)) throw new IOException("Surrogate escape unsupported");
                } else c = switch (c) {
                    case 't' -> '\t'; case 'n' -> '\n'; case 'r' -> '\r'; case 'f' -> '\f'; default -> c;
                };
            }
            out.append(c);
        }
        return out.toString();
    }

    private static String token(String value) throws IOException {
        if (value == null || value.length() > MAX_BYTES) throw new IOException("Invalid property replacement");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isSurrogate(c)) throw new IOException("Replacement surrogate unsupported");
            switch (c) {
                case '\\' -> out.append("\\\\");
                case ' ' -> out.append("\\ ");
                case '\t' -> out.append("\\t");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 32 || c >= 127) out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }

    static Map<String, String> values(byte[] raw) throws IOException { return values(raw, Encoding.UTF8); }
    static Map<String, String> values(byte[] raw, Encoding encoding) throws IOException {
        return Map.copyOf(new RequiredProperties(raw, encoding).values);
    }
    /** Semantic deltas, sorted by decoded key; null before/after denotes absence. */
    static List<Delta> deltas(byte[] before, byte[] after, Encoding encoding) throws IOException {
        Map<String, String> a = before == null ? Map.of() : values(before, encoding);
        Map<String, String> b = after == null ? Map.of() : values(after, encoding);
        Set<String> keys = new TreeSet<>(a.keySet());
        keys.addAll(b.keySet());
        List<Delta> result = new ArrayList<>();
        for (String key : keys)
            if (!Objects.equals(a.get(key), b.get(key))) result.add(new Delta(key, a.get(key), b.get(key)));
        return List.copyOf(result);
    }
    static byte[] transform(byte[] raw, Map<String, String> required) throws IOException {
        return transform(raw, required, Encoding.UTF8);
    }
    /** Proposal only: caller must bind exact inputs/deltas to separate repair consent. */
    static byte[] transform(byte[] raw, Map<String, String> required, Encoding encoding) throws IOException {
        RequiredProperties doc = new RequiredProperties(raw == null ? new byte[0] : raw, encoding);
        if (required == null || required.size() > MAX_LINES) throw new IOException("Bounded requirements required");
        for (var entry : required.entrySet())
            if (entry.getKey() == null || entry.getValue() == null) throw new IOException("Null requirement");
        List<Edit> edits = new ArrayList<>();
        StringBuilder inserts = new StringBuilder();
        Map<String, String> expected = new TreeMap<>(doc.values);
        long outputBound = doc.text.length();
        for (var entry : new TreeMap<>(required).entrySet()) {
            String key = entry.getKey(), value = entry.getValue();
            if (Objects.equals(doc.values.get(key), value)) continue;
            String replacement = token(value);
            Span span = doc.spans.get(key);
            if (span != null) {
                String replacementToken = (span.needsSeparator ? "=" : "") + replacement;
                outputBound += replacementToken.length() - (span.end - span.start);
                edits.add(new Edit(span.start, span.end, replacementToken));
            }
            else {
                if (!key.matches("[A-Za-z0-9_.-]+")) throw new IOException("Unsupported inserted key");
                outputBound += key.length() + 1L + replacement.length() + doc.eol.length();
                if (outputBound > MAX_BYTES) throw new IOException("Properties output bound");
                inserts.append(key).append('=').append(replacement).append(doc.eol);
            }
            if (outputBound > MAX_BYTES) throw new IOException("Properties output bound");
            expected.put(key, value);
        }
        if (!inserts.isEmpty()) {
            String prefix = !doc.text.isEmpty() && !doc.text.endsWith("\n") ? doc.eol : "";
            edits.add(new Edit(doc.text.length(), doc.text.length(), prefix + inserts));
        }
        edits.sort(Comparator.comparingInt(Edit::start));
        StringBuilder output = new StringBuilder();
        int cursor = 0;
        for (Edit edit : edits) {
            output.append(doc.text, cursor, edit.start).append(edit.token);
            cursor = edit.end;
        }
        output.append(doc.text, cursor, doc.text.length());
        byte[] result = output.toString().getBytes(doc.charset);
        RequiredProperties post = new RequiredProperties(result, encoding);
        if (!post.values.equals(expected)) throw new IOException("Properties postimage/preservation mismatch");
        return result;
    }

    /**
     * Selected dedicated policy only. Fresh means caller-proven approved ABSENT
     * document/empty target before ordinary non-demo creation, not an empty file.
     * Existing means permission precondition validation, exact no-op, no seed.
     * Actual WorldOptions and loaded permission still require game validation.
     */
    static byte[] dedicated(byte[] raw, boolean freshDedicated) throws IOException {
        if (freshDedicated) {
            if (raw != null) throw new IOException("Fresh seed requires approved absent document");
            return transform(null, Map.of("generate-structures", "true"), Encoding.SERVER_UTF8_THEN_LATIN1);
        }
        if (raw == null) throw new IOException("Existing operator properties observation required");
        String permission = values(raw, Encoding.SERVER_UTF8_THEN_LATIN1).get("function-permission-level");
        if (permission == null || !permission.matches("[0-9]+"))
            throw new IOException("Explicit operator permission disposition required");
        try {
            if (Integer.parseInt(permission) < 2) throw new IOException("Operator permission below 2");
        } catch (NumberFormatException bad) {
            throw new IOException("Operator permission outside consumer integer range", bad);
        }
        return raw.clone();
    }
}
