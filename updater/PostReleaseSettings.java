/* Original Materie/AI-assisted work, 2026-12-06. MIT; see LICENSE.
 * Interface identifiers measured from official VeinMiner 2.14.1, not copied code.
 * Pure supplied-byte edit; reuses our original strict JSON source-offset reader.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class PostReleaseSettings {
    static final String OPERATION = "tuning-policy-v1";
    static final String PROFILE = "selected-tuning-v1";
    static final String VEINMINER = "config/Veinminer/settings.json";

    static byte[] noMetrics(byte[] raw) throws IOException {
        String text;
        try {
            text = raw == null ? "{}" : StandardCharsets.UTF_8.newDecoder()
                    .decode(ByteBuffer.wrap(raw)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new IOException("VeinMiner settings require UTF-8", e);
        }
        if (text.length() > 1048576 || text.startsWith("\ufeff"))
            throw new IOException("Unsupported VeinMiner settings size/BOM");
        var root = new PrismPlatform.Json(text).parse();
        Map<String, PrismPlatform.Node> object = root.object();
        var metrics = object.get("metrics");
        String result;
        if (metrics != null) {
            if (!(metrics.value instanceof PrismPlatform.Atom a)
                    || !a.text().matches("true|false"))
                throw new IOException("VeinMiner metrics must be a JSON boolean");
            if (((PrismPlatform.Atom)metrics.value).text().equals("false")) return raw;
            result = text.substring(0, metrics.start) + "false" + text.substring(metrics.end);
        } else {
            // Append one field, without reserializing personal settings or nested overrides.
            int end = root.end - 1;
            result = text.substring(0, end) + (object.isEmpty() ? "" : ",")
                    + "\"metrics\": false" + text.substring(end);
        }
        var after = new PrismPlatform.Json(result).parse().object();
        if (!new PrismPlatform.Atom("false").equals(after.get("metrics").value))
            throw new IOException("VeinMiner metrics postimage failed");
        for (var entry : object.entrySet()) if (!entry.getKey().equals("metrics")) {
            var before = entry.getValue(); var next = after.get(entry.getKey());
            if (next == null || !text.substring(before.start, before.end)
                    .equals(result.substring(next.start, next.end)))
                throw new IOException("VeinMiner unrelated field changed");
        }
        return result.getBytes(StandardCharsets.UTF_8);
    }
}
