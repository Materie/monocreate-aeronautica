/*
 * Original Materie/AI-assisted work, 2026-12-01. MIT; see LICENSE.
 * Reuses the locally authored RequiredToml/RequiredProperties editors.
 * No copied upstream implementation. This is a stopped-process file updater,
 * not a game launcher, world migrator, security sandbox or atomic transaction.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

public final class PracticalUpdate {
    static final String STATE = ".mca-practical";
    // Deliberately not a general kubejs/ ownership grant.
    static final String JEI_SCRIPT = "kubejs/client_scripts/monocreate_jei_cleanup.js";
    static final String COCONUT_SCRIPT = "kubejs/server_scripts/monocreate_coconut_milk.js";
    static final String SEAMLESS_ORES_SCRIPT = "kubejs/server_scripts/monocreate_seamless_ores.js";
    static final String TOOL_REPAIR_SCRIPT = "kubejs/startup_scripts/monocreate_tool_repairs.js";
    static final Set<String> HAT_PAYLOADS = Set.of(
            "kubejs/startup_scripts/monocreate_red_white_hat.js",
            "kubejs/server_scripts/monocreate_hat_recipe.js",
            "kubejs/assets/kubejs/models/item/red_white_hat_model.json",
            "kubejs/assets/kubejs/textures/item/hat_texture_red.png");
    static boolean payloadName(String name) {
        return name.startsWith("mods/") || name.startsWith("resourcepacks/")
                || name.startsWith("shaderpacks/") || name.startsWith("moonlight-global-datapacks/")
                || name.equals(JEI_SCRIPT) || name.equals(COCONUT_SCRIPT) || name.equals(SEAMLESS_ORES_SCRIPT)
                || name.equals(TOOL_REPAIR_SCRIPT) || HAT_PAYLOADS.contains(name);
    }
    record Pin(String path, String algorithm, String hash) {}
    interface Backend { void run(Path backup) throws Exception; }

    static Path path(Path root, String name) throws IOException {
        if (name.isEmpty() || name.contains("\\") || name.contains(":") || name.startsWith("/")
                || Arrays.stream(name.split("/", -1)).anyMatch(p -> p.isEmpty() || p.equals(".") || p.equals("..")
                    || p.endsWith(".") || p.endsWith(" ")
                    || p.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?")))
            throw new IOException("Unsafe relative path: " + name);
        Path result = root.resolve(name);
        for (Path p = result; p != null; p = p.getParent()) {
            if (Files.exists(p, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(p) || Files.readAttributes(p, java.nio.file.attribute.BasicFileAttributes.class,
                        LinkOption.NOFOLLOW_LINKS).isOther())
                    throw new IOException("Linked/special path refused: " + p);
            }
        }
        if (Files.exists(result) && !Files.isRegularFile(result))
            throw new IOException("Expected a regular file: " + result);
        return result;
    }
    static byte[] read(Path p) throws IOException { return Files.exists(p) ? Files.readAllBytes(p) : null; }
    static String hash(byte[] raw, String algorithm) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(raw));
    }
    static Map<String, Pin> pins(Path file) throws IOException {
        Map<String, Pin> result = new TreeMap<>();
        Set<String> folded = new HashSet<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] v = line.split("\t", -1);
            if (v.length != 3 || !List.of("SHA-1", "SHA-256", "SHA-512").contains(v[1])
                    || !v[2].matches("[0-9a-f]{" + (v[1].equals("SHA-1") ? 40 : v[1].equals("SHA-256") ? 64 : 128) + "}")
                    || !folded.add(v[0].toLowerCase(Locale.ROOT)))
                throw new IOException("Invalid/duplicate payload pin in " + file);
            result.put(v[0], new Pin(v[0], v[1], v[2]));
        }
        return result;
    }
    static void verify(Path target, Map<String, Pin> rows) throws Exception {
        for (Pin pin : rows.values()) {
            byte[] raw = read(path(target, pin.path));
            if (raw == null || !hash(raw, pin.algorithm).equals(pin.hash))
                throw new IOException("Missing or incorrect installed payload: " + pin.path);
        }
    }
    static void write(Path p, byte[] raw) throws IOException {
        Files.createDirectories(p.getParent());
        Path temp = p.resolveSibling(p.getFileName() + ".mca-new");
        try (var stream = Files.newOutputStream(temp, StandardOpenOption.CREATE_NEW)) { stream.write(raw); }
        Files.move(temp, p, StandardCopyOption.REPLACE_EXISTING);
        if (!Arrays.equals(Files.readAllBytes(p), raw)) throw new IOException("Write verification failed: " + p);
    }
    static void deltas(String name, byte[] before, byte[] after) throws IOException {
        Map<String, ?> old, next;
        if (name.endsWith(".toml")) {
            old = RequiredToml.consumerValues(before == null ? new byte[0] : before);
            next = RequiredToml.consumerValues(after);
        } else {
            var encoding = name.equals("server.properties") ? RequiredProperties.Encoding.SERVER_UTF8_THEN_LATIN1
                : RequiredProperties.Encoding.UTF8;
            old = before == null ? Map.of() : RequiredProperties.values(before, encoding);
            next = RequiredProperties.values(after, encoding);
        }
        for (String key : new TreeSet<>(next.keySet()))
            if (!Objects.equals(old.get(key), next.get(key)))
                System.out.println("  " + key + ": " + (old.containsKey(key) ? old.get(key) : "<absent>") + " -> " + next.get(key));
    }
    static Map<String, byte[]> settings(Path target, boolean client, boolean freshServer, String world) throws Exception {
        Map<String, byte[]> result = new TreeMap<>();
        String current = "";
        try {
            current = "config/artifacts/items.toml";
            result.put(current, RequiredToml.artifacts(read(path(target, current))));
            current = "config/moonlight-common.toml";
            result.put(current, RequiredToml.moonlight(read(path(target, current))));
            current = "config/ae2-common.toml";
            result.put(current, RequiredToml.requiredConsumer(read(path(target, current)), RequiredToml.AE2, false));
            current = "config/create_enchantment_industry-server.toml";
            if (world != null) {
                String override = world + "/serverconfig/create_enchantment_industry-server.toml";
                path(target, override);
                if (!Files.isDirectory(target.resolve(world)))
                    throw new IOException("Supplied world root does not exist: " + world);
                if (Files.exists(path(target, override))) current = override;
            }
            result.put(current, RequiredToml.requiredConsumer(read(path(target, current)), RequiredToml.CEI_EFFECTIVE, false));
            for (var helper : RequiredProperties.Helper.values()) {
                current = helper.path;
                result.put(current, RequiredProperties.helperTransform(read(path(target, current)), helper));
            }
            current = "config/fml.toml";
            result.put(current, RequiredToml.fml(read(path(target, current)),
                client ? "fresh-integrated" : "fresh-dedicated"));
            if (!client) {
                if (!freshServer && world == null)
                    throw new IOException("Continuing server requires --world <relative-world-root>; no world is guessed");
                current = "server.properties";
                byte[] before = read(path(target, current));
                if (freshServer && before == null) {
                    result.put(current, RequiredProperties.transform(null, Map.of(
                        "generate-structures", "true", "function-permission-level", "2")));
                } else result.put(current, RequiredProperties.dedicated(before, false));
            }
        } catch (IOException e) {
            throw new IOException(current + ": " + e.getMessage() + ". Original files untouched; review this document manually.", e);
        }
        return result;
    }

    static void update(Path target, Map<String, Pin> next, Map<String, byte[]> desired,
            boolean apply, boolean repair, Backend backend) throws Exception {
        update(target, next, desired, apply, repair, backend, null);
    }
    static void update(Path target, Map<String, Pin> next, Map<String, byte[]> desired,
            boolean apply, boolean repair, Backend backend, ServerAdoption adoption) throws Exception {
        Path pending = path(target, STATE + "/PENDING.txt");
        if (Files.exists(pending)) throw new IOException("Previous update incomplete. Read " + pending + " and restore before retrying.");
        Path owned = path(target, STATE + "/owned.tsv");
        if (adoption != null && Files.exists(owned))
            throw new IOException("Already adopted; use ordinary update, not --adopt");
        if (adoption != null) adoption.verifyBaseline(target);
        Map<String, Pin> old = adoption != null ? adoption.managed : Files.exists(owned) ? pins(owned) : Map.of();
        Path ledger = path(target, "packwiz.json");
        if (adoption == null && old.isEmpty() && Files.exists(ledger))
            throw new IOException("Existing packwiz installation has no practical-updater baseline. Adoption needs an explicit file review.");
        if (adoption == null && !old.isEmpty()) {
            byte[] currentLedger = read(ledger);
            byte[] savedHash = read(path(target, STATE + "/ledger.sha256"));
            if (currentLedger == null || savedHash == null
                    || !hash(currentLedger, "SHA-256").equals(new String(savedHash, StandardCharsets.UTF_8).trim()))
                throw new IOException("packwiz ledger changed/missing; review it before updating. No guessed tracked-file removals.");
        }
        if (adoption == null && old.isEmpty()) {
            for (String root : List.of("mods", "resourcepacks", "shaderpacks", "moonlight-global-datapacks")) {
                Path dir = target.resolve(root);
                path(target, root + "/.mca-path-check");
                if (Files.isDirectory(dir)) {
                    try (var children = Files.list(dir)) {
                        if (children.findAny().isPresent())
                            throw new IOException("First setup needs empty payload folders; existing " + root
                                + " requires a reviewed adoption/retirement plan.");
                    }
                }
            }
        }
        Set<String> union = new TreeSet<>(old.keySet());
        union.addAll(next.keySet());
        for (String name : union) {
            if (!payloadName(name))
                throw new IOException("Non-payload ownership refused: " + name);
            byte[] current = read(path(target, name));
            if (!old.containsKey(name) && current != null)
                throw new IOException("New managed path is already occupied; preserve/review it: " + name);
            if (old.containsKey(name) && (current == null
                    || !hash(current, old.get(name).algorithm).equals(old.get(name).hash)))
                throw new IOException("Previously managed payload changed; preserve/review it: " + name);
        }
        Map<String, byte[]> changes = new TreeMap<>();
        for (var entry : desired.entrySet()) {
            byte[] before = read(path(target, entry.getKey()));
            if (!Arrays.equals(before, entry.getValue())) {
                changes.put(entry.getKey(), entry.getValue());
                System.out.println("Required settings: " + entry.getKey() + (before == null ? " (create)" : " (edit required keys only)"));
                deltas(entry.getKey(), before, entry.getValue());
            }
        }
        System.out.println("Payloads: " + old.size() + " -> " + next.size() + "; settings documents changed: " + changes.size());
        if (adoption != null) {
            System.out.println("Server adoption: old packwiz ledger will be backed up and reset, not trusted for removals.");
            for (String name : adoption.retired) System.out.println("  Explicit retirement after backup: " + name);
            for (String name : adoption.preserved) System.out.println("  Preserve outside updater ownership: " + name);
        }
        if (!apply) { System.out.println("Review only; nothing written. Stop the game/server before applying."); return; }
        if (!repair && !changes.isEmpty())
            throw new IOException("Settings changes need --repair after review. No files changed.");
        union.addAll(changes.keySet());
        union.addAll(List.of("packwiz.json", STATE + "/owned.tsv", STATE + "/READY.txt", STATE + "/ledger.sha256"));
        Map<String, byte[]> before = new TreeMap<>();
        for (String name : union) before.put(name, read(path(target, name)));
        String id = "backup-" + UUID.randomUUID();
        Path backup = target.resolve(STATE).resolve(id);
        Files.createDirectories(backup);
        StringBuilder inventory = new StringBuilder();
        for (var entry : before.entrySet()) {
            String name = entry.getKey();
            byte[] raw = entry.getValue();
            inventory.append(name).append('\t').append(raw == null ? "ABSENT" : hash(raw, "SHA-256")).append('\n');
            if (raw != null) {
                Path save = path(backup.resolve("files"), name);
                Files.createDirectories(save.getParent());
                Files.write(save, raw, StandardOpenOption.CREATE_NEW);
                if (!Arrays.equals(read(save), raw)) throw new IOException("Backup verification failed: " + name);
            }
        }
        Files.writeString(backup.resolve("inventory.tsv"), inventory, StandardOpenOption.CREATE_NEW);
        Files.writeString(backup.resolve("RESTORE.txt"),
            "STOP game/server. Do not retry or launch a partially updated pack.\n"
            + "Target: " + target + "\nFor each inventory.tsv row: copy files/<path> back to target/<path>.\n"
            + "ABSENT means remove ONLY that exact file, after saving any later edits elsewhere.\n"
            + "Check each saved file SHA-256 against inventory.tsv before restoring.\n"
            + "Restore packwiz.json, owned.tsv and READY.txt as well as payloads/settings.\n"
            + "Keep extras/options/catalogues/operator files unchanged. This backup contains NO WORLD DATA.\n"
            + "After every listed row is restored, remove .mca-practical/PENDING.txt; retry or use the old release.\n"
            + "If the game/server has run, file restoration cannot undo world changes. Use the separate world backup if needed.\n");
        for (var entry : before.entrySet())
            if (!Arrays.equals(read(path(target, entry.getKey())), entry.getValue()))
                throw new IOException("File changed during backup: " + entry.getKey());
        Files.writeString(pending, "Incomplete until verified. Backup: " + backup + "\nSee RESTORE.txt there.\n",
            StandardOpenOption.CREATE_NEW);
        try {
            if (adoption != null) adoption.beginBackend(target);
            backend.run(backup);
            verify(target, next); // Exit 0 alone is not successful installation.
            if (adoption != null) adoption.verifyPreserved(target);
            for (String name : old.keySet())
                if (!next.containsKey(name) && Files.exists(path(target, name)))
                    throw new IOException("Retired owned payload still present: " + name);
            for (var entry : changes.entrySet()) {
                if (!Arrays.equals(read(path(target, entry.getKey())), before.get(entry.getKey())))
                    throw new IOException("Settings changed while installer ran: " + entry.getKey());
                write(path(target, entry.getKey()), entry.getValue());
            }
            StringBuilder rows = new StringBuilder();
            for (Pin pin : next.values())
                rows.append(pin.path).append('\t').append(pin.algorithm).append('\t').append(pin.hash).append('\n');
            write(owned, rows.toString().getBytes(StandardCharsets.UTF_8));
            byte[] installedLedger = read(ledger);
            if (installedLedger == null) throw new IOException("Installer did not write packwiz.json");
            write(path(target, STATE + "/ledger.sha256"), hash(installedLedger, "SHA-256").getBytes(StandardCharsets.UTF_8));
            write(path(target, STATE + "/READY.txt"), "Files verified; gameplay not certified.\n".getBytes(StandardCharsets.UTF_8));
            Files.delete(pending);
            System.out.println("Update files verified. Backup retained at " + backup);
        } catch (Exception e) {
            throw new IOException("UPDATE FAILED: " + e.getMessage() + "\nDo not launch. Log/backup: "
                + backup + "\nManual recovery: " + backup.resolve("RESTORE.txt"), e);
        }
    }
    public static void main(String[] args) {
        try { command(args); }
        catch (Exception e) { System.err.println(e.getMessage()); System.exit(2); }
    }
    /** Shared invocation for accepted-target adapters and the retained legacy CLI.
     * Caller must pin/verify tools and graph BEFORE calling; never use this on Play.
     */
    static void runPackwiz(Path target, Path backup, Path tools, Path role, boolean client) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin",
            System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        List<String> command = List.of(java, "-jar", tools.resolve("bootstrap-0.0.3.jar").toString(),
            "--bootstrap-no-update", "--bootstrap-main-jar", tools.resolve("installer-0.5.14.jar").toString(),
            "--pack-folder", target.toString(), "--multimc-folder", backup.toString(),
            "--meta-file", "packwiz.json", "--side", client ? "client" : "server", "--timeout", "-1", "--no-gui",
            role.resolve("pack.toml").toUri().toString());
        Files.writeString(backup.resolve("command.txt"), String.join("\n", command));
        Process process = new ProcessBuilder(command).directory(target.toFile())
            .redirectErrorStream(true).redirectOutput(backup.resolve("installer.log").toFile()).start();
        int code = process.waitFor();
        if (code != 0) throw new IOException("packwiz exit " + code + "; see installer.log");
    }
    static void command(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("check")) {
            Path target = Path.of(args[1]).toAbsolutePath().normalize();
            if (Files.exists(path(target, STATE + "/PENDING.txt")) || !Files.exists(path(target, STATE + "/READY.txt")))
                throw new IOException("Pack setup/update incomplete. Run the updater; if it failed, follow its backup/RESTORE.txt.");
            return;
        }
        if (args.length < 5 || !List.of("review", "apply").contains(args[0]))
            throw new IOException("Usage: review|apply <candidate> <client-integrated|dedicated-server> <game-folder> <tools-folder>"
                + " [--stopped] [--repair] [--fresh-server | --world relative-root] [--adopt private-plan.tsv]\nOr: check <game-folder>");
        Set<String> flags = new HashSet<>();
        String world = null, adoptionPath = null;
        for (int i = 5; i < args.length; i++) {
            if (args[i].equals("--world") && i + 1 < args.length && world == null) world = args[++i];
            else if (args[i].equals("--adopt") && i + 1 < args.length && adoptionPath == null) adoptionPath = args[++i];
            else if (!List.of("--stopped", "--repair", "--fresh-server").contains(args[i]) || !flags.add(args[i]))
                throw new IOException("Unknown/duplicate option: " + args[i]);
        }
        boolean apply = args[0].equals("apply"), client = args[2].equals("client-integrated");
        if (!client && !args[2].equals("dedicated-server")) throw new IOException("Unknown role");
        if (client && (world != null || flags.contains("--fresh-server"))
                || world != null && flags.contains("--fresh-server")) throw new IOException("Conflicting role/world options");
        if (adoptionPath != null && (client || world == null || flags.contains("--fresh-server")))
            throw new IOException("--adopt is only for the continuing dedicated server with explicit --world");
        if (apply && !flags.contains("--stopped")) throw new IOException("Stop the game/server; confirm with --stopped.");
        Path bundle = Path.of(args[1]).toAbsolutePath().normalize();
        Path target = Path.of(args[3]).toAbsolutePath().normalize();
        Path tools = Path.of(args[4]).toAbsolutePath().normalize();
        if (!Files.isDirectory(target) || target.startsWith(bundle) || bundle.startsWith(target))
            throw new IOException("Use a separate existing target game folder, not the candidate/source folder.");
        Map<String, Pin> graph = pins(bundle.resolve("graph-files.tsv"));
        verify(bundle, graph);
        Path role = bundle.resolve(args[2]);
        Map<String, Pin> rows = pins(role.resolve("payloads.tsv"));
        ServerAdoption adoption = adoptionPath == null ? null : ServerAdoption.load(Path.of(adoptionPath),
            hash(Files.readAllBytes(role.resolve("payloads.tsv")), "SHA-256"), rows);
        if (adoption != null) adoption.verifyWorld(world);
        Map<String, byte[]> desired = settings(target, client, flags.contains("--fresh-server"), world);
        if (!apply) { update(target, rows, desired, false, flags.contains("--repair"), null, adoption); return; }
        verify(tools, Map.of(
            "bootstrap-0.0.3.jar", new Pin("bootstrap-0.0.3.jar", "SHA-256", "a8fbb24dc604278e97f4688e82d3d91a318b98efc08d5dbfcbcbcab6443d116c"),
            "installer-0.5.14.jar", new Pin("installer-0.5.14.jar", "SHA-256", "c9f646908d340d84773948a9a7d98bc1dae250d35e1016dc6e2b8459760b5598")));
        Path lockPath = path(target, STATE + "/update.lock");
        Files.createDirectories(lockPath.getParent());
        try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock lock = channel.tryLock()) {
            if (lock == null) throw new IOException("Another updater is running.");
            // Re-read settings under the cooperative lock.
            desired = settings(target, client, flags.contains("--fresh-server"), world);
            update(target, rows, desired, true, flags.contains("--repair"), backup -> {
                runPackwiz(target, backup, tools, role, client);
            }, adoption);
        }
    }
}
