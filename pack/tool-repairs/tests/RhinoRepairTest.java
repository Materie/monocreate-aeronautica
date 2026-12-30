/* Original Materie/AI-assisted pinned-engine bridge fixture, 2026-12-27/28; MIT.
 * Synthetic public API shapes, NOT Minecraft classes or a gameplay test.
 */
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaClass;
import dev.latvian.mods.rhino.NativeJavaObject;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.type.TypeInfo;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

public final class RhinoRepairTest {
    public record Key(String name) {}
    public record Text(String value) {
        public String getString() { return value; }
    }
    public record ID(String value) {
        @Override public String toString() { return value; }
    }
    public enum Priority { LOWEST }
    public static final class Keys {
        public final Key CUSTOM_NAME = new Key("custom_name");
        public final Key STORED_ENCHANTMENTS = new Key("stored_enchantments");
    }
    public static final class Priorities {
        public final Priority LOWEST = Priority.LOWEST;
    }
    public static final class Components {
        public Text literal(String name) { return new Text(name); }
    }
    public static final class Registry {
        public ID getKey(Item item) { return new ID(item.id); }
    }
    public static final class Registries {
        public final Registry ITEM = new Registry();
    }
    public static final class Item {
        final String id;
        final Set<String> materials;
        Item(String id, String material) {
            this.id = id;
            this.materials = new HashSet<>(Arrays.asList(material.split(",")));
        }
        public boolean isValidRepairItem(Stack left, Stack right) {
            return materials.contains(right.item.id);
        }
    }
    public static final class Stack {
        final Item item;
        final int maximum, count;
        int damage;
        final Map<Key, Object> components = new HashMap<>();
        Stack(String id, int maximum, int damage, int count, String material) {
            this.item = new Item(id, material);
            this.maximum = maximum;
            this.damage = damage;
            this.count = count;
        }
        public boolean isEmpty() { return count < 1 || item.id.equals("minecraft:air"); }
        public boolean isDamageableItem() {
            return maximum > 0 && !Boolean.TRUE.equals(components.get(new Key("unbreakable")));
        }
        public boolean isDamaged() { return isDamageableItem() && damage > 0; }
        public int getCount() { return count; }
        public int getMaxDamage() { return maximum; }
        public int getDamageValue() { return damage; }
        public void setDamageValue(int value) { damage = value; }
        public Item getItem() { return item; }
        public boolean has(Key key) { return components.containsKey(key); }
        public Object get(Key key) { return components.get(key); }
        public Object set(Key key, Object value) { return components.put(key, value); }
        public Object remove(Key key) { return components.remove(key); }
        public Text getHoverName() {
            return (Text) components.getOrDefault(new Key("custom_name"), new Text(item.id));
        }
        public Stack copy() {
            Stack result = new Stack(item.id, maximum, damage, count, String.join(",", item.materials));
            result.components.putAll(components);
            return result;
        }
        public String signature() {
            Map<String, String> sorted = new TreeMap<>();
            components.forEach((key, value) -> sorted.put(key.name(), String.valueOf(value)));
            return item.id + "/" + maximum + "/" + damage + "/" + count + "/" + sorted;
        }
        public static boolean matches(Stack a, Stack b) {
            return a.count == b.count && isSameItemSameComponents(a, b);
        }
        public static boolean isSameItemSameComponents(Stack a, Stack b) {
            return a.item.id.equals(b.item.id) && a.maximum == b.maximum &&
                    a.damage == b.damage && a.components.equals(b.components);
        }
    }
    public static final class Menu {
        int cost = 173;
        public int getCost() { return cost; }
    }
    public static final class Abilities {
        public boolean instabuild;
    }
    public static final class World {
        final boolean clientSide;
        World(boolean clientSide) { this.clientSide = clientSide; }
        public boolean isClientSide() { return clientSide; }
    }
    public static class Player {
        public int experienceLevel;
        public double experienceProgress = 0.375;
        public int totalExperience = 1234;
        public int refunds;
        public boolean cancelCharges, cancelAfterChargeEvent;
        public Integer chargeOverride;
        public Object containerMenu = new Menu();
        final Abilities abilities = new Abilities();
        final World world;
        final Native events;
        Player(int levels, boolean creative, boolean clientSide, Native events) {
            experienceLevel = levels;
            abilities.instabuild = creative;
            world = new World(clientSide);
            this.events = events;
        }
        public Abilities getAbilities() { return abilities; }
        public World level() { return world; }
        // KubeJS supplies this getter as a mapped level property.
        public World getLevel() { return world; }
        public void giveExperienceLevels(int amount) {
            var event = new LevelChange(this, amount);
            if (amount < 0 && cancelCharges) event.canceled = true;
            if (amount < 0 && chargeOverride != null) event.levels = chargeOverride;
            events.fire(event);
            if (event.isCanceled() || (amount < 0 && cancelAfterChargeEvent)) return;
            experienceLevel += event.getLevels();
            if (event.getLevels() > 0) refunds++;
        }
    }
    public static final class ServerPlayer extends Player {
        ServerPlayer(int levels, boolean creative, Native events) {
            super(levels, creative, false, events);
        }
    }
    public static final class MappedContext extends Context {
        MappedContext(ContextFactory factory) { super(factory); }
        @Override
        public Scriptable wrapAsJavaObject(Scriptable scope, Object object, TypeInfo type) {
            Scriptable wrapped = super.wrapAsJavaObject(scope, object, type);
            if (object instanceof Player player && wrapped instanceof NativeJavaObject nativeObject)
                nativeObject.addCustomProperty("level", TypeInfo.of(World.class), cx -> player.getLevel());
            return wrapped;
        }
    }
    public static final class LevelChange {
        final Player player;
        int levels;
        boolean canceled;
        LevelChange(Player player, int levels) { this.player = player; this.levels = levels; }
        public Player getEntity() { return player; }
        public int getLevels() { return levels; }
        public boolean isCanceled() { return canceled; }
    }
    public static final class Event {
        final Stack left, right;
        final String name;
        final Player player;
        Stack output = new Stack("fixture:existing_result", 0, 0, 1, "");
        long cost = 173;
        int materialCost = 7;
        boolean canceled;
        Event(Stack left, Stack right, String name, Player player) {
            this.left = left; this.right = right; this.name = name;
            this.player = player;
        }
        public Stack getLeft() { return left; }
        public Stack getRight() { return right; }
        public String getName() { return name; }
        public Player getPlayer() { return player; }
        public Stack getOutput() { return output; }
        public long getCost() { return cost; }
        public int getMaterialCost() { return materialCost; }
        public boolean isCanceled() { return canceled; }
        public void setOutput(Stack output) { this.output = output; }
        public void setCost(long cost) { this.cost = cost; }
        public void setMaterialCost(int materialCost) { this.materialCost = materialCost; }
        public void setCanceled(boolean canceled) { this.canceled = canceled; }
    }
    public static final class Pickup {
        final Player player;
        final Stack left, right, output;
        Pickup(Player player, Stack left, Stack right, Stack output) {
            this.player = player; this.left = left; this.right = right; this.output = output;
        }
        public Player getEntity() { return player; }
        public Stack getLeft() { return left; }
        public Stack getRight() { return right; }
        public Stack getOutput() { return output; }
    }
    public static final class Native {
        record Listener(Class<?> type, Consumer<Object> consumer, boolean receiveCanceled) {}
        final List<Listener> listeners = new ArrayList<>();
        public void onEvent(Priority priority, Class<?> type, Consumer<Object> consumer) {
            if (priority != Priority.LOWEST || (type != Event.class && type != Pickup.class))
                throw new AssertionError("Native registration");
            listeners.add(new Listener(type, consumer, false));
        }
        public void addListener(Priority priority, boolean receiveCanceled, Class<?> type, Consumer<Object> consumer) {
            if (priority != Priority.LOWEST || !receiveCanceled || type != LevelChange.class)
                throw new AssertionError("XP observer registration");
            listeners.add(new Listener(type, consumer, true));
        }
        public void fire(Object event) {
            boolean canceled = (event instanceof Event update && update.isCanceled()) ||
                    (event instanceof LevelChange xp && xp.isCanceled());
            for (var listener : listeners)
                if (listener.type().isInstance(event) && (listener.receiveCanceled() || !canceled))
                    listener.consumer().accept(event);
        }
        public int size() { return listeners.size(); }
    }
    public static final class Bus {
        public final Native EVENT_BUS;
        Bus(Native events) { EVENT_BUS = events; }
    }
    public static final class Bridge {
        final Context cx;
        final Scriptable scope;
        final Native nativeEvents = new Native();
        final Keys keys = new Keys();
        final Set<String> missing = new HashSet<>();
        Bridge(Context cx, Scriptable scope) { this.cx = cx; this.scope = scope; }
        public Keys keys() { return keys; }
        public Key key(String name) { return new Key(name); }
        public Native nativeEvents() { return nativeEvents; }
        public Stack stack(String id, int maximum, int damage, int count, String material) {
            return new Stack(id, maximum, damage, count, material);
        }
        public Stack item(String id) { return new Stack(id, 0, 0, 1, ""); }
        public boolean exists(String id) { return !missing.contains(id); }
        public void setExists(String id, boolean exists) {
            if (exists) missing.remove(id); else missing.add(id);
        }
        public Event event(Stack left, Stack right, String name) {
            return new Event(left, right, name, player(20, false, false));
        }
        public Event eventForPlayer(Player player, Stack left, Stack right, String name) {
            return new Event(left, right, name, player);
        }
        public Player player(int levels, boolean creative, boolean clientSide) {
            return clientSide ? new Player(levels, creative, true, nativeEvents)
                : new ServerPlayer(levels, creative, nativeEvents);
        }
        public Menu newMenu(Player player) {
            Menu menu = new Menu();
            player.containerMenu = menu;
            return menu;
        }
        public Object foreignMenu() { return new Object(); }
        public void setCost(Player player, int cost) { ((Menu) player.containerMenu).cost = cost; }
        public Pickup pickup(Player player, Stack left, Stack right, Stack output) {
            return new Pickup(player, left, right, output);
        }
        public Text text(String name) { return new Text(name); }
        public Object classFor(String name) {
            return switch (name) {
                case "net.neoforged.bus.api.EventPriority" -> new Priorities();
                case "net.neoforged.neoforge.event.AnvilUpdateEvent" -> new NativeJavaClass(cx, scope, Event.class);
                case "net.neoforged.neoforge.event.entity.player.AnvilRepairEvent" -> new NativeJavaClass(cx, scope, Pickup.class);
                case "net.neoforged.neoforge.event.entity.player.PlayerXpEvent$LevelChange" -> new NativeJavaClass(cx, scope, LevelChange.class);
                case "net.neoforged.neoforge.common.NeoForge" -> new Bus(nativeEvents);
                case "net.minecraft.world.inventory.AnvilMenu" -> new NativeJavaClass(cx, scope, Menu.class);
                case "net.minecraft.server.level.ServerPlayer" -> new NativeJavaClass(cx, scope, ServerPlayer.class);
                case "net.minecraft.world.item.ItemStack" -> new NativeJavaClass(cx, scope, Stack.class);
                case "java.util.WeakHashMap" -> new NativeJavaClass(cx, scope, WeakHashMap.class);
                case "java.util.List" -> new NativeJavaClass(cx, scope, List.class);
                case "net.minecraft.core.component.DataComponents" -> keys;
                case "net.minecraft.network.chat.Component" -> new Components();
                case "net.minecraft.core.registries.BuiltInRegistries" -> new Registries();
                default -> throw new AssertionError("Unexpected Java class: " + name);
            };
        }
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Context cx = new ContextFactory() {
            @Override protected Context createContext() { return new MappedContext(this); }
        }.enter();
        var scope = cx.initStandardObjects();
        cx.addToScope(scope, "bridge", new Bridge(cx, scope));
        cx.evaluateString(scope, Files.readString(root.resolve("tests/repair-fixture.js")), "fixture", 1, null);
        Object mapping = cx.evaluateString(scope, "checkRepairPlayerMapping()", "mapped player assertions", 1, null);
        cx.evaluateString(scope, Files.readString(root.resolve("monocreate_tool_repairs.js")), "repair", 1, null);
        Object result = cx.evaluateString(scope, "checkToolRepairs()", "assertions", 1, null);
        Object refunds = cx.evaluateString(scope, "checkRepairRefunds()", "refund assertions", 1, null);
        System.out.println("Pinned Rhino passed " + result + " repair + " + refunds +
                " refund assertions and " + mapping +
                " mapped-player assertions with Java event/stack/component/String/Consumer/WeakHashMap bridges.");
    }
}
