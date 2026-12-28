// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '../../..');

describe('Design tokens & config tools', () => {
  it('generates valid Web CSS and Android Kotlin theme files from design-tokens.json', () => {
    execFileSync(process.execPath, [path.join(__dirname, '../generate-theme.mjs')], { stdio: 'pipe' });
    const css = fs.readFileSync(path.join(root, 'apps/web/src/tokens.css'), 'utf8');
    const kt = fs.readFileSync(
      path.join(root, 'android/app/src/main/kotlin/dev/badhusha/droidpilot/ui/theme/DesignTokens.kt'),
      'utf8',
    );
    assert.match(css, /--dp-primary:\s*#14B8A6/i);
    assert.match(css, /\[data-theme="light"\]/);
    assert.match(kt, /val Primary = Color\(0xFF14B8A6\)/);
  });
});
