/*
 * Original Materie/AI-assisted Rhino-engine interface fixture, 2026-12-07; MIT.
 * Uses the unchanged official Rhino JAR; no Minecraft/JEI runtime claim.
 */
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.nio.file.*;
import java.util.*;

public final class RhinoViewerTest {
    public enum Kind { EXPECTED, CHANGED }
    // Minecraft Recipe.getType() returns an interface. Unlike an enum return type,
    // its Rhino wrapper does not expose inherited Object.equals.
    public interface RecipeTypeView {}
    public static final class TypeValue implements RecipeTypeView {
        private final String id;
        public TypeValue(String id) { this.id = id; }
        @Override public String toString() { return id; }
    }
    public record Recipe(Kind type) {
        public RecipeTypeView getType() {
            return new TypeValue(type == Kind.EXPECTED ? "create:crushing" : "test:changed");
        }
    }
    public record Holder(Recipe value) {}
    public static final class Manager {
        final Set<String> known = new HashSet<>();
        String missing, changed;
        public Optional<Holder> byKey(String id) {
            return !known.contains(id) || id.equals(missing) ? Optional.empty()
                : Optional.of(new Holder(new Recipe(id.equals(changed) ? Kind.CHANGED : Kind.EXPECTED)));
        }
    }
    public static final class Level {
        final Manager manager = new Manager();
        public Manager getRecipeManager() { return manager; }
    }
    public static final class Event {
        final List<String> calls = new ArrayList<>();
        // Same Context-first/array conversion shape as the selected KubeJS event.
        public void removeFromCategory(Context cx, String category, String[] ids) {
            if (cx == null || ids.length != 1) throw new AssertionError();
            calls.add(category + "\t" + ids[0]);
        }
    }
    public static final class LangEvent {
        int calls;
        // Pinned LangKubeEvent.add(String namespace, String key, String value).
        public void add(String namespace, String key, String value) {
            if (!namespace.equals("farmersdelight") || !key.equals("farmersdelight.jei.cooking")
                    || !value.equals("Copper Pot Cooking")) throw new AssertionError("Unexpected translation");
            calls++;
        }
    }
    public static void main(String[] args) throws Exception {
        String script = Files.readString(Path.of(args[0]));
        Level level = new Level();
        List<String[]> rows = Files.readAllLines(Path.of(args[1])).stream().skip(1)
            .map(line -> line.split("\t")).toList();
        for (String[] row : rows) { level.manager.known.add(row[1]); level.manager.known.add(row[2]); }
        Context cx = new ContextFactory().enter();
        var scope = cx.initStandardObjects();
        cx.addToScope(scope, "fixtureLevel", level);
        LangEvent lang = new LangEvent();
        cx.addToScope(scope, "fixtureLang", lang);
        String preamble = """
            var callback;
            var langCallback;
            var ClientEvents = { lang: function(language, f) {
              if (language !== 'en_us') throw Error('Unexpected language');
              langCallback = f;
            } };
            var RecipeViewerEvents = { removeRecipes: function(f) { callback = f; } };
            var Java = { loadClass: function(name) {
              if (name === 'net.minecraft.client.Minecraft')
                return { getInstance: function() { return { level: fixtureLevel }; } };
              if (name === 'net.minecraft.resources.ResourceLocation')
                return { parse: function(id) { return id; } };
              throw Error('Unapproved class ' + name);
            } };
            var console = { info: function(s) {}, warn: function(s) {} };
            """;
        cx.evaluateString(scope, preamble, "fixture", 1, null);
        cx.evaluateString(scope, "var observedType = fixtureLevel.getRecipeManager().byKey('"
            + rows.getFirst()[1] + "').get().value().getType();"
            + "if (typeof observedType !== 'object' || typeof observedType.equals !== 'undefined'"
            + " || String(observedType) !== 'create:crushing')"
            + " throw Error('Fixture must reproduce interface wrapping without Object.equals');",
            "bridge-shape", 1, null);
        cx.evaluateString(scope, script, "selected-viewer-script", 1, null);
        if (script.contains("ClientEvents.lang(")) {
            cx.evaluateString(scope, "langCallback(fixtureLang); langCallback(fixtureLang);",
                "language-load-and-reload", 1, null);
            if (lang.calls != 2) throw new AssertionError("Language calls " + lang.calls);
        }
        Event event = new Event();
        cx.addToScope(scope, "fixtureEvent", event);
        cx.evaluateString(scope, "callback(fixtureEvent)", "full-selection", 1, null);
        if (event.calls.size() != 1044) throw new AssertionError("Full selection " + event.calls.size());
        for (int i = 0; i < rows.size(); i++)
            if (!event.calls.get(i).equals(rows.get(i)[0] + "\t" + rows.get(i)[1])) throw new AssertionError();
        event.calls.clear(); level.manager.missing = rows.getFirst()[2];
        cx.evaluateString(scope, "callback(fixtureEvent)", "missing-counterpart", 1, null);
        if (event.calls.size() != 1043) throw new AssertionError("Missing-counterpart count " + event.calls.size());
        event.calls.clear(); level.manager.missing = null; level.manager.changed = rows.getFirst()[2];
        cx.evaluateString(scope, "callback(fixtureEvent)", "changed-type", 1, null);
        if (event.calls.size() != 1043) throw new AssertionError("Changed-type count " + event.calls.size());
        event.calls.clear(); level.manager.changed = null;
        cx.evaluateString(scope, "callback(fixtureEvent)", "viewer-rebuild", 1, null);
        if (event.calls.size() != 1044) throw new AssertionError("Rebuild count " + event.calls.size());
        event.calls.clear();
        cx.evaluateString(scope, "fixtureLevel = null; callback(fixtureEvent)", "no-client-level", 1, null);
        if (!event.calls.isEmpty()) throw new AssertionError();
        System.out.println("Selected Rhino engine passed: 1,044 rules, RecipeType-style interface wrapping without Object.equals, Optional/record wrapping, Context/array conversion, safety skips and rebuild.");
    }
}
