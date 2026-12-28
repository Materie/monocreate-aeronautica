// Original Materie/AI-assisted Node runner, 2026-12-27; MIT.
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const root = path.join(__dirname, '..');
const context = vm.createContext({});
vm.runInContext(
  fs.readFileSync(path.join(__dirname, 'seamless-fixture.js'), 'utf8') + '\n' +
  fs.readFileSync(path.join(root, 'monocreate_seamless_ores.js'), 'utf8') +
  '\ncheckSeamlessOres();', context
);
console.log('Seamless Ores: active variants, source tiers, exact data preservation, existing routes, reload and safety fixtures passed.');
if (process.argv[2]) {
  context.corpus = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
  vm.runInContext('checkSeamlessCorpus(corpus)', context);
  console.log('External Minecraft/Create corpus: 187 additions across 67 representative mappings; existing zinc cooking preserved.');
}
