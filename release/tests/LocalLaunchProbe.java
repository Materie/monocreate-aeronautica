/* Original Materie/AI-assisted launch-warning regressions, 2026; scoped MIT.
 * Tiny synthetic payloads only. No launcher, game, network or real world. */
package dev.materie.monocreate.setup;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static dev.materie.monocreate.setup.BackendProbe.*;
import static dev.materie.monocreate.setup.SafetyProbe.*;

public final class LocalLaunchProbe {
    static void blocked(Path root, String session) throws Exception {
        require(ToolMaintenance.localChanges(root) == null, "Unsafe state cannot offer warning bypass");
        refuses("Launch refused:", () -> PrismOnboarding.guard(root, session, true));
    }
    public static void main(String[] args) throws Exception {
        Path base = Files.createDirectory(Path.of(args[0]));
        Path instance = Files.createDirectory(base.resolve("instance"));
        Path root = Files.createDirectory(instance.resolve(".minecraft"));
        seed(root, CLIENT);
        put(instance, "mmc-pack.json", bytes("""
                {"formatVersion":1,"components":[
                  {"uid":"net.minecraft","version":"1.21.1"},
                  {"uid":"net.neoforged","version":"21.1.265"}]}
                """));
        var installed = InstallState.observe(root).installed();
        put(root, PrismPlatform.RECEIPT, wire("MCA-PRISM-INSTALLED-1", Map.of(
                "root", b64(root.toString()), "descriptor", installed.descriptorHash(),
                "envelope", installed.envelopeHash(), "minecraft", "1.21.1",
                "neoforge", "21.1.265", "plan", "a".repeat(64))));
        var receipt = new TreeMap<>(ReleaseTarget.parse(Files.readAllBytes(root.resolve(InstallState.INSTALLED)),
                "MCA-INSTALLED-1"));
        long count = receipt.keySet().stream().filter(k -> k.startsWith("check.")).count();
        receipt.put("check.row." + count, b64(PrismPlatform.RECEIPT) + "|"
                + hash(Files.readAllBytes(root.resolve(PrismPlatform.RECEIPT))));
        put(root, InstallState.INSTALLED, wire("MCA-INSTALLED-1", receipt));
        var original = snapshot(root);
        PrismOnboarding.guard(root); // Existing exact-file Play is unchanged.
        require(ToolMaintenance.localChanges(root) == null, "No warning for verified installation");
        put(root, "mods/synthetic.jar", bytes("intentional local edit"));
        var modified = snapshot(root);
        var changes = ToolMaintenance.localChanges(root);
        require(changes != null && changes.paths().equals(List.of("mods/synthetic.jar")), "Payload warning");
        require(!ToolMaintenance.observe(root).play(), "Ordinary Play remains strict");
        var driver = new CompanionController.Driver() {
            public InstallState.Observation observe(Path p) { return ToolMaintenance.observe(p); }
            public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer o) { throw new AssertionError(); }
            public InstallState.Prepared prepare(Path p, ReleaseTarget.CompleteTarget t) { throw new AssertionError(); }
            public ToolMaintenance.Outcome apply(Path p, InstallState.Accepted a, boolean s) { throw new AssertionError(); }
        };
        var c = new CompanionController(root, () -> { throw new AssertionError("No discovery on launch"); },
                driver, Runnable::run);
        var cancelled = new CompanionController(root, () -> { throw new AssertionError(); }, driver, Runnable::run);
        cancelled.close();
        require(!cancelled.launchAnyway(changes.digest()) && cancelled.launchConsent() == null,
                "Closing does not consent");
        require(c.view().localChanges() != null && !c.play() && !c.notNow(), "Only explicit new action qualifies");
        require(!c.launchAnyway("0".repeat(64)), "Stale/mismatched warning rejected");
        require(c.launchAnyway(changes.digest()), "Explicit warning confirmation");
        require(c.launchConsent().equals(changes) && !c.launchAnyway(changes.digest()), "Consent once only");
        unchanged(modified, root);
        String session = "fixture-prism-session";
        refuses("approval missing", () -> PrismOnboarding.guard(root, session, true));
        PrismOnboarding.approveLocalLaunch(root, c.launchConsent(), session);
        refuses("approval no longer matches", () -> PrismOnboarding.guard(root, "another-session", true));
        PrismOnboarding.guard(root, session, false); // Pre-load.
        PrismOnboarding.guard(root, session, true); // Post-resolution, consumes approval.
        refuses("approval missing", () -> PrismOnboarding.guard(root, session, true));
        unchanged(modified, root); // No receipt/ledger/settings mutation or policy application.
        PrismOnboarding.approveLocalLaunch(root, changes, session);
        put(root, "mods/synthetic.jar", bytes("changed after consent"));
        refuses("approval no longer matches", () -> PrismOnboarding.guard(root, session, true));
        put(root, "mods/synthetic.jar", bytes("intentional local edit"));
        Files.delete(root.resolve(PrismOnboarding.LOCAL_LAUNCH));
        PrismOnboarding.approveLocalLaunch(root, changes, session);
        var approval = new TreeMap<>(ReleaseTarget.parse(
                Files.readAllBytes(root.resolve(PrismOnboarding.LOCAL_LAUNCH)), "MCA-LOCAL-LAUNCH-1"));
        approval.put("expires", Long.toString(Instant.now().minusSeconds(1).toEpochMilli()));
        put(root, PrismOnboarding.LOCAL_LAUNCH, wire("MCA-LOCAL-LAUNCH-1", approval));
        refuses("approval expired", () -> PrismOnboarding.guard(root, session, true));
        put(root, InstallState.PENDING, bytes("malformed pending"));
        blocked(root, session);
        Files.delete(root.resolve(InstallState.PENDING));
        put(root, ToolMaintenance.ACTIVE, bytes("unresolved tool handoff"));
        blocked(root, session);
        Files.delete(root.resolve(ToolMaintenance.ACTIVE));
        byte[] ledger = Files.readAllBytes(root.resolve("packwiz.json"));
        put(root, "packwiz.json", bytes("damaged ledger"));
        blocked(root, session);
        put(root, "packwiz.json", ledger);
        byte[] metadata = Files.readAllBytes(instance.resolve("mmc-pack.json"));
        put(instance, "mmc-pack.json", bytes(new String(metadata, java.nio.charset.StandardCharsets.UTF_8)
                .replace("21.1.265", "21.1.266")));
        blocked(root, session);
        put(instance, "mmc-pack.json", metadata);
        put(root, PracticalUpdate.STATE + "/PENDING.txt", bytes("legacy interruption"));
        blocked(root, session);
        Files.delete(root.resolve(PracticalUpdate.STATE + "/PENDING.txt"));
        byte[] platform = Files.readAllBytes(root.resolve(PrismPlatform.RECEIPT));
        put(root, PrismPlatform.RECEIPT, bytes("damaged platform receipt"));
        blocked(root, session);
        put(root, PrismPlatform.RECEIPT, platform);
        Files.delete(root.resolve("mods/synthetic.jar"));
        require(ToolMaintenance.localChanges(root) != null, "Removed owned mod can be explicitly launched");
        Files.createDirectory(root.resolve("mods/synthetic.jar"));
        blocked(root, session);
        Files.delete(root.resolve("mods/synthetic.jar"));
        put(root, InstallState.INSTALLED, bytes("malformed installed receipt"));
        blocked(root, session);
        Path empty = Files.createDirectory(base.resolve("empty"));
        require(ToolMaintenance.localChanges(empty) == null, "Fresh incomplete install cannot bypass");
        Path server = Files.createDirectory(base.resolve("server"));
        seed(server, SERVER);
        put(server, "mods/synthetic.jar", bytes("server modification"));
        require(ToolMaintenance.localChanges(server) == null, "No server gate change");
        System.out.println("PASS explicit local-file launch warning, two-hook consent, expiry/replay/change refusal;"
                + " pending/handoff/ledger/platform/receipt/server gates unchanged. No game executed.");
    }
}
