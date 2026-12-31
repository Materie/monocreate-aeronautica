/* Original Materie/AI-assisted synthetic API/engine test, 2026-12-31; MIT.
 * No Minecraft launch or visual/heatstroke gameplay acceptance is claimed.
 */
import dev.latvian.mods.rhino.*;
import dev.latvian.mods.rhino.type.TypeInfo;
import java.nio.file.*;
import java.util.function.Supplier;

public final class RhinoHatTest {
    public record SlotContext(Object entity) {}
    // Same erased generic SAM shape as Curios ICurioRenderer.
    public interface Renderer {
        <T, M> void render(Object stack, Object context, Object poses, Object parent,
                          Object buffers, int light, float a, float b, float c, float d, float e, float f);
    }
    public static final class Bridge {
        final Context cx;
        final Scriptable scope;
        Renderer renderer;
        Bridge(Context cx, Scriptable scope) { this.cx = cx; this.scope = scope; }
        public Object cast(Class<?> type, Object value) {
            return cx.jsToJava(value, TypeInfo.of(type));
        }
        public void register(Object item, Supplier<Renderer> factory) {
            renderer = factory.get();
        }
        public Renderer renderer() { return renderer; }
        public SlotContext slotContext(Object entity) { return new SlotContext(entity); }
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        for (int trial = 0; trial < 3; trial++) {
            boolean client = trial != 0;
            boolean earlyInit = trial == 2;
            Context cx = new ContextFactory().enter();
            Scriptable scope = cx.initStandardObjects();
            scope.put(cx, "clientSide", scope, client);
            cx.evaluateString(scope, Files.readString(root.resolve("tests/hat-fixture.js")), "fixture", 1, null);
            Bridge bridge = new Bridge(cx, scope);
            scope.put(cx, "bridge", scope, cx.wrap(scope, bridge, TypeInfo.of(Bridge.class)));
            scope.put(cx, "rendererType", scope, new NativeJavaClass(cx, scope, Renderer.class));
            cx.evaluateString(scope, """
                    Java.cast = function(type, fn) { return bridge.cast(type, fn); };
                    makeHatContext = function(player) { return bridge.slotContext(player); };
                    fakeClasses['top.theillusivec4.curios.api.client.ICurioRenderer'] = rendererType;
                    fakeClasses['top.theillusivec4.curios.api.client.CuriosRendererRegistry'] = {
                      register: function(item, factory) {
                        hatAssert(item === 'kubejs:red_white_hat', 'native renderer item');
                        rendererSupplier = function() {
                          bridge.register(item, factory);
                          return bridge.renderer();
                        };
                      }
                    };
                    """, "native-bridge", 1, null);
            for (String name : new String[]{"monocreate_red_white_hat.js", "monocreate_hat_recipe.js"}) {
                String text = Files.readString(root.resolve(name));
                if (earlyInit && name.equals("monocreate_red_white_hat.js")) {
                    if (!text.contains("StartupEvents.postInit("))
                        throw new AssertionError("Missing deferred renderer hook");
                    text = text.replace("StartupEvents.postInit(", "StartupEvents.init(");
                }
                cx.evaluateString(scope, text, name, 1, null);
            }
            if (earlyInit) {
                try {
                    cx.evaluateString(scope, "checkHat()", "early-init-mutation", 1, null);
                    throw new AssertionError("Early item lookup was not rejected");
                } catch (RhinoException expected) {
                    if (!expected.getMessage().contains("Item with ID kubejs:red_white_hat does not exist!"))
                        throw expected;
                }
                System.out.println("Pinned Rhino reproduces the early-init missing-item mutation.");
                continue;
            }
            Object checks = cx.evaluateString(scope, "checkHat()", "checks", 1, null);
            System.out.println("Pinned Rhino " + (client ? "client" : "dedicated") + " hat: " + checks);
        }
    }
}
