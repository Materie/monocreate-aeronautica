/* Original synthetic regression fixtures, MIT; no live server/world operations. */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class SafetyProbe {
    interface Action { void run() throws Exception; }
    static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }
    static void refuses(String message, Action action) throws Exception {
        try { action.run(); }
        catch (IOException error) {
            require(error.getMessage().contains(message), "Wrong refusal: " + error);
            return;
        }
        throw new AssertionError("Expected refusal: " + message);
    }
    static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static String b64(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes(value));
    }
    static void policy() throws Exception {
        var policy = ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"));
        Map<String, byte[]> state = new HashMap<>();
        state.put("options.txt", bytes("music:0.3\n"));
        state.put("config/iris.properties", bytes("enableShaders=true\n"));
        state.put(ConfigPolicy.SOLO_SEED, bytes("# personal seed\n"));
        var context = new ConfigPolicy.Context(ReleaseTarget.CLIENT, true, null);
        var plan = ConfigPolicy.preview(policy, context, state::get, "a".repeat(64));
        require(!plan.outputs().containsKey("config/iris.properties"), "Preserve personal shader choice");
        require(!plan.outputs().containsKey(ConfigPolicy.SOLO_SEED), "Never replace existing solo seed");
        require(new String(plan.outputs().get("options.txt"), StandardCharsets.UTF_8).contains("music:0.3"),
                "Preserve unrelated personal option");
        require(plan.outputs().containsKey(ConfigPolicy.CEI), "Required CEI enforced");
        plan.revalidate(state::get);
        state.put("options.txt", bytes("music:0.9\n"));
        refuses("Preview input changed", () -> plan.revalidate(state::get));
        var existing = ConfigPolicy.preview(policy,
                new ConfigPolicy.Context(ReleaseTarget.CLIENT, false, null), p -> null, "b".repeat(64));
        require(!existing.outputs().containsKey("config/iris.properties"), "Shaders seed is fresh-only");
        var fresh = ConfigPolicy.preview(policy, context, p -> null, "c".repeat(64));
        require(fresh.outputs().containsKey("config/iris.properties"), "Fresh shader seed");
        refuses("Conflicting obsolete CEI key", () -> ConfigPolicy.preview(policy, context,
                p -> p.equals(ConfigPolicy.CEI)
                        ? bytes("[enchantments]\nblazeEnchanterMaxLevelExtension = 1\n") : null, "d".repeat(64)));
        var tuning = ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-tuning-v1\n"));
        var freshTuning = ConfigPolicy.preview(tuning, context, p -> null, "e".repeat(64));
        var existingTuning = ConfigPolicy.preview(tuning,
            new ConfigPolicy.Context(ReleaseTarget.CLIENT, false, null), p -> null, "e".repeat(64));
        require(RequiredOptions.values(freshTuning.outputs().get("options.txt")).get("resourcePacks")
            .toString().contains(RequiredOptions.GLOW), "Fresh-only glow pack enabled");
        require(!RequiredOptions.values(existingTuning.outputs().get("options.txt")).get("resourcePacks")
            .toString().contains(RequiredOptions.GLOW), "Existing players choose glow pack themselves");
        state.put(PostReleaseSettings.VEINMINER, bytes("{\"metrics\":true,\"personal\":{\"mode\":7}}"));
        var metrics = ConfigPolicy.preview(tuning, context, state::get, "e".repeat(64));
        require(new String(metrics.outputs().get(PostReleaseSettings.VEINMINER), StandardCharsets.UTF_8)
            .equals("{\"metrics\":false,\"personal\":{\"mode\":7}}"), "Only enforced metrics changes");
        Map<String, byte[]> server = new HashMap<>();
        String override = "custom-world/serverconfig/create_enchantment_industry-server.toml";
        server.put(override, bytes("[kinetics.enchantments]\nblazeEnchanterMaxLevelExtension = 8\n"));
        server.put(ConfigPolicy.CEI, bytes("# lower priority config remains untouched\n"));
        server.put("server.properties", bytes("generate-structures=false\nfunction-permission-level=4\nmotd=personal\n"));
        var dedicated = ConfigPolicy.preview(policy, new ConfigPolicy.Context(ReleaseTarget.SERVER, false, "custom-world"),
            server::get, "f".repeat(64));
        require(dedicated.outputs().containsKey(override) && !dedicated.outputs().containsKey(ConfigPolicy.CEI),
            "Existing dedicated world override owns effective CEI settings");
        require(RequiredToml.consumerValues(dedicated.outputs().get(override))
            .get("kinetics.enchantments.blazeEnchanterMaxLevelExtension").equals(0L), "CEI required value enforced");
        require(!dedicated.outputs().containsKey("server.properties"), "Existing operator values preserved");
        require(dedicated.observed().keySet().stream().noneMatch(p -> p.startsWith("saves/")), "No client world editing");
        refuses("explicit operator disposition", () -> ConfigPolicy.preview(policy,
            new ConfigPolicy.Context(ReleaseTarget.SERVER, true, null), server::get, "f".repeat(64)));
        server.put("server.properties", bytes("generate-structures=false\nfunction-permission-level=1\n"));
        refuses("Operator permission below 2", () -> ConfigPolicy.preview(policy,
            new ConfigPolicy.Context(ReleaseTarget.SERVER, false, "custom-world"), server::get, "f".repeat(64)));
        refuses("Duplicate", () -> ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"
            + "file.a=shared|seed|config/custom.txt|bytes|eA|-|-\n"
            + "file.b=shared|seed|config/CUSTOM.txt|bytes|eA|-|-\n")));
        var dhPolicy = ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"
            + "file.dh-updater=client-integrated|mixed|config/DistantHorizons.toml|toml|"
            + "W2NsaWVudC5hZHZhbmNlZC5hdXRvVXBkYXRlcl0KZW5hYmxlQXV0b1VwZGF0ZXIgPSBmYWxzZQplbmFibGVTaWxlbnRVcGRhdGVzID0gZmFsc2UK|-|-\n"));
        String dhPath = "config/DistantHorizons.toml";
        byte[] personalDh = bytes("# personal DH settings\n[client.advanced.autoUpdater]\n"
            + "enableAutoUpdater = true\n enableSilentUpdates = true\nupdateBranch = \"AUTO\"\n"
            + "[client.advanced.graphics.quality]\nlodChunkRenderDistanceRadius = 192\n");
        var dhPlan = ConfigPolicy.preview(dhPolicy, context,
            p -> p.equals(dhPath) ? personalDh : null, "a".repeat(64));
        byte[] updatedDh = dhPlan.outputs().get(dhPath);
        var dhValues = RequiredToml.consumerValues(updatedDh);
        require(Boolean.FALSE.equals(dhValues.get("client.advanced.autoUpdater.enableAutoUpdater"))
            && Boolean.FALSE.equals(dhValues.get("client.advanced.autoUpdater.enableSilentUpdates")),
            "DH update checks and silent installs disabled");
        require(dhValues.get("client.advanced.graphics.quality.lodChunkRenderDistanceRadius").equals(192L)
            && dhValues.get("client.advanced.autoUpdater.updateBranch").equals("AUTO"),
            "Preserve personal DH render distance and unrelated updater setting");
        require(!ConfigPolicy.preview(dhPolicy, context, p -> p.equals(dhPath) ? updatedDh : null,
            "a".repeat(64)).outputs().containsKey(dhPath), "DH enforcement idempotent");
        require(ConfigPolicy.preview(dhPolicy, context, p -> null, "a".repeat(64))
            .outputs().containsKey(dhPath), "Fresh DH settings created");
        server.put("server.properties", bytes("generate-structures=false\nfunction-permission-level=4\n"));
        var dhServer = ConfigPolicy.preview(dhPolicy,
            new ConfigPolicy.Context(ReleaseTarget.SERVER, false, "custom-world"), server::get, "a".repeat(64));
        require(!dhServer.observed().containsKey(dhPath) && !dhServer.outputs().containsKey(dhPath),
            "Client DH policy never reads or writes dedicated config");
        String mezzDefault = "config/mezz_config_gui/client/default/mezz_config_gui.ini";
        String mezzPersonal = "config/mezz_config_gui/client/mezz_config_gui.ini";
        String mezzValue = b64("[integrations]\nenableNativeConfigDiscovery = false\n");
        String mezzRule = "file.default=client-integrated|mixed|" + mezzDefault + "|mezz-ini|" + mezzValue + "|-|-\n";
        var mezzPolicy = ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"
            + mezzRule + "file.personal=client-integrated|mixed|" + mezzPersonal + "|mezz-ini|" + mezzValue + "|-|-\n"));
        byte[] personalMezz = bytes("# personal GUI preferences\r\n[display]\r\n"
            + "\tguiMode = WINDOW\r\n\twindowWidth = 523\r\n"
            + "[navigation]\r\n\tnavigationDepth = 1..10\r\n[modList]\r\n"
            + "\thiddenMods = [\"some_mod\", \"other_mod\"]\r\n"
            + "[integrations]\r\n\tshowKeyMappings = false\r\n"
            + "\tenableNativeConfigDiscovery = true # keep comment\r\n"
            + "[advanced]\r\n\tdiscoveryLogging = WARNINGS\r\n");
        var mezzPlan = ConfigPolicy.preview(mezzPolicy, context,
            p -> p.equals(mezzDefault) || p.equals(mezzPersonal) ? personalMezz : null, "a".repeat(64));
        for (String path : List.of(mezzDefault, mezzPersonal)) {
            byte[] updatedMezz = mezzPlan.outputs().get(path);
            require(Arrays.equals(updatedMezz, bytes(new String(personalMezz, StandardCharsets.UTF_8)
                .replace("enableNativeConfigDiscovery = true", "enableNativeConfigDiscovery = false"))),
                "Only native discovery changes; preserve all other INI bytes/comments/CRLF");
            require(!ConfigPolicy.preview(mezzPolicy, context,
                p -> p.equals(mezzDefault) || p.equals(mezzPersonal) ? updatedMezz : null, "a".repeat(64))
                .outputs().containsKey(path), "INI enforcement idempotent");
        }
        var freshMezz = ConfigPolicy.preview(mezzPolicy, context, p -> null, "a".repeat(64));
        for (String path : List.of(mezzDefault, mezzPersonal))
            require(RequiredToml.mezzIniValues(freshMezz.outputs().get(path))
                .equals(Map.of("integrations.enableNativeConfigDiscovery", false)), "Create minimal missing INI");
        var missingKeyMezz = ConfigPolicy.preview(mezzPolicy, context,
            p -> p.equals(mezzDefault) || p.equals(mezzPersonal) ? bytes("[integrations]\nshowKeyMappings = true\n[advanced]\ndiscoveryLogging = WARNINGS\n") : null,
            "a".repeat(64));
        require(new String(missingKeyMezz.outputs().get(mezzDefault), StandardCharsets.UTF_8)
            .contains("enableNativeConfigDiscovery=false\n[advanced]"), "Insert INI key into correct existing section");
        for (String invalid : List.of(
                "[integrations]\nenableNativeConfigDiscovery = MAYBE\n",
                "[integrations]\nenableNativeConfigDiscovery = true\nenableNativeConfigDiscovery = false\n",
                "[integrations]\nx = true\n[integrations]\ny = false\n",
                "[integrations]\nenableNativeConfigDiscovery = true\ninvalid statement\n")) {
            refuses("", () -> ConfigPolicy.preview(mezzPolicy, context,
                p -> p.equals(mezzPersonal) ? bytes(invalid) : null, "a".repeat(64)));
        }
        var mezzServer = ConfigPolicy.preview(mezzPolicy,
            new ConfigPolicy.Context(ReleaseTarget.SERVER, false, "custom-world"), server::get, "a".repeat(64));
        require(!mezzServer.observed().containsKey(mezzDefault) && !mezzServer.observed().containsKey(mezzPersonal),
            "Dedicated policy never reads or writes either client INI");
        refuses("confined", () -> ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"
            + mezzRule.replace(mezzDefault, "config/unrelated.ini"))));
        refuses("only disables", () -> ConfigPolicy.parse(bytes("MCA-POLICY-1\nprofile=selected-v1\n"
            + mezzRule.replace(mezzValue, b64("[integrations]\nenableNativeConfigDiscovery = true\n")))));
    }
    static void cobblestonePolicy() throws Exception {
        String path = "config/createcobblestone-common.toml";
        var policy = ConfigPolicy.parse(Files.readAllBytes(Path.of("pack/selected-policy.mca")));
        byte[] original = bytes("# operator settings\r\n[common]\r\n"
            + "outputPerSecondPerRpm = 2.5 # output rate\r\n"
            + "generatorStress = 12\r\nmaxGeneratorStorage = 128\r\n"
            + "[common.generatorsEnabled]\r\nstoneGeneratorEnabled = false\r\n");
        for (String role : List.of(ReleaseTarget.CLIENT, ReleaseTarget.SERVER)) {
            for (boolean fresh : List.of(true, false)) {
                var context = new ConfigPolicy.Context(role, fresh,
                    role.equals(ReleaseTarget.SERVER) && !fresh ? "custom-world" : null);
                Map<String, byte[]> state = new HashMap<>();
                state.put("server.properties", bytes("generate-structures=true\nfunction-permission-level=2\n"));
                state.put(path, original);
                var plan = ConfigPolicy.preview(policy, context,
                    state::get, "a".repeat(64));
                byte[] updated = plan.outputs().get(path);
                require(Arrays.equals(updated, bytes(new String(original, StandardCharsets.UTF_8)
                    .replace("outputPerSecondPerRpm = 2.5", "outputPerSecondPerRpm = 0.03"))),
                    "Only generator output changes; preserve stress, storage, modes and comments");
                state.put(path, updated);
                require(!ConfigPolicy.preview(policy, context, state::get, "a".repeat(64)).outputs().containsKey(path),
                    "Generator tuning idempotent for both roles and install types");
                state.remove(path);
                var created = ConfigPolicy.preview(policy, context, state::get, "a".repeat(64));
                require(RequiredToml.consumerValues(created.outputs().get(path))
                    .equals(Map.of("common.outputPerSecondPerRpm", 0.03d)),
                    "Missing generator config gets only the required output rate");
            }
        }
    }
    static void backup(Path base) throws Exception {
        Path server = Files.createDirectory(base.resolve("server"));
        Path world = Files.createDirectory(server.resolve("world"));
        Path destination = Files.createDirectory(base.resolve("backups"));
        Files.writeString(server.resolve("server.properties"), "level-name=world\n");
        Files.writeString(world.resolve("synthetic.txt"), "synthetic bytes, not a world\n");
        var request = new ServerBackup.Request(server, destination, List.of(world), List.of(), List.of(), true);
        refuses("shutdown confirmation required", () ->
                new ServerBackup.Gate(request, () -> false, () -> false, null).complete(server));
        try (var list = Files.list(destination)) { require(list.findAny().isEmpty(), "No copy without consent"); }
        var unconfirmed = new ServerBackup.Request(server, destination, List.of(world), List.of(), List.of(), false);
        refuses("Confirm actual", () ->
                new ServerBackup.Gate(unconfirmed, () -> true, () -> false, null).complete(server));
        refuses("Backup cancelled", () ->
                new ServerBackup.Gate(request, () -> true, () -> true, null).complete(server));
        refuses("Insufficient backup capacity", () ->
                new ServerBackup.Gate(request, () -> true, () -> false, null, new ServerBackup.IO() {
                    public long usable(Path path) { return 0; }
                }).complete(server));
        refuses("injected copy failure", () ->
                new ServerBackup.Gate(request, () -> true, () -> false, null, new ServerBackup.IO() {
                    public void copy(Path from, Path to) throws IOException { throw new IOException("injected copy failure"); }
                }).complete(server));
        try (var dirs = Files.list(destination)) {
            for (Path failed : dirs.toList()) {
                require(Files.exists(failed.resolve("INCOMPLETE.txt")), "Keep partial evidence");
                require(!Files.exists(failed.resolve("COMPLETE.mca")), "No successful receipt after failure");
            }
        }
        var receipt = new ServerBackup.Gate(request, () -> true, () -> false, null).complete(server);
        require(Files.exists(receipt.directory().resolve("COMPLETE.mca")), "Complete copy receipt");
        require(!Files.exists(receipt.directory().resolve("INCOMPLETE.txt")), "No incomplete success");
        require(Files.readString(receipt.directory().resolve("files/root-0/world/synthetic.txt"))
                .equals(Files.readString(world.resolve("synthetic.txt"))), "Verified full synthetic copy");
        int[] confirmations = {0};
        refuses("Shutdown confirmation withdrawn", () ->
                new ServerBackup.Gate(request, () -> ++confirmations[0] == 1, () -> false, null).complete(server));
        require(Files.readString(world.resolve("synthetic.txt")).equals("synthetic bytes, not a world\n"),
                "Backup fixtures never mutate source");
        var overlap = new ServerBackup.Request(server, world, List.of(world), List.of(), List.of(), true);
        refuses("overlaps source", () ->
            new ServerBackup.Gate(overlap, () -> true, () -> false, null).complete(server));
        var omitted = new ServerBackup.Request(server, destination, List.of(), List.of(), List.of(), true);
        refuses("omit configured", () ->
            new ServerBackup.Gate(omitted, () -> true, () -> false, null).complete(server));
        boolean[] changed = {false};
        refuses("Source changed during backup", () ->
            new ServerBackup.Gate(request, () -> true, () -> false, progress -> {
                if (progress.stage().equals("copy") && !changed[0]) {
                    changed[0] = true;
                    try { Files.writeString(world.resolve("drift.txt"), "synthetic concurrent writer"); }
                    catch (IOException error) { throw new java.io.UncheckedIOException(error); }
                }
            }).complete(server));
        try (var dirs = Files.list(destination)) {
            for (Path entry : dirs.toList()) if (Files.exists(entry.resolve("INCOMPLETE.txt")))
                require(!Files.exists(entry.resolve("COMPLETE.mca")), "Failed/drifting copies never get complete receipts");
        }
    }
    public static void main(String[] args) throws Exception {
        Path base = Files.createDirectory(Path.of(args[0]));
        policy();
        cobblestonePolicy();
        backup(base);
        System.out.println("PASS policy ownership/revalidation and synthetic stopped-server backup gates/failures");
    }
}
