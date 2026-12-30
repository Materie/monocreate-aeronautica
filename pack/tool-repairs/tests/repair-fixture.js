// Original Materie/AI-assisted synthetic event contract, 2026-12-27/28; MIT.
// Shared Node/Rhino assertions. Java-backed shapes are supplied by RhinoRepairTest.
var repairAssertions = 0;
function repairCheck(ok, message) {
  repairAssertions++;
  if (!ok) throw new Error('Tool repair contract: ' + message);
}
function repairEqual(actual, expected, message) {
  repairCheck(actual === expected, message + ': expected ' + expected + ', got ' + actual);
}

// Node-only doubles; Rhino instead exercises Java Strings, methods, enums,
// component keys, registry IDs and a Consumer<Event> callback.
if (typeof bridge === 'undefined') {
  var repairKeys = { CUSTOM_NAME: 'custom_name', STORED_ENCHANTMENTS: 'stored_enchantments' };
  function RepairText(value) { this.value = value; }
  RepairText.prototype.getString = function () { return this.value; };
  RepairText.prototype.toString = function () { return this.value; };
  function RepairName(value) { this.value = value; }
  RepairName.prototype.toString = function () { return this.value; };
  RepairName.prototype.isBlank = function () {
    // Java Character.isWhitespace differs from JS \s for nonbreaking spaces.
    return /^[\u0009-\u000d\u001c-\u0020\u1680\u2000-\u2006\u2008-\u200a\u2028\u2029\u205f\u3000]*$/.test(this.value);
  };
  function RepairStack(id, maximum, damage, count, material) {
    this.id = id;
    this.maximum = maximum;
    this.damage = damage;
    this.count = count;
    this.material = material;
    this.components = {};
  }
  RepairStack.prototype.isEmpty = function () { return this.count < 1 || this.id === 'minecraft:air'; };
  RepairStack.prototype.isDamaged = function () { return this.isDamageableItem() && this.damage > 0; };
  RepairStack.prototype.isDamageableItem = function () { return this.maximum > 0 && !this.components.unbreakable; };
  RepairStack.prototype.getCount = function () { return this.count; };
  RepairStack.prototype.getMaxDamage = function () { return this.maximum; };
  RepairStack.prototype.getDamageValue = function () { return this.damage; };
  RepairStack.prototype.setDamageValue = function (value) { this.damage = value; };
  RepairStack.prototype.has = function (key) { return Object.prototype.hasOwnProperty.call(this.components, key); };
  RepairStack.prototype.set = function (key, value) { this.components[key] = value; };
  RepairStack.prototype.get = function (key) { return this.has(key) ? this.components[key] : null; };
  RepairStack.prototype.remove = function (key) { delete this.components[key]; };
  RepairStack.prototype.getItem = function () {
    var self = this;
    return {
      id: self.id,
      isValidRepairItem: function (left, right) {
        return (self.material || '').split(',').indexOf(right.id) !== -1;
      }
    };
  };
  RepairStack.prototype.getHoverName = function () {
    return this.get('custom_name') || new RepairText(this.id);
  };
  RepairStack.prototype.copy = function () {
    var result = new RepairStack(this.id, this.maximum, this.damage, this.count, this.material);
    Object.keys(this.components).forEach(function (key) { result.components[key] = this.components[key]; }, this);
    return result;
  };
  RepairStack.prototype.signature = function () {
    var self = this;
    return JSON.stringify([this.id, this.maximum, this.damage, this.count,
      Object.keys(this.components).sort().map(function (k) { return [k, String(self.components[k])]; })]);
  };
  function RepairMenu() { this.cost = 173; }
  RepairMenu.prototype.getCost = function () { return this.cost; };
  function RepairPlayer(levels, creative, clientSide) {
    this.experienceLevel = levels;
    this.experienceProgress = 0.375;
    this.totalExperience = 1234;
    this.refunds = 0;
    this.cancelCharges = false;
    this.cancelAfterChargeEvent = false;
    this.chargeOverride = null;
    this.containerMenu = new RepairMenu();
    this.abilities = { instabuild: creative };
    this.world = { isClientSide: function () { return clientSide; } };
    // Match KubeJS/Rhino: the level object shadows vanilla's level() method.
    this.level = this.world;
  }
  RepairPlayer.prototype.getAbilities = function () { return this.abilities; };
  RepairPlayer.prototype.level = function () { return this.world; };
  function RepairServerPlayer(levels, creative) {
    RepairPlayer.call(this, levels, creative, false);
  }
  RepairServerPlayer.prototype = Object.create(RepairPlayer.prototype);
  RepairServerPlayer.prototype.constructor = RepairServerPlayer;
  RepairPlayer.prototype.giveExperienceLevels = function (amount) {
    var event = new RepairLevelChange(this, amount);
    if (amount < 0 && this.cancelCharges) event.canceled = true;
    if (amount < 0 && this.chargeOverride !== null) event.levels = this.chargeOverride;
    repairNative.fire(event);
    if (event.isCanceled() || (amount < 0 && this.cancelAfterChargeEvent)) return;
    this.experienceLevel += event.getLevels();
    if (event.getLevels() > 0) this.refunds++;
  };
  function RepairWeakMap() { this.values = new WeakMap(); }
  RepairWeakMap.prototype.put = function (key, value) { this.values.set(key, value); };
  RepairWeakMap.prototype.remove = function (key) {
    var value = this.values.get(key);
    this.values.delete(key);
    return typeof value === 'undefined' ? null : value;
  };
  RepairWeakMap.prototype.get = function (key) {
    var value = this.values.get(key);
    return typeof value === 'undefined' ? null : value;
  };
  function RepairLevelChange(player, levels) {
    this.type = 'LevelChange'; this.player = player; this.levels = levels; this.canceled = false;
  }
  RepairLevelChange.prototype.getEntity = function () { return this.player; };
  RepairLevelChange.prototype.getLevels = function () { return this.levels; };
  RepairLevelChange.prototype.isCanceled = function () { return this.canceled; };
  function RepairEvent(left, right, name, player) {
    this.type = 'AnvilUpdateEvent';
    this.left = left; this.right = right;
    this.player = player || new RepairServerPlayer(20, false);
    this.name = name === null ? null : new RepairName(name);
    this.output = new RepairStack('fixture:existing_result', 0, 0, 1, '');
    this.cost = 173; this.materialCost = 7; this.canceled = false;
  }
  RepairEvent.prototype.getLeft = function () { return this.left; };
  RepairEvent.prototype.getRight = function () { return this.right; };
  RepairEvent.prototype.getName = function () { return this.name; };
  RepairEvent.prototype.getPlayer = function () { return this.player; };
  RepairEvent.prototype.getOutput = function () { return this.output; };
  RepairEvent.prototype.getCost = function () { return this.cost; };
  RepairEvent.prototype.getMaterialCost = function () { return this.materialCost; };
  RepairEvent.prototype.isCanceled = function () { return this.canceled; };
  RepairEvent.prototype.setOutput = function (v) { this.output = v; };
  RepairEvent.prototype.setCost = function (v) { this.cost = v; };
  RepairEvent.prototype.setMaterialCost = function (v) { this.materialCost = v; };
  RepairEvent.prototype.setCanceled = function (v) { this.canceled = v; };
  function RepairPickupEvent(player, left, right, output) {
    this.type = 'AnvilRepairEvent';
    this.player = player; this.left = left; this.right = right; this.output = output;
  }
  RepairPickupEvent.prototype.getEntity = function () { return this.player; };
  RepairPickupEvent.prototype.getLeft = function () { return this.left; };
  RepairPickupEvent.prototype.getRight = function () { return this.right; };
  RepairPickupEvent.prototype.getOutput = function () { return this.output; };
  var repairMissing = {};
  var repairNative = {
    listeners: [],
    onEvent: function (priority, type, listener) {
      repairEqual(priority, 'LOWEST', 'priority after existing NORMAL handler');
      repairCheck(type === 'AnvilUpdateEvent' || type === 'AnvilRepairEvent', 'native event type');
      this.listeners.push({ type: type, listener: listener });
    },
    addListener: function (priority, receiveCanceled, type, listener) {
      repairCheck(priority === 'LOWEST' && receiveCanceled === true, 'XP observer sees canceled changes');
      repairEqual(type, 'LevelChange', 'XP observer type');
      this.listeners.push({ type: type, listener: listener, receiveCanceled: receiveCanceled });
    },
    fire: function (event) {
      this.listeners.forEach(function (entry) {
        if (entry.type === event.type &&
            (entry.receiveCanceled || !event.isCanceled || !event.isCanceled())) entry.listener(event);
      });
    },
    size: function () { return this.listeners.length; }
  };
  var bridge = {
    keys: function () { return repairKeys; },
    nativeEvents: function () { return repairNative; },
    stack: function (id, max, damage, count, material) { return new RepairStack(id, max, damage, count, material); },
    event: function (left, right, name) { return new RepairEvent(left, right, name); },
    eventForPlayer: function (player, left, right, name) { return new RepairEvent(left, right, name, player); },
    player: function (levels, creative, clientSide) {
      return clientSide ? new RepairPlayer(levels, creative, true) : new RepairServerPlayer(levels, creative);
    },
    newMenu: function (player) { player.containerMenu = new RepairMenu(); return player.containerMenu; },
    foreignMenu: function () { return {}; },
    pickup: function (player, left, right, output) { return new RepairPickupEvent(player, left, right, output); },
    setCost: function (player, value) { player.containerMenu.cost = value; },
    exists: function (id) { return !repairMissing[id]; },
    setExists: function (id, exists) { repairMissing[id] = !exists; },
    item: function (id) { return new RepairStack(id, 0, 0, 1, ''); },
    text: function (value) { return new RepairText(value); },
    key: function (value) { return value; },
    classFor: function (name) {
      if (name === 'net.neoforged.bus.api.EventPriority') return { LOWEST: 'LOWEST' };
      if (name === 'net.neoforged.neoforge.event.AnvilUpdateEvent') return 'AnvilUpdateEvent';
      if (name === 'net.neoforged.neoforge.event.entity.player.AnvilRepairEvent') return 'AnvilRepairEvent';
      if (name === 'net.neoforged.neoforge.event.entity.player.PlayerXpEvent$LevelChange') return 'LevelChange';
      if (name === 'net.neoforged.neoforge.common.NeoForge') return { EVENT_BUS: repairNative };
      if (name === 'net.minecraft.world.inventory.AnvilMenu') return RepairMenu;
      if (name === 'net.minecraft.server.level.ServerPlayer') return RepairServerPlayer;
      if (name === 'java.util.WeakHashMap') return RepairWeakMap;
      if (name === 'java.util.List') {
        return { of: function (left, right, output) {
          var values = [left, right, output];
          return { get: function (index) { return values[index]; } };
        } };
      }
      if (name === 'net.minecraft.world.item.ItemStack') {
        return {
          matches: function (a, b) { return a.signature() === b.signature(); },
          isSameItemSameComponents: function (a, b) {
            var copy = a.copy();
            copy.count = b.count;
            return copy.signature() === b.signature();
          }
        };
      }
      if (name === 'net.minecraft.core.component.DataComponents') return repairKeys;
      if (name === 'net.minecraft.network.chat.Component') return { literal: this.text };
      if (name === 'net.minecraft.core.registries.BuiltInRegistries') {
        return { ITEM: { getKey: function (item) { return item.id; } } };
      }
      throw new Error('Unexpected Java class ' + name);
    }
  };
}
var Java = { loadClass: function (name) { return bridge.classFor(name); } };
var NativeEvents = bridge.nativeEvents();
var Item = {
  exists: function (id) { return bridge.exists(id); },
  of: function (id) { return bridge.item(id); }
};

function checkRepairPlayerMapping() {
  var assertions = 0;
  [false, true].forEach(function (clientSide) {
    var player = bridge.player(20, false, clientSide);
    repairCheck(typeof player.level === 'object', 'KubeJS level is an object property');
    var threw = false;
    try { player.level(); } catch (error) { threw = String(error).indexOf('level') !== -1; }
    repairCheck(threw, 'calling the mapped level property reproduces the runtime error');
    var serverPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer');
    repairEqual(player instanceof serverPlayer, !clientSide, 'physical side matches native player class');
    assertions += 3;
  });
  return assertions;
}

function checkToolRepairs() {
  var keys = bridge.keys();
  var prior = bridge.key('repair_cost');
  var enchants = bridge.key('enchantments');
  var custom = bridge.key('custom_data');
  var empty = function () { return bridge.stack('minecraft:air', 0, 0, 0, ''); };
  var material = function (id, count) { return bridge.stack(id, 0, 0, count, ''); };
  function eventFor(left, right, name) {
    return bridge.event(left, right, typeof name === 'undefined' ? null : name);
  }
  function fire(event) { NativeEvents.fire(event); return event; }
  function assertUnchanged(event, message) {
    var before = String(event.getOutput().signature());
    var cost = event.getCost(), used = event.getMaterialCost();
    fire(event);
    repairEqual(String(event.getOutput().signature()), before, message + ' output');
    repairEqual(event.getCost(), cost, message + ' cost');
    repairEqual(event.getMaterialCost(), used, message + ' materials');
  }
  repairEqual(NativeEvents.size(), 3, 'one update, charge and success listener');

  // Registry census: every explicitly admitted tool row, never suffix/tag guesses.
  var cases = [];
  function add(namespace, tiers, kinds, maximum) {
    tiers.forEach(function (tier) {
      kinds.forEach(function (kind) {
        cases.push({ id: namespace + ':' + tier + '_' + kind, kind: kind, maximum: maximum });
      });
    });
  }
  var standard = ['pickaxe', 'axe', 'sword', 'shovel', 'hoe'];
  add('minecraft', ['wooden', 'stone', 'iron', 'golden', 'diamond', 'netherite'], standard, 1561);
  add('create_ironworks', ['copper', 'brass', 'bronze', 'steel'], standard, 1476);
  add('create_ironworks', ['copper', 'brass', 'bronze', 'steel', 'iron', 'gold', 'diamond', 'netherite'],
    ['paxel'], 250);
  add('deeperdarker', ['resonarium', 'warden'], standard, 2519);
  var whole = { pickaxe: 2, axe: 2, sword: 2, paxel: 3, shovel: 1, hoe: 1 };
  var nuggets = { pickaxe: 18, axe: 18, sword: 14, paxel: 27, shovel: 5, hoe: 9 };
  cases.forEach(function (test) {
    // A matching fixture predicate exercises existing-material delegation, not
    // an invented claim that every real tier uses iron.
    var left = bridge.stack(test.id, test.maximum, test.maximum - 1, 1, 'fixture:original_material');
    left.set(prior, 127); left.set(enchants, 'sharpness=5;unbreaking=3');
    left.set(custom, 'owner=test;marker=preserved');
    left.set(keys.CUSTOM_NAME, bridge.text('Kept name'));
    var before = String(left.signature());
    var right = material('fixture:original_material', 64);
    var rightBefore = String(right.signature());
    var event = fire(eventFor(left, right));
    repairEqual(event.getOutput().getDamageValue(), 0, test.id + ' full repair');
    repairEqual(event.getMaterialCost(), whole[test.kind], test.id + ' whole-material bill');
    repairEqual(event.getCost(), 1, test.id + ' flat minimum XP');
    repairEqual(Number(event.getOutput().get(prior)), 127, test.id + ' preserve prior-work data');
    repairEqual(String(event.getOutput().get(enchants)), 'sharpness=5;unbreaking=3', 'preserve enchantments');
    repairEqual(String(event.getOutput().get(custom)), 'owner=test;marker=preserved', 'preserve custom data');
    repairEqual(String(event.getOutput().getHoverName().getString()), 'Kept name', 'preserve custom name');
    repairEqual(String(left.signature()), before, 'input not mutated');
    repairEqual(String(right.signature()), rightBefore, 'right input not mutated during calculation');
  });
  repairEqual(cases.length, 68, 'explicit tool census');

  var metals = [
    ['minecraft:iron', 'minecraft:iron_ingot', 'minecraft:iron_nugget'],
    ['minecraft:golden', 'minecraft:gold_ingot', 'minecraft:gold_nugget'],
    ['create_ironworks:copper', 'minecraft:copper_ingot', 'create:copper_nugget'],
    ['create_ironworks:brass', 'create:brass_ingot', 'create:brass_nugget'],
    ['create_ironworks:bronze', 'create_ironworks:bronze_ingot', 'create_ironworks:bronze_nugget'],
    ['create_ironworks:steel', 'create_ironworks:steel_ingot', 'create_ironworks:steel_nugget']
  ];
  metals.forEach(function (metal) {
    standard.concat(['paxel']).forEach(function (kind) {
      var prefix = kind === 'paxel' && metal[0].indexOf('minecraft:') === 0
        ? 'create_ironworks:' + (metal[0] === 'minecraft:golden' ? 'gold' : 'iron') : metal[0];
      var maximum = metal[0] === 'minecraft:golden' ? 32 : 250;
      var left = bridge.stack(prefix + '_' + kind, maximum, maximum - 1, 1, metal[1]);
      var event = fire(eventFor(left, material(metal[2], 64), 'Repaired'));
      repairEqual(event.getOutput().getDamageValue(), 0, metal[2] + ' full ' + kind);
      repairEqual(event.getMaterialCost(), nuggets[kind], metal[2] + ' exact near-broken ' + kind + ' bill');
      repairEqual(event.getCost(), 1, 'nugget batch plus rename costs one');
      repairEqual(String(event.getOutput().getHoverName().getString()), 'Repaired', 'rename alongside nuggets');
      metals.forEach(function (wrong) {
        if (wrong[2] !== metal[2]) {
          assertUnchanged(eventFor(left, material(wrong[2], 64)), 'wrong-metal ' + wrong[2]);
        }
      });
    });
  });

  // Exhaustive durability arithmetic over representative real tier maxima.
  [32, 59, 131, 144, 240, 250, 1476, 1561, 2031, 2519].forEach(function (maximum) {
    ['pickaxe', 'axe', 'sword', 'paxel', 'shovel', 'hoe'].forEach(function (kind) {
      var id = kind === 'paxel' ? 'create_ironworks:iron_paxel' : 'minecraft:iron_' + kind;
      var left = bridge.stack(id, maximum, maximum - 1, 1, 'minecraft:iron_ingot');
      for (var count = 1; count <= nuggets[kind] + 1; count++) {
        var event = fire(eventFor(left, material('minecraft:iron_nugget', count)));
        var used = Math.min(count, Math.ceil((maximum - 1) * nuggets[kind] / maximum));
        repairEqual(event.getMaterialCost(), used, 'bounded nugget consumption');
        repairEqual(event.getOutput().getDamageValue(),
          Math.max(0, maximum - 1 - Math.floor(maximum * used / nuggets[kind])), 'batch rounding');
        repairEqual(event.getCost(), 1, 'partial batch flat XP');
      }
      [1, Math.floor(maximum / 2), maximum - 1].forEach(function (damage) {
        var damaged = bridge.stack(id, maximum, damage, 1, 'minecraft:iron_ingot');
        var event = fire(eventFor(damaged, material('minecraft:iron_nugget', 64)));
        repairEqual(event.getOutput().getDamageValue(), 0, 'surplus repairs fully');
        repairEqual(event.getMaterialCost(), Math.ceil(damage * nuggets[kind] / maximum), 'minimal required inputs');
      });
    });
  });

  var ironPick = function (damage) {
    return bridge.stack('minecraft:iron_pickaxe', 250, damage, 1, 'minecraft:iron_ingot');
  };
  var partial = fire(eventFor(ironPick(249), material('minecraft:iron_ingot', 1)));
  repairEqual(partial.getOutput().getDamageValue(), 124, 'one ingot partial repair');
  repairEqual(partial.getMaterialCost(), 1, 'partial ingot consumption');
  // Model pickup's consumption separately: no input mutation during preview.
  var stack = material('minecraft:iron_nugget', 64);
  var batch = fire(eventFor(ironPick(249), stack));
  repairEqual(stack.getCount() - batch.getMaterialCost(), 46, 'surplus stack retains 46 nuggets at pickup');

  // Reduced MAX_DAMAGE cannot yield a material-consuming zero-durability repair.
  var tiny = bridge.stack('minecraft:iron_sword', 2, 1, 1, 'minecraft:iron_ingot');
  var tooSmall = fire(eventFor(tiny, material('minecraft:iron_nugget', 1)));
  repairCheck(tooSmall.isCanceled(), 'zero-restoration custom-max-damage batch canceled');
  var enough = fire(eventFor(tiny, material('minecraft:iron_nugget', 7)));
  repairEqual(enough.getOutput().getDamageValue(), 0, 'low durability batch repairs');
  repairEqual(enough.getMaterialCost(), 7, 'low durability requires enough nuggets');

  // Rename-only accepts arbitrary/stacked items and does not erase prior work.
  ['minecraft:diamond_shovel', 'minecraft:name_tag', 'minecraft:diamond_chestplate', 'fixture:personal_item'].forEach(function (id) {
    var left = bridge.stack(id, 0, 0, 64, '');
    left.set(prior, 2047); left.set(custom, 'opaque');
    var event = fire(eventFor(left, empty(), ' New name '));
    repairEqual(event.getCost(), 1, 'rename-only minimum');
    repairEqual(event.getMaterialCost(), 0, 'rename-only has no right input');
    repairEqual(event.getOutput().getCount(), 64, 'stack count preserved');
    repairEqual(String(event.getOutput().getHoverName().getString()), ' New name ', 'meaningful spaces preserved');
    repairEqual(Number(event.getOutput().get(prior)), 2047, 'rename keeps existing penalty data');
    repairEqual(String(event.getOutput().get(custom)), 'opaque', 'rename keeps other components');
    var noName = fire(eventFor(event.getOutput(), empty(), ' \t\n'));
    repairCheck(!noName.getOutput().has(keys.CUSTOM_NAME), 'blank clears existing custom name');
    repairEqual(noName.getCost(), 1, 'clearing name minimum');
    assertUnchanged(eventFor(event.getOutput(), empty(), ' New name '), 'unchanged name');
    assertUnchanged(eventFor(left, empty(), null), 'null name');
    assertUnchanged(eventFor(left, empty(), ''), 'empty name without custom name');
    assertUnchanged(eventFor(left, empty(), id), 'default display name is no-op');
  });
  var named = ironPick(249);
  named.set(keys.CUSTOM_NAME, bridge.text('Remove me'));
  var cleared = fire(eventFor(named, material('minecraft:iron_ingot', 2), ''));
  repairCheck(!cleared.getOutput().has(keys.CUSTOM_NAME), 'repair plus name clearing');
  repairEqual(cleared.getCost(), 1, 'repair plus clearing has no surcharge');
  var unicodeBlank = fire(eventFor(named, empty(), '\u2003'));
  repairCheck(!unicodeBlank.getOutput().has(keys.CUSTOM_NAME), 'Java Unicode whitespace clears name');
  var nonbreaking = fire(eventFor(named, empty(), '\u00a0'));
  repairEqual(String(nonbreaking.getOutput().getHoverName().getString()), '\u00a0', 'nonbreaking space is not Java blank');
  var repeated = named;
  repeated.set(prior, 32767);
  for (var repeat = 0; repeat < 10; repeat++) {
    repeated.setDamageValue(249);
    var again = fire(eventFor(repeated, material('minecraft:iron_ingot', 2), 'Again ' + repeat));
    repairEqual(again.getCost(), 1, 'repeated repair/rename never escalates XP');
    repairEqual(Number(again.getOutput().get(prior)), 32767, 'repeated repair does not change stored prior work');
    repeated = again.getOutput();
  }

  assertUnchanged(eventFor(empty(), material('minecraft:iron_ingot', 2), 'Name'), 'empty left');
  assertUnchanged(eventFor(ironPick(0), material('minecraft:iron_ingot', 2), 'Name'), 'undamaged with material');
  assertUnchanged(eventFor(ironPick(249), material('minecraft:diamond', 2)), 'wrong whole material');
  assertUnchanged(eventFor(ironPick(249), ironPick(100), 'Name'), 'item-to-item repair');
  assertUnchanged(eventFor(ironPick(249), material('minecraft:enchanted_book', 1), 'Name'), 'enchanted book');
  var decorated = material('minecraft:iron_ingot', 2);
  decorated.set(keys.STORED_ENCHANTMENTS, 'stored');
  assertUnchanged(eventFor(ironPick(249), decorated), 'stored-enchantment input');
  ['create_ironworks:iron_hammer', 'fixture:iron_pickaxe', 'minecraft:diamond_chestplate',
    'minecraft:bow', 'farmersdelight:iron_knife'].forEach(function (id) {
    assertUnchanged(eventFor(bridge.stack(id, 250, 249, 1, 'minecraft:iron_ingot'),
      material('minecraft:iron_ingot', 64)), 'unclassified ' + id);
  });
  var unbreakable = ironPick(249);
  unbreakable.set(bridge.key('unbreakable'), true);
  assertUnchanged(eventFor(unbreakable, material('minecraft:iron_ingot', 2)), 'unbreakable');
  var stacked = bridge.stack('minecraft:iron_pickaxe', 250, 249, 2, 'minecraft:iron_ingot');
  assertUnchanged(eventFor(stacked, material('minecraft:iron_ingot', 2)), 'invalid stacked tools');
  bridge.setExists('minecraft:iron_ingot', false);
  assertUnchanged(eventFor(ironPick(249), material('minecraft:iron_nugget', 64)), 'absent mapped ingot');
  bridge.setExists('minecraft:iron_ingot', true);
  var diamond = bridge.stack('minecraft:diamond_shovel', 1561, 1560, 1, 'minecraft:diamond');
  var repairedDiamond = fire(eventFor(diamond, material('minecraft:diamond', 1)));
  repairEqual(repairedDiamond.getOutput().getDamageValue(), 0, 'diamond uses one whole diamond');
  ['minecraft:iron_nugget', 'minecraft:gold_nugget', 'create:brass_nugget',
    'fixture:diamond_fragment', 'fixture:diamond_nugget'].forEach(function (id) {
    assertUnchanged(eventFor(diamond, material(id, 64)), 'no diamond fractions ' + id);
  });
  var canceled = eventFor(ironPick(249), material('minecraft:iron_ingot', 2));
  canceled.setCanceled(true);
  assertUnchanged(canceled, 'cancellation respected');

  // Startup scope is registered once, not by a reloadable recipe/server event.
  repairEqual(NativeEvents.size(), 3, 'no callback multiplication during events');
  return repairAssertions;
}

function checkRepairRefunds() {
  var start = repairAssertions;
  function empty() { return bridge.stack('minecraft:air', 0, 0, 0, ''); }
  function ingots(count) { return bridge.stack('minecraft:iron_ingot', 0, 0, count, ''); }
  function pick(damage) { return bridge.stack('minecraft:iron_pickaxe', 250, damage, 1, 'minecraft:iron_ingot'); }
  function preview(player, left, right, name) {
    var event = bridge.eventForPlayer(player, left, right, name === undefined ? null : name);
    NativeEvents.fire(event);
    // Model CommonHooks applying the preview cost to the active menu.
    bridge.setCost(player, event.getCost());
    return event;
  }
  function success(player, event, output) {
    var pickup = bridge.pickup(player, event.getLeft(), event.getRight(),
      output === undefined ? event.getOutput() : output);
    NativeEvents.fire(pickup);
    return pickup;
  }
  function take(player, event, output) {
    // Model the inspected mayPickup -> deduction -> onAnvilRepair order.
    if (event.isCanceled() || event.getCost() <= 0 ||
        (!player.getAbilities().instabuild && player.experienceLevel < event.getCost())) return null;
    if (!player.getAbilities().instabuild) player.giveExperienceLevels(-event.getCost());
    return success(player, event, output);
  }
  // Reported crash: putting a wooden hoe into the anvil, before any repair.
  [false, true].forEach(function (clientSide) {
    var player = bridge.player(1, false, clientSide);
    var hoe = bridge.stack('minecraft:wooden_hoe', 59, 0, 1, 'minecraft:oak_planks');
    var event = preview(player, hoe, empty());
    repairEqual(event.getCost(), 173, 'wooden hoe insertion leaves earlier preview unchanged');
    repairEqual(player.refunds, 0, 'wooden hoe insertion cannot grant XP');
    var renamedHoe = preview(player, hoe, empty(), 'Garden hoe');
    repairEqual(String(renamedHoe.getOutput().getHoverName().getString()), 'Garden hoe',
      'wooden hoe client/server rename preview works with mapped level');
    if (!clientSide) {
      take(player, renamedHoe);
      repairEqual(player.experienceLevel, 1, 'wooden hoe rename refunds deposit on server');
    }
    var damaged = bridge.stack('minecraft:wooden_hoe', 59, 58, 1, 'minecraft:oak_planks');
    var repairedHoe = preview(player, damaged, bridge.item('minecraft:oak_planks'));
    repairEqual(repairedHoe.getOutput().getDamageValue(), 0, 'wooden hoe repairs with one plank');
    repairEqual(repairedHoe.getMaterialCost(), 1, 'wooden hoe repair consumes one plank');
    if (!clientSide) {
      take(player, repairedHoe, empty());
      repairEqual(player.experienceLevel, 1, 'wooden hoe shift-click repair refunds once');
    } else {
      success(player, repairedHoe);
      repairEqual(player.refunds, 0, 'mapped client player cannot receive a refund');
    }
  });
  [1, 2, 30, 100].forEach(function (levels) {
    var player = bridge.player(levels, false, false);
    var event = preview(player, pick(249), ingots(64), 'Refunded repair');
    repairEqual(player.experienceLevel, levels, 'preview never refunds/charges');
    repairEqual(player.refunds, 0, 'preview has no positive XP grant');
    repairEqual(event.getCost(), 1, 'one-level deposit remains visible');
    var pickup = take(player, event);
    repairCheck(pickup !== null, 'player with one or more levels can take');
    repairEqual(player.experienceLevel, levels, 'successful repair has zero net level cost');
    repairEqual(player.refunds, 1, 'one refund per successful repair');
    repairEqual(player.experienceProgress, 0.375, 'XP-bar fraction preserved');
    repairEqual(player.totalExperience, 1234, 'total-experience counter preserved');
    NativeEvents.fire(pickup);
    repairEqual(player.refunds, 1, 'duplicate pickup event cannot refund twice');
    repairEqual(player.experienceLevel, levels, 'duplicate does not generate XP');
  });
  var zero = bridge.player(0, false, false);
  var zeroPreview = preview(zero, pick(249), ingots(2));
  repairEqual(take(zero, zeroPreview), null, 'zero-level survival player remains blocked');
  repairEqual(zero.experienceLevel, 0, 'blocked pickup receives no level');
  repairEqual(zero.refunds, 0, 'no refund before success');

  ['normal pickup', 'shift-click emptied output'].forEach(function (mode) {
    var player = bridge.player(1, false, false);
    var output;
    var event = preview(player, pick(249), ingots(2));
    if (mode.indexOf('shift-click') === 0) output = empty();
    take(player, event, output);
    repairEqual(player.experienceLevel, 1, mode + ' restores deposit');
    repairEqual(player.refunds, 1, mode + ' refunds exactly once');
  });
  // Rename-only, clearing and nugget repairs use the same success path.
  var tags = bridge.stack('minecraft:name_tag', 0, 0, 64, '');
  var renamePlayer = bridge.player(1, false, false);
  var renamed = preview(renamePlayer, tags, empty(), 'Batch name');
  take(renamePlayer, renamed);
  repairEqual(renamePlayer.experienceLevel, 1, 'stacked renaming net zero');
  var partialTagsPlayer = bridge.player(1, false, false);
  var partialTags = preview(partialTagsPlayer, tags, empty(), 'Batch name');
  var remainingTags = bridge.stack('minecraft:name_tag', 0, 0, 32, '');
  remainingTags.set(bridge.keys().CUSTOM_NAME, bridge.text('Batch name'));
  take(partialTagsPlayer, partialTags, remainingTags);
  repairEqual(partialTagsPlayer.refunds, 1, 'partial shift-click output matches components, not original count');
  var cleared = preview(renamePlayer, renamed.getOutput(), empty(), '');
  take(renamePlayer, cleared, empty());
  repairEqual(renamePlayer.refunds, 2, 'clearing name refunds after take');
  var nuggetPlayer = bridge.player(1, false, false);
  var sword = bridge.stack('minecraft:iron_sword', 250, 249, 1, 'minecraft:iron_ingot');
  var nuggetEvent = preview(nuggetPlayer, sword,
    bridge.stack('minecraft:iron_nugget', 0, 0, 14, ''), 'Sword');
  take(nuggetPlayer, nuggetEvent);
  repairEqual(nuggetPlayer.experienceLevel, 1, 'nugget repairs net zero');
  repairEqual(nuggetEvent.getMaterialCost(), 14, 'XP refund does not alter material bill');

  // No creative grants and no client-side grants, including integrated clients.
  var creative = bridge.player(0, true, false);
  take(creative, preview(creative, pick(249), ingots(2)));
  repairEqual(creative.experienceLevel, 0, 'creative never gains refunded XP');
  repairEqual(creative.refunds, 0, 'creative was not charged, so no refund');
  var client = bridge.player(20, false, true);
  success(client, preview(client, pick(249), ingots(2)));
  repairEqual(client.experienceLevel, 20, 'client callback never changes levels');
  repairEqual(client.refunds, 0, 'refund is server-only');
  var changedMode = bridge.player(1, false, false);
  var modeEvent = preview(changedMode, pick(249), ingots(2));
  changedMode.getAbilities().instabuild = true;
  take(changedMode, modeEvent);
  repairEqual(changedMode.refunds, 0, 'switching to creative before take cannot grant XP');
  var lateCreative = bridge.player(1, false, false);
  var lateCreativeEvent = preview(lateCreative, pick(249), ingots(2));
  lateCreative.giveExperienceLevels(-1);
  lateCreative.getAbilities().instabuild = true;
  success(lateCreative, lateCreativeEvent);
  repairEqual(lateCreative.refunds, 0, 'creative guard also suppresses a recorded charge receipt');
  ['canceled deduction', 'late canceled deduction', 'zero deduction', 'modified deduction'].forEach(function (mode) {
    var player = bridge.player(20, false, false);
    var event = preview(player, pick(249), ingots(2));
    // An unrelated earlier level change must not survive a canceled onTake debit.
    player.giveExperienceLevels(-1);
    if (mode === 'canceled deduction') player.cancelCharges = true;
    if (mode === 'late canceled deduction') player.cancelAfterChargeEvent = true;
    if (mode === 'zero deduction') player.chargeOverride = 0;
    if (mode === 'modified deduction') player.chargeOverride = -2;
    take(player, event);
    repairEqual(player.refunds, 0, mode + ' cannot mint a refund');
    repairEqual(player.experienceLevel, mode === 'modified deduction' ? 17 : 19, mode + ' respects XP hook');
  });
  var gained = bridge.player(1, false, false);
  var gainedEvent = preview(gained, pick(249), ingots(2));
  gained.giveExperienceLevels(3);
  take(gained, gainedEvent);
  repairEqual(gained.experienceLevel, 4, 'gaining levels after preview does not lose refund');
  repairEqual(gained.refunds, 2, 'fixture XP grant plus one genuine refund');

  // Each new preview invalidates its predecessor, even when it falls through.
  [
    function (p) { return preview(p, pick(249), ingots(0)); },
    function (p) { return preview(p, pick(0), ingots(2)); },
    function (p) { return preview(p, pick(249), bridge.stack('minecraft:enchanted_book', 0, 0, 1, '')); },
    function (p) { return preview(p, pick(249), pick(100)); },
    function (p) { return preview(p, empty(), empty()); }
  ].forEach(function (supersede) {
    var player = bridge.player(20, false, false);
    var old = preview(player, pick(249), ingots(2));
    player.giveExperienceLevels(-1);
    supersede(player);
    bridge.setCost(player, 1);
    success(player, old); // a stale/forged success must not mint a refund
    repairEqual(player.refunds, 0, 'invalid/no-op/unrelated preview discards old refund ticket');
  });
  var canceledPlayer = bridge.player(20, false, false);
  var canceled = bridge.eventForPlayer(canceledPlayer, pick(249), ingots(2), null);
  canceled.setCanceled(true);
  NativeEvents.fire(canceled);
  bridge.setCost(canceledPlayer, 1);
  success(canceledPlayer, canceled);
  repairEqual(canceledPlayer.refunds, 0, 'canceled preview never records a refundable operation');
  var untracked = bridge.player(20, false, false);
  var noPreview = bridge.eventForPlayer(untracked, pick(249), ingots(2), null);
  bridge.setCost(untracked, 1);
  success(untracked, noPreview);
  repairEqual(untracked.refunds, 0, 'untracked one-level operation is not refunded');

  // Costs/inputs/output must still agree with the recorded covered preview.
  ['cost', 'left', 'right', 'output', 'output name', 'output count'].forEach(function (mismatch) {
    var player = bridge.player(20, false, false);
    var event = preview(player, pick(249), ingots(2));
    player.giveExperienceLevels(-1);
    if (mismatch === 'cost') bridge.setCost(player, 3);
    var actualOutput = event.getOutput().copy();
    if (mismatch === 'output') actualOutput = pick(200);
    if (mismatch === 'output name') actualOutput.set(bridge.keys().CUSTOM_NAME, bridge.text('Unexpected'));
    if (mismatch === 'output count') actualOutput = bridge.stack('minecraft:iron_pickaxe', 250, 0, 2, 'minecraft:iron_ingot');
    var pickup = bridge.pickup(player,
      mismatch === 'left' ? pick(248) : event.getLeft(),
      mismatch === 'right' ? ingots(3) : event.getRight(),
      actualOutput);
    NativeEvents.fire(pickup);
    repairEqual(player.refunds, 0, 'changed ' + mismatch + ' is not refunded');
    bridge.setCost(player, 1);
    success(player, event);
    repairEqual(player.refunds, 0, 'rejected ticket is consumed, not reusable');
  });
  var reopened = bridge.player(20, false, false);
  var staleMenu = preview(reopened, pick(249), ingots(2));
  reopened.giveExperienceLevels(-1);
  bridge.newMenu(reopened);
  bridge.setCost(reopened, 1);
  success(reopened, staleMenu);
  repairEqual(reopened.refunds, 0, 'closed/reopened menu cannot use previous ticket');
  var foreign = bridge.player(20, false, false);
  foreign.containerMenu = bridge.foreignMenu();
  var foreignEvent = bridge.eventForPlayer(foreign, pick(249), ingots(2), null);
  NativeEvents.fire(foreignEvent);
  success(foreign, foreignEvent);
  repairEqual(foreign.refunds, 0, 'non-anvil menu cannot refund');

  // Two players/menus cannot consume each other's operation, and a new real
  // operation can refund again without retaining the previous success ticket.
  var alice = bridge.player(1, false, false), bob = bridge.player(1, false, false);
  var aliceEvent = preview(alice, pick(249), ingots(2));
  var bobEvent = preview(bob, sword, bridge.stack('minecraft:iron_nugget', 0, 0, 14, ''));
  take(alice, aliceEvent);
  take(bob, bobEvent);
  repairEqual(alice.refunds, 1, 'first player refund isolated');
  repairEqual(bob.refunds, 1, 'second player refund isolated');
  for (var i = 0; i < 10; i++) take(alice, preview(alice, pick(249), ingots(2), 'Repeat ' + i));
  repairEqual(alice.experienceLevel, 1, 'repeated deposits never drain or mint levels');
  repairEqual(alice.refunds, 11, 'each separate successful operation refunds once');
  repairEqual(NativeEvents.size(), 3, 'refund tests do not register extra listeners');
  return repairAssertions - start;
}
