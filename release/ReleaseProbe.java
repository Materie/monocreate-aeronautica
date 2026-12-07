/*
 * Original Materie/AI-assisted production-preview probe, 2026-12-07; scoped MIT.
 * Only new synthetic directories below the supplied external workspace are written.
 * All actual dependency inputs are read by their supplied hash-pinned source map.
 * No installer/game/server execution or existing-world access.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class ReleaseProbe {
    static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        Path candidate = Path.of(args[0]).toRealPath();
        Map<String, Path> paths = new HashMap<>();
        for (String line : Files.readAllLines(Path.of(args[1]))) {
            String[] row = line.split("\t", -1);
            require(row.length == 2 && paths.putIfAbsent(row[0], Path.of(row[1])) == null, "Invalid source map");
        }
        var envelope = ReleaseTarget.inspect(Files.readAllBytes(candidate.resolve("envelope.mca")));
        String release = envelope.value("release");
        String expected = args.length > 4 ? args[4] : "v1.2.4";
        String predecessor = args.length > 5 ? args[5] : "v1.2.3";
        require(release.equals(expected), "Wrong release");
        ReleaseTarget.Source source = new ReleaseTarget.Source() {
            public byte[] read(String fixed, String name) throws IOException {
                require(fixed.equals(release), "Moving source");
                return Files.readAllBytes(candidate.resolve(name));
            }
            public InputStream openAsset(String fixed, ReleaseTarget.Asset asset) throws IOException {
                require(fixed.equals(release), "Moving asset");
                Path path = asset.locator().equals("release") ? candidate.resolve(asset.path()) : paths.get(asset.path());
                if (path == null) throw new IOException("Missing exact source: " + asset.path());
                return Files.newInputStream(path);
            }
        };
        var offer = new ReleaseTarget.Offer("stable", release, envelope.hash());
        var client = ReleaseTarget.resolve(offer, ReleaseTarget.CLIENT, PrismOnboarding.capabilities(), source);
        var server = ReleaseTarget.resolve(offer, ReleaseTarget.SERVER, ServerEntry.capabilities(), source);
        for (var target : List.of(client, server))
            target.supportsStart(predecessor, envelope.value("start." + predecessor));
        Path base = Files.createDirectory(Path.of(args[2]));
        Path instance = Files.createDirectory(base.resolve("synthetic-instance"));
        Path game = Files.createDirectory(instance.resolve(".minecraft"));
        Files.writeString(instance.resolve("mmc-pack.json"), """
            {"formatVersion":1,"components":[{"uid":"net.minecraft","version":"1.21.1"},
            {"uid":"net.neoforged","version":"21.1.265"}]}
            """);
        Files.writeString(instance.resolve("instance.cfg"), "[General]\nConfigVersion=1.3\nInstanceType=OneSix\n"
            + "OverrideCommands=true\nPreLoadCommand=" + PrismPlatform.iniCommand(PrismOnboarding.hook("pre-load"))
            + "\nPreLaunchCommand=" + PrismPlatform.iniCommand(PrismOnboarding.hook("pre-launch")) + "\n");
        var platform = PrismPlatform.adapter(PrismPlatform.plan(game, client,
            PrismOnboarding.context(Path.of(args[3]), PrismPlatform.Phase.PRE_LOAD)));
        var clientPlan = InstallState.prepare(game, client,
            Files.readAllBytes(candidate.resolve(ReleaseTarget.CLIENT + "/payloads.tsv")),
            Files.readAllBytes(candidate.resolve("selected-policy.mca")),
            new ConfigPolicy.Context(ReleaseTarget.CLIENT, true, null), PrismOnboarding.capabilities(),
            "empty", source, new PackwizAdapter(candidate, platform));
        Path root = Files.createDirectory(base.resolve("synthetic-server"));
        Path workspace = Files.createDirectory(base.resolve("synthetic-server-workspace"));
        var settings = new ServerEntry.Settings(root, workspace, "stable", "run.bat", "-Xms6G -Xmx6G\r\n",
            null, List.of(), List.of(), List.of());
        var serverPlan = ServerEntry.prepare(settings, server, source, new ServerEntry.Integration() {
            public Path stage(ReleaseTarget.CompleteTarget target) { return candidate; }
            public InstallState.Adapter adapter(Path r, ReleaseTarget.CompleteTarget target, Path stage,
                    ServerPlatform.Context context, ServerBackup.Gate backup) throws Exception {
                return new PackwizAdapter(stage, ServerPlatform.adapter(ServerPlatform.plan(r, target, context), backup));
            }
        }, () -> false, path -> {});
        for (var plan : List.of(clientPlan, serverPlan)) {
            require(!plan.policy().deltas().isEmpty(), "Missing configuration plan");
            try (var entries = Files.list(plan.root())) {
                require(entries.findAny().isEmpty(), "Read-only preview changed installation");
            }
        }
        System.out.println("PASS exact " + expected + " target resolution, all supplied asset hashes, both production role previews and " + predecessor + " predecessor admission; no installation/game executed.");
    }
}
