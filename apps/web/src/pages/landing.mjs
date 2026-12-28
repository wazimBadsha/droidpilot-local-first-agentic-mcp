// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import { codeBlock, esc } from '../templates/layout.mjs';

export function renderLandingBody(brand) {
  return `
<section class="hero">
  <div class="container hero-grid">
    <div>
      <span class="eyebrow">v${esc(brand.version)} · ${esc(brand.license)} · MCP ${esc(brand.mcpProtocolVersion)}</span>
      <h1>Local-first Android AI control you can verify before it acts.</h1>
      <p class="lead">${esc(brand.positioning)}</p>
      <div class="cta-row">
        <a class="btn btn-primary" href="docs/index.html#installation">Quick Start Docs</a>
        <a class="btn" href="docs/index.html#workflows">Workflow Guide</a>
        <a class="btn" href="${esc(brand.owner.repo)}" target="_blank" rel="noreferrer">View Source</a>
      </div>
    </div>
    <div class="panel" aria-label="Interactive planner preview">
      <div class="console-header">
        <span class="console-title">PLANNER PREVIEW · CLIENT-SIDE SIMULATION</span>
        <span class="badge badge-ro">READ-ONLY DEFAULT</span>
      </div>
      <form id="planner-preview-form" class="console-input-row">
        <input id="planner-preview-input" class="input" type="text" aria-label="Describe a phone task" value="Review WhatsApp messages, draft a reply, and check calendar conflicts" />
        <button class="btn btn-primary btn-sm" type="submit">Plan</button>
      </form>
      <div class="chip-row">
        <button class="chip" type="button" data-sample-goal="Review WhatsApp messages, draft a reply, and check calendar conflicts">Message + Calendar</button>
        <button class="chip" type="button" data-sample-goal="Clean up spam newsletters and delete old promos">Cleanup review</button>
        <button class="chip" type="button" data-sample-goal="Open my banking wallet and check balance">Test denylist</button>
      </div>
      <div id="planner-preview-output" class="plan-list" aria-live="polite"></div>
      <p class="console-note">Simulated deterministic preview matching <code>@droidpilot/orchestrator</code> policy logic. Not connected to a live phone.</p>
    </div>
  </div>
</section>

<section id="experience">
  <div class="container">
    <h2>Designed Around Tasks, Not Raw Tool Loops</h2>
    <p class="section-sub">Five clear destinations serve both everyday device owners and AI platform developers without exposing internal JSON-RPC clutter.</p>
    <div class="grid-3">
      <article class="card"><span class="badge badge-ok">01</span><h3>Command Center</h3><p>Live endpoint status, read-only posture, pending SHA-256 approval queue, and recent verified runs at a glance.</p></article>
      <article class="card"><span class="badge badge-ro">02</span><h3>Natural Language Command</h3><p>Plain-language task input decomposed into ordered steps with explicit risk badges before anything executes.</p></article>
      <article class="card"><span class="badge badge-warn">03</span><h3>Workflows &amp; Approvals</h3><p>Single-use expiring approval cards bound to exact payload hashes, cancellation controls, and redacted timelines.</p></article>
      <article class="card"><span class="badge badge-err">04</span><h3>Security Center</h3><p>Least-privilege tool toggles (high-blast tools off by default), sensitive-app denylists, and session hygiene.</p></article>
      <article class="card"><span class="badge badge-ro">05</span><h3>Developer Hub</h3><p>Streamable HTTP endpoint config, client setup snippets, tool discovery schemas, and Apache-2.0 ownership details.</p></article>
      <article class="card"><span class="badge badge-ok">06</span><h3>Precision Instrument UI</h3><p>One shared token file drives dark and light themes across both Web docs and Jetpack Compose Android screens.</p></article>
    </div>
  </div>
</section>

<section id="architecture">
  <div class="container">
    <h2>Clean-Room Layered Architecture</h2>
    <p class="section-sub">Zero third-party runtime dependencies in the Node.js orchestrator, CLI, config validators, and static web generator. Clean Kotlin + Compose + Ktor CIO on Android.</p>
    <div class="panel" style="overflow-x:auto;">
      <svg class="arch-svg" viewBox="0 0 920 190" role="img" aria-label="DroidPilot MCP clean-room architecture diagram">
        <rect x="12" y="38" width="170" height="114" rx="12" fill="var(--dp-surface-elevated)" stroke="var(--dp-border-strong)" stroke-width="1.5"/>
        <text x="97" y="80" text-anchor="middle" fill="var(--dp-text-primary)" font-size="14" font-weight="700">AI Clients</text>
        <text x="97" y="102" text-anchor="middle" fill="var(--dp-text-secondary)" font-size="11">ChatGPT · Claude · Gemini</text>
        <text x="97" y="120" text-anchor="middle" fill="var(--dp-text-muted)" font-size="11">Kimi · CLI · Cursor</text>

        <line x1="182" y1="95" x2="232" y2="95" stroke="var(--dp-primary)" stroke-width="2.5"/>
        <rect x="232" y="20" width="248" height="150" rx="12" fill="var(--dp-surface-sunken)" stroke="var(--dp-primary)" stroke-width="1.75"/>
        <text x="356" y="50" text-anchor="middle" fill="var(--dp-primary)" font-size="13" font-weight="700">@droidpilot/orchestrator</text>
        <text x="356" y="74" text-anchor="middle" fill="var(--dp-text-primary)" font-size="11">Planner · Policy · Denylist</text>
        <text x="356" y="96" text-anchor="middle" fill="var(--dp-approval)" font-size="11">SHA-256 Approval Vault</text>
        <text x="356" y="118" text-anchor="middle" fill="var(--dp-telemetry)" font-size="11">Idempotency · Stale-UI Verifier</text>
        <text x="356" y="140" text-anchor="middle" fill="var(--dp-text-muted)" font-size="11">Redacted JSONL Audit · Registry</text>

        <line x1="480" y1="95" x2="532" y2="95" stroke="var(--dp-verified)" stroke-width="2.5"/>
        <rect x="532" y="42" width="150" height="106" rx="12" fill="var(--dp-surface-elevated)" stroke="var(--dp-border-strong)" stroke-width="1.5"/>
        <text x="607" y="84" text-anchor="middle" fill="var(--dp-text-primary)" font-size="13" font-weight="700">MCP Transport</text>
        <text x="607" y="106" text-anchor="middle" fill="var(--dp-text-secondary)" font-size="11">ADB forward / LAN</text>
        <text x="607" y="124" text-anchor="middle" fill="var(--dp-text-muted)" font-size="11">Cloudflare / ngrok</text>

        <line x1="682" y1="95" x2="730" y2="95" stroke="var(--dp-primary)" stroke-width="2.5"/>
        <rect x="730" y="20" width="178" height="150" rx="12" fill="var(--dp-surface-sunken)" stroke="var(--dp-border-strong)" stroke-width="1.5"/>
        <text x="819" y="50" text-anchor="middle" fill="var(--dp-verified)" font-size="13" font-weight="700">Android App</text>
        <text x="819" y="74" text-anchor="middle" fill="var(--dp-text-primary)" font-size="11">dev.badhusha.droidpilot</text>
        <text x="819" y="96" text-anchor="middle" fill="var(--dp-text-secondary)" font-size="11">Ktor CIO + Security Guards</text>
        <text x="819" y="118" text-anchor="middle" fill="var(--dp-text-secondary)" font-size="11">:privacy-core Redactor</text>
        <text x="819" y="140" text-anchor="middle" fill="var(--dp-text-muted)" font-size="11">Accessibility + Compose UI</text>
      </svg>
    </div>
  </div>
</section>

<section id="security">
  <div class="container">
    <h2>Security by Construction</h2>
    <p class="section-sub">Every safety property is enforced in runtime code rather than relying on LLM system prompts.</p>
    <div class="grid-2">
      <article class="card"><h3>Structural Approval Binding</h3><p>Human approvals bind to canonical JSON SHA-256 hashes, expire automatically, compare timing-safely, and consume atomically on execution.</p></article>
      <article class="card"><h3>Sensitive-App &amp; Self-UI Isolation</h3><p>Banking, wallets, authenticators, password managers, and <code>dev.badhusha.droidpilot</code> are blocked from agent inspection, plus <code>FLAG_SECURE</code> on approval screens.</p></article>
      <article class="card"><h3>Bounded Retries &amp; Verification</h3><p>Read-only calls retry up to twice. Mutations execute at most once with caller-scoped idempotency and screen-fingerprint postcondition checks.</p></article>
      <article class="card"><h3>Zero-Leak Audit &amp; Privacy Core</h3><p>Bearer tokens, JWTs, API keys, OTPs, emails, phone numbers, and Luhn-valid cards are redacted before leaving the device or entering logs.</p></article>
    </div>
  </div>
</section>

<section id="clients">
  <div class="container">
    <h2>AI Client Integrations</h2>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Client</th><th>Transport</th><th>Auth</th><th>Configuration Summary</th></tr></thead>
        <tbody>
          <tr><td><strong>Claude Code / Gemini CLI / Cursor</strong></td><td>Stdio MCP</td><td>Env vars</td><td><code>node packages/cli/bin/droidpilot.mjs stdio</code></td></tr>
          <tr><td><strong>Custom Agents</strong></td><td>Streamable HTTP</td><td>Bearer token</td><td><code>POST /mcp</code> with <code>DROIDPILOT_MCP_TOKEN</code></td></tr>
          <tr><td><strong>ChatGPT / Gemini / Claude.ai</strong></td><td>Streamable HTTP</td><td>OAuth 2.1 + PKCE</td><td>HTTPS tunnel (full consent routes slated for v2.2)</td></tr>
          <tr><td><strong>Kimi</strong></td><td>Streamable HTTP</td><td>OAuth 2.1</td><td>Custom plugin builder (verify on target account)</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</section>

<section id="quickstart">
  <div class="container">
    <h2>Quick Start</h2>
    ${codeBlock(`# Run unit, security, gateway, CLI, and token-sync tests\nnode --test packages/orchestrator/test/*.test.mjs packages/cli/test/*.test.mjs packages/config-tools/test/*.test.mjs\n\n# Build & validate landing page + 17-section docs portal\nnode apps/web/scripts/build.mjs\nnode --test apps/web/test/*.test.mjs\n\n# Run clean-room, link, JSON, brand, and secret scan\nnode packages/config-tools/check-integrity.mjs`)}
  </div>
</section>`;
}
