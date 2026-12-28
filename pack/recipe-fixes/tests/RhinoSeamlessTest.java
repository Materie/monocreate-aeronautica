/* Original Materie/AI-assisted pinned-engine bridge fixture, 2026-12-27; MIT.
 * Synthetic Java API shapes, not a Minecraft integration test.
 */
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.nio.file.*;
import java.util.*;

public final class RhinoSeamlessTest {
    public record ID(String value) {
        @Override public String toString() { return value; }
    }
    public record Variant(ID id, ID source) {}
    public static final class Recipe {
        private final String id;
        public final JsonObject json;
        public Recipe(String id, String json) {
            this.id = id;
            this.json = JsonParser.parseString(json).getAsJsonObject();
        }
        public String getId() { return id; }
        public Recipe serializeChanges() { return this; }
    }
    public static final class Bridge {
        public List<Object> list(Object[] values) { return new ArrayList<>(Arrays.asList(values)); }
        public Variant variant(String id, String source) {
            return new Variant(new ID(id), source == null ? null : new ID(source));
        }
        public Recipe recipe(String id, String json) { return new Recipe(id, json); }
    }
    public static void main(String[] args) throws Exception {
        Context cx = new ContextFactory().enter();
        var scope = cx.initStandardObjects();
        cx.addToScope(scope, "bridge", new Bridge());
        Path root = Path.of(args[0]);
        cx.evaluateString(scope, Files.readString(root.resolve("tests/seamless-fixture.js")), "fixture", 1, null);
        cx.evaluateString(scope, Files.readString(root.resolve("monocreate_seamless_ores.js")), "recipe", 1, null);
        cx.evaluateString(scope, "checkSeamlessOres()", "assertions", 1, null);
        System.out.println("Selected Rhino passed Seamless Ores contract tests with Java List/iterator, record ID and Gson JSON bridges.");
    }
}
