// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
export const esc = (s) =>
  String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');

export const codeBlock = (code) =>
  `<div class="code-wrap"><button class="copy-btn" type="button" aria-label="Copy code">Copy</button><pre><code>${esc(code)}</code></pre></div>`;

export function renderLayout({ title, description, prefix, svgMark, brand, body }) {
  return `<!doctype html>
<html lang="en" data-theme="dark">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${esc(title)}</title>
  <meta name="description" content="${esc(description)}" />
  <link rel="stylesheet" href="${prefix}tokens.css" />
  <link rel="stylesheet" href="${prefix}styles.css" />
</head>
<body>
<a class="skip-link" href="#main-content">Skip to content</a>
<header class="topbar">
  <div class="container topbar-inner">
    <a class="brand" href="${prefix}index.html">
      ${svgMark}
      <span>${esc(brand.productName)}</span>
    </a>
    <button class="btn btn-sm menu-toggle" type="button" data-menu-toggle aria-expanded="false" aria-label="Toggle navigation">Menu</button>
    <nav class="nav" data-primary-nav aria-label="Primary navigation">
      <a href="${prefix}index.html#experience">Experience</a>
      <a href="${prefix}index.html#architecture">Architecture</a>
      <a href="${prefix}index.html#security">Security</a>
      <a href="${prefix}index.html#clients">AI Clients</a>
      <a href="${prefix}docs/index.html">Docs</a>
      <a href="${esc(brand.owner.repo)}" target="_blank" rel="noreferrer">GitHub</a>
      <button class="btn btn-sm" type="button" data-theme-toggle>Light theme</button>
    </nav>
  </div>
</header>
<main id="main-content">${body}</main>
<footer class="footer">
  <div class="container footer-inner">
    <div>
      <strong>${esc(brand.productName)}</strong> v${esc(brand.version)} · ${esc(brand.license)} ·
      Authored by <a href="${esc(brand.owner.portfolio)}" target="_blank" rel="noreferrer">${esc(brand.owner.name)}</a>
      (<a href="mailto:${esc(brand.owner.email)}">${esc(brand.owner.email)}</a>)
    </div>
    <div class="footer-links">
      <a href="${prefix}docs/index.html">Docs</a>
      <a href="${esc(brand.owner.repo)}" target="_blank" rel="noreferrer">Repository</a>
      <a href="${esc(brand.owner.github)}" target="_blank" rel="noreferrer">GitHub</a>
      <a href="${esc(brand.owner.linkedin)}" target="_blank" rel="noreferrer">LinkedIn</a>
      <a href="${esc(brand.owner.x)}" target="_blank" rel="noreferrer">X</a>
      <a href="${esc(brand.owner.portfolio)}" target="_blank" rel="noreferrer">Portfolio</a>
    </div>
  </div>
</footer>
<script src="${prefix}app.js"></script>
</body>
</html>
`;
}
