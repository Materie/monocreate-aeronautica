// Synthetic API contract, not Minecraft gameplay or visual acceptance.
var hatChecks = 0;
function hatAssert(value, message) {
  hatChecks++;
  if (!value) throw new Error(message);
}
function optional(value) { return { orElse: function (fallback) { return value == null ? fallback : value; } }; }
function ServerPlayer() {
  this.inventory = null;
  this.level = 'level';
  this.getId = function () { return 42; };
}
var registration, effectCallback, initCallback, postInitCallback, registryCallback, recipe;
var itemsRegistered = false;
var rendererSupplier, rendererCalls = [], poseCalls = [];
var nativeLoads = [];
var fakeClasses = {
  'net.minecraft.core.registries.BuiltInRegistries': {
    ITEM: { getKey: function (item) { return item; } },
    MOB_EFFECT: { getKey: function (effect) { return effect; } }
  },
  'top.theillusivec4.curios.api.CuriosApi': {
    getCuriosInventory: function (player) { return optional(player.inventory); }
  },
  'net.neoforged.neoforge.event.entity.living.MobEffectEvent$Applicable': 'applicable',
  'net.neoforged.neoforge.event.entity.living.MobEffectEvent$Applicable$Result': { DO_NOT_APPLY: 'deny' },
  'net.neoforged.bus.api.EventPriority': { LOWEST: 'lowest' },
  'net.minecraft.server.level.ServerPlayer': ServerPlayer,
  'top.theillusivec4.curios.api.client.CuriosRendererRegistry': {
    register: function (item, supplier) {
      hatAssert(item === 'kubejs:red_white_hat', 'renderer item');
      rendererSupplier = supplier;
    }
  },
  'top.theillusivec4.curios.api.client.ICurioRenderer': 'renderer interface',
  'net.minecraft.client.Minecraft': { getInstance: function () {
    return { getItemRenderer: function () {
      return { renderStatic: function () {
        rendererCalls.push(Array.prototype.slice.call(arguments));
        if (failRender) throw new Error('synthetic renderer failure');
      } };
    } };
  } },
  'net.minecraft.client.renderer.entity.layers.CustomHeadLayer': { translateToHead: function (pose, villager) {
    hatAssert(!villager, 'player head transform');
    poseCalls.push('head');
  } },
  'net.minecraft.world.item.ItemDisplayContext': { HEAD: 'head context' },
  'net.minecraft.client.renderer.texture.OverlayTexture': { NO_OVERLAY: 123 }
};
var failRender = false;
var Java = {
  loadClass: function (name) {
    nativeLoads.push(name);
    if (!(name in fakeClasses)) throw new Error('Unexpected class: ' + name);
    return fakeClasses[name];
  },
  cast: function (type, fn) { return { render: fn }; }
};
var StartupEvents = {
  registry: function (kind, fn) {
    hatAssert(kind === 'item', 'only item registry');
    registryCallback = function () { fn({ create: function (id) {
      registration = { id: id, tags: [] };
      var builder = {};
      ['displayName', 'maxStackSize', 'parentModel', 'tooltip'].forEach(function (key) {
        builder[key] = function (value) { registration[key] = value; return builder; };
      });
      builder.tag = function (tag) { registration.tags.push(tag); return builder; };
      return builder;
    } }); };
  },
  init: function (fn) { initCallback = fn; },
  postInit: function (fn) { postInitCallback = fn; }
};
var NativeEvents = { onEvent: function (priority, type, fn) {
  hatAssert(priority === 'lowest' && type === 'applicable', 'exact native hook');
  hatAssert(!effectCallback, 'single effect hook');
  effectCallback = fn;
} };
var Platform = { isClientEnvironment: function () { return clientSide; } };
var Text = { gray: function (value) { return value; } };
var Item = { of: function (id) {
  if (!itemsRegistered) throw new Error('Item with ID ' + id + ' does not exist!');
  return { getItem: function () { return id; } };
} };
var ServerEvents = { recipes: function (fn) { fn({ shaped: function (output, pattern, ingredients) {
  hatAssert(!recipe, 'one recipe');
  recipe = { output: output, pattern: pattern, ingredients: ingredients };
  return { id: function (id) { recipe.id = id; } };
} }); } };
function stack(id) {
  return { isEmpty: function () { return id === 'minecraft:air'; }, getItem: function () { return id; } };
}
function inventory(main, cosmetic, active, hasCosmetic, slotName) {
  var handler = function (items) {
    return { getStackInSlot: function (i) { return stack(items[i]); } };
  };
  var head = {
    getStacks: function () { return handler(main); },
    getCosmeticStacks: function () { return handler(cosmetic); },
    getSlots: function () { return main.length; },
    hasCosmetic: function () { return hasCosmetic; }
  };
  return {
    getStacksHandler: function (slot) {
      hatAssert(slot === 'head', 'only head slot queried');
      return optional(slotName === 'head' ? head : null);
    },
    isSlotActive: function (slot, i) { return active[i]; }
  };
}
function applyEffect(player, id, initial) {
  var event = {
    result: initial,
    getEntity: function () { return player; },
    getEffectInstance: function () { return { getEffect: function () {
      return { value: function () { return id; } };
    } }; },
    setResult: function (result) { this.result = result; }
  };
  effectCallback(event);
  return event.result;
}
function makeHatContext(player) {
  return { entity: function () { return player; } };
}
function checkHat() {
  // Pinned KubeJS posts init in its constructor, before registry events.
  // postInit runs in the enqueued FMLLoadCompleteEvent work.
  hatAssert(!registration && !itemsRegistered && !rendererSupplier, 'startup defers item/renderer work');
  if (initCallback) initCallback();
  hatAssert(!rendererSupplier, 'no renderer item lookup before registration');
  registryCallback();
  itemsRegistered = true;
  hatAssert(!rendererSupplier, 'renderer waits until postInit');
  if (postInitCallback) postInitCallback();
  var id = 'kubejs:red_white_hat', air = 'minecraft:air', other = 'artifacts:night_vision_goggles';
  hatAssert(registration.id === id && registration.maxStackSize === 1, 'unstackable registered hat');
  hatAssert(registration.displayName === 'Red & White Hat', 'display name');
  hatAssert(registration.parentModel === 'kubejs:item/red_white_hat_model', 'no recursive parent model');
  hatAssert(registration.tags.join(',') === 'curios:head,eclipticseasons:heat_protective_helmets', 'slot and heat tags');
  hatAssert(recipe.output === id && recipe.id === id, 'exact recipe result/id');
  hatAssert(recipe.pattern.join('|') === ' L |LLL|   ' && recipe.ingredients.L === 'minecraft:leather', 'four leather recipe');
  var player = new ServerPlayer();
  var heat = 'eclipticseasons:heat_stroke';
  hatAssert(applyEffect(player, heat, 'default') === 'default', 'no Curios capability');
  var cases = [
    [[id], [air], [true], true, 'head', true],
    [[other], [id], [true], true, 'head', true],
    [[air, id], [air, air], [true, true], true, 'head', true],
    [[air], [id], [true], true, 'head', true],
    [[air], [id], [true], false, 'head', false],
    [[id], [air], [false], true, 'head', false],
    [[other], [air], [true], true, 'head', false],
    [[id], [air], [true], true, 'necklace', false]
  ];
  cases.forEach(function (c) {
    player.inventory = inventory(c[0], c[1], c[2], c[3], c[4]);
    ['default', 'apply', 'deny'].forEach(function (initial) {
      hatAssert(applyEffect(player, heat, initial) === (c[5] ? 'deny' : initial), 'equipped-only heat protection');
      ['minecraft:poison', 'minecraft:slowness', 'fixture:heat_stroke'].forEach(function (effect) {
        hatAssert(applyEffect(player, effect, initial) === initial, 'unrelated effect preserved');
      });
    });
  });
  hatAssert(applyEffect({}, heat, 'default') === 'default', 'non-player/client entity ignored');
  // Unequipping must immediately stop protection; no cached or timed resistance.
  player.inventory = inventory([id], [air], [true], true, 'head');
  hatAssert(applyEffect(player, heat, 'default') === 'deny', 'equip');
  player.inventory = inventory([air], [air], [true], true, 'head');
  hatAssert(applyEffect(player, heat, 'default') === 'default', 'unequip');
  if (!clientSide) {
    hatAssert(!initCallback && !postInitCallback && !rendererSupplier, 'dedicated has no renderer hook');
    hatAssert(!nativeLoads.some(function (name) {
      return name.indexOf('net.minecraft.client.') === 0 || name.indexOf('.api.client.') > 0;
    }), 'dedicated loads no client classes');
  } else {
    hatAssert(!initCallback && !!postInitCallback && !!rendererSupplier, 'renderer registered after items, before layer loading');
    var renderer = rendererSupplier();
    var poses = {
      pushPose: function () { poseCalls.push('push'); },
      popPose: function () { poseCalls.push('pop'); }
    };
    var parent = { getModel: function () { return { getHead: function () {
      return { translateAndRotate: function () { poseCalls.push('rotate'); } };
    } }; } };
    var context = makeHatContext(player);
    renderer.render('stack', context, poses, parent, 'buffers', 157, 0, 0, 0, 0, 0, 0);
    hatAssert(poseCalls.join(',') === 'push,rotate,head,pop', 'head follows animated player model');
    hatAssert(rendererCalls[0].join('|') === 'stack|head context|157|123|[object Object]|buffers|level|42', 'HEAD context, lighting and level');
    failRender = true;
    try {
      renderer.render('stack', context, poses, parent, 'buffers', 157, 0, 0, 0, 0, 0, 0);
      hatAssert(false, 'renderer must throw');
    } catch (error) {
      hatAssert(String(error).indexOf('synthetic renderer failure') >= 0, 'original render error');
    }
    hatAssert(poseCalls[poseCalls.length - 1] === 'pop', 'pose restored on failure');
  }
  return hatChecks;
}
