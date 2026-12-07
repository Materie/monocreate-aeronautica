// Original Materie/AI-assisted synthetic recipe-event fixture, 2026-12-07; MIT.
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const script = fs.readFileSync(path.join(__dirname, '../monocreate_coconut_milk.js'), 'utf8');
const fixture = fs.readFileSync(path.join(__dirname, 'recipe-fixture.js'), 'utf8');
vm.runInNewContext(fixture + '\n' + script + '\ncheckRecipe();', {});
console.log('Coconut recipe fixture passed (exact ID, ingredients, fluid, yield, reload).');
