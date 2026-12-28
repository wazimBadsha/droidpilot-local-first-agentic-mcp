// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import path from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const cliPath = path.resolve(__dirname, '../bin/droidpilot.mjs');

describe('DroidPilot CLI', () => {
  it('lists 10 workflow blueprints', () => {
    const out = execFileSync(process.execPath, [cliPath, 'workflows'], { encoding: 'utf8' });
    const parsed = JSON.parse(out);
    assert.equal(Array.isArray(parsed), true);
    assert.equal(parsed.length, 10);
  });

  it('plans natural-language requests with read-only default', () => {
    const out = execFileSync(process.execPath, [cliPath, 'plan', 'Compare hotel prices and summarize'], { encoding: 'utf8' });
    const plan = JSON.parse(out);
    assert.equal(plan.readOnlyDefault, true);
    assert.equal(plan.steps.length >= 1, true);
  });

  it('prints help output', () => {
    const out = execFileSync(process.execPath, [cliPath, 'help'], { encoding: 'utf8' });
    assert.match(out, /DroidPilot MCP CLI v2\.0\.0/);
  });
});
