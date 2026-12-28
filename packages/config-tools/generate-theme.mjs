// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
// Generates Web CSS custom properties and Android Compose color tokens from brand/design-tokens.json.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '../..');
const tokens = JSON.parse(fs.readFileSync(path.join(root, 'brand', 'design-tokens.json'), 'utf8'));

const kebab = (key) => key.replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase();
const ktHex = (hex) => `Color(0xFF${hex.replace('#', '').toUpperCase()})`;

const cssLines = [
  '/* GENERATED FILE — Edit brand/design-tokens.json and run packages/config-tools/generate-theme.mjs */',
  ':root, [data-theme="dark"] {',
  ...Object.entries(tokens.color.dark).map(([k, v]) => `  --dp-${kebab(k)}: ${v};`),
  `  --dp-font-sans: ${tokens.typography.fontSans};`,
  `  --dp-font-mono: ${tokens.typography.fontMono};`,
  ...Object.entries(tokens.radiusPx).map(([k, v]) => `  --dp-radius-${k}: ${v}px;`),
  '}',
  '[data-theme="light"] {',
  ...Object.entries(tokens.color.light).map(([k, v]) => `  --dp-${kebab(k)}: ${v};`),
  '}',
  '',
];

const cssOut = path.join(root, 'apps', 'web', 'src', 'tokens.css');
fs.mkdirSync(path.dirname(cssOut), { recursive: true });
fs.writeFileSync(cssOut, cssLines.join('\n'), 'utf8');

const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);
const ktLines = [
  '// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.',
  '// GENERATED FILE — Edit brand/design-tokens.json and run packages/config-tools/generate-theme.mjs.',
  'package dev.badhusha.droidpilot.ui.theme',
  '',
  'import androidx.compose.ui.graphics.Color',
  '',
  'object DroidPilotDarkTokens {',
  ...Object.entries(tokens.color.dark).map(([k, v]) => `    val ${cap(k)} = ${ktHex(v)}`),
  '}',
  '',
  'object DroidPilotLightTokens {',
  ...Object.entries(tokens.color.light).map(([k, v]) => `    val ${cap(k)} = ${ktHex(v)}`),
  '}',
  '',
];

const ktOut = path.join(
  root,
  'android',
  'app',
  'src',
  'main',
  'kotlin',
  'dev',
  'badhusha',
  'droidpilot',
  'ui',
  'theme',
  'DesignTokens.kt',
);
fs.mkdirSync(path.dirname(ktOut), { recursive: true });
fs.writeFileSync(ktOut, ktLines.join('\n'), 'utf8');

console.log(`Generated theme tokens -> ${path.relative(root, cssOut)} and ${path.relative(root, ktOut)}`);
