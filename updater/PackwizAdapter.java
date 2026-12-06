/* Original Materie/AI-assisted work, 2026-12-05. MIT; see LICENSE.
 * Shared pinned stock-packwiz bridge; no alternative payload installer.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Trusted environment adapter supplies task-10/12/13 platform/backup operations.
 * No default "platform succeeded" implementation. Offline tests never call install.
 */
public final class PackwizAdapter implements InstallState.Adapter {
    private final Path stage;
    private final InstallState.Adapter environment;
    public PackwizAdapter(Path verifiedStage, InstallState.Adapter environment) throws IOException {
        stage = verifiedStage.toRealPath(); this.environment = Objects.requireNonNull(environment);
    }
    public Set<String> operations() {
        Set<String> operations = new HashSet<>(environment.operations());
        operations.add("curseforge-metadata-v1");
        operations.add(PostReleaseSettings.OPERATION); return Set.copyOf(operations);
    }
    public Set<String> affected() { return environment.affected(); }
    public String binding() { return environment.binding(); }
    public Set<String> externalAffected() { return environment.externalAffected(); }
    public ServerBackup.Gate serverBackup() { return environment.serverBackup(); }
    public void preflight(Path root, ReleaseTarget.CompleteTarget target) throws Exception {
        if (stage.startsWith(root) || root.startsWith(stage))
            throw new IOException("Packwiz stage and installation must be disjoint");
        if (!target.envelope().value("bootstrap").equals("0.0.3")
                || !target.envelope().value("installer").equals("0.5.14"))
            throw new IOException("Stock bridge supports only pinned bootstrap 0.0.3 / installer 0.5.14");
        for (String kind : List.of("bootstrap", "installer")) {
            var a = target.assets().get(target.metadata().get(kind));
            String version = target.envelope().value(kind);
            if (!a.locator().equals("release") || !a.path().equals("tools/" + kind + "-" + version + ".jar"))
                throw new IOException("Stock invocation tool path is not target-pinned: " + kind);
        }
        var pack = target.assets().get(target.metadata().get(target.identity().role()));
        if (!pack.locator().equals("release") || !pack.path().equals(target.identity().role() + "/pack.toml"))
            throw new IOException("Stock invocation graph path is not target-pinned");
        // Revalidate every staged release-local input, including direct payloads,
        // pinned tools, sources/notices and graph metadata; never re-resolve latest.
        for (var a : target.assets().values()) if (a.locator().equals("release")) {
            Path file = PracticalUpdate.path(stage, a.path());
            try (var in = Files.newInputStream(file)) { ReleaseTarget.verifyAsset(a, in); }
        }
        environment.preflight(root, target);
    }
    public void beforeMutation(Path root, Path backup, ReleaseTarget.CompleteTarget target, boolean update) throws Exception {
        environment.beforeMutation(root, backup, target, update);
    }
    public void install(Path root, Path backup, ReleaseTarget.CompleteTarget target) throws Exception {
        // Recheck pinned graph/tool bytes immediately before stock process execution.
        preflight(root, target);
        environment.install(root, backup, target);
        PracticalUpdate.runPackwiz(root, backup, stage.resolve("tools"),
                stage.resolve(target.identity().role()), target.identity().role().equals(ReleaseTarget.CLIENT));
    }
    public void verify(Path root, ReleaseTarget.CompleteTarget target) throws Exception {
        environment.verify(root, target);
    }
}
