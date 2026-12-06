/* Original Materie/AI-assisted work, 2026-12-06; MIT, see LICENSE.
 * Stable pre-companion loader: pinned tool/source generations and atomic activation.
 * No policy/receipt/world mutation. Uses existing fixed GitHub transport, not URLs
 * selected by a downloaded executable or user-supplied endpoint.
 */
package dev.materie.monocreate.setup;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class EntryBootstrap {
    static final String ACTIVE = ".mca/entry/bootstrap-active.mca";
    static final String VERSIONS = ".mca/entry/versions/";
    record Pair(Path jar, Path source, String jarHash, String sourceHash) {}
    static void require(boolean ok, String why) throws IOException {
        if (!ok) throw new IOException(why);
    }
    static Path file(Path root, String name) throws IOException {
        return PracticalUpdate.path(root, name);
    }
    static byte[] bounded(Path p, long max) throws IOException {
        require(Files.isRegularFile(p) && Files.size(p) <= max, "Missing/oversize bootstrap file");
        return Files.readAllBytes(p);
    }
    static Map<String,String> record(Path p) throws IOException {
        return ReleaseTarget.parse(bounded(p, 4096), "MCA-ENTRY-BOOTSTRAP-1");
    }
    static void hash(String h) throws IOException {
        require(h != null && h.matches("[0-9a-f]{64}"), "Invalid bootstrap hash");
    }
    static Pair pair(Path root, Map<String,String> m, boolean base) throws IOException {
        require(m.keySet().equals(Set.of("jar", "source")), "Unknown bootstrap record fields");
        hash(m.get("jar")); hash(m.get("source"));
        String dir = base ? ".mca/entry/" : VERSIONS + m.get("jar") + "/" + m.get("source") + "/";
        Path jar = file(root, dir + "companion.jar"), source = file(root, dir + "updater-source.zip");
        require(ReleaseTarget.sha256(bounded(jar, 16 * 1024 * 1024)).equals(m.get("jar"))
                && ReleaseTarget.sha256(bounded(source, 16 * 1024 * 1024)).equals(m.get("source")),
                "Bootstrap tool/source changed; preserve files and restore the matching pair");
        return new Pair(jar, source, m.get("jar"), m.get("source"));
    }
    static Pair current(Path root) throws IOException {
        Path active = file(root, ACTIVE);
        var base = record(file(root, ".mca/entry/bootstrap-base.mca"));
        if (!Files.exists(active)) return pair(root, base, true);
        var selected = record(active);
        return pair(root, selected, selected.equals(base));
    }
    static byte[] wire(String j, String s) {
        return ("MCA-ENTRY-BOOTSTRAP-1\njar=" + j + "\nsource=" + s + "\n")
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    }
    static void compatibleJar(byte[] raw) throws IOException {
        try (var z = new ZipInputStream(new ByteArrayInputStream(raw))) {
            Set<String> names = new HashSet<>();
            boolean protocol = false, entry = false;
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                require(names.add(e.getName()), "Duplicate updater JAR entry");
                if (e.getName().equals("entry-bootstrap-protocol.mca"))
                    protocol = Arrays.equals(z.readNBytes(128),
                            "MCA-BOOTSTRAP-1\nprotocol=1\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                if (e.getName().equals("dev/materie/monocreate/setup/EntryBootstrap.class")) entry = true;
            }
            require(protocol && entry, "Channel updater lacks bootstrap protocol 1; no tool change");
        }
    }
    static Pair activate(Path root, Pair old, byte[] jar, byte[] source,
                         String jh, String sh) throws Exception {
        hash(jh); hash(sh);
        require(jar.length <= 16 * 1024 * 1024 && source.length <= 16 * 1024 * 1024
                && ReleaseTarget.sha256(jar).equals(jh) && ReleaseTarget.sha256(source).equals(sh),
                "Downloaded companion/source hash or size mismatch; no activation");
        compatibleJar(jar);
        if (old.jarHash.equals(jh) && old.sourceHash.equals(sh)) return old;
        String dir = VERSIONS + jh + "/" + sh + "/";
        Path generation = file(root, dir + "companion.jar").getParent();
        // Immutable generations: an interrupted existing generation is never trusted.
        if (!Files.exists(generation)) {
            Files.createDirectories(generation);
            Files.write(file(root, dir + "companion.jar"), jar, StandardOpenOption.CREATE_NEW);
            Files.write(file(root, dir + "updater-source.zip"), source, StandardOpenOption.CREATE_NEW);
        }
        var next = pair(root, Map.of("jar", jh, "source", sh), false);
        Path history = file(root, ".mca/entry/bootstrap-history/" + UUID.randomUUID() + ".mca");
        Files.createDirectories(history.getParent());
        // Retain previous identity and both immutable generations. Base stays bundled.
        Files.write(history, wire(old.jarHash, old.sourceHash), StandardOpenOption.CREATE_NEW);
        Path active = file(root, ACTIVE), temp = file(root, ACTIVE + "." + UUID.randomUUID() + ".tmp");
        Files.write(temp, wire(jh, sh), StandardOpenOption.CREATE_NEW);
        Files.move(temp, active, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        return next;
    }
    static boolean checking(Path root) throws IOException {
        Path p = file(root, CompanionController.PREFERENCES);
        if (!Files.exists(p)) return true;
        var m = ReleaseTarget.parse(bounded(p, 4096), "MCA-COMPANION-1");
        require(m.keySet().equals(Set.of("checking")) && Set.of("true", "false").contains(m.get("checking")),
                "Invalid checking preference; no automatic entry refresh");
        return m.get("checking").equals("true");
    }
    static String[] asset(Map<String,String> target, String id) throws IOException {
        String raw = target.get("asset." + id);
        require(raw != null, "Missing bootstrap asset");
        String[] a = raw.split("\\|", -1);
        require(a.length == 7 && a[5].equals("release"), "Bootstrap tools must be release-local");
        ReleaseTarget.safePath(a[0]); hash(a[1]);
        require(a[4].matches("[0-9]{1,8}") && Long.parseLong(a[4]) <= 16 * 1024 * 1024,
                "Bootstrap tool size limit");
        return a;
    }
    static Pair refresh(Path root, Pair old, ReleaseTransport transport) throws Exception {
        ReleaseTarget.Offer offer;
        try { offer = transport.latest(); }
        catch (IOException unavailable) {
            System.err.println("Companion discovery unavailable; keeping verified previous entry. "
                    + "Normal companion still controls offline Play/install: " + unavailable.getMessage());
            return old;
        }
        byte[] raw = transport.read(offer.release(), "envelope.mca");
        require(ReleaseTarget.sha256(raw).equals(offer.envelopeHash()), "Bootstrap envelope pin mismatch");
        var env = ReleaseTarget.parse(raw, "MCA-ENVELOPE-1");
        require(offer.release().equals(env.get("release")), "Bootstrap envelope release mismatch");
        byte[] descriptor = transport.read(offer.release(), "target.mca");
        require(ReleaseTarget.sha256(descriptor).equals(env.get("descriptor-sha256")),
                "Bootstrap descriptor pin mismatch");
        var target = ReleaseTarget.parse(descriptor, "MCA-TARGET-1");
        require(offer.release().equals(target.get("release")), "Bootstrap descriptor release mismatch");
        String[] jar = asset(target, target.get("updater"));
        var sources = new ArrayList<String[]>();
        for (String id : target.getOrDefault("sources", "").split(",")) {
            String[] a = asset(target, id);
            if (a[0].equals("sources/updater-source.zip")) sources.add(a);
        }
        require(sources.size() == 1, "Expected exactly one matching updater source");
        String[] source = sources.getFirst();
        byte[] jb = toolBytes(transport, offer.release(), jar);
        byte[] sb = toolBytes(transport, offer.release(), source);
        require(jb.length == Long.parseLong(jar[4]) && sb.length == Long.parseLong(source[4]),
                "Bootstrap asset size mismatch");
        return activate(root, old, jb, sb, jar[1], source[1]);
    }
    static byte[] toolBytes(ReleaseTransport transport, String release, String[] a) throws Exception {
        var asset = new ReleaseTarget.Asset("bootstrap-tool", a[0], a[1], a[2], a[3],
                Long.parseLong(a[4]), a[5], Set.of());
        try (var in = transport.openAsset(release, asset)) {
            return in.readNBytes(16 * 1024 * 1024 + 1);
        }
    }
    static int run(String[] args) throws Exception {
        require(args.length == 1 && Set.of("pre-load", "pre-launch").contains(args[0]), "Invalid bootstrap phase");
        Path root = PrismOnboarding.root(System.getenv());
        Path lockPath = file(root, ".mca/entry/bootstrap.lock");
        try (var channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.tryLock()) {
            require(lock != null, "Another companion/bootstrap is still running");
            Pair selected = current(root);
            if (args[0].equals("pre-load") && checking(root)) {
                Path cache = root.getParent().resolve(".mca-cache");
                PracticalUpdate.path(root.getParent(), ".mca-cache/bootstrap");
                Files.createDirectories(cache);
                var transport = new ReleaseTransport(Files.createTempDirectory(cache, "bootstrap-"),
                        PrismOnboarding.channel(root));
                selected = refresh(root, selected, transport);
            }
            String java = Path.of(System.getenv("INST_JAVA")).toRealPath().toString();
            var child = new ProcessBuilder(java, "-cp", selected.jar.toString(),
                    "dev.materie.monocreate.setup.PrismOnboarding", args[0]).inheritIO();
            child.environment().put("MCA_ENTRY_BOOTSTRAP", "1");
            return child.start().waitFor();
        }
    }
    public static void main(String[] args) {
        int code;
        try { code = run(args); }
        catch (Throwable e) {
            System.err.println("MonoCreate bootstrap stopped: " + e.getMessage()
                    + ". Previous files retained; no policy/receipt/world repair attempted.");
            code = 1;
        }
        System.exit(code);
    }
}
