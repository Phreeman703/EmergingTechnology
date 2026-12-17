// tools/fix-fully-qualified-names.js
//
// Mechanical cleanup: replaces fully-qualified class names in CODE with the
// simple name + an import, per the porting rule (02 - Правила портирования):
// "не использовать полные пути в коде, если это не требуется".
//
// Safety model:
// - comments (// /* */), string/char literals and text blocks are MASKED
//   (offset-preserving) and never touched;
// - package/import declaration lines are skipped;
// - a FQN is only matched when the last segment starts uppercase (the class)
//   and the chain starts from a known package root (java/javax/net/com/io/
//   org/dev/team/me/mezz);
// - if the file already imports the same simple name from a DIFFERENT FQN,
//   the occurrence is left qualified (name collision) and reported;
// - classes from the file's own package get no import (same package is
//   auto-visible); everything else gets a sorted import inserted after the
//   last import line.
//
// Run: node tools/fix-fully-qualified-names.js [--check]
//   --check reports what would change without writing anything.

'use strict';

const fs = require('fs');
const path = require('path');

const CHECK_ONLY = process.argv.includes('--check');

const ROOTS = [
  'common/src/main/java',
  'jei/src/main/java',
  'rei/src/main/java',
  'forge/src/main/java',
  'neoforge/src/main/java',
  'fabric/src/main/java',
];

const FQN_RE = /(?<![\w$.])(?:java|javax|net|com|io|org|dev|team|me|mezz)\.(?:[a-z_$][\w$]*\.)+[A-Z][\w$]*/g;

/** Offsets-preserving mask: comments and string/char/text-block contents become spaces. */
function maskLiterals(src) {
  const out = src.split('');
  let i = 0;
  const n = src.length;
  const blank = (from, to) => {
    for (let k = from; k < to; k++) {
      if (src[k] !== '\n' && src[k] !== '\r') out[k] = ' ';
    }
  };
  while (i < n) {
    const two = src.substr(i, 2);
    const three = src.substr(i, 3);
    if (two === '//') {
      let j = src.indexOf('\n', i);
      if (j === -1) j = n;
      blank(i, j);
      i = j;
    } else if (two === '/*') {
      let j = src.indexOf('*/', i + 2);
      j = j === -1 ? n : j + 2;
      blank(i, j);
      i = j;
    } else if (three === '"""') {
      let j = src.indexOf('"""', i + 3);
      j = j === -1 ? n : j + 3;
      blank(i, j);
      i = j;
    } else if (src[i] === '"') {
      let j = i + 1;
      while (j < n) {
        if (src[j] === '\\') { j += 2; continue; }
        if (src[j] === '"' || src[j] === '\n') break;
        j++;
      }
      j = Math.min(j + 1, n);
      blank(i, j);
      i = j;
    } else if (src[i] === "'") {
      let j = i + 1;
      while (j < n) {
        if (src[j] === '\\') { j += 2; continue; }
        if (src[j] === "'" || src[j] === '\n') break;
        j++;
      }
      j = Math.min(j + 1, n);
      blank(i, j);
      i = j;
    } else {
      i++;
    }
  }
  return out.join('');
}

function walkJava(dir, acc) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, entry.name);
    if (entry.isDirectory()) walkJava(p, acc);
    else if (entry.name.endsWith('.java')) acc.push(p);
  }
  return acc;
}

function lineStarts(masked) {
  const starts = [0];
  for (let i = 0; i < masked.length; i++) {
    if (masked[i] === '\n') starts.push(i + 1);
  }
  return starts;
}

function lineOf(starts, offset) {
  let lo = 0, hi = starts.length - 1;
  while (lo < hi) {
    const mid = (lo + hi + 1) >> 1;
    if (starts[mid] <= offset) lo = mid; else hi = mid - 1;
  }
  return lo;
}

function processFile(file) {
  const original = fs.readFileSync(file, 'utf8');
  const masked = maskLiterals(original);
  const starts = lineStarts(masked);

  const pkgMatch = masked.match(/^package\s+([\w.]+);/m);
  const pkg = pkgMatch ? pkgMatch[1] : null;

  // Existing single-type imports: simple name -> fqn.
  const importMap = new Map();
  const importLines = [];
  const importRe = /^import\s+(?:static\s+)?([\w.]+)\s*;/gm;
  let m;
  while ((m = importRe.exec(masked)) !== null) {
    importLines.push(m[0]);
    if (!/^\s*import\s+static/.test(m[0])) {
      const fqn = m[1];
      const simple = fqn.substring(fqn.lastIndexOf('.') + 1);
      importMap.set(simple, fqn);
    }
  }
  const lastImportEnd = (() => {
    // End of the LAST import STATEMENT (no trailing whitespace swallowing:
    // masked-out comments are whitespace too, and `\s*$` would slide the
    // insertion point past the file header comment).
    const re = /^import\s+[^;]+;/gm;
    let last = -1, r;
    while ((r = re.exec(masked)) !== null) last = r.index + r[0].length;
    return last;
  })();

  // Collect FQN usages in code (skip package/import declaration lines).
  const usages = new Map(); // fqn -> count
  const spans = [];
  let r;
  FQN_RE.lastIndex = 0;
  while ((r = FQN_RE.exec(masked)) !== null) {
    const lineText = masked.slice(starts[lineOf(starts, r.index)]).match(/^[^\n]*/)[0];
    if (/^\s*(package|import)\b/.test(lineText)) continue;
    const fqn = r[0];
    spans.push({ fqn, start: r.index, end: r.index + fqn.length });
    usages.set(fqn, (usages.get(fqn) || 0) + 1);
  }
  if (usages.size === 0) return null;

  // Resolve: simple name -> decision (replace + import / replace / skip).
  const decisions = new Map(); // fqn -> {simple, addImport, skip?}
  const skips = [];
  const fqns = [...usages.keys()].sort();
  for (const fqn of fqns) {
    const simple = fqn.substring(fqn.lastIndexOf('.') + 1);
    const existing = importMap.get(simple);
    if (existing !== undefined && existing !== fqn) {
      // Name collision with an existing import: keep the qualification.
      skips.push({ fqn, simple, reason: `simple name ${simple} already imported from ${existing}` });
      continue;
    }
    const samePackage = pkg !== null && (fqn === pkg + '.' + simple || fqn.startsWith(pkg + '.' + simple + '.'));
    if (existing === fqn) {
      decisions.set(fqn, { simple, addImport: false });
    } else if (samePackage) {
      decisions.set(fqn, { simple, addImport: false });
    } else {
      decisions.set(fqn, { simple, addImport: true });
      importMap.set(simple, fqn); // a second candidate with the same simple name now collides
    }
  }

  const replaced = [...decisions.keys()].reduce((acc, f) => acc + usages.get(f), 0);
  if (replaced === 0) {
    return { file, replaced: 0, skips, newImports: [] };
  }

  // Apply replacements (masked offsets == original offsets).
  let out = original;
  spans.sort((a, b) => b.start - a.start);
  for (const span of spans) {
    const decision = decisions.get(span.fqn);
    if (!decision) continue;
    out = out.slice(0, span.start) + decision.simple + out.slice(span.end);
  }

  if (!CHECK_ONLY) {
    const addImports = [...new Set(
      [...decisions.values()].filter(d => d.addImport).map(d => importMap.get(d.simple))
    )].sort();
    if (addImports.length > 0) {
      // After the last import; a file without imports gets the block right
      // after its package declaration (including the semicolon) — never
      // before the package.
      let insertAt = lastImportEnd;
      let prefix = '\n';
      if (insertAt < 0) {
        const pkgDecl = masked.match(/^package\s+[^;]+;/m);
        if (pkgDecl) {
          insertAt = pkgDecl.index + pkgDecl[0].length;
          prefix = '\n';
        } else {
          insertAt = 0; // default package: imports go first
          prefix = '';
        }
      }
      const block = prefix + addImports.map(f => `import ${f};`).join('\n');
      out = out.slice(0, insertAt) + block + out.slice(insertAt);
    }
    fs.writeFileSync(file, out);
  }

  return {
    file,
    replaced,
    skips,
    newImports: [...new Set([...decisions.values()].filter(d => d.addImport).map(d => importMap.get(d.simple)))].sort(),
  };
}

// Trustworthy "0 usages": a second, root-independent audit. Every package
// prefix that appears in ANY import statement across the codebase counts as
// "known"; the audit then flags code-region chains starting with a known
// package whose root the main regex does not cover (the missing `team` root
// previously produced a false "0 usages" while real FQNs remained).
function auditKnownPackages(files) {
  const pkgs = new Set();
  for (const file of files) {
    const masked = maskLiterals(fs.readFileSync(file, 'utf8'));
    const re = /^import\s+(?:static\s+)?([\w.]+)\s*;/gm;
    let m;
    while ((m = re.exec(masked)) !== null) {
      const parts = m[1].split('.');
      for (let k = 1; k < parts.length; k++) pkgs.add(parts.slice(0, k).join('.'));
    }
  }
  const ROOT_LIST = ['java', 'javax', 'net', 'com', 'io', 'org', 'dev', 'team'];
  const leftovers = [];
  for (const file of files) {
    const original = fs.readFileSync(file, 'utf8');
    const masked = maskLiterals(original);
    const starts = lineStarts(masked);
    const re = /(?<![\w$.])([a-z_$][\w$]*(?:\.[a-z_$][\w$]*)*)\.([A-Z][\w$]*)/g;
    let r;
    while ((r = re.exec(masked)) !== null) {
      const lineText = masked.slice(starts[lineOf(starts, r.index)]).match(/^[^\n]*/)[0];
      if (/^\s*(package|import)\b/.test(lineText)) continue;
      const segs = r[1].split('.');
      for (let k = segs.length; k >= 1; k--) {
        if (!pkgs.has(segs.slice(0, k).join('.'))) continue;
        if (!ROOT_LIST.includes(segs[0])) {
          const line = original.slice(0, r.index).split('\n').length;
          leftovers.push(`${path.relative('.', file)}:${line} ${r[1]}.${r[2]} (root "${segs[0]}" is outside the root list)`);
        }
        break;
      }
    }
  }
  return leftovers;
}

let touched = 0, totalReplaced = 0;
const allSkips = [];
for (const root of ROOTS) {
  if (!fs.existsSync(root)) continue;
  for (const file of walkJava(root, [])) {
    const result = processFile(file);
    if (result && result.replaced > 0) {
      touched++;
      totalReplaced += result.replaced;
      const rel = path.relative('.', file);
      console.log(`${rel}: ${result.replaced} usages replaced, +${result.newImports.length} imports`);
      for (const skip of result.skips) {
        console.log(`  SKIP ${skip.fqn} -> ${skip.reason}`);
        allSkips.push(`${rel}: ${skip.reason}`);
      }
    }
  }
}
console.log(`\n${CHECK_ONLY ? 'would change' : 'changed'} ${touched} files, ${totalReplaced} usages`);
if (allSkips.length > 0) {
  console.log('\nLeft qualified (name collisions):');
  for (const s of allSkips) console.log('  ' + s);
}

// The audit runs after the main pass: in fix mode it re-scans the just-written
// files, in --check mode the untouched ones. Any leftover means the root list
// missed a package — "0 usages" must never rest on the root list alone.
const allFiles = [];
for (const root of ROOTS) {
  if (fs.existsSync(root)) walkJava(root, allFiles);
}
const leftovers = auditKnownPackages(allFiles);
if (leftovers.length > 0) {
  console.log('\nAUDIT: code usages of known packages missed by the root list:');
  for (const l of leftovers) console.log('  ' + l);
  process.exitCode = 1;
} else {
  console.log('audit: no known-package usages outside the root list');
}
