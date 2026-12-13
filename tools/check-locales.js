// Validate every production locale against en_us.json.
//
// Run: node tools/check-locales.js check
//
// Checks JSON syntax, key-set equality, non-empty values and matching %s/%d
// placeholder counts. Permanent test infrastructure may use EN_ONLY_KEYS.
'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const PORT_LANG = path.join(ROOT, 'common', 'src', 'main', 'resources', 'assets', 'emergingtechnology', 'lang');
const LOCALES = ['en_us', 'ru_ru', 'uk_ua', 'de_de', 'es_es', 'fr_fr', 'nl_nl', 'tr_tr', 'zh_cn'];

// Permanent test infrastructure ships en-only: the adapter probe block and
// its creative tab are dev-facing tools, so translated locales omit them.
const EN_ONLY_KEYS = new Set([
    'block.emergingtechnology.adapter_probe',
    'itemGroup.emergingtechnology.adapter',
]);

function loadJson(file) {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
}

function countPlaceholders(value) {
    return (value.match(/%(?:\d+\$)?[sd]/g) || []).length;
}

function check() {
    let failed = false;
    const reference = loadJson(path.join(PORT_LANG, 'en_us.json'));
    const refKeys = Object.keys(reference).sort();
    for (const locale of LOCALES) {
        const file = path.join(PORT_LANG, locale + '.json');
        if (!fs.existsSync(file)) {
            console.log('[FAIL] ' + locale + '.json: file missing');
            failed = true;
            continue;
        }
        let dict;
        try {
            dict = loadJson(file);
        } catch (err) {
            console.log('[FAIL] ' + locale + '.json: invalid JSON: ' + err.message);
            failed = true;
            continue;
        }
        const keys = Object.keys(dict).sort();
        const missing = refKeys.filter(k => !(k in dict) && !EN_ONLY_KEYS.has(k));
        const extra = keys.filter(k => !(k in reference));
        const empty = keys.filter(k => typeof dict[k] !== 'string' || dict[k].trim().length === 0);
        const placeholders = keys.filter(k => k in reference && countPlaceholders(dict[k]) !== countPlaceholders(reference[k]));
        if (missing.length || extra.length || empty.length || placeholders.length) {
            failed = true;
            console.log('[FAIL] ' + locale + '.json' +
                (missing.length ? ' missing=' + missing.length : '') +
                (extra.length ? ' extra=' + extra.length : '') +
                (empty.length ? ' empty=' + empty.length : '') +
                (placeholders.length ? ' placeholder-mismatch=' + placeholders.length : ''));
            for (const k of missing) console.log('  missing: ' + k);
            for (const k of extra) console.log('  extra: ' + k);
            for (const k of empty) console.log('  empty: ' + k);
            for (const k of placeholders) console.log('  placeholder mismatch: ' + k);
        } else {
            console.log('[OK] ' + locale + '.json: ' + keys.length + ' keys, matches en_us key set');
        }
    }
    process.exitCode = failed ? 1 : 0;
}

const mode = process.argv[2] || 'check';
if (mode !== 'check') {
    console.log('Unknown mode: ' + mode + ' (use check)');
    process.exitCode = 1;
} else {
    check();
}
