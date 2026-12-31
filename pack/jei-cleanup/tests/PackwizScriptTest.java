/*
 * Original Materie/AI-assisted scoped stock-packwiz test, 2026-12-07; MIT.
 * No Minecraft/launcher execution. Only new directories under the supplied root.
 */
package dev.materie.monocreate.setup;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class PackwizScriptTest {
    static boolean client;
    static List<String> names() {
        List<String> names = new ArrayList<>(List.of("mods/kubejs.pw.toml",
            "mods/rhino.pw.toml", PracticalUpdate.COCONUT_SCRIPT,
            PracticalUpdate.SEAMLESS_ORES_SCRIPT, PracticalUpdate.TOOL_REPAIR_SCRIPT));
        names.addAll(new TreeSet<>(PracticalUpdate.HAT_PAYLOADS));
        if (client) names.addAll(List.of("mods/better-advanced-tooltips.pw.toml", PracticalUpdate.JEI_SCRIPT));
        return names;
    }
    static void require(boolean ok) { if (!ok) throw new AssertionError(); }
    static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    static void put(Path p, byte[] raw) throws Exception {
        Files.createDirectories(p.getParent()); Files.write(p, raw);
    }
    static void graph(Path role) throws Exception {
        StringBuilder index = new StringBuilder("hash-format = \"sha256\"\n\n");
        for (String name : names()) {
            index.append("[[files]]\nfile = \"").append(name).append("\"\nhash = \"")
                .append(PracticalUpdate.hash(Files.readAllBytes(role.resolve(name)), "SHA-256"))
                .append("\"\nmetafile = ").append(name.endsWith(".pw.toml")).append("\n\n");
        }
        put(role.resolve("index.toml"), bytes(index.toString()));
        put(role.resolve("pack.toml"), bytes("""
            name = "PRIVATE KubeJS script installation fixture"
            pack-format = "packwiz:1.1.0"
            version = "private-unpublished"
            [index]
            file = "index.toml"
            hash-format = "sha256"
            hash = "%s"
            [versions]
            minecraft = "1.21.1"
            neoforge = "21.1.266"
            """.formatted(PracticalUpdate.hash(bytes(index.toString()), "SHA-256"))));
    }
    public static void main(String[] args) throws Exception {
        Path selected = Path.of(args[0]), tools = Path.of(args[1]);
        client = args.length < 4 || !args[3].equals("server");
        Path base = Path.of(args[2]); Files.createDirectory(base);
        Path role = Files.createDirectory(base.resolve("slice-graph"));
        Path target = Files.createDirectory(base.resolve("game-fixture"));
        for (String name : names())
            put(role.resolve(name), Files.readAllBytes(selected.resolve(name)));
        graph(role);
        var scripts = new ArrayList<>(List.of(PracticalUpdate.COCONUT_SCRIPT,
            PracticalUpdate.SEAMLESS_ORES_SCRIPT, PracticalUpdate.TOOL_REPAIR_SCRIPT));
        scripts.addAll(new TreeSet<>(PracticalUpdate.HAT_PAYLOADS));
        Map<String, PracticalUpdate.Pin> next = new TreeMap<>();
        for (var entry : PracticalUpdate.pins(selected.resolve("payloads.tsv")).entrySet()) {
            String name = entry.getKey();
            if (scripts.contains(name) || (client && name.equals(PracticalUpdate.JEI_SCRIPT))
                    || name.startsWith("mods/kubejs-") || name.startsWith("mods/rhino-")
                    || (client && name.startsWith("mods/better-advanced-tooltips-")))
                next.put(name, entry.getValue());
        }
        require(next.size() == (client ? 7 : 5) + PracticalUpdate.HAT_PAYLOADS.size());
        Path personal = target.resolve("kubejs/client_scripts/personal.js");
        Path startup = target.resolve("kubejs/startup_scripts/personal.js");
        Path config = target.resolve("kubejs/config/personal.json");
        put(personal, bytes("// unrelated personal script\n")); put(config, bytes("{\"personal\":true}\n"));
        put(startup, bytes("// unrelated personal startup script\n"));
        PracticalUpdate.update(target, next, Map.of(), true, false,
            backup -> PracticalUpdate.runPackwiz(target, backup, tools, role, client));
        for (String script : scripts)
            require(Arrays.equals(Files.readAllBytes(target.resolve(script)), Files.readAllBytes(role.resolve(script))));
        require(Files.readString(personal).equals("// unrelated personal script\n"));
        require(Files.readString(config).equals("{\"personal\":true}\n"));
        Map<String, byte[]> old = new TreeMap<>(), revised = new TreeMap<>();
        for (String script : scripts) {
            old.put(script, Files.readAllBytes(target.resolve(script)));
            byte[] raw = Arrays.copyOf(old.get(script), old.get(script).length + 1);
            raw[raw.length - 1] = 42; // Opaque payload mutation also covers PNG assets.
            revised.put(script, raw);
            put(role.resolve(script), raw);
            next.put(script, new PracticalUpdate.Pin(script, "SHA-256", PracticalUpdate.hash(raw, "SHA-256")));
        }
        graph(role);
        PracticalUpdate.update(target, next, Map.of(), true, false,
            backup -> PracticalUpdate.runPackwiz(target, backup, tools, role, client));
        for (String script : scripts)
            require(Arrays.equals(Files.readAllBytes(target.resolve(script)), revised.get(script)));
        Set<String> backedUp = new HashSet<>();
        try (var backups = Files.list(target.resolve(PracticalUpdate.STATE))) {
            for (Path backup : backups.toList()) {
                for (String script : scripts) {
                    Path copy = backup.resolve("files").resolve(script);
                    if (Files.isRegularFile(copy) && Arrays.equals(Files.readAllBytes(copy), old.get(script)))
                        backedUp.add(script);
                }
            }
        }
        require(backedUp.equals(new HashSet<>(scripts)));
        for (String script : scripts) {
            put(target.resolve(script), bytes("// user edited this managed script\n"));
            boolean[] invoked = {false};
            try {
                PracticalUpdate.update(target, next, Map.of(), true, false, backup -> invoked[0] = true);
                throw new AssertionError("Edited managed script accepted");
            } catch (java.io.IOException expected) { require(!invoked[0]); }
            require(Files.readString(target.resolve(script)).equals("// user edited this managed script\n"));
            put(target.resolve(script), revised.get(script));
        }
        require(Files.readString(personal).equals("// unrelated personal script\n"));
        require(Files.readString(config).equals("{\"personal\":true}\n"));
        require(Files.readString(startup).equals("// unrelated personal startup script\n"));
        System.out.println("Stock packwiz passed (" + (client ? "client" : "server")
            + "): exact dependencies/payloads install, gameplay/hat payload updates, preimage backups, edited-payload refusals and personal startup/client/config preservation. No game executed.");
    }
}
