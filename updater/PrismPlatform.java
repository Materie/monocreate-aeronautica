/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * Bounded Prism platform planner/adapter. No copied launcher code or metadata.
 * No launcher replacement, downloads, game execution or automatic relaunch.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

public final class PrismPlatform {
    private PrismPlatform() {}
    public static final String RECEIPT = ".mca/prism/platform.mca";
    public static final String OPERATION = "prism-neoforge-v1";
    public static final String PRISM_SHA256 = "690863cb69fb99100471e54bfb926012a7e94cb7cde74c8db76a17a1cfe5007d";
    public enum Phase { PRE_LOAD, PRE_LAUNCH, MANUAL }
    /** Trusted entry supplies measured executable, actual hook phase and expected
     * instance-local command. Target metadata cannot select any of these. */
    public record Context(Path executable, String version, Phase phase, String preLoadCommand, String preLaunchCommand) {}
    private static void require(boolean yes, String why) throws IOException {
        if (!yes) throw new IOException(why);
    }
    private static byte[] utf8(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static String text(byte[] b) throws IOException {
        require(b != null && b.length <= 131072, "Missing/oversize Prism metadata");
        try { return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(b)).toString(); }
        catch (CharacterCodingException e) { throw new IOException("Invalid Prism UTF-8", e); }
    }
    private static byte[] read(Path root, String name) throws IOException {
        Path p = PracticalUpdate.path(root, name);
        require(!Files.exists(p) || Files.size(p) <= 131072, "Oversize Prism state: " + name);
        return PracticalUpdate.read(p);
    }
    private static String hash(byte[] b) { return b == null ? "absent" : ReleaseTarget.sha256(b); }
    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(utf8(s));
    }
    static byte[] wire(String magic, Map<String,String> fields) {
        StringBuilder s = new StringBuilder(magic + "\n");
        new TreeMap<>(fields).forEach((k,v) -> s.append(k).append('=').append(v).append('\n'));
        return utf8(s.toString());
    }
    private static Path instance(Path root) throws IOException {
        root = root.toRealPath();
        require(Set.of(".minecraft", "minecraft").contains(root.getFileName().toString()),
                "Prism requires the instance-local minecraft/.minecraft folder");
        Path parent = root.getParent().toRealPath();
        PracticalUpdate.path(parent, "mmc-pack.json"); PracticalUpdate.path(parent, "instance.cfg");
        require(!Files.exists(parent.resolve(root.getFileName().toString().equals("minecraft") ? ".minecraft" : "minecraft")),
                "Ambiguous Prism game directory");
        return parent;
    }
    /** QSettings 1.3 INI scalar encoding. Do not emit old-format unversioned INI. */
    public static String iniCommand(String command) throws IOException {
        require(!command.isBlank() && command.length() <= 8192
                && command.chars().noneMatch(c -> c < 32), "Invalid Prism hook command");
        return "\"" + command.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
    private static String commandValue(String value) throws IOException {
        require(value != null, "Missing Prism hook");
        // Qt may omit the enclosing INI quotes when it saves a scalar without
        // commas/equals/semicolons. The embedded command quotes remain escaped.
        if (value.startsWith("\"") && value.endsWith("\"")) value = value.substring(1,value.length()-1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                require(++i < value.length() && "\\\"".indexOf(value.charAt(i)) >= 0,
                        "Unsupported Prism hook INI escape");
                c = value.charAt(i);
            }
            require(c >= 32, "Control in Prism command"); out.append(c);
        }
        return out.toString();
    }
    static Map<String,String> general(byte[] raw) throws IOException {
        Map<String,String> out = new TreeMap<>(); String section = "";
        for (String line : text(raw).split("\\R")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#") || t.startsWith(";")) continue;
            if (t.startsWith("[") && t.endsWith("]")) { section = t; continue; }
            if (!section.equals("[General]")) continue;
            int eq = line.indexOf('=');
            require(eq > 0, "Unsupported Prism INI line");
            String key = line.substring(0, eq).trim(), value = line.substring(eq + 1).trim();
            require(out.put(key, value) == null, "Duplicate Prism setting: " + key);
        }
        require("1.3".equals(out.get("ConfigVersion")), "Prism instance requires reviewed ConfigVersion=1.3");
        require("OneSix".equals(out.get("InstanceType")), "Unsupported Prism instance type");
        require(out.get("UseLatestMinecraftVersion") == null || "false".equals(out.get("UseLatestMinecraftVersion")),
                "Disable automatic Minecraft version changes before updating");
        return out;
    }
    private static void context(Path root, Context c) throws Exception {
        require(c != null && c.phase == Phase.PRE_LOAD, "Platform update requires Prism Pre-Load, not Pre-Launch/manual continuation");
        verifyLaunchContext(root,c);
    }
    /** Entry/quiet guard validation without platform mutation or network access. */
    public static void verifyLaunchContext(Path root, Context c) throws Exception {
        require(c != null && Set.of(Phase.PRE_LOAD,Phase.PRE_LAUNCH).contains(c.phase), "Use the installed Prism hooks");
        require("12.0.0".equals(c.version), "Unsupported Prism version; platform support needs a reviewed probe");
        require(System.getProperty("os.name").startsWith("Windows"), "Only the measured Windows Prism build is supported");
        require(Files.isRegularFile(c.executable) && Files.size(c.executable) < 100_000_000
                && hash(Files.readAllBytes(c.executable)).equals(PRISM_SHA256),
                "Unsupported Prism executable; do not mutate platform state");
        Map<String,String> settings = general(read(instance(root), "instance.cfg"));
        require("true".equals(settings.get("OverrideCommands"))
                && c.preLoadCommand.equals(commandValue(settings.get("PreLoadCommand")))
                && c.preLaunchCommand != null && !c.preLaunchCommand.isBlank()
                && c.preLaunchCommand.equals(commandValue(settings.get("PreLaunchCommand"))),
                "Expected instance-local Pre-Load and post-metadata guard hooks are not installed; use reviewed setup/maintenance");
    }
    private static void patches(Path parent) throws IOException {
        PracticalUpdate.path(parent, "patches/path-check");
        if (Files.isDirectory(parent.resolve("patches"))) try (var entries = Files.list(parent.resolve("patches"))) {
            require(entries.findAny().isEmpty(), "Custom Prism patches require an explicit platform scope decision");
        }
    }

    // Original small strict JSON reader: source offsets permit changing only the
    // loader version string, preserving every unrelated byte, order and whitespace.
    static final class Node {
        final int start, end; final Object value;
        Node(int start, int end, Object value) { this.start = start; this.end = end; this.value = value; }
        @SuppressWarnings("unchecked") Map<String,Node> object() throws IOException {
            require(value instanceof Map, "Expected Prism JSON object"); return (Map<String,Node>)value;
        }
        @SuppressWarnings("unchecked") List<Node> array() throws IOException {
            require(value instanceof List, "Expected Prism JSON array"); return (List<Node>)value;
        }
        String string() throws IOException { require(value instanceof String, "Expected Prism JSON string"); return (String)value; }
    }
    static final class Json {
        final String s; int p, nodes;
        Json(String s) { this.s = s; }
        void ws() { while (p < s.length() && " \r\n\t".indexOf(s.charAt(p)) >= 0) p++; }
        char take() throws IOException { require(p < s.length(), "Truncated Prism JSON"); return s.charAt(p++); }
        String string() throws IOException {
            require(take() == '"', "Expected Prism JSON string"); StringBuilder b = new StringBuilder();
            while (true) {
                char c = take(); if (c == '"') return b.toString();
                require(c >= 32, "Control in Prism JSON");
                if (c != '\\') { b.append(c); continue; }
                char e = take();
                switch (e) {
                    case '"', '\\', '/' -> b.append(e);
                    case 'b' -> b.append('\b'); case 'f' -> b.append('\f');
                    case 'n' -> b.append('\n'); case 'r' -> b.append('\r'); case 't' -> b.append('\t');
                    case 'u' -> {
                        require(p + 4 <= s.length() && s.substring(p,p+4).matches("[0-9a-fA-F]{4}"), "Invalid JSON escape");
                        b.append((char)Integer.parseInt(s.substring(p,p+4),16)); p += 4;
                    }
                    default -> throw new IOException("Invalid Prism JSON escape");
                }
            }
        }
        Node value(int depth) throws IOException {
            require(depth < 16 && ++nodes < 5000, "Prism JSON complexity limit"); ws(); int start = p;
            require(p < s.length(), "Truncated Prism JSON"); char c = s.charAt(p);
            Object v;
            if (c == '{') {
                p++; ws(); Map<String,Node> m = new LinkedHashMap<>();
                if (p < s.length() && s.charAt(p) == '}') p++;
                else while (true) {
                    ws(); String k = string(); ws(); require(take() == ':', "Expected JSON colon");
                    require(!m.containsKey(k), "Duplicate JSON key: " + k); m.put(k, value(depth+1));
                    ws(); char sep = take(); if (sep == '}') break; require(sep == ',', "Expected JSON comma");
                }
                v = m;
            } else if (c == '[') {
                p++; ws(); List<Node> list = new ArrayList<>();
                if (p < s.length() && s.charAt(p) == ']') p++;
                else while (true) {
                    list.add(value(depth+1)); ws(); char sep = take();
                    if (sep == ']') break; require(sep == ',', "Expected JSON comma");
                }
                v = list;
            } else if (c == '"') v = string();
            else {
                int begin = p;
                while (p < s.length() && " \r\n\t,]}".indexOf(s.charAt(p)) < 0) p++;
                String atom = s.substring(begin,p);
                require(atom.matches("true|false|null|-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?"), "Invalid JSON atom");
                // Distinguish atom and string values.
                v = new Atom(atom);
            }
            return new Node(start,p,v);
        }
        Node parse() throws IOException { Node n = value(0); ws(); require(p == s.length(), "Trailing Prism JSON"); return n; }
    }
    record Atom(String text) {}
    record Metadata(String minecraft, String neoforge, Node loaderVersion) {}
    static Metadata metadata(byte[] raw) throws IOException {
        var object = new Json(text(raw)).parse().object();
        require(object.keySet().equals(Set.of("formatVersion","components"))
                && new Atom("1").equals(object.get("formatVersion").value), "Unsupported Prism component format");
        String mc = null, neo = null; Node version = null; Set<String> seen = new HashSet<>();
        for (Node n : object.get("components").array()) {
            var comp = n.object();
            require(comp.containsKey("uid") && comp.containsKey("version"), "Missing Prism component identity");
            String uid = comp.get("uid").string();
            require(seen.add(uid), "Duplicate Prism component");
            require(Set.of("net.minecraft","net.neoforged","org.lwjgl3","org.lwjgl").contains(uid),
                    "Unsupported/custom Prism component: " + uid);
            require(!comp.containsKey("disabled") || new Atom("false").equals(comp.get("disabled").value),
                    "Disabled platform component");
            if (Set.of("net.minecraft","net.neoforged").contains(uid))
                require(!comp.containsKey("dependencyOnly") || new Atom("false").equals(comp.get("dependencyOnly").value),
                        "Explicit Minecraft/NeoForge pins required, not dependency-only components");
            if (uid.equals("net.minecraft")) mc = comp.get("version").string();
            if (uid.equals("net.neoforged")) { version = comp.get("version"); neo = version.string(); }
        }
        require(mc != null && neo != null, "Missing Minecraft/NeoForge component");
        return new Metadata(mc,neo,version);
    }
    static void versions(String mc, String neo) throws IOException {
        require(mc.equals("1.21.1") && Set.of("21.1.264","21.1.265","21.1.266").contains(neo),
                "Unsupported platform transition; only Minecraft 1.21.1 / NeoForge 21.1.264–266 are bounded here");
    }
    // Original local extension, 2026-12-06, MIT. Explicit pairs, not a version range.
    static boolean supportedTransition(String old, String next) {
        return (next.equals("21.1.265") && Set.of("21.1.264","21.1.265").contains(old))
                || (next.equals("21.1.266") && Set.of("21.1.265","21.1.266").contains(old));
    }
    public static final class Plan {
        private final Path root, parent;
        private final Context context;
        private final ReleaseTarget.Identity identity;
        private final String minecraft, neoforge, digest;
        private final byte[] before, after, cfg;
        private Plan(Path root, Context context, ReleaseTarget.Identity identity,
                String minecraft, String neoforge) throws Exception {
            this.root = root.toRealPath(); this.parent = instance(this.root); this.context = context;
            this.identity = identity; this.minecraft = minecraft; this.neoforge = neoforge;
            require(identity.role().equals(ReleaseTarget.CLIENT), "Prism platform is client-only");
            versions(minecraft,neoforge); context(root,context); patches(parent);
            before = read(parent,"mmc-pack.json"); cfg = read(parent,"instance.cfg");
            Metadata old = metadata(before); versions(old.minecraft,old.neoforge);
            require(supportedTransition(old.neoforge,neoforge),
                    "Supported transitions: 264->265, same-265, 265->266, same-266; reverse/skip transitions require review");
            require(old.minecraft.equals(minecraft), "Major Minecraft upgrades require an explicit scope decision");
            String s = text(before);
            after = old.neoforge.equals(neoforge) ? before.clone() : utf8(s.substring(0,old.loaderVersion.start)
                    + "\"" + neoforge + "\"" + s.substring(old.loaderVersion.end));
            digest = hash(wire("MCA-PRISM-PLAN-1",Map.of("root",b64(this.root.toString()),
                    "before",hash(before),"after",hash(after),"cfg",hash(cfg),
                    "envelope",identity.envelopeHash(),"descriptor",identity.descriptorHash(),
                    "prism",PRISM_SHA256,"phase","pre-load")));
        }
        public String digest() { return digest; }
        public boolean changesLoader() { return !Arrays.equals(before,after); }
        public String minecraft() { return minecraft; }
        public String neoforge() { return neoforge; }
        public Set<String> externalAffected() { return Set.of("../mmc-pack.json"); }
        private void unchanged() throws Exception {
            context(root,context); patches(parent);
            require(Arrays.equals(before,read(parent,"mmc-pack.json")) && Arrays.equals(cfg,read(parent,"instance.cfg")),
                    "Prism metadata/settings changed after preview; preview and consent again");
        }
        private byte[] receipt() {
            return wire("MCA-PRISM-INSTALLED-1",Map.of("root",b64(root.toString()),
                    "descriptor",identity.descriptorHash(),"envelope",identity.envelopeHash(),
                    "minecraft",minecraft,"neoforge",neoforge,"plan",digest));
        }
    }
    public static Plan plan(Path root, ReleaseTarget.CompleteTarget target, Context context) throws Exception {
        return new Plan(root,context,target.identity(),target.platform().minecraft(),target.platform().neoforge());
    }
    /** Package-private fixture seam uses identical planning with independently
     * authored synthetic target identities; never changes the supported executable gate. */
    static Plan plan(Path root, ReleaseTarget.Identity target, String mc, String neo, Context c) throws Exception {
        return new Plan(root,c,target,mc,neo);
    }
    /** Compose as PackwizAdapter's environment (plus tool-maintenance operation if
     * required). InstallState owns consent, pending marker, lock and final receipt. */
    public static InstallState.Adapter adapter(Plan p) {
        return new InstallState.Adapter() {
            public Set<String> operations() { return Set.of(OPERATION); }
            public Set<String> affected() { return Set.of(RECEIPT); }
            public String binding() { return p.digest; }
            public Set<String> externalAffected() { return p.externalAffected(); }
            private void target(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                require(root.toRealPath().equals(p.root) && t.identity().equals(p.identity),
                        "Prism plan is for another instance/accepted target");
            }
            public void preflight(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                target(root,t); p.unchanged();
            }
            public void beforeMutation(Path root, Path backup, ReleaseTarget.CompleteTarget t, boolean update) throws Exception {
                preflight(root,t);
                Path dir = backup.resolve("prism-platform"); Files.createDirectory(dir);
                Files.write(dir.resolve("mmc-pack.json"),p.before,StandardOpenOption.CREATE_NEW);
                Files.write(dir.resolve("instance.cfg.reference"),p.cfg,StandardOpenOption.CREATE_NEW);
                Files.write(dir.resolve("binding.mca"),wire("MCA-PRISM-BACKUP-1",Map.of(
                        "root",b64(p.root.toString()),"before",hash(p.before),"after",hash(p.after),
                        "cfg",hash(p.cfg),"minecraft",p.minecraft,"neoforge",p.neoforge)),
                        StandardOpenOption.CREATE_NEW);
                Files.writeString(backup.resolve("RESTORE.txt"),
                        "\nPRISM PLATFORM: with game/companion stopped and Prism closed, restore this backup's "
                        + "prism-platform/mmc-pack.json to the SAME instance's mmc-pack.json as well as all "
                        + "ordinary inventory rows. Verify exact preimage hash from prism-platform/binding.mca. "
                        + "instance.cfg.reference is reference ONLY; do not overwrite personal Java/memory/hook settings. "
                        + "No launcher/global/account files or worlds are part of this restore.\n",
                        StandardOpenOption.APPEND);
            }
            public void install(Path root, Path backup, ReleaseTarget.CompleteTarget t) throws Exception {
                preflight(root,t);
                // Write owned receipt FIRST. An interruption cannot appear unchanged
                // merely because external metadata lies outside the game directory.
                PracticalUpdate.write(PracticalUpdate.path(root,RECEIPT),p.receipt());
                if (p.changesLoader()) PracticalUpdate.write(PracticalUpdate.path(p.parent,"mmc-pack.json"),p.after);
            }
            public void verify(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                target(root,t);
                require(Arrays.equals(p.after,read(p.parent,"mmc-pack.json")), "Prism metadata write verification failed");
                verifyInstalled(root,p.identity);
            }
        };
    }
    /** Read-only launch eligibility; cache additions/reformatting by Prism are
     * allowed, but missing/wrong/disabled/customized platform state is not. */
    static void verifyInstalled(Path root, ReleaseTarget.Identity installed) throws Exception {
        verifyInstalled(root, installed, null);
    }
    // Original client relocation fix, Materie/AI-assisted, 2026-12-07, MIT.
    // Compare historical roots between receipts, not against the current folder.
    // All live metadata is still read strictly from the current instance.
    static void verifyInstalled(Path root, ReleaseTarget.Identity installed, String recordedRoot) throws Exception {
        byte[] raw = read(root,RECEIPT); if (raw == null) return; // Earlier non-Prism backend state.
        var m = ReleaseTarget.parse(raw,"MCA-PRISM-INSTALLED-1");
        require(m.keySet().equals(Set.of("root","descriptor","envelope","minecraft","neoforge","plan"))
                && installed.role().equals(ReleaseTarget.CLIENT)
                && (recordedRoot == null || m.get("root").equals(b64(recordedRoot)))
                && m.get("descriptor").equals(installed.descriptorHash())
                && m.get("envelope").equals(installed.envelopeHash())
                && m.get("plan").matches("[0-9a-f]{64}"), "Invalid installed Prism target receipt");
        String historicalRoot = new String(Base64.getUrlDecoder().decode(m.get("root")), StandardCharsets.UTF_8);
        require(b64(historicalRoot).equals(m.get("root")) && Path.of(historicalRoot).isAbsolute(),
                "Invalid recorded Prism root");
        Path parent = instance(root); patches(parent);
        Metadata md = metadata(read(parent,"mmc-pack.json"));
        require(md.minecraft.equals(m.get("minecraft")) && md.neoforge.equals(m.get("neoforge")),
                "Installed Prism platform differs from accepted target; do not launch");
    }
    /** Task-11 Pre-Launch gate must call this AFTER Prism metadata resolution,
     * and fail nonzero on any error. Pre-Load update success alone cannot permit
     * game launch: Prism may have had a scheduled save of old component state. */
    public static void verifyContinuation(Path root, ReleaseTarget.Identity installed) throws Exception {
        require(read(root,RECEIPT) != null, "Missing accepted Prism platform receipt; do not launch");
        verifyInstalled(root,installed);
    }
    /** Additional pending-recovery gate for external preimages. Never restore here.
     * Even deleting/restoring the in-game receipt cannot hide changed launcher state. */
    static void verifyRecovery(Path root, Path backup, boolean committed) throws Exception {
        Path marker = PracticalUpdate.path(backup,"prism-platform/binding.mca");
        if (!Files.exists(marker)) {
            require(!Files.exists(backup.resolve("prism-platform")), "Incomplete Prism external backup; review before retry");
            return;
        }
        var m = ReleaseTarget.parse(read(backup,"prism-platform/binding.mca"),"MCA-PRISM-BACKUP-1");
        require(m.keySet().equals(Set.of("root","before","after","cfg","minecraft","neoforge"))
                && m.get("root").equals(b64(root.toRealPath().toString())), "Invalid external Prism backup identity");
        byte[] old = read(backup,"prism-platform/mmc-pack.json");
        require(hash(old).equals(m.get("before"))
                && hash(read(backup,"prism-platform/instance.cfg.reference")).equals(m.get("cfg")),
                "Prism backup missing/changed; manual review required");
        if (committed) {
            Metadata md = metadata(read(instance(root),"mmc-pack.json"));
            require(md.minecraft.equals(m.get("minecraft")) && md.neoforge.equals(m.get("neoforge")),
                    "Committed Prism platform not present");
        } else require(hash(read(instance(root),"mmc-pack.json")).equals(m.get("before")),
                "Restore external Prism mmc-pack.json from this backup before acknowledging recovery");
    }
}
