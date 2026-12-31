/*
 * Original Materie/AI-assisted synthetic updater regression, 2026-12-07; MIT.
 * Writes only below the explicitly supplied new temporary directory.
 */
package dev.materie.monocreate.setup;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

public final class ManagedScriptTest {
    static void require(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]); Files.createDirectory(root);
        String script = PracticalUpdate.JEI_SCRIPT;
        Method allowed = InstallState.class.getDeclaredMethod("payloadPath", String.class);
        allowed.setAccessible(true);
        allowed.invoke(null, script);
        allowed.invoke(null, PracticalUpdate.COCONUT_SCRIPT);
        require(PracticalUpdate.payloadName(PracticalUpdate.COCONUT_SCRIPT));
        allowed.invoke(null, PracticalUpdate.SEAMLESS_ORES_SCRIPT);
        require(PracticalUpdate.payloadName(PracticalUpdate.SEAMLESS_ORES_SCRIPT));
        allowed.invoke(null, PracticalUpdate.TOOL_REPAIR_SCRIPT);
        require(PracticalUpdate.payloadName(PracticalUpdate.TOOL_REPAIR_SCRIPT));
        for (String name : PracticalUpdate.HAT_PAYLOADS) {
            allowed.invoke(null, name);
            require(PracticalUpdate.payloadName(name));
        }
        for (String bad : List.of("kubejs/server_scripts/a.js", "kubejs/startup_scripts/a.js",
                "kubejs/client_scripts/personal.js", "kubejs/config/personal.json",
                "kubejs/server_scripts/monocreate_coconut_milk.js.extra",
                "kubejs/server_scripts/monocreate_seamless_ores.js.extra",
                "kubejs/client_scripts/monocreate_seamless_ores.js",
                "kubejs/startup_scripts/monocreate_tool_repairs.js.extra",
                "kubejs/server_scripts/monocreate_tool_repairs.js",
                "kubejs/client_scripts/monocreate_tool_repairs.js",
                "kubejs/assets/kubejs/models/item/personal.json",
                "kubejs/assets/kubejs/textures/item/personal.png",
                "kubejs/startup_scripts/monocreate_red_white_hat.js.extra",
                "kubejs/client_scripts/monocreate_red_white_hat.js",
                "kubejs/assets/kubejs/models/item/red_white_hat_model.json.extra",
                "kubejs/assets/kubejs/textures/item/hat_texture_red.png.extra",
                "kubejs/client_scripts/../server_scripts/a.js", "config/personal.toml")) {
            require(!PracticalUpdate.payloadName(bad));
            try { allowed.invoke(null, bad); throw new AssertionError("Accepted " + bad); }
            catch (InvocationTargetException expected) { require(expected.getCause() instanceof java.io.IOException); }
        }
        Path personal = root.resolve("kubejs/client_scripts/personal.js");
        Files.createDirectories(personal.getParent()); Files.writeString(personal, "// personal\n");
        Path personalStartup = root.resolve("kubejs/startup_scripts/personal.js");
        Files.createDirectories(personalStartup.getParent()); Files.writeString(personalStartup, "// personal startup\n");
        require(InstallState.observe(root).status() == InstallState.Status.EMPTY);
        var managedPaths = new ArrayList<>(List.of(script, PracticalUpdate.COCONUT_SCRIPT,
                PracticalUpdate.SEAMLESS_ORES_SCRIPT, PracticalUpdate.TOOL_REPAIR_SCRIPT));
        managedPaths.addAll(PracticalUpdate.HAT_PAYLOADS);
        for (String selectedScript : managedPaths) {
            Path managed = root.resolve(selectedScript);
            Files.createDirectories(managed.getParent());
            Files.writeString(managed, "// occupied\n");
            // Observation is target-independent: a personal script is not an installation.
            // Target preparation/update refuses it only when that exact path is requested.
            require(InstallState.observe(root).status() == InstallState.Status.EMPTY);
            byte[] desired = "// managed fixture\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            var pin = new PracticalUpdate.Pin(selectedScript, "SHA-256", PracticalUpdate.hash(desired, "SHA-256"));
            boolean[] invoked = {false};
            try {
                PracticalUpdate.update(root, Map.of(selectedScript, pin), Map.of(), false, false, b -> invoked[0] = true);
                throw new AssertionError("Occupied script was not refused");
            } catch (java.io.IOException expected) { require(!invoked[0]); }
            require(Files.readString(managed).equals("// occupied\n"));
            PracticalUpdate.update(root, Map.of(), Map.of(), false, false, b -> invoked[0] = true);
            require(!invoked[0]); require(Files.readString(managed).equals("// occupied\n"));
            Files.delete(managed); // Only this test's own exact fixture.
            PracticalUpdate.update(root, Map.of(selectedScript, pin), Map.of(), false, false, b -> invoked[0] = true);
            require(!invoked[0]); require(!Files.exists(managed));
            require(Files.readString(personal).equals("// personal\n"));
            require(Files.readString(personalStartup).equals("// personal startup\n"));
        }
        System.out.println("Managed script tests passed: exact path, exclusions, fresh-state collision, read-only preview, personal file preservation.");
    }
}
