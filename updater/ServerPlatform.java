/* Original Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
 * Dedicated Windows NeoForge adapter. No bundled upstream code/resources.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Trusted-admin stopped operation, not a service manager or automatic rollback. */
public final class ServerPlatform {
    private ServerPlatform() {}
    public static final String OPERATION = "dedicated-neoforge-v1";
    public static final String RECEIPT = ".mca/server/platform.mca";
    private static final String JOURNAL = "server-platform";
    private static String official(String version) {
        return "https://maven.neoforged.net/releases/net/neoforged/neoforge/"
                + version + "/neoforge-" + version + "-installer.jar";
    }
    /** java is the installer JVM only. Existing server JVM/arguments are never replaced.
     * freshJvmArguments is explicit operator input, not an updater memory default.
     * launchFile is a root-local .bat/.cmd; existing scripts need exactly one supported
     * @libraries/.../win_args.txt token. Custom wrappers require an explicit scope decision. */
    public record Context(Path java, Path installer, String launchFile, String freshJvmArguments) {}
    @FunctionalInterface interface Runner {
        void run(Path java, Path installer, Path work, Path log) throws Exception;
        default void deploy(Path from, Path to) throws IOException {
            Files.copy(from,to,StandardCopyOption.REPLACE_EXISTING);
        }
    }
    private static void check(boolean v, String why) throws IOException {
        if (!v) throw new IOException(why);
    }
    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static String hash(byte[] b) { return b == null ? "absent" : ReleaseTarget.sha256(b); }
    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes(s));
    }
    private static String un64(String s) throws IOException {
        try { return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException e) { throw new IOException("Invalid loader inventory name", e); }
    }
    private static byte[] read(Path root, String name) throws IOException {
        return PracticalUpdate.read(PracticalUpdate.path(root, name));
    }
    private static String fileHash(Path p) throws IOException {
        try (var in = Files.newInputStream(p)) {
            try {
                var d = java.security.MessageDigest.getInstance("SHA-256");
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) != -1) d.update(buf, 0, n);
                return HexFormat.of().formatHex(d.digest());
            } catch (java.security.NoSuchAlgorithmException e) { throw new AssertionError(e); }
        }
    }
    /** Complete library baseline prevents preview-to-apply additions/changes, too. */
    private static Map<String,String> libraries(Path root) throws IOException {
        Map<String,String> out = new TreeMap<>();
        Path lib = PracticalUpdate.path(root, "libraries/path-check").getParent();
        if (!Files.exists(lib)) return out;
        try (var walk = Files.walk(lib)) {
            for (Path p : walk.toList()) {
                var a = Files.readAttributes(p, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                check(!a.isSymbolicLink() && !a.isOther(), "Linked/special loader path refused: " + p);
                String name = root.relativize(p).toString().replace('\\','/');
                PracticalUpdate.path(root, a.isDirectory() ? name + "/path-check" : name);
                if (a.isRegularFile()) out.put(name, fileHash(p));
                else check(a.isDirectory(), "Unsupported loader entry: " + p);
            }
        }
        return out;
    }
    private static byte[] inventory(String magic, Map<String,String> files) {
        Map<String,String> m = new TreeMap<>();
        m.put("format","1");
        int n = 0;
        for (var e : new TreeMap<>(files).entrySet())
            m.put("file." + String.format(Locale.ROOT,"%06d",n++),b64(e.getKey()) + "|" + e.getValue());
        return PrismPlatform.wire(magic, m);
    }
    private static Map<String,String> parseInventory(byte[] raw, String magic) throws IOException {
        Map<String,String> out = new TreeMap<>(); Set<String> folded = new HashSet<>();
        for (var e : ReleaseTarget.parse(raw,magic).entrySet()) {
            if (e.getKey().equals("format")) {
                check(e.getValue().equals("1"), "Unsupported loader inventory format");
                continue;
            }
            check(e.getKey().startsWith("file."), "Unexpected loader inventory field");
            String[] row = e.getValue().split("\\|",-1);
            check(row.length == 2, "Invalid loader inventory row");
            String p = un64(row[0]), h = row[1];
            check((p.startsWith("libraries/") || p.equals("user_jvm_args.txt"))
                    && !p.contains("\\") && folded.add(p.toLowerCase(Locale.ROOT))
                    && (h.equals("absent") || h.matches("[0-9a-f]{64}")),
                    "Invalid/aliased loader inventory row");
            out.put(p,h);
        }
        return out;
    }
    private static void seal(Path journal, Path root, Map<String,String> before) throws IOException {
        byte[] inv = inventory("MCA-SERVER-BACKUP-1",before);
        StringBuilder readable = new StringBuilder("path\tsha256-or-absent\n");
        new TreeMap<>(before).forEach((p,h) -> readable.append(p).append('\t').append(h).append('\n'));
        PracticalUpdate.write(journal.resolve("inventory.tsv"),bytes(readable.toString()));
        PracticalUpdate.write(journal.resolve("inventory.mca"),inv);
        PracticalUpdate.write(journal.resolve("binding.mca"),PrismPlatform.wire("MCA-SERVER-BACKUP-BINDING-1",
                Map.of("root",b64(root.toString()),"inventory",hash(inv))));
    }
    private static void matches(Path root, Map<String,String> m) throws IOException {
        for (var e : m.entrySet()) {
            Path p = PracticalUpdate.path(root,e.getKey());
            check((Files.exists(p) ? fileHash(p) : "absent").equals(e.getValue()),
                    "Loader file differs: " + e.getKey());
        }
    }
    private static String args(String version) {
        return "libraries/net/neoforged/neoforge/" + version + "/win_args.txt";
    }
    private static void process(Path java, Path installer, Path work, Path log) throws Exception {
        // Only installer mode, no run.bat/game command, no shell and no EULA flag.
        Process p = new ProcessBuilder(java.toRealPath().toString(), "-jar", installer.toRealPath().toString(),
                "--installServer", work.toString()).directory(work.toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            check(p.waitFor(Duration.ofMinutes(20).toMillis(),TimeUnit.MILLISECONDS),
                    "NeoForge installer timeout; inspect " + log);
            check(p.exitValue() == 0, "NeoForge installer failed; inspect " + log);
        } finally {
            if (p.isAlive()) {
                p.descendants().forEach(ProcessHandle::destroyForcibly);
                p.destroyForcibly(); p.waitFor();
            }
        }
    }
    public static final class Plan {
        private final Path root;
        private final Context context;
        private final ReleaseTarget.CompleteTarget target;
        private final ReleaseTarget.Asset installer;
        private final Map<String,String> baseline;
        private final byte[] launch, jvm, eula, nextLaunch, nextJvm;
        private final String javaHash, digest;
        private final boolean fresh;
        private final Runner runner;
        private final String version;
        private Plan(Path input, ReleaseTarget.CompleteTarget target, Context c, Runner runner,
                boolean fixture) throws Exception {
            root = input.toRealPath(); context = c; this.target = target; this.runner = runner;
            version = target.platform().neoforge();
            check(target.identity().role().equals(ReleaseTarget.SERVER), "Dedicated platform is server-only");
            check(target.platform().minecraft().equals("1.21.1") && Set.of("21.1.265","21.1.266").contains(version)
                    && target.platform().javaMinimum() == 21 && Runtime.version().feature() >= 21,
                    "Supported dedicated target: Minecraft 1.21.1 / NeoForge 21.1.265 or 266 / Java 21; review other transitions");
            check(c != null && c.launchFile() != null && c.launchFile().matches("[A-Za-z0-9_-]+\\.(bat|cmd)"),
                    "Select one root-local Windows launch .bat/.cmd; custom/external wrappers need review");
            check(fixture || System.getProperty("os.name").startsWith("Windows"), "Dedicated adapter supports Windows only");
            installer = target.assets().get(target.metadata().get("loader"));
            check(installer != null && installer.id().equals("loader-neoforge-" + version)
                    && (fixture || installer.locator().equals(official(version))), "Installer must be target-pinned official NeoForge input");
            check(Files.isRegularFile(c.java()) && Files.isRegularFile(c.installer()), "Staged installer and local Java required");
            check(c.java().toRealPath().equals(Path.of(ProcessHandle.current().info().command()
                    .orElseThrow(() -> new IOException("Cannot identify current suitable Java"))).toRealPath()),
                    "Use the current suitable Java for installation; server launch JVM is preserved separately");
            check(!c.installer().toRealPath().startsWith(root), "Installer staging must be outside the server");
            javaHash = fileHash(c.java());
            verifyInstaller();
            baseline = Map.copyOf(libraries(root));
            launch = read(root,c.launchFile()); jvm = read(root,"user_jvm_args.txt"); eula = read(root,"eula.txt");
            fresh = launch == null;
            if (fresh) {
                check(baseline.isEmpty() && jvm == null && read(root,RECEIPT) == null
                        && !Files.exists(root.resolve("run.bat")) && !Files.exists(root.resolve("run.cmd")),
                        "Fresh loader setup requires no existing loader/launch inputs; select/review actual launch script");
                check(c.freshJvmArguments() != null && !c.freshJvmArguments().isBlank(),
                        "Specify fresh JVM/memory arguments explicitly; updater supplies no generic memory default");
                String java = c.java().toRealPath().toString();
                check(java.chars().noneMatch(x -> "\"%\r\n".indexOf(x) >= 0), "Java path cannot be safely quoted in Windows script");
                nextJvm = bytes(c.freshJvmArguments());
                nextLaunch = bytes("@echo off\r\n\"" + java + "\" @user_jvm_args.txt @" + args(version) + " %*\r\n");
            } else {
                check(jvm != null, "Existing user_jvm_args.txt required; no JVM/memory reset is supported");
                String s = new String(launch,StandardCharsets.UTF_8);
                check(Arrays.equals(bytes(s),launch), "Launch script must be UTF-8/ASCII; review unsupported encoding");
                var matcher = java.util.regex.Pattern.compile("@libraries/net/neoforged/neoforge/(21\\.1\\.[0-9]+)/win_args\\.txt(?=[\\s\"]|$)").matcher(s);
                check(matcher.find(), "Unsupported launch wrapper; expected explicit @libraries/.../win_args.txt token");
                String old = matcher.group(1); int start = matcher.start(), end = matcher.end();
                check(PrismPlatform.supportedTransition(old,version) && !matcher.find(),
                        "Supported dedicated transitions: 264->265, same-265, 265->266, same-266");
                check(baseline.containsKey(args(old)), "Selected existing loader argument file is missing; review/restore before updating");
                nextLaunch = bytes(s.substring(0,start) + "@" + args(version) + s.substring(end));
                nextJvm = jvm;
            }
            digest = hash(PrismPlatform.wire("MCA-SERVER-PLAN-1",Map.of(
                    "root",b64(root.toString()), "descriptor",target.identity().descriptorHash(),
                    "envelope",target.identity().envelopeHash(), "launch",hash(launch),
                    "launch-path",c.launchFile(), "next-launch",hash(nextLaunch), "jvm",hash(nextJvm),
                    "eula",hash(eula), "libraries",hash(inventory("MCA-LIBRARIES-1",baseline)),
                    "installer-java",javaHash)));
        }
        private void verifyInstaller() throws Exception {
            try (var in = Files.newInputStream(context.installer())) { ReleaseTarget.verifyAsset(installer,in); }
        }
        private void unchanged() throws Exception {
            verifyInstaller();
            check(fileHash(context.java()).equals(javaHash) && libraries(root).equals(baseline)
                    && Arrays.equals(launch,read(root,context.launchFile()))
                    && Arrays.equals(jvm,read(root,"user_jvm_args.txt"))
                    && Arrays.equals(eula,read(root,"eula.txt")), "Loader/JVM/launch/EULA inputs changed; preview and consent again");
        }
        public String digest() { return digest; }
        public boolean fresh() { return fresh; }
    }
    public static Plan plan(Path root, ReleaseTarget.CompleteTarget target, Context context) throws Exception {
        return new Plan(root,target,context,ServerPlatform::process,false);
    }
    static Plan fixturePlan(Path root, ReleaseTarget.CompleteTarget target, Context context, Runner runner) throws Exception {
        return new Plan(root,target,context,runner,true);
    }
    /** Compose inside PackwizAdapter. Backend consent and mandatory update backup run first. */
    public static InstallState.Adapter adapter(Plan p, ServerBackup.Gate gate) {
        return new InstallState.Adapter() {
            public Set<String> operations() { return Set.of(OPERATION); }
            public Set<String> affected() {
                return Set.of(RECEIPT,p.context.launchFile());
            }
            public Set<String> externalAffected() {
                // Display-only scope, not an installation-relative file inventory row.
                Set<String> out = new TreeSet<>(Set.of("libraries/** (pinned NeoForge installer outputs; separately inventoried)"));
                if (p.fresh) out.add("user_jvm_args.txt (fresh operator seed; separately inventoried)");
                return Set.copyOf(out);
            }
            public String binding() { return p.digest; }
            public ServerBackup.Gate serverBackup() { return gate; }
            private void target(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                check(root.toRealPath().equals(p.root) && t.identity().equals(p.target.identity()),
                        "Dedicated plan is for another server/target");
            }
            public void preflight(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                target(root,t); p.unchanged();
            }
            public void beforeMutation(Path root, Path backup, ReleaseTarget.CompleteTarget t, boolean update) throws Exception {
                preflight(root,t);
                Files.writeString(backup.resolve("RESTORE.txt"),
                        "\nDEDICATED LOADER: keep server stopped. Also verify server-platform/binding.mca and "
                        + "its inventory.mca SHA-256 (inventory.tsv is the readable path/hash/absence list), "
                        + "then restore EVERY supplemental row from server-platform/files/. "
                        + "'absent' removes ONLY that exact generated file or fresh JVM seed. Keep diagnostic installer-work/logs. "
                        + "Restore ordinary launch/receipt rows as well; never execute run scripts as recovery. "
                        + "If the loader journal is incomplete, manual review is required. "
                        + "For updates prefer matching coherent world+installation backup. No automatic restore.\n",
                        StandardOpenOption.APPEND);
            }
            public void install(Path root, Path backup, ReleaseTarget.CompleteTarget t) throws Exception {
                preflight(root,t);
                Path journal = backup.resolve(JOURNAL); Files.createDirectory(journal);
                // No installed mutation while the installer runs. A normal installer
                // failure can acknowledge unchanged state without inventing a restore.
                seal(journal,root,Map.of());
                Path work = journal.resolve("installer-work"); Files.createDirectory(work);
                p.runner.run(p.context.java(),p.context.installer(),work,journal.resolve("installer.log"));
                Map<String,String> outputs = libraries(work);
                check(outputs.containsKey(args(p.version)) && outputs.containsKey(
                        "libraries/net/neoforged/neoforge/" + p.version + "/neoforge-" + p.version + "-server.jar"),
                        "Installer omitted required NeoForge launch inputs");
                // Never deploy installer-generated run scripts, JVM defaults or EULA.
                // Stage all preimages before touching ANY installed loader file.
                p.unchanged();
                Map<String,String> before = new TreeMap<>();
                for (String name : outputs.keySet()) {
                    Path dest = PracticalUpdate.path(root,name);
                    before.put(name,Files.exists(dest) ? fileHash(dest) : "absent");
                    if (Files.exists(dest)) {
                        Path saved = PracticalUpdate.path(journal,"files/" + name);
                        Files.createDirectories(saved.getParent()); Files.copy(dest,saved);
                        check(fileHash(saved).equals(before.get(name)), "Loader backup copy verification failed");
                    }
                }
                if (p.fresh) before.put("user_jvm_args.txt","absent");
                seal(journal,root,before);
                p.unchanged();
                // The binding is complete before any installed mutation. If interrupted
                // earlier, recovery still refuses until explicit journal review.
                for (var e : outputs.entrySet()) {
                    Path dest = PracticalUpdate.path(root,e.getKey());
                    Files.createDirectories(dest.getParent());
                    check(fileHash(work.resolve(e.getKey())).equals(e.getValue()), "Staged loader output changed");
                    p.runner.deploy(work.resolve(e.getKey()),dest);
                }
                PracticalUpdate.write(PracticalUpdate.path(root,p.context.launchFile()),p.nextLaunch);
                if (p.fresh) PracticalUpdate.write(PracticalUpdate.path(root,"user_jvm_args.txt"),p.nextJvm);
                matches(root,outputs);
                Map<String,String> receipt = new TreeMap<>();
                receipt.put("root",b64(root.toString())); receipt.put("descriptor",t.identity().descriptorHash());
                receipt.put("envelope",t.identity().envelopeHash()); receipt.put("neoforge",p.version);
                receipt.putAll(ReleaseTarget.parse(inventory("MCA-LIBRARIES-1",outputs),"MCA-LIBRARIES-1"));
                PracticalUpdate.write(PracticalUpdate.path(root,RECEIPT),PrismPlatform.wire("MCA-SERVER-INSTALLED-1",receipt));
            }
            public void verify(Path root, ReleaseTarget.CompleteTarget t) throws Exception {
                target(root,t); verifyInstalled(root,t.identity());
                check(Arrays.equals(p.nextLaunch,read(root,p.context.launchFile()))
                        && Arrays.equals(p.nextJvm,read(root,"user_jvm_args.txt"))
                        && Arrays.equals(p.eula,read(root,"eula.txt")), "Launch/JVM/EULA preservation failed");
            }
        };
    }
    static void verifyInstalled(Path root, ReleaseTarget.Identity identity) throws IOException {
        byte[] raw = read(root,RECEIPT); if (raw == null) return; // Earlier backend consumers.
        var m = new TreeMap<>(ReleaseTarget.parse(raw,"MCA-SERVER-INSTALLED-1"));
        String version = m.remove("neoforge");
        check(identity.role().equals(ReleaseTarget.SERVER) && b64(root.toRealPath().toString()).equals(m.remove("root"))
                && identity.descriptorHash().equals(m.remove("descriptor"))
                && identity.envelopeHash().equals(m.remove("envelope"))
                && Set.of("21.1.265","21.1.266").contains(version == null ? "" : version),
                "Dedicated platform receipt identity mismatch");
        var files = parseInventory(PrismPlatform.wire("MCA-LIBRARIES-1",m),"MCA-LIBRARIES-1");
        check(files.containsKey(args(version)) && files.values().stream().noneMatch("absent"::equals),
                "Incomplete dedicated platform receipt");
        check(files.keySet().stream().allMatch(p -> p.startsWith("libraries/")), "Invalid installed loader output scope");
        matches(root,files);
    }
    static void verifyRecovery(Path root, Path backup, boolean committed) throws IOException {
        Path journal = PracticalUpdate.path(backup,JOURNAL + "/path-check").getParent();
        if (!Files.exists(journal)) return;
        byte[] binding = read(journal,"binding.mca");
        check(binding != null, "Incomplete dedicated installer journal; review before acknowledging recovery");
        var b = ReleaseTarget.parse(binding,"MCA-SERVER-BACKUP-BINDING-1");
        byte[] raw = read(journal,"inventory.mca");
        check(b.keySet().equals(Set.of("root","inventory")) && b64(root.toRealPath().toString()).equals(b.get("root"))
                && hash(raw).equals(b.get("inventory")), "Damaged dedicated loader recovery inventory");
        var inv = parseInventory(raw,"MCA-SERVER-BACKUP-1");
        for (var e : inv.entrySet()) if (!e.getValue().equals("absent"))
            check(fileHash(PracticalUpdate.path(journal,"files/" + e.getKey())).equals(e.getValue()),
                    "Damaged dedicated loader backup file");
        if (!committed) matches(root,inv);
    }
}
