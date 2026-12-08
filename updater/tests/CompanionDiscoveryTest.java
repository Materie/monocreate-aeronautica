/* Original Materie/AI-assisted regression checks, 2026-12-08. MIT; see ../LICENSE.
 * Run with the compiled updater classes on the classpath. No network or game files.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayDeque;

public final class CompanionDiscoveryTest {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("mca-discovery-test-");
        try {
            for (String action : new String[] {"failure", "play", "close", "disable"}) {
                var jobs = new ArrayDeque<Runnable>();
                var installed = new ReleaseTarget.Identity(ReleaseTarget.PACK, "old",
                        "a".repeat(64), "b".repeat(64), ReleaseTarget.CLIENT);
                CompanionController[] controller = new CompanionController[1];
                var driver = new CompanionController.Driver() {
                    public InstallState.Observation observe(Path path) {
                        return new InstallState.Observation(InstallState.Status.COMPLETE,
                                installed, true, true, "", null);
                    }
                    public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer offer) throws Exception {
                        var c = controller[0];
                        var v = c.view();
                        require(v.phase() == CompanionController.Phase.VERIFYING, "Early verification phase");
                        require("new".equals(v.offeredVersion()), "Early release ID");
                        require(v.offered() == null && v.preview() == null, "No verified offer or consent yet");
                        require(!v.update() && !v.notNow() && v.play(), "Only unchanged Play is eligible");
                        switch (action) {
                            case "play" -> require(c.play(), "Play during verification");
                            case "close" -> c.close();
                            case "disable" -> c.checking(false);
                            default -> {}
                        }
                        throw new IOException("fixture verification failure");
                    }
                    public InstallState.Prepared prepare(Path path, ReleaseTarget.CompleteTarget target) {
                        throw new AssertionError("Discovery must not prepare");
                    }
                    public ToolMaintenance.Outcome apply(Path path, InstallState.Accepted accepted, boolean stopped) {
                        throw new AssertionError("Discovery must not apply");
                    }
                };
                controller[0] = new CompanionController(root,
                        () -> new ReleaseTarget.Offer("stable", "new", "c".repeat(64)), driver, jobs::add);
                var c = controller[0];
                c.start();
                require(c.view().phase() == CompanionController.Phase.CHECKING, "Discovery phase");
                jobs.remove().run();
                var v = c.view();
                require(v.offeredVersion() == null && v.offered() == null, "Clear informational candidate");
                require(!v.update(), "No update after failed or cancelled verification");
                switch (action) {
                    case "failure" -> require(v.phase() == CompanionController.Phase.READY
                            && v.message().contains("fixture verification failure"), "Visible verification failure");
                    case "play" -> require(v.phase() == CompanionController.Phase.CONTINUE, "Ignore late failure after Play");
                    case "close" -> require(v.phase() == CompanionController.Phase.CLOSED, "Ignore late failure after Close");
                    case "disable" -> require(v.phase() == CompanionController.Phase.READY
                            && !v.checkingEnabled() && v.message().isEmpty(), "Ignore late failure after disable");
                }
            }
            System.out.println("Companion discovery feedback checks passed");
        } finally {
            // Only this fixture's known preference and temporary directories.
            Files.deleteIfExists(root.resolve(CompanionController.PREFERENCES));
            Files.deleteIfExists(root.resolve(".mca/companion"));
            Files.deleteIfExists(root.resolve(".mca"));
            Files.delete(root);
        }
    }
}
