/*
 * Original Materie/AI-assisted stopped-server adoption, 2026-12-01; MIT.
 * A supplied private exact-file plan is NOT deployment authorization.
 * Discards no world data and never imports an old packwiz ledger's unknown
 * removal instructions. Only disjoint, explicitly named legacy payloads retire.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class ServerAdoption {
    final Map<String, String> checks = new TreeMap<>();
    final Map<String, PracticalUpdate.Pin> managed = new TreeMap<>();
    final Set<String> retired = new TreeSet<>(), preserved = new TreeSet<>();
    static ServerAdoption load(Path file, String graphHash, Map<String, PracticalUpdate.Pin> next) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.size() < 2 || !lines.get(0).equals("MCA-SERVER-ADOPTION-1")
                || !lines.get(1).equals("GRAPH\t" + graphHash))
            throw new IOException("Server adoption plan format/candidate mismatch");
        ServerAdoption plan = new ServerAdoption();
        Map<String, String> actions = new TreeMap<>();
        Set<String> checkFolded = new HashSet<>(), actionFolded = new HashSet<>();
        for (String line : lines.subList(2, lines.size())) {
            String[] v = line.split("\t", -1);
            if (v.length != 3 || !v[2].matches("(?:[0-9a-f]{64}|ABSENT)"))
                throw new IOException("Malformed adoption row");
            if (v[0].equals("CHECK")) {
                if (!checkFolded.add(v[1].toLowerCase(Locale.ROOT)))
                    throw new IOException("Duplicate adoption check");
                plan.checks.put(v[1], v[2]);
            } else if (List.of("MANAGE", "RETIRE", "PRESERVE").contains(v[0])) {
                if (!actionFolded.add(v[1].toLowerCase(Locale.ROOT)) || v[2].equals("ABSENT")
                        || !v[1].startsWith("mods/") && !v[1].startsWith("disabled-mods/"))
                    throw new IOException("Invalid/duplicate adoption action");
                actions.put(v[1], v[2]);
                if (v[0].equals("PRESERVE")) {
                    if (next.containsKey(v[1])) throw new IOException("Preserved payload is indexed by candidate");
                    plan.preserved.add(v[1]);
                } else {
                    if (!v[1].startsWith("mods/") || v[0].equals("MANAGE") != next.containsKey(v[1]))
                        throw new IOException("Adoption manage/retire candidate mismatch");
                    plan.managed.put(v[1], new PracticalUpdate.Pin(v[1], "SHA-256", v[2]));
                    if (v[0].equals("RETIRE")) plan.retired.add(v[1]);
                }
            } else throw new IOException("Unknown adoption action");
        }
        if (plan.managed.isEmpty() || !plan.checks.containsKey("packwiz.json"))
            throw new IOException("Incomplete server adoption baseline");
        for (var entry : actions.entrySet())
            if (!entry.getValue().equals(plan.checks.get(entry.getKey())))
                throw new IOException("Adoption action is not covered by exact baseline");
        return plan;
    }
    void verifyBaseline(Path target) throws Exception {
        for (var entry : checks.entrySet()) {
            byte[] raw = PracticalUpdate.read(PracticalUpdate.path(target, entry.getKey()));
            String current = raw == null ? "ABSENT" : PracticalUpdate.hash(raw, "SHA-256");
            if (!entry.getValue().equals(current))
                throw new IOException("Server baseline changed: " + entry.getKey()
                    + ". Refresh/review this private plan after stopping the server; no automatic adoption.");
        }
    }
    void verifyWorld(String world) throws IOException {
        if (world == null || !checks.containsKey(world + "/serverconfig/create_enchantment_industry-server.toml"))
            throw new IOException("Explicit world root does not match the server adoption plan");
    }
    void beginBackend(Path target) throws Exception {
        verifyBaseline(target);
        // The old ledger was backed up before pending was written. Starting
        // packwiz afresh avoids unknown stale ledger paths being removed.
        Files.deleteIfExists(PracticalUpdate.path(target, "packwiz.json"));
        for (String name : retired) Files.delete(PracticalUpdate.path(target, name));
    }
    void verifyPreserved(Path target) throws Exception {
        for (String name : preserved) {
            byte[] raw = PracticalUpdate.read(PracticalUpdate.path(target, name));
            if (raw == null || !PracticalUpdate.hash(raw, "SHA-256").equals(checks.get(name)))
                throw new IOException("Preserved server extra changed: " + name);
        }
    }
}
