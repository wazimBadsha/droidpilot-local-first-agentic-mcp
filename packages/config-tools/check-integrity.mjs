// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
// Repository integrity validator: brand identity, forbidden legacy references, secret patterns, markdown links.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '../..');

const SKIP_DIRS = new Set(['.git', 'node_modules', 'dist', '.gradle', 'build']);
const TEXT_EXT = new Set(['.md', '.mjs', '.js', '.css', '.html', '.json', '.kt', '.kts', '.xml', '.yml', '.yaml', '.pro', '.example']);

const SECRET_PATTERNS = [
  /ghp_[A-Za-z0-9]{20,}/,
  /github_pat_[A-Za-z0-9_]{20,}/,
  /AKIA[0-9A-Z]{16}/,
  /AIza[0-9A-Za-z_-]{30,}/,
  /-----BEGIN (RSA|EC|OPENSSH|PRIVATE) KEY-----/,
  /\.d\.arc-tunnel\.io/i,
];

const FORBIDDEN_LEGACY_RE = /\bdanielealbano\b|\bd\.albano@gmail\.com\b|\bcom\.danielealbano\.androidremotecontrolmcp\b/i;

function walk(dir, acc = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (SKIP_DIRS.has(entry.name)) continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, acc);
    else acc.push(full);
  }
  return acc;
}

const errors = [];
const identity = JSON.parse(fs.readFileSync(path.join(root, 'brand', 'identity.json'), 'utf8'));
if (identity.license !== 'Apache-2.0') errors.push(`Expected Apache-2.0 in brand/identity.json, got ${identity.license}`);
if (!identity.owner?.repo?.includes('droidpilot-local-first-agentic-mcp')) {
  errors.push('brand/identity.json owner.repo must reference droidpilot-local-first-agentic-mcp');
}

for (const file of ['LICENSE', 'NOTICE', 'THIRD_PARTY_NOTICES.md', 'README.md', 'brand/design-tokens.json', 'brand/droidpilot-mark.svg']) {
  if (!fs.existsSync(path.join(root, file))) errors.push(`Missing required file: ${file}`);
}

const files = walk(root);
for (const file of files) {
  const rel = path.relative(root, file).replace(/\\/g, '/');
  const ext = path.extname(file);
  if (!TEXT_EXT.has(ext) && path.basename(file) !== 'LICENSE' && path.basename(file) !== 'NOTICE') continue;
  const content = fs.readFileSync(file, 'utf8');

  if (rel !== 'packages/config-tools/check-integrity.mjs') {
    for (const re of SECRET_PATTERNS) {
      if (re.test(content)) errors.push(`Potential secret/tunnel pattern (${re}) found in ${rel}`);
    }
    if (FORBIDDEN_LEGACY_RE.test(content)) {
      errors.push(`Forbidden legacy upstream identifier found in ${rel}`);
    }
  }

  if (ext === '.json') {
    try {
      JSON.parse(content);
    } catch (err) {
      errors.push(`Invalid JSON in ${rel}: ${err.message}`);
    }
  }

  if (ext === '.md') {
    const linkRe = /\[[^\]]+\]\(([^)#]+)(?:#[^)]*)?\)/g;
    for (const match of content.matchAll(linkRe)) {
      const target = match[1].trim();
      if (/^(https?:|mailto:|#)/i.test(target)) continue;
      const resolved = path.resolve(path.dirname(file), target);
      if (!fs.existsSync(resolved)) {
        errors.push(`Broken markdown link in ${rel} -> ${target}`);
      }
    }
  }
}

if (errors.length > 0) {
  console.error('Integrity checks FAILED:');
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}

console.log(`Integrity checks PASSED across ${files.length} files (brand, JSON, links, clean-room, secrets).`);
