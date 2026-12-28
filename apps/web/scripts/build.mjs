// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { renderDocsBody } from '../src/pages/docs.mjs';
import { renderLandingBody } from '../src/pages/landing.mjs';
import { renderLayout } from '../src/templates/layout.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '../../..');
const brand = JSON.parse(fs.readFileSync(path.join(root, 'brand', 'identity.json'), 'utf8'));
const svgMark = fs.readFileSync(path.join(root, 'brand', 'droidpilot-mark.svg'), 'utf8').trim();
const srcDir = path.join(root, 'apps', 'web', 'src');
const distDir = path.join(root, 'apps', 'web', 'dist');
const docsDir = path.join(distDir, 'docs');

fs.rmSync(distDir, { recursive: true, force: true });
fs.mkdirSync(docsDir, { recursive: true });

fs.copyFileSync(path.join(srcDir, 'tokens.css'), path.join(distDir, 'tokens.css'));
fs.copyFileSync(path.join(srcDir, 'styles.css'), path.join(distDir, 'styles.css'));
fs.copyFileSync(path.join(srcDir, 'app.js'), path.join(distDir, 'app.js'));

fs.writeFileSync(
  path.join(distDir, 'index.html'),
  renderLayout({
    title: `${brand.productName} — ${brand.tagline}`,
    description: brand.description,
    prefix: '',
    svgMark,
    brand,
    body: renderLandingBody(brand),
  }),
  'utf8',
);

fs.writeFileSync(
  path.join(docsDir, 'index.html'),
  renderLayout({
    title: `Documentation — ${brand.productName}`,
    description: `Complete 17-section documentation for ${brand.productName}.`,
    prefix: '../',
    svgMark,
    brand,
    body: renderDocsBody(brand),
  }),
  'utf8',
);

console.log(`Built ${brand.productName} web portal -> ${path.relative(root, distDir)}`);
