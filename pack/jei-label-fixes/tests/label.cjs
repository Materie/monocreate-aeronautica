// Original Materie/AI-assisted fixture, 2026-12-08. SPDX-License-Identifier: MIT
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')

for (const path of process.argv.slice(2)) {
  const callbacks = []
  vm.runInNewContext(fs.readFileSync(path, 'utf8'), {
    ClientEvents: { lang(language, callback) {
      assert.equal(language, 'en_us')
      callbacks.push(callback)
    } },
    RecipeViewerEvents: { removeRecipes() {} }
  })
  assert.equal(callbacks.length, 1)
  for (let reload = 0; reload < 2; reload++) {
    const calls = []
    callbacks[0]({ add: (...args) => calls.push(args) })
    assert.deepEqual(calls, [
      ['farmersdelight', 'farmersdelight.jei.cooking', 'Copper Pot Cooking']
    ])
    assert.ok(!calls.some(call => call[1] === 'jei.farmersdelight.cooking'))
  }
}
console.log('Label fixture passed: English event, exact namespace/key, normal Cooking untouched, reload.')
