/*
 * Original Materie/AI-assisted actual-bootstrap probe, 2026-12-07; scoped MIT.
 * Runs the unchanged v1.2.3 bootstrap code in an isolated loader against loopback.
 * Writes only a new synthetic entry; no launcher/game or live installation.
 */
package dev.materie.monocreate.setup;

import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class BootstrapProbe {
    static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        Path stage = Path.of(args[0]), baseline = Path.of(args[1]);
        String expected = args.length > 3 ? args[3] : "v1.2.4";
        Path base = Files.createDirectory(Path.of(args[2]));
        Path game = Files.createDirectory(base.resolve("synthetic-game"));
        Path entry = game.resolve(".mca/entry"); Files.createDirectories(entry);
        try (var zip = new ZipFile(baseline.resolve("Prism-Setup.zip").toFile())) {
            for (String name : List.of("companion.jar", "updater-source.zip", "bootstrap-base.mca", "bootstrap.jar")) {
                var item = zip.getEntry(".minecraft/.mca/entry/" + name);
                try (var input = zip.getInputStream(item)) { Files.write(entry.resolve(name), input.readAllBytes()); }
            }
        }
        byte[] oldJar = Files.readAllBytes(entry.resolve("companion.jar"));
        byte[] oldSource = Files.readAllBytes(entry.resolve("updater-source.zip"));
        byte[] wantedJar = Files.readAllBytes(stage.resolve("release-assets/updater.jar"));
        byte[] wantedSource = Files.readAllBytes(stage.resolve("release-assets/updater-source.zip"));
        Map<String, byte[]> routes = Map.of(
            "/channel.mca", Files.readAllBytes(stage.resolve("release-assets/channel.mca")),
            "/releases/download/" + expected + "/release-files.zip", Files.readAllBytes(stage.resolve("release-assets/release-files.zip")));
        List<String> requests = new ArrayList<>();
        HttpServer http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        http.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            synchronized (requests) { requests.add(path); }
            byte[] raw = routes.get(path);
            exchange.sendResponseHeaders(raw == null ? 404 : 200, raw == null ? -1 : raw.length);
            if (raw != null) exchange.getResponseBody().write(raw);
            exchange.close();
        });
        http.start();
        try (var loader = new URLClassLoader(new URL[]{entry.resolve("bootstrap.jar").toUri().toURL()},
                ClassLoader.getPlatformClassLoader())) {
            Class<?> bootstrap = loader.loadClass("dev.materie.monocreate.setup.EntryBootstrap");
            Class<?> transportClass = loader.loadClass("dev.materie.monocreate.setup.ReleaseTransport");
            URI origin = URI.create("http://127.0.0.1:" + http.getAddress().getPort());
            var constructor = transportClass.getDeclaredConstructor(Path.class, URI.class, URI.class, boolean.class, int.class);
            constructor.setAccessible(true);
            Object transport = constructor.newInstance(Files.createDirectory(base.resolve("cache")),
                origin, origin.resolve("/channel.mca"), true, 10000);
            Method current = bootstrap.getDeclaredMethod("current", Path.class); current.setAccessible(true);
            Object previous = current.invoke(null, game);
            Method refresh = bootstrap.getDeclaredMethod("refresh", Path.class, previous.getClass(), transportClass);
            refresh.setAccessible(true);
            Object selected = refresh.invoke(null, game, previous, transport);
            for (String accessor : List.of("jar", "source")) {
                Method get = selected.getClass().getDeclaredMethod(accessor); get.setAccessible(true);
                byte[] actual = Files.readAllBytes((Path) get.invoke(selected));
                require(Arrays.equals(actual, accessor.equals("jar") ? wantedJar : wantedSource), "Wrong activated pair");
            }
            require(Arrays.equals(oldJar, Files.readAllBytes(entry.resolve("companion.jar"))), "Previous JAR replaced");
            require(Arrays.equals(oldSource, Files.readAllBytes(entry.resolve("updater-source.zip"))), "Previous source replaced");
            require(!Files.exists(game.resolve(InstallState.INSTALLED)), "Bootstrap invented installed state");
            require(requests.equals(List.of("/channel.mca", "/releases/download/" + expected + "/release-files.zip")), "Unexpected requests");
        } finally {
            http.stop(0);
        }
        System.out.println("PASS shipped bootstrap accepts the exact " + expected + " companion/source over loopback; previous pair retained; no installation/game executed.");
    }
}
