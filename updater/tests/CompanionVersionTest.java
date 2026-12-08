/* Original Materie/AI-assisted UI-state regression fixture, 2026-12-08. MIT.
 * Private constructors are used ONLY for inert test data, not verification tests.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class CompanionVersionTest {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static <T> T fixture(Class<T> type, Object... args) throws Exception {
        var constructor = type.getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        return type.cast(constructor.newInstance(args));
    }
    private static void set(CompanionController controller, String name, Object value) throws Exception {
        var field = CompanionController.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(controller, value);
    }
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("mca-version-test-").toRealPath();
        try {
            var envelope = ReleaseTarget.inspect(("""
                    MCA-ENVELOPE-1
                    pack=%s
                    release=v1.2.6
                    display=MonoCreate Aeronautica 1.2.6
                    descriptor=target.mca
                    descriptor-sha256=%s
                    descriptor-schema=1
                    policy-schema=1
                    stable-min=1
                    java-min=21
                    updater=fixture
                    updater-protocol=1
                    bootstrap=fixture
                    installer=fixture
                    pack-format=fixture
                    operations=payloads
                    starts=empty
                    guide=bundled
                    """).formatted(ReleaseTarget.PACK, "a".repeat(64)).getBytes(StandardCharsets.US_ASCII));
            var target = fixture(ReleaseTarget.CompleteTarget.class, envelope, new byte[0],
                    Map.of(), Map.of(), ReleaseTarget.CLIENT);
            var policy = fixture(ConfigPolicy.Plan.class, Map.of(), Map.of(), List.of(), "fixture");
            var adapter = new InstallState.Adapter() {
                public Set<String> operations() { return Set.of(); }
                public Set<String> affected() { return Set.of(); }
                public void preflight(Path p, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
                public void install(Path p, Path b, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
                public void verify(Path p, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
            };
            var prepared = fixture(InstallState.Prepared.class, root, target, policy, adapter,
                    Map.of(), Map.of(), "update");
            var jobs = new ArrayDeque<Runnable>();
            CompanionController[] holder = new CompanionController[1];
            var driver = new CompanionController.Driver() {
                public InstallState.Observation observe(Path p) {
                    return new InstallState.Observation(InstallState.Status.COMPLETE,
                            new ReleaseTarget.Identity(ReleaseTarget.PACK, "v1.2.5", "b".repeat(64),
                                    "c".repeat(64), ReleaseTarget.CLIENT), true, true, "", null);
                }
                public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer offer) { throw new AssertionError(); }
                public InstallState.Prepared prepare(Path p, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
                public ToolMaintenance.Outcome apply(Path p, InstallState.Accepted accepted, boolean stopped) {
                    var v = holder[0].view();
                    require(v.phase() == CompanionController.Phase.APPLYING, "Applying phase");
                    require("v1.2.6".equals(v.offeredVersion()), "Target visible inside backend");
                    require(accepted.target().identity().equals(v.offered()), "Visible target matches acceptance");
                    throw new IllegalStateException("fixture failure");
                }
            };
            var c = new CompanionController(root, () -> null, driver, jobs::add);
            holder[0] = c;
            set(c, "offered", target);
            set(c, "phase", CompanionController.Phase.OFFER);
            require("v1.2.5".equals(c.view().installedVersion()), "Installed release ID");
            require("v1.2.6".equals(c.view().offeredVersion()), "Offered release ID, not pack display name");
            set(c, "prepared", prepared);
            set(c, "preview", new CompanionController.Preview("fixture-token", target.identity(),
                    "fixture", "update", prepared.digest(), List.of(), Set.of(), Set.of(),
                    "fixture", "fixture", "fixture", "21"));
            set(c, "phase", CompanionController.Phase.CONSENT);
            c.consent("fixture-token", true);
            var v = c.view();
            require("v1.2.6".equals(v.offeredVersion()), "Target retained immediately after acceptance");
            require(v.preview() == null && !v.update() && !v.play(), "Consent consumed and actions disabled");
            try {
                c.consent("fixture-token", true);
                throw new AssertionError("Consent must not be reusable");
            } catch (IOException expected) {}
            jobs.remove().run();
            require(c.view().offered() == null, "Failed target cleared");
            System.out.println("Companion version display checks passed");
        } finally {
            Files.delete(root);
        }
    }
}
