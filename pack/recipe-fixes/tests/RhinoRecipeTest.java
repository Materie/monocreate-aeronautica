/* Original Materie/AI-assisted scoped engine fixture, 2026-12-07; MIT. */
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.nio.file.*;

public final class RhinoRecipeTest {
    public static void main(String[] args) throws Exception {
        Context cx = new ContextFactory().enter();
        var scope = cx.initStandardObjects();
        Path source = Path.of(args[0]);
        cx.evaluateString(scope, Files.readString(source.resolve("tests/recipe-fixture.js")), "fixture", 1, null);
        cx.evaluateString(scope, Files.readString(source.resolve("monocreate_coconut_milk.js")), "recipe", 1, null);
        cx.evaluateString(scope, "checkRecipe()", "assertions", 1, null);
        System.out.println("Selected Rhino passed exact coconut recipe event/reload fixture.");
    }
}
