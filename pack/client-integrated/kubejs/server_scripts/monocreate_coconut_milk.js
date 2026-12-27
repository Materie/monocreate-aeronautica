// Original Materie/AI-assisted pack compatibility logic, 2026-12-07.
// SPDX-License-Identifier: MIT
// See pack/recipe-fixes/PROVENANCE.md in the source repository.
// Preserve the existing recipe identity, inputs and yield; correct only its fluid.
ServerEvents.recipes(function (event) {
  event.remove({ id: 'crabbersdelight:integration/create/compacting/coconut_milk' });
  event.custom({
    type: 'create:compacting',
    ingredients: [
      { item: 'crabbersdelight:coconut' },
      { item: 'crabbersdelight:coconut' }
    ],
    results: [
      { id: 'crabbersdelight:coconut_milk', amount: 500 }
    ]
  }).id('crabbersdelight:integration/create/compacting/coconut_milk');
});
