// Original Materie/AI-assisted pack customization, 2026-12-27/28; MIT.
// Install in kubejs/startup_scripts/ in BOTH roles. Restart after changes.
// Exact pinned API/conflict analysis and rounding contract: README.md.
(function () {
  var priority = Java.loadClass('net.neoforged.bus.api.EventPriority');
  var anvilUpdate = Java.loadClass('net.neoforged.neoforge.event.AnvilUpdateEvent');
  var anvilRepair = Java.loadClass('net.neoforged.neoforge.event.entity.player.AnvilRepairEvent');
  var anvilMenu = Java.loadClass('net.minecraft.world.inventory.AnvilMenu');
  var serverPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer');
  var itemStack = Java.loadClass('net.minecraft.world.item.ItemStack');
  var weakMap = Java.loadClass('java.util.WeakHashMap');
  var list = Java.loadClass('java.util.List');
  var levelChange = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerXpEvent$LevelChange');
  var neoForge = Java.loadClass('net.neoforged.neoforge.common.NeoForge');
  var components = Java.loadClass('net.minecraft.core.component.DataComponents');
  var component = Java.loadClass('net.minecraft.network.chat.Component');
  var registries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries');

  // Positive minimum: 1.21.1 AnvilMenu.mayPickup explicitly requires cost > 0.
  // The server refunds this deposit only after a matching successful pickup.
  // No global config mutation, extra dependency, or enchantment discount.
  var levelCost = 1;
  // Weak menu keys: closing a menu cannot retain a player or stale refund ticket.
  // Values contain stack snapshots only, never a reference back to the menu.
  var pendingRefunds = new weakMap();
  var pendingCharges = new weakMap();
  var rates = {
    pickaxe: { whole: 2, nugget: 18 },
    axe: { whole: 2, nugget: 18 },
    sword: { whole: 2, nugget: 14 },
    paxel: { whole: 3, nugget: 27 },
    shovel: { whole: 1, nugget: 5 },
    hoe: { whole: 1, nugget: 9 }
  };
  var tools = {};
  function addTools(namespace, tiers, kinds) {
    tiers.forEach(function (tier) {
      kinds.forEach(function (kind) {
        var id = namespace + ':' + tier + '_' + kind;
        if (!rates[kind] || tools[id]) throw new Error('[Tool repairs] Invalid/duplicate rule: ' + id);
        tools[id] = rates[kind];
      });
    });
  }
  var standard = ['pickaxe', 'axe', 'sword', 'shovel', 'hoe'];
  addTools('minecraft', ['wooden', 'stone', 'iron', 'golden', 'diamond', 'netherite'], standard);
  addTools('create_ironworks', ['copper', 'brass', 'bronze', 'steel'], standard);
  addTools('create_ironworks',
    ['copper', 'brass', 'bronze', 'steel', 'iron', 'gold', 'diamond', 'netherite'], ['paxel']);
  addTools('deeperdarker', ['resonarium', 'warden'], standard);

  // Verified 9:1 pairs in the pinned pack. Never guess names/tags or add items.
  // Test the tool's ORIGINAL repair predicate against the corresponding ingot,
  // so a copper nugget cannot repair iron/diamond/wood/other-metal tools.
  var nuggetIngots = {
    'minecraft:iron_nugget': 'minecraft:iron_ingot',
    'minecraft:gold_nugget': 'minecraft:gold_ingot',
    'create:copper_nugget': 'minecraft:copper_ingot',
    'create:brass_nugget': 'create:brass_ingot',
    'create_ironworks:bronze_nugget': 'create_ironworks:bronze_ingot',
    'create_ironworks:steel_nugget': 'create_ironworks:steel_ingot'
  };

  function id(stack) {
    return String(registries.ITEM.getKey(stack.getItem()));
  }

  function rename(output, requested) {
    if (requested === null) return false;
    var name = String(requested);
    // AnvilMenu has already validated the incoming name. Match its blank-name
    // semantics without trimming meaningful leading/trailing spaces.
    if (requested.isBlank()) {
      if (!output.has(components.CUSTOM_NAME)) return false;
      output.remove(components.CUSTOM_NAME);
      return true;
    }
    if (name === String(output.getHoverName().getString())) return false;
    output.set(components.CUSTOM_NAME, component.literal(name));
    return true;
  }

  function serverMenu(player) {
    // KubeJS exposes level as an object property, shadowing vanilla level().
    // Native player identity also avoids world/member mapping for the refund gate.
    if (!(player instanceof serverPlayer)) return null;
    var menu = player.containerMenu;
    return menu instanceof anvilMenu ? menu : null;
  }

  NativeEvents.onEvent(priority.LOWEST, anvilUpdate, function (event) {
    // The native wrapper already skips canceled events; retain the guard for
    // direct calls/tests and never revive another mod's cancellation.
    if (event.isCanceled()) return;
    var menu = serverMenu(event.getPlayer());
    // Any new preview supersedes the previous ticket, including no-ops,
    // invalid inputs and enchantment operations that this script leaves alone.
    if (menu !== null) {
      pendingRefunds.remove(menu);
      pendingCharges.remove(menu);
    }
    var left = event.getLeft();
    if (left.isEmpty()) return;
    var right = event.getRight();
    var output;
    var used = 0;

    if (right.isEmpty()) {
      // Rename-only applies to any item, including stacked name tags.
      output = left.copy();
      if (!rename(output, event.getName())) return;
    } else {
      var rule = tools[id(left)];
      if (!rule || !left.isDamaged() || !left.isDamageableItem() || left.getCount() !== 1 ||
          right.has(components.STORED_ENCHANTMENTS) || id(left) === id(right)) return;
      var ingot = nuggetIngots[id(right)];
      var denominator;
      if (ingot) {
        if (!Item.exists(ingot) || !left.getItem().isValidRepairItem(left, Item.of(ingot))) return;
        denominator = rule.nugget;
      } else {
        if (!left.getItem().isValidRepairItem(left, right)) return;
        denominator = rule.whole;
      }

      var maximum = left.getMaxDamage();
      var damage = left.getDamageValue();
      if (maximum < 1 || damage < 1) return;
      // Round once per operation, DOWN, so small-durability tools (notably gold)
      // do not receive a large discount from rounding every nugget up. A stack
      // of denominator materials always restores maximum durability. Partial
      // operations lose less than one point; no extra components store fractions.
      used = Math.min(right.getCount(), Math.ceil(damage * denominator / maximum));
      if (used < 1) return;
      var restored = Math.floor(maximum * used / denominator);
      if (restored < 1) {
        // Possible only with externally reduced MAX_DAMAGE. Never consume
        // material for zero restoration or leave an earlier mod's result active.
        event.setCanceled(true);
        return;
      }
      output = left.copy();
      output.setDamageValue(Math.max(0, damage - restored));
      rename(output, event.getName());
    }

    // Copying preserves REPAIR_COST and every other unrelated component.
    // Returning an event output skips vanilla's prior-work escalation entirely.
    // LOWEST runs after pinned Fixed Anvil Repair Cost 4.0's NORMAL listener;
    // overwrite its result ONLY for the operations handled above.
    event.setOutput(output);
    event.setMaterialCost(used);
    event.setCost(levelCost);
    if (menu !== null) {
      // A Java list of stacks, not a JS object retaining an activation scope.
      pendingRefunds.put(menu, list.of(left.copy(), right.copy(), output.copy()));
    }
  });

  // Unlike NativeEvents' receiveCanceled=false wrapper, observe canceled XP
  // changes too, so a canceled deduction invalidates any earlier charge receipt.
  // Startup-only registration, on the same bus/signature as NativeEvents.
  neoForge.EVENT_BUS.addListener(priority.LOWEST, true, levelChange, function (event) {
    var player = event.getEntity();
    var menu = serverMenu(player);
    if (menu === null) return;
    pendingCharges.remove(menu);
    if (event.isCanceled() || event.getLevels() !== -levelCost ||
        player.getAbilities().instabuild || menu.getCost() !== levelCost ||
        pendingRefunds.get(menu) === null) return;
    // Observe before Player applies the delta; verify the actual level drop
    // at success, in case another same-priority XP listener subsequently vetoes it.
    pendingCharges.put(menu, list.of(player.experienceLevel));
  });

  NativeEvents.onEvent(priority.LOWEST, anvilRepair, function (event) {
    var player = event.getEntity();
    var menu = serverMenu(player);
    if (menu === null) return;
    // Consume the ticket FIRST: a second callback cannot refund the same pickup.
    var pending = pendingRefunds.remove(menu);
    var charge = pendingCharges.remove(menu);
    if (pending === null || charge === null || player.getAbilities().instabuild ||
        menu.getCost() !== levelCost || player.experienceLevel !== Number(charge.get(0)) - levelCost) return;
    if (!itemStack.matches(event.getLeft(), pending.get(0)) ||
        !itemStack.matches(event.getRight(), pending.get(1))) return;
    var output = event.getOutput();
    var expected = pending.get(2);
    // Shift-click can empty the transferred output stack before onTake fires.
    // Inputs and cost are still intact here; a nonempty output must also match.
    if (!output.isEmpty() && (!itemStack.isSameItemSameComponents(output, expected) ||
        output.getCount() > expected.getCount())) return;
    // Pinned NeoForge fires this event AFTER vanilla deducts levels and BEFORE
    // clearing inputs/cost. Restore one LEVEL, preserving the XP-bar fraction.
    // Client-side previews, creative pickups and unrelated operations never pay.
    player.giveExperienceLevels(levelCost);
  });
})();
