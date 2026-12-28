// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '../../..');
const distDir = path.join(root, 'apps', 'web', 'dist');

describe('DroidPilot Web Platform & Docs Portal', () => {
  it('builds landing page and 17-section docs cleanly with valid links and tokens', () => {
    execFileSync(process.execPath, [path.join(root, 'apps/web/scripts/build.mjs')], { stdio: 'pipe' });
    const landing = fs.readFileSync(path.join(distDir, 'index.html'), 'utf8');
    const docs = fs.readFileSync(path.join(distDir, 'docs', 'index.html'), 'utf8');
    const tokens = fs.readFileSync(path.join(distDir, 'tokens.css'), 'utf8');

    assert.match(landing, /DroidPilot MCP/);
    assert.match(landing, /Badhusha K/);
    assert.match(landing, /Apache-2\.0/);
    assert.match(landing, /planner-preview-form/);
    assert.match(landing, /CLIENT-SIDE SIMULATION/);
    assert.equal(landing.includes('demo-reddit-post'), false);
    assert.match(tokens, /--dp-primary:\s*#14B8A6/i);

    const sectionMatches = docs.match(/class="doc-section"/g) ?? [];
    assert.equal(sectionMatches.length, 17);

    // Check internal anchors referenced in docs TOC resolve to real section ids
    for (const m of docs.matchAll(/href="#([^"]+)"/g)) {
      assert.equal(docs.includes(`id="${m[1]}"`), true, `Missing anchor id="${m[1]}" in docs/index.html`);
    }

    // Ensure JS syntax is valid
    execFileSync(process.execPath, ['--check', path.join(distDir, 'app.js')], { stdio: 'pipe' });
  });
});
