// Original Materie/AI-assisted tests, 2026-12-07. SPDX-License-Identifier: MIT
// A JS interface fixture, not a Minecraft/JEI runtime acceptance claim.
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const script = fs.readFileSync(process.argv[2], 'utf8')
const rows = fs.readFileSync(process.argv[3], 'utf8').trim().split('\n')
  .slice(1).map(line => line.split('\t'))

function run(options = {}) {
  let listener
  const calls = []
  const logs = []
  // Support string-valued bridges and object-valued types without relying on
  // Java Object.equals being exposed to scripts.
  const sameType = options.javaObjects
    ? { toString: () => 'create:crushing', equals(other) { return this === other } }
    : 'create:crushing'
  const otherType = options.javaObjects
    ? { toString: () => 'test:changed', equals(other) { return this === other } }
    : 'test:changed'
  const known = new Set(rows.flatMap(row => [row[1], row[2]]))
  const manager = {
    byKey(id) {
      const present = known.has(id) && id !== options.missing
      return {
        isPresent: () => present,
        get: () => {
          assert.ok(present, 'must not dereference missing recipe')
          return { value: () => ({ getType: () => id === options.changedType ? otherType : sameType }) }
        }
      }
    }
  }
  const level = options.noLevel ? null : { getRecipeManager: () => manager }
  vm.runInNewContext(script, {
    // Bundled cosmetic language event is checked separately by the label fixture.
    ClientEvents: { lang() {} },
    RecipeViewerEvents: { removeRecipes(callback) { listener = callback } },
    Java: {
      loadClass(name) {
        if (name === 'net.minecraft.client.Minecraft') return { getInstance: () => ({ level }) }
        if (name === 'net.minecraft.resources.ResourceLocation') return { parse: id => id }
        throw new Error('Unexpected Java access: ' + name)
      }
    },
    console: { info: msg => logs.push(msg), warn: msg => logs.push(msg) }
  })
  assert.equal(typeof listener, 'function')
  const event = { removeFromCategory(category, ids) {
    assert.equal(ids.length, 1)
    calls.push([category, ids[0]])
  } }
  listener(event)
  if (options.repeat) listener(event)
  return { calls, logs }
}

const all = run()
assert.equal(all.calls.length, 1044)
assert.deepEqual(all.calls, rows.map(row => [row[0], row[1]]))
assert.equal(all.calls.filter(row => row[0] === 'minecraft:crafting').length, 1041)
assert.equal(all.calls.filter(row => row[0] === 'create:crushing').length, 3)
assert.ok(all.calls.some(row => row[1] === 'createfood:crafting/shaped/bread_fried_egg_from_shaped'))
assert.ok(!all.calls.some(row => row[1].includes('kelp_roll_') || row[1].includes('corn_dough_')))
assert.ok(!all.calls.some(row => rows.some(pair => pair[2] === row[1])))
assert.equal(run({ missing: rows[0][2] }).calls.length, 1043, 'missing counterpart stays visible')
assert.equal(run({ missing: rows[0][1] }).calls.length, 1043, 'inactive candidate is harmless')
assert.equal(run({ changedType: rows[0][2] }).calls.length, 1043, 'changed recipe type stays visible')
assert.equal(run({ javaObjects: true }).calls.length, 1044, 'object-valued recipe types are supported')
assert.equal(run({ javaObjects: true, changedType: rows[0][2] }).calls.length, 1043,
  'changed object-valued recipe type stays visible')
assert.equal(run({ noLevel: true }).calls.length, 0, 'no level is harmless')
assert.equal(run({ repeat: true }).calls.length, 2088, 'JEI rebuild re-applies the same reviewed rules')
console.log('Viewer fixture passed: primitive-string and object-valued types, full selection, category bounds, exclusions, absent/mismatched counterpart, no level, rebuild.')
