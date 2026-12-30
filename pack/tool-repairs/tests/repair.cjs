// Original Materie/AI-assisted Node contract runner, 2026-12-27/28; MIT.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const root = path.resolve(__dirname, '..');
const source = fs.readFileSync(path.join(root, 'monocreate_tool_repairs.js'), 'utf8');
for (const forbidden of ['ServerEvents.', 'ClientEvents.', 'StartupEvents.',
  'setMaximumCost', 'ConfigHandler', 'diamond_fragment']) {
  if (source.includes(forbidden)) throw new Error('Unexpected runtime scope/hook: ' + forbidden);
}
// Fresh scopes model physical-side startup/restart, not re-evaluating startup
// scripts on a datapack reload. No assertions claim an actual Minecraft launch.
for (const side of ['integrated startup', 'dedicated startup', 'fresh restart']) {
  const scope = vm.createContext({});
  vm.runInContext(fs.readFileSync(path.join(__dirname, 'repair-fixture.js'), 'utf8'), scope);
  const mapping = vm.runInContext('checkRepairPlayerMapping()', scope);
  vm.runInContext(source, scope, { filename: 'monocreate_tool_repairs.js' });
  const assertions = vm.runInContext('checkToolRepairs()', scope);
  const refunds = vm.runInContext('checkRepairRefunds()', scope);
  console.log(`${side}: ${assertions} repair + ${refunds} refund + ${mapping} mapped-player assertions passed.`);
}
