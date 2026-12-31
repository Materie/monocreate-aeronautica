const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const root = path.resolve(__dirname, '..');
for (const clientSide of [false, true]) {
  const scope = vm.createContext({ clientSide });
  for (const file of ['tests/hat-fixture.js', 'monocreate_red_white_hat.js', 'monocreate_hat_recipe.js']) {
    vm.runInContext(fs.readFileSync(path.join(root, file), 'utf8'), scope, { filename: file });
  }
  console.log(`${clientSide ? 'Client' : 'Dedicated'} hat contract: ${vm.runInContext('checkHat()', scope)} assertions passed.`);
}
const early = vm.createContext({ clientSide: true });
for (const file of ['tests/hat-fixture.js', 'monocreate_red_white_hat.js', 'monocreate_hat_recipe.js']) {
  let text = fs.readFileSync(path.join(root, file), 'utf8');
  if (file === 'monocreate_red_white_hat.js') {
    assert.ok(text.includes('StartupEvents.postInit('));
    text = text.replace('StartupEvents.postInit(', 'StartupEvents.init(');
  }
  vm.runInContext(text, early, { filename: file });
}
assert.throws(() => vm.runInContext('checkHat()', early),
  /Item with ID kubejs:red_white_hat does not exist!/);
console.log('Early-init mutation reproduces the missing-item failure.');
