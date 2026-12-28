// Original Materie/AI-assisted pack compatibility logic, 2026-12-27; MIT.
// Pinned APIs: Seamless Ores 5.1.0, KubeJS 2101.7.2-build.381.
// See PROVENANCE.md. Only add missing routes; never modify a baseline recipe.
ServerEvents.recipes(function (event) {
  if (!Platform.isLoaded('seamlessores')) return;

  // This list excludes retired placeholders and absent optional integrations.
  // source() preserves host-tier selection (notably tuff -> deepslate).
  var content = Java.loadClass('com.chillpavz.seamlessores.content.SeamlessOresContent');
  var variants = content.variants();
  var types = ['create:crushing', 'create:milling', 'minecraft:smelting', 'minecraft:blasting'];
  var recipes = {};
  var pending = [];
  var coverage = [];
  var errors = [];

  // Snapshot before adding anything. Do not depend on KubeJS's optional
  // matchJsonRecipes setting for Create's unknown-schema input filters.
  types.forEach(function (type) {
    recipes[type] = [];
    var iterator = event.findRecipes({ type: type }).iterator();
    while (iterator.hasNext()) {
      var recipe = iterator.next();
      recipe.serializeChanges();
      var json = JSON.parse(String(recipe.json));
      var inputs = json.ingredients || (json.ingredient ? [json.ingredient] : []);
      recipes[type].push({ id: String(recipe.getId()), json: json, inputs: inputs });
    }
  });

  function accepts(recipe, item) {
    return recipe.inputs.some(function (input) {
      return Ingredient.of(input).test(Item.of(item));
    });
  }

  function existing(type, item) {
    return recipes[type].some(function (recipe) { return accepts(recipe, item); });
  }

  function baseline(type, source) {
    // Only duplicate a simple, single item/tag route. Do not turn a multi-input,
    // counted or custom-ingredient source recipe into a cheaper recipe.
    var matches = recipes[type].filter(function (recipe) {
      return recipe.inputs.length === 1 &&
        Object.keys(recipe.inputs[0]).length === 1 &&
        (recipe.inputs[0].item === source ||
          (recipe.inputs[0].tag && accepts(recipe, source)));
    });
    if (matches.length > 1) {
      errors.push('Ambiguous ' + type + ' baseline for ' + source);
      return null;
    }
    return matches.length === 1 ? matches[0] : null;
  }

  function addRoute(type, item, source, states) {
    var route = type.substring(type.indexOf(':') + 1);
    if (existing(type, item) ||
        (type === 'create:crushing' && existing('create:milling', item))) {
      states.push(route + '=existing');
      return;
    }
    var original = baseline(type, source);
    if (!original) {
      states.push(route + '=no-baseline');
      // All vanilla ore forms and Create zinc have these three baseline routes
      // in this pack. A dependency/recipe change must not silently lose coverage.
      if (/^(minecraft:.*_ore|create:(deepslate_)?zinc_ore)$/.test(source)) {
        errors.push('Missing ' + type + ' baseline for ' + item + ' <- ' + source);
      }
      return;
    }
    var json = JSON.parse(JSON.stringify(original.json));
    if (type === 'create:crushing') json.ingredients = [{ item: item }];
    else json.ingredient = { item: item };
    // Preserve every other field, including results, probabilities, duration,
    // cooking XP/time and the baseline's stone byproduct. Never crush the host.
    var id = 'monocreate:seamless_ores/' + route + '/' + item.substring('seamlessores:'.length);
    if (event.containsRecipe({ id: id })) {
      errors.push('Occupied compatibility recipe ID: ' + id);
      return;
    }
    pending.push({ id: id, json: json });
    states.push(route + '=added');
  }

  for (var i = 0; i < variants.size(); i++) {
    var variant = variants.get(i);
    var item = String(variant.id());
    var sourceID = variant.source();
    if (item.indexOf('seamlessores:') !== 0 || !Item.exists(item) || sourceID === null) {
      errors.push('Invalid active Seamless Ores variant: ' + item);
      continue;
    }
    var source = String(sourceID);
    if (!Item.exists(source)) {
      errors.push('Missing source item for ' + item + ': ' + source);
      continue;
    }
    var states = [];
    ['create:crushing', 'minecraft:smelting', 'minecraft:blasting'].forEach(function (type) {
      addRoute(type, item, source, states);
    });
    coverage.push(item + ' <- ' + source + ': ' + states.join(', '));
  }

  // Diagnose the whole mapping before mutating the event; never knowingly
  // install only half of a broken compatibility mapping.
  if (errors.length) throw new Error('[Seamless Ores processing] ' + errors.join('; '));
  pending.forEach(function (recipe) { event.custom(recipe.json).id(recipe.id); });
  coverage.forEach(function (line) { console.info('[Seamless Ores processing] ' + line); });
  console.info('[Seamless Ores processing] Added ' + pending.length +
    ' missing recipes for ' + variants.size() + ' active variants.');
});
