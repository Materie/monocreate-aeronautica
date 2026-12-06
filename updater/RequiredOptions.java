/* Original Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
 * Minecraft options interface identifiers are facts, not copied implementation.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Bounded UTF-8 natural-line key:value source editor; only two values are JSON string arrays. */
final class RequiredOptions {
    static final String NOTES = "file/monocreate-aeronautica-tide-notes.zip";
    static final String OLD_NOTES = "file/monocreate_tide_notes";
    static final String GLOW = "file/SeamlessGlowingOres-Glow.zip";
    private record Span(int start, int end) {}
    private final String text, eol;
    private final Map<String, String> rawValues = new TreeMap<>();
    private final Map<String, Span> spans = new HashMap<>();
    private RequiredOptions(byte[] raw) throws IOException {
        if (raw.length > 1048576) throw new IOException("Options size bound");
        try { text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw)).toString(); }
        catch (java.nio.charset.CharacterCodingException e) { throw new IOException("Options requires UTF-8", e); }
        if (text.startsWith("\ufeff") || text.replace("\r\n", "").indexOf('\r') >= 0
                || text.chars().anyMatch(c -> c < 32 && c != '\t' && c != '\r' && c != '\n' || c == 127))
            throw new IOException("Unsupported options BOM/control/bare CR");
        eol = text.contains("\r\n") ? "\r\n" : "\n";
        int at = 0;
        for (String line : text.split("(?<=\\n)", -1)) {
            String body = line.replaceFirst("\\r?\\n$", "");
            if (!body.isEmpty()) {
                int colon = body.indexOf(':');
                if (colon <= 0) throw new IOException("Unsupported options statement");
                String key = body.substring(0, colon);
                if (!key.matches("[A-Za-z0-9_./-]+") || rawValues.putIfAbsent(key, body.substring(colon + 1)) != null)
                    throw new IOException("Invalid/duplicate options key: " + key);
                spans.put(key, new Span(at + colon + 1, at + body.length()));
            }
            at += line.length();
        }
        for (String key : List.of("resourcePacks", "incompatibleResourcePacks"))
            if (rawValues.containsKey(key)) array(rawValues.get(key));
    }
    static Map<String, Object> values(byte[] raw) throws IOException {
        var doc = new RequiredOptions(raw);
        Map<String, Object> result = new TreeMap<>(doc.rawValues);
        for (String key : List.of("resourcePacks", "incompatibleResourcePacks"))
            if (result.containsKey(key)) result.put(key, array(doc.rawValues.get(key)));
        return Collections.unmodifiableMap(result);
    }
    static byte[] notes(byte[] raw) throws IOException {
        return defaults(raw, false);
    }
    static byte[] defaults(byte[] raw, boolean freshGlow) throws IOException {
        var doc = new RequiredOptions(raw == null ? new byte[0] : raw);
        Map<String, List<String>> wanted = new TreeMap<>();
        List<String> packs = new ArrayList<>(doc.rawValues.containsKey("resourcePacks")
                ? array(doc.rawValues.get("resourcePacks")) : List.of());
        packs.remove(OLD_NOTES);
        if (!packs.contains(NOTES)) packs.add(NOTES);
        if (freshGlow && !packs.contains(GLOW)) packs.add(GLOW);
        wanted.put("resourcePacks", List.copyOf(packs));
        if (doc.rawValues.containsKey("incompatibleResourcePacks")) {
            List<String> incompatible = new ArrayList<>(array(doc.rawValues.get("incompatibleResourcePacks")));
            incompatible.remove(OLD_NOTES);
            wanted.put("incompatibleResourcePacks", List.copyOf(incompatible));
        }
        String result = doc.text;
        List<String> keys = new ArrayList<>(wanted.keySet());
        keys.sort(Comparator.comparingInt((String k) -> doc.spans.containsKey(k) ? doc.spans.get(k).start : -1).reversed());
        for (String key : keys) {
            if (doc.rawValues.containsKey(key) && array(doc.rawValues.get(key)).equals(wanted.get(key))) continue;
            String value = encode(wanted.get(key));
            Span s = doc.spans.get(key);
            if (s != null) result = result.substring(0, s.start) + value + result.substring(s.end);
            else result += (!result.isEmpty() && !result.endsWith("\n") ? doc.eol : "") + key + ":" + value + doc.eol;
        }
        byte[] post = result.getBytes(StandardCharsets.UTF_8);
        Map<String, Object> expected = new TreeMap<>(values(raw == null ? new byte[0] : raw));
        expected.putAll(wanted);
        if (!values(post).equals(expected)) throw new IOException("Options preservation/postimage mismatch");
        return post;
    }
    private static void spaces(String s, int[] p) {
        while (p[0] < s.length() && (s.charAt(p[0]) == ' ' || s.charAt(p[0]) == '\t')) p[0]++;
    }
    private static List<String> array(String s) throws IOException {
        int[] p = {0}; spaces(s, p);
        if (p[0] >= s.length() || s.charAt(p[0]++) != '[') throw new IOException("Options JSON string array required");
        List<String> result = new ArrayList<>();
        spaces(s, p);
        if (p[0] < s.length() && s.charAt(p[0]) != ']') {
            while (true) {
                spaces(s, p);
                if (p[0] >= s.length() || s.charAt(p[0]++) != '"') throw new IOException("Options JSON string required");
                StringBuilder item = new StringBuilder(); boolean closed = false;
                while (p[0] < s.length()) {
                    char c = s.charAt(p[0]++);
                    if (c == '"') { closed = true; break; }
                    if (c == '\\') {
                        if (p[0] >= s.length()) throw new IOException("Options incomplete escape");
                        char escape = s.charAt(p[0]++);
                        if (escape == 'u') {
                            if (p[0] + 4 > s.length() || !s.substring(p[0], p[0] + 4).matches("[0-9a-fA-F]{4}"))
                                throw new IOException("Options invalid Unicode escape");
                            c = (char) Integer.parseInt(s.substring(p[0], p[0] + 4), 16); p[0] += 4;
                            if (Character.isSurrogate(c)) throw new IOException("Options escaped surrogates unsupported");
                        } else c = switch (escape) {
                            case '"', '\\', '/' -> escape;
                            case 'b' -> '\b'; case 'f' -> '\f'; case 'n' -> '\n'; case 'r' -> '\r'; case 't' -> '\t';
                            default -> throw new IOException("Options invalid JSON escape");
                        };
                    } else if (c < 32) throw new IOException("Options JSON control");
                    item.append(c);
                }
                if (!closed) throw new IOException("Options unclosed JSON string");
                result.add(item.toString());
                spaces(s, p);
                if (p[0] >= s.length()) throw new IOException("Options unclosed JSON array");
                if (s.charAt(p[0]) != ',') break;
                p[0]++;
            }
        }
        if (p[0] >= s.length() || s.charAt(p[0]++) != ']') throw new IOException("Options JSON array terminator");
        spaces(s, p);
        if (p[0] != s.length() || new HashSet<>(result).size() != result.size())
            throw new IOException("Options trailing syntax/duplicate pack ID");
        return List.copyOf(result);
    }
    private static String encode(List<String> list) {
        List<String> out = new ArrayList<>();
        for (String item : list) {
            StringBuilder s = new StringBuilder("\"");
            for (char c : item.toCharArray()) {
                if (c == '"' || c == '\\') s.append('\\').append(c);
                else if (c < 32) s.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                else s.append(c);
            }
            out.add(s.append('"').toString());
        }
        return "[" + String.join(",", out) + "]";
    }
}
