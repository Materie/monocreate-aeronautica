// Original Materie/AI-assisted synthetic event contract tests, 2026-12-27; MIT.
// Also run in the pinned Rhino engine with Java List/record/Gson bridge objects.
var seamlessCallback;
var ServerEvents = { recipes: function (fn) {
  if (seamlessCallback) throw Error('Multiple event registrations');
  seamlessCallback = fn;
} };
var activeVariants = [], registered = {}, tags = {}, loaded = true, messages = [];
var Platform = { isLoaded: function (id) {
  if (id !== 'seamlessores') throw Error('Unexpected dependency');
  return loaded;
} };
var console = { info: function (message) { messages.push(String(message)); } };
function assertOre(condition, message) { if (!condition) throw Error(message); }
function copyOre(value) { return JSON.parse(JSON.stringify(value)); }
function oreList(values) {
  if (typeof bridge !== 'undefined') return bridge.list(values);
  return {
    size: function () { return values.length; },
    get: function (i) { return values[i]; },
    iterator: function () {
      var index = 0;
      return { hasNext: function () { return index < values.length; },
        next: function () { return values[index++]; } };
    }
  };
}
var Java = { loadClass: function (name) {
  assertOre(name === 'com.chillpavz.seamlessores.content.SeamlessOresContent', 'Unexpected class');
  return { variants: function () { return oreList(activeVariants); } };
} };
var Item = {
  exists: function (id) { return registered[String(id)] === true; },
  of: function (id) { return String(id); }
};
var Ingredient = { of: function (input) {
  return { test: function (item) {
    if (Array.isArray(input)) return input.some(function (v) { return Ingredient.of(v).test(item); });
    if (input.item) return input.item === item;
    if (input.tag) return (tags[input.tag] || []).indexOf(item) >= 0;
    throw Error('Unsupported fixture ingredient: ' + JSON.stringify(input));
  } };
} };
function oreVariant(id, source) {
  registered[id] = true;
  if (source !== null) registered[source] = true;
  var variant = typeof bridge !== 'undefined' ? bridge.variant(id, source) :
    { id: function () { return id; }, source: function () { return source; } };
  activeVariants.push(variant);
}
function fixtureRecipe(id, json) {
  if (typeof bridge !== 'undefined') return bridge.recipe(id, JSON.stringify(json));
  return { getId: function () { return id; }, serializeChanges: function () {},
    json: { toString: function () { return JSON.stringify(json); } } };
}
function oreEvent(rows) {
  var added = [];
  return {
    added: added,
    findRecipes: function (filter) {
      assertOre(Object.keys(filter).join() === 'type', 'Do not use optional JSON input filters');
      return oreList(rows.filter(function (r) { return r.json.type === filter.type; })
        .map(function (r) { return fixtureRecipe(r.id, r.json); }));
    },
    containsRecipe: function (filter) {
      return rows.some(function (r) { return r.id === filter.id; });
    },
    custom: function (json) {
      return { id: function (id) {
        assertOre(!added.some(function (r) { return r.id === id; }), 'Duplicate new ID');
        added.push({ id: id, json: copyOre(json) });
      } };
    }
  };
}
function sourceRoutes(source, amount) {
  return [
    { id: 'fixture:crushing/' + source.replace(':', '/'), json: {
      type: 'create:crushing', ingredients: [{ item: source }], processing_time: 350,
      results: [{ id: 'fixture:ore_product', count: amount },
        { id: 'fixture:bonus', chance: 0.25 },
        { id: 'create:experience_nugget', chance: 0.75 },
        { id: 'minecraft:cobbled_deepslate', chance: 0.125 }] } },
    { id: 'fixture:smelting/' + source.replace(':', '/'), json: {
      type: 'minecraft:smelting', ingredient: { item: source },
      result: { id: 'fixture:cooked', count: 1 }, experience: 0.7,
      cookingtime: 200, category: 'misc', group: 'fixture' } },
    { id: 'fixture:blasting/' + source.replace(':', '/'), json: {
      type: 'minecraft:blasting', ingredient: { item: source },
      result: { id: 'fixture:cooked', count: 1 }, experience: 0.7,
      cookingtime: 100, category: 'misc', group: 'fixture' } }
  ];
}
function resetOres() { activeVariants = []; registered = {}; tags = {}; messages = []; loaded = true; }
function expectOreFailure(rows, fragment) {
  var event = oreEvent(rows), message = '';
  try { seamlessCallback(event); } catch (error) { message = String(error); }
  assertOre(message.indexOf(fragment) >= 0, 'Expected failure: ' + fragment + ', got ' + message);
  assertOre(event.added.length === 0, 'Failed validation must not partially add recipes');
}
function checkSeamlessOres() {
  resetOres();
  var rows = [], mapping = [];
  ['coal', 'iron', 'copper', 'gold', 'redstone', 'lapis', 'diamond', 'emerald', 'zinc'].forEach(function (ore) {
    var ns = ore === 'zinc' ? 'create:' : 'minecraft:';
    var stone = ns + ore + '_ore', deep = ns + 'deepslate_' + ore + '_ore';
    rows = rows.concat(sourceRoutes(stone, 1), sourceRoutes(deep, 2));
    ['granite', 'diorite', 'andesite', 'dripstone', 'create_limestone', 'create_scoria'].forEach(function (host) {
      mapping.push(['seamlessores:' + host + '_' + ore + '_ore', stone]);
    });
    mapping.push(['seamlessores:tuff_' + ore + '_ore', deep]);
  });
  ['gold', 'quartz'].forEach(function (ore) {
    var source = 'minecraft:nether_' + ore + '_ore';
    rows = rows.concat(sourceRoutes(source, ore === 'gold' ? 18 : 2));
    ['basalt', 'blackstone'].forEach(function (host) {
      mapping.push(['seamlessores:' + host + '_' + ore + '_ore', source]);
    });
  });
  mapping.forEach(function (pair) { oreVariant(pair[0], pair[1]); });
  // Registered placeholders/other namespaces are deliberately not active variants.
  registered['seamlessores:retired_iron_ore'] = true;
  registered['othermod:tuff_iron_ore'] = true;
  rows.push({ id: 'fixture:tuff', json: { type: 'create:crushing',
    ingredients: [{ item: 'minecraft:tuff' }], results: [{ id: 'fixture:wrong' }] } });
  var original = JSON.stringify(rows), first, event;
  for (var reload = 0; reload < 2; reload++) {
    event = oreEvent(rows);
    seamlessCallback(event);
    assertOre(event.added.length === mapping.length * 3, 'Complete active-variant coverage');
    assertOre(JSON.stringify(rows) === original, 'Baseline recipes mutated');
    event.added.forEach(function (added) {
      var input = added.json.ingredient || added.json.ingredients[0];
      var pair = mapping.filter(function (p) { return p[0] === input.item; })[0];
      assertOre(!!pair, 'Recipe for inactive or unrelated item');
      var expected = copyOre(rows.filter(function (r) {
        return r.json.type === added.json.type &&
          (r.json.ingredient || r.json.ingredients[0]).item === pair[1];
      })[0].json);
      if (expected.ingredient) expected.ingredient = { item: pair[0] };
      else expected.ingredients = [{ item: pair[0] }];
      assertOre(JSON.stringify(added.json) === JSON.stringify(expected), 'Changed baseline yields/metadata');
      assertOre(added.id === 'monocreate:seamless_ores/' + added.json.type.split(':')[1] +
        '/' + pair[0].split(':')[1], 'Unstable ID');
    });
    if (reload === 0) first = JSON.stringify(event.added);
    else assertOre(JSON.stringify(event.added) === first, 'Reload drift');
  }
  // A reload with the fix already supplied by a datapack must add nothing.
  var allExisting = oreEvent(rows.concat(JSON.parse(first)));
  seamlessCallback(allExisting);
  assertOre(allExisting.added.length === 0, 'Existing compatibility recipes duplicated');

  resetOres();
  var item = 'seamlessores:tuff_iron_ore', source = 'minecraft:deepslate_iron_ore';
  oreVariant(item, source);
  rows = sourceRoutes(source, 2);
  tags['fixture:iron'] = [item];
  var existingRows = [
    { id: 'other:mill', json: { type: 'create:milling', ingredients: [{ tag: 'fixture:iron' }],
      results: [{ id: 'fixture:keep' }] } },
    { id: 'other:smelt', json: { type: 'minecraft:smelting', ingredient: [{ item: item }],
      result: { id: 'fixture:keep' } } }
  ];
  event = oreEvent(rows.concat(existingRows));
  seamlessCallback(event);
  assertOre(event.added.length === 1 && event.added[0].json.type === 'minecraft:blasting',
    'Preserve existing tag-based milling and alternative-ingredient cooking');

  tags['fixture:source_only'] = [source];
  var tagRows = copyOre(rows);
  tagRows[1].json.ingredient = { tag: 'fixture:source_only' };
  event = oreEvent(tagRows);
  seamlessCallback(event);
  assertOre(event.added.length === 3 && event.added[1].json.ingredient.item === item,
    'A simple source-only cooking tag can be narrowed to the exact variant');

  expectOreFailure(rows.slice(1), 'Missing create:crushing baseline');
  var duplicate = copyOre(rows[0]); duplicate.id = 'other:ambiguous';
  expectOreFailure(rows.concat([duplicate]), 'Ambiguous create:crushing baseline');
  var multiple = copyOre(rows);
  multiple[0].json.ingredients.push({ item: 'fixture:extra_cost' });
  expectOreFailure(multiple, 'Missing create:crushing baseline');
  var collision = { id: 'monocreate:seamless_ores/crushing/tuff_iron_ore', json: {
    type: 'fixture:unrelated', ingredient: { item: 'minecraft:tuff' } } };
  expectOreFailure(rows.concat([collision]), 'Occupied compatibility recipe ID');
  delete registered[source];
  expectOreFailure(rows, 'Missing source item');
  registered[source] = true;
  delete registered[item];
  expectOreFailure(rows, 'Invalid active Seamless Ores variant');

  resetOres();
  oreVariant('seamlessores:optional_test_ore', 'optional:test_ore');
  event = oreEvent([]);
  seamlessCallback(event);
  assertOre(event.added.length === 0 &&
    messages.some(function (s) { return s.indexOf('crushing=no-baseline') >= 0; }),
    'Unsupported families must not get invented routes; log exclusions');
  resetOres();
  loaded = false;
  seamlessCallback({ findRecipes: function () { throw Error('Absent mod accessed'); } });
}

// Optional read-only test against externally extracted Minecraft/Create recipe
// JSON. These are representative mappings, not an actual runtime variant census.
function checkSeamlessCorpus(corpus) {
  resetOres();
  ['coal', 'iron', 'copper', 'gold', 'redstone', 'lapis', 'diamond', 'emerald', 'zinc'].forEach(function (ore) {
    ['granite', 'diorite', 'andesite', 'dripstone', 'create_limestone', 'create_scoria', 'tuff'].forEach(function (host) {
      oreVariant('seamlessores:' + host + '_' + ore + '_ore',
        (ore === 'zinc' ? 'create:' : 'minecraft:') +
        (host === 'tuff' ? 'deepslate_' : '') + ore + '_ore');
    });
  });
  ['gold', 'quartz'].forEach(function (ore) {
    ['basalt', 'blackstone'].forEach(function (host) {
      oreVariant('seamlessores:' + host + '_' + ore + '_ore', 'minecraft:nether_' + ore + '_ore');
    });
  });
  tags['c:ores/zinc'] = ['create:zinc_ore', 'create:deepslate_zinc_ore'];
  activeVariants.forEach(function (v) {
    if (String(v.id()).indexOf('_zinc_ore') >= 0) tags['c:ores/zinc'].push(String(v.id()));
  });
  // This corpus check excludes conditional integration recipes, rather than
  // pretending to evaluate NeoForge load conditions outside Minecraft.
  var rows = corpus.filter(function (r) { return !r.json['neoforge:conditions']; });
  var before = JSON.stringify(rows), event = oreEvent(rows);
  seamlessCallback(event);
  assertOre(event.added.length === 187, 'Real corpus: missing/extra routes');
  event.added.forEach(function (r) {
    var item = (r.json.ingredient || r.json.ingredients[0]).item;
    var source = String(activeVariants.filter(function (v) { return String(v.id()) === item; })[0].source());
    var original = rows.filter(function (b) {
      var input = b.json.ingredient || (b.json.ingredients || [])[0];
      return b.json.type === r.json.type && input && input.item === source;
    })[0];
    assertOre(!!original, 'Real corpus: missing exact baseline');
    var expected = copyOre(original.json);
    if (expected.ingredient) expected.ingredient = { item: item };
    else expected.ingredients = [{ item: item }];
    assertOre(JSON.stringify(r.json) === JSON.stringify(expected), 'Real corpus: baseline data changed');
  });
  assertOre(JSON.stringify(rows) === before, 'Real corpus: baseline mutated');
}
