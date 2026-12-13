'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const RESOURCES = path.join(ROOT, 'common', 'src', 'main', 'resources');
const RECIPE_DIR = path.join(RESOURCES, 'data', 'emergingtechnology', 'recipe');
const ADVANCEMENT_DIR = path.join(RESOURCES, 'data', 'emergingtechnology', 'advancement', 'recipes');
const ITEM_DIR = path.join(RESOURCES, 'assets', 'emergingtechnology', 'items');
const MOD_ID = 'emergingtechnology';
const MACHINES = [
    'biomassgenerator', 'injector', 'solar', 'solarglass', 'wind', 'tidalgenerator', 'piezoelectric',
    'battery', 'shredder', 'processor', 'cooker', 'collector', 'optimiser', 'fabricator', 'bioreactor',
    'algaebioreactor', 'diffuser', 'light', 'filler', 'hydroponic', 'speaker', 'scaffolder', 'scrubber',
    'harvester', 'aquaponic', 'aquaponicport',
];

function loadJson(file) {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
}

function fail(message) {
    console.error(`[FAIL] ${message}`);
    process.exitCode = 1;
}

const recipeFiles = fs.readdirSync(RECIPE_DIR).filter(file => file.endsWith('.json')).sort();
const recipeIds = new Set(recipeFiles.map(file => file.slice(0, -5)));
const rewards = new Set();

for (const file of recipeFiles) {
    const id = file.slice(0, -5);
    let recipe;
    try {
        recipe = loadJson(path.join(RECIPE_DIR, file));
    } catch (error) {
        fail(`${file}: ${error.message}`);
        continue;
    }
    const result = recipe.result?.id;
    if (!result) {
        fail(`${file}: missing result.id`);
        continue;
    }
    if (result.startsWith(`${MOD_ID}:`)) {
        const itemPath = result.slice(MOD_ID.length + 1);
        if (!fs.existsSync(path.join(ITEM_DIR, `${itemPath}.json`))) {
            fail(`${file}: result has no item definition: ${result}`);
        }
    }
    if (MACHINES.includes(id) && result !== `${MOD_ID}:${id}`) {
        fail(`${file}: machine recipe result must be ${MOD_ID}:${id}, got ${result}`);
    }
}

for (const machine of MACHINES) {
    if (!recipeIds.has(machine)) fail(`missing machine crafting recipe: ${machine}`);
}

for (const file of fs.readdirSync(ADVANCEMENT_DIR).filter(file => file.endsWith('.json'))) {
    let advancement;
    try {
        advancement = loadJson(path.join(ADVANCEMENT_DIR, file));
    } catch (error) {
        fail(`${file}: ${error.message}`);
        continue;
    }
    for (const id of advancement.rewards?.recipes || []) rewards.add(id);
}

for (const id of [...recipeIds].sort()) {
    if (!rewards.has(`${MOD_ID}:${id}`)) fail(`recipe has no recipe-book unlock: ${id}`);
}
for (const id of [...rewards].sort()) {
    if (id.startsWith(`${MOD_ID}:`) && !recipeIds.has(id.slice(MOD_ID.length + 1))) {
        fail(`advancement rewards a missing recipe: ${id}`);
    }
}

if (!process.exitCode) {
    console.log(`[OK] ${recipeIds.size} recipes; ${MACHINES.length} machine crafting recipes; all results resolve; all recipes unlocked`);
}
