# DroidPilot MCP — System Architecture

## 1. Architectural Overview

DroidPilot MCP is a **clean-room, local-first Android AI agent platform** organized as a zero-dependency-core monorepo licensed under **Apache-2.0**.

```mermaid
flowchart TB
    subgraph Clients["AI Clients & Developers"]
        Assistants["ChatGPT / Claude / Gemini / Kimi"]
        Agents["CLI / Claude Code / Gemini CLI / Cursor"]
        Web["Web Console & 17-Section Docs (apps/web)"]
    end

    subgraph Orchestrator["@droidpilot/orchestrator (Node.js 20+ Zero-Dep ESM)"]
        Planner["planner/workflow-planner.mjs"]
        Policy["policy/policy-engine.mjs"]
        Vault["approval/approval-vault.mjs"]
        Ledger["execution/idempotency-ledger.mjs"]
        Verifier["verification/state-verifier.mjs"]
        Audit["audit/audit-trail.mjs"]
        Registry["core/device-registry.mjs"]
        Runtime["core/workflow-runtime.mjs"]
        HttpClient["transport/http-mcp-client.mjs"]
        StdioGw["transport/stdio-mcp-gateway.mjs"]
    end

    subgraph Android["Android Runtime (dev.badhusha.droidpilot)"]
        ComposeUI["Task-Oriented Material 3 UI\n(Command Center / Command / Workflows / Security / Dev Hub)"]
        McpSvc["McpForegroundService + McpHttpServer\n(Ktor CIO, Streamable HTTP 2025-03-26)"]
        Guards["security/*\n(TokenAuthenticator, KeystoreSecretStore, RateLimiter,\nOAuthCore, IntentGuard, ShareUriGuard, ShellGuard, IdempotencyGuard)"]
        Device["device/*\n(DroidPilotAccessibilityService, ScreenFingerprint, NotificationGuard)"]
        Privacy[":privacy-core\n(PatternRedactor, PseudonymVault)"]
    end

    Agents --> StdioGw
    StdioGw --> Runtime
    Runtime --> Planner
    Runtime --> Policy
    Runtime --> Vault
    Runtime --> Ledger
    Runtime --> Verifier
    Runtime --> Audit
    Runtime --> Registry
    Runtime --> HttpClient
    HttpClient -->|"Bearer + HTTPS/LAN /mcp"| McpSvc
    Assistants -->|"OAuth 2.1 + PKCE /mcp"| McpSvc
    McpSvc --> Guards
    Guards --> Device
    Guards --> Privacy
    ComposeUI --> McpSvc
```

## 2. Module Boundaries & Dependency Direction

Strict acyclic dependency rules:

1. `brand/` + `contracts/` — leaf specs (no code imports).
2. `packages/config-tools/` — reads `brand/` and generates CSS/Kotlin theme files + runs integrity checks.
3. `packages/orchestrator/` — zero external npm dependencies; depends only on Node.js built-ins.
4. `packages/cli/` — thin command-line adapter over `@droidpilot/orchestrator`.
5. `apps/web/` — static generator reading `brand/` and `contracts/` to build landing page, interactive planner preview, and 17-section documentation portal.
6. `android/privacy-core/` — pure-JVM Kotlin PII redaction & pseudonymization engine (zero Android SDK dependency).
7. `android/app/` — Kotlin + Jetpack Compose + Ktor CIO Android application under `dev.badhusha.droidpilot`, depending on `:privacy-core`.

## 3. Architecture Decision Records (ADRs)

| ADR | Decision | Justification | Alternatives Rejected |
| :--- | :--- | :--- | :--- |
| **ADR-01** | Clean-room rewrite under **Apache-2.0** (`dev.badhusha.droidpilot`) | Eliminates GPLv3 copyleft entanglement and legacy architecture debt; ensures unambiguous ownership by Badhusha K. | Forking/rebranding existing GPLv3 app |
| **ADR-02** | Zero-dependency Node.js 20+ ESM for `@droidpilot/orchestrator`, `@droidpilot/cli`, and `apps/web` | Zero supply-chain risk, instant execution on dev laptops and CI, native `node:test`, native `crypto`/`fetch`/`AbortController`. | Heavy npm frameworks / bundler toolchains |
| **ADR-03** | Ktor CIO engine on Android (minimal footprint) | Pure-Kotlin coroutine server, clean middleware pipeline for rate limits, security headers, and live Bearer rotation. | Embedding Netty + bulky transitive deps |
| **ADR-04** | Single-source design tokens (`brand/design-tokens.json`) compiled to CSS + Kotlin | Guarantees visual consistency across Web and Android without manual hex drift. | Separate hand-maintained palettes |
| **ADR-05** | Payload-bound SHA-256 approvals + screen-fingerprint verification | Blocks TOCTOU tampering, duplicate side effects, and false-positive "success" claims after silent UI stalls. | Prompt-only safety disclaimers |
| **ADR-06** | Local-first JSONL redacted audit logs (no cloud backend) | Protects user privacy, avoids backend hosting cost and attack surface, keeps audit trails inspectable offline. | Hosted telemetry database |

## 4. Compatibility Strategy

`@droidpilot/orchestrator` communicates using the public **MCP Streamable HTTP (`2025-03-26`)** specification (JSON or SSE responses). It works with the clean-room `dev.badhusha.droidpilot` Android server **and** any standards-compliant Android MCP endpoint via configurable tool mapping.
