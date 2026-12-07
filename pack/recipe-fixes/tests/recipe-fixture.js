// Original Materie/AI-assisted event contract fixture, 2026-12-07; MIT.
var callback;
var ServerEvents = { recipes: function (fn) {
  if (callback) throw Error('Multiple event registrations');
  callback = fn;
} };
function checkRecipe() {
  var expectedID = 'crabbersdelight:integration/create/compacting/coconut_milk';
  var expectedRecipe = {
    type: 'create:compacting',
    ingredients: [{ item: 'crabbersdelight:coconut' }, { item: 'crabbersdelight:coconut' }],
    results: [{ id: 'crabbersdelight:coconut_milk', amount: 500 }]
  };
  // Each reload rebuilds recipes; the replacement must retain the same ID.
  for (var reload = 0; reload < 2; reload++) {
    var calls = [];
    callback({
      remove: function (filter) { calls.push(['remove', filter]); },
      custom: function (recipe) {
        calls.push(['custom', recipe]);
        return { id: function (id) { calls.push(['id', id]); } };
      }
    });
    var expected = [['remove', { id: expectedID }], ['custom', expectedRecipe], ['id', expectedID]];
    if (JSON.stringify(calls) !== JSON.stringify(expected)) throw Error('Unexpected recipe mutation');
  }
}
