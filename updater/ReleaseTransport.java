/* Original Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
 * Fixed-repository transport. No credentials, publication or alternate installer.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.zip.*;

/** Fixed GitHub release namespace plus explicitly permitted official downloads.
 * Read-only staging lives OUTSIDE the game root. Every executable/payload is
 * still independently pinned by ReleaseTarget before preparation/application.
 */
public final class ReleaseTransport implements ReleaseTarget.Source, CompanionController.Discovery {
    public static final String REPOSITORY = "https://github.com/Materie/monocreate-aeronautica";
    public static final String CHANNEL = REPOSITORY + "/releases/latest/download/channel.mca";
    static final long MAX_BUNDLE = 512L * 1024 * 1024, MAX_ASSET = 512L * 1024 * 1024;
    static final Set<String> OFFICIAL = Set.of("cdn.modrinth.com", "mediafilez.forgecdn.net",
            "edge.forgecdn.net", "www.curseforge.com", "maven.neoforged.net",
            "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com");
    private final Path cache;
    private final URI repository, channel;
    private final boolean fixture;
    private final String channelName;
    private final int timeout;
    private final Map<String, Path> bundles = new HashMap<>();
    private final Map<String, Path> assets = new HashMap<>();

    public ReleaseTransport(Path cache) throws IOException {
        this(cache, "stable");
    }
    public ReleaseTransport(Path cache, String channelName) throws IOException {
        this(cache, URI.create(REPOSITORY), channelURI(channelName), false, 30_000);
    }
    static URI channelURI(String name) throws IOException {
        require(Set.of("stable","testing").contains(name), "Unsupported entry channel");
        return URI.create(name.equals("stable") ? CHANNEL
                : REPOSITORY + "/releases/download/testing-channel/channel.mca");
    }
    /** Package-only local test seam. Production entry has no endpoint/config flags. */
    ReleaseTransport(Path cache, URI repository, URI channel, boolean fixture, int timeout) throws IOException {
        this.cache = cache.toRealPath(); this.repository = repository; this.channel = channel;
        this.fixture = fixture; this.timeout = timeout;
        this.channelName = channel.toString().equals(REPOSITORY + "/releases/download/testing-channel/channel.mca")
                ? "testing" : "stable";
        if (fixture && (!loopback(repository) || !loopback(channel))) throw new IOException("Loopback fixtures only");
        if (!fixture && (!repository.toString().equals(REPOSITORY)
                || !(channel.equals(channelURI("stable")) || channel.equals(channelURI("testing")))))
            throw new IOException("Untrusted release namespace");
    }
    static boolean loopback(URI uri) {
        return "http".equals(uri.getScheme()) && "127.0.0.1".equals(uri.getHost())
                && uri.getPort() > 0 && uri.getRawUserInfo() == null && uri.getRawFragment() == null;
    }
    private static void require(boolean yes, String why) throws IOException {
        if (!yes) throw new IOException(why);
    }
    void allowed(URI uri, boolean release, URI initial) throws IOException {
        require(uri.getRawUserInfo() == null && uri.getRawFragment() == null
                && uri.normalize().equals(uri), "Unsafe transport URL");
        require(uri.getPath() != null && !uri.getPath().contains("\\")
                && Arrays.stream(uri.getPath().split("/",-1)).noneMatch(s -> s.equals(".") || s.equals("..")),
                "Encoded transport traversal");
        if (fixture) {
            require(loopback(uri) && uri.getPort() == repository.getPort(), "Fixture origin escape");
            return;
        }
        require("https".equals(uri.getScheme()) && (uri.getPort() == -1 || uri.getPort() == 443),
                "HTTPS required");
        if (release) {
            require(("github.com".equals(uri.getHost())
                    && uri.getPath().startsWith("/Materie/monocreate-aeronautica/releases/")
                    && uri.getRawQuery() == null)
                    || Set.of("release-assets.githubusercontent.com", "objects.githubusercontent.com").contains(uri.getHost()),
                    "Release redirect left trusted repository/CDN");
        } else {
            require(OFFICIAL.contains(uri.getHost()), "Unapproved official origin: " + uri.getHost());
            // Official requests cannot redirect to arbitrary other approved services.
            String first = initial.getHost(), next = uri.getHost();
            boolean cf = Set.of("www.curseforge.com", "mediafilez.forgecdn.net", "edge.forgecdn.net").contains(first)
                    && Set.of("mediafilez.forgecdn.net", "edge.forgecdn.net").contains(next);
            boolean gh = first.equals("github.com")
                    && Set.of("release-assets.githubusercontent.com", "objects.githubusercontent.com").contains(next);
            require(first.equals(next) || cf || gh, "Official redirect crossed origin boundary");
        }
    }
    /** Bounded redirects, socket timeouts, total body deadline and bytes. No auth/cookies. */
    private void download(URI initial, Path destination, long limit, boolean release) throws IOException {
        URI uri = initial;
        long deadline = System.nanoTime() + Duration.ofMinutes(5).toNanos();
        for (int redirects = 0; redirects <= 4; redirects++) {
            allowed(uri, release, initial);
            HttpURLConnection c = (HttpURLConnection) uri.toURL().openConnection(Proxy.NO_PROXY);
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(timeout); c.setReadTimeout(timeout);
            c.setRequestProperty("User-Agent", "MonoCreate-Aeronautica-Companion/1");
            c.setRequestProperty("Accept-Encoding", "identity");
            try {
                int code = c.getResponseCode();
                if (Set.of(301,302,303,307,308).contains(code)) {
                    String location = c.getHeaderField("Location");
                    require(location != null && redirects < 4, "Missing/excessive redirect");
                    try { uri = uri.resolve(location); }
                    catch (IllegalArgumentException e) { throw new IOException("Invalid redirect", e); }
                    continue;
                }
                require(code == 200, "Download returned HTTP " + code);
                require(c.getContentLengthLong() <= limit, "Download exceeds byte limit");
                String encoding = c.getContentEncoding();
                require(encoding == null || encoding.equals("identity"), "Unexpected content encoding");
                try (var in = c.getInputStream(); var out = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW)) {
                    byte[] buf = new byte[65536]; long count = 0; int n;
                    while ((n = in.read(buf)) != -1) {
                        count += n;
                        require(count <= limit && System.nanoTime() < deadline, "Download size/deadline exceeded");
                        out.write(buf, 0, n);
                    }
                    require(c.getContentLengthLong() < 0 || count == c.getContentLengthLong(), "Truncated download");
                }
                return;
            } finally { c.disconnect(); }
        }
        throw new IOException("Redirect limit");
    }
    private Path fetched(URI uri, long limit, boolean release) throws IOException {
        Path p = PracticalUpdate.path(cache, "download-" + UUID.randomUUID() + ".part");
        download(uri, p, limit, release); return p;
    }
    public ReleaseTarget.Offer latest() throws IOException {
        byte[] raw = Files.readAllBytes(fetched(channel, 4096, true));
        var m = ReleaseTarget.parse(raw, "MCA-CHANNEL-1");
        require(m.keySet().equals(Set.of("pack","channel","release","envelope-sha256"))
                && m.get("pack").equals(ReleaseTarget.PACK) && m.get("channel").equals(channelName)
                && m.get("release").matches("[a-z0-9][a-z0-9._-]{0,95}")
                && m.get("envelope-sha256").matches("[a-f0-9]{64}"), "Invalid stable channel");
        return new ReleaseTarget.Offer("stable", m.get("release"), m.get("envelope-sha256"));
    }
    private static void name(String name) throws IOException {
        if (!Set.of("envelope.mca","target.mca").contains(name)) ReleaseTarget.safePath(name);
    }
    private synchronized Path bundle(String release) throws IOException {
        require(release.matches("[a-z0-9][a-z0-9._-]{0,95}"), "Invalid fixed release");
        if (bundles.containsKey(release)) return bundles.get(release);
        URI url = URI.create(repository + "/releases/download/" + release + "/release-files.zip");
        Path p = fetched(url, MAX_BUNDLE, true);
        try (var zip = new ZipFile(p.toFile())) {
            Set<String> names = new HashSet<>(); long total = 0; int count = 0;
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var e = entries.nextElement(); name(e.getName());
                require(!e.isDirectory() && ++count <= 4098 && e.getSize() >= 0 && e.getSize() <= MAX_ASSET,
                        "Bundle entry limit/type");
                String n = e.getName().toLowerCase(Locale.ROOT);
                require(names.add(n), "Duplicate/aliased bundle member");
                total += e.getSize(); require(total <= 2L * 1024 * 1024 * 1024, "Expanded bundle limit");
            }
            for (String n : names) for (int i = n.indexOf('/'); i >= 0; i = n.indexOf('/', i+1))
                require(!names.contains(n.substring(0,i)), "Bundle file/directory alias");
            require(names.containsAll(Set.of("envelope.mca","target.mca")), "Missing bundle target documents");
        }
        bundles.put(release, p); return p;
    }
    private Path member(String release, String relative, long limit) throws IOException {
        name(relative);
        try (var zip = new ZipFile(bundle(release).toFile())) {
            ZipEntry e = zip.getEntry(relative);
            require(e != null && e.getSize() <= limit, "Missing/oversize release member: " + relative);
            Path p = PracticalUpdate.path(cache, "member-" + UUID.randomUUID() + ".part");
            try (var in = zip.getInputStream(e); var out = Files.newOutputStream(p, StandardOpenOption.CREATE_NEW)) {
                byte[] b = new byte[65536]; long count = 0; int n;
                while ((n = in.read(b)) != -1) {
                    count += n; require(count <= limit, "Expanded member exceeds limit"); out.write(b,0,n);
                }
                require(count == e.getSize(), "Truncated bundle member");
            }
            return p;
        }
    }
    public byte[] read(String release, String relative) throws IOException {
        return Files.readAllBytes(member(release, relative, 262144));
    }
    public synchronized InputStream openAsset(String release, ReleaseTarget.Asset asset) throws IOException {
        require(asset.size() <= MAX_ASSET, "Asset size limit");
        String key = asset.hash() + "-" + asset.size();
        Path p = assets.get(key);
        if (p == null) {
            if (asset.locator().equals("release")) p = member(release, asset.path(), asset.size());
            else {
                String locator = asset.locator();
                if (locator.startsWith("curseforge:")) {
                    require(locator.matches("curseforge:[1-9][0-9]{0,9}:[1-9][0-9]{0,9}"), "Invalid CurseForge locator");
                    String[] ids = locator.split(":");
                    locator = "https://www.curseforge.com/api/v1/mods/" + ids[1] + "/files/" + ids[2] + "/download";
                }
                p = fetched(URI.create(locator), asset.size(), false);
            }
            try (var in = Files.newInputStream(p)) { ReleaseTarget.verifyAsset(asset, in); }
            assets.put(key, p);
        }
        // Cached bytes never bypass independent verification by the caller.
        return Files.newInputStream(p);
    }
    /** Only target-declared release bytes are staged; official dependencies are
     * verified via openAsset, never repackaged/rehosted or copied by an installer.
     */
    public synchronized Path stage(ReleaseTarget.CompleteTarget target) throws IOException {
        String directory = "target-" + target.identity().descriptorHash();
        Path stage = cache.resolve(directory);
        if (!Files.exists(stage)) Files.createDirectory(stage);
        require(Files.isDirectory(stage) && !Files.isSymbolicLink(stage), "Unsafe stage");
        for (var a : target.assets().values()) if (a.locator().equals("release")) {
            Path dest = PracticalUpdate.path(stage, a.path());
            if (!Files.exists(dest)) {
                Files.createDirectories(dest.getParent());
                try (var in = openAsset(target.identity().release(), a)) { Files.copy(in, dest); }
            }
            try (var in = Files.newInputStream(dest)) { ReleaseTarget.verifyAsset(a, in); }
        }
        return stage;
    }
}
