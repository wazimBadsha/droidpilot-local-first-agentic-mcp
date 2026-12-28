# DroidPilot MCP

**Local-first, policy-enforced Android AI agent platform built on the Model Context Protocol (MCP).**

> *"My AI agent can securely understand my request, interact with my Android device, complete approved workflows, verify results, and report what happened."*

- **Owner & Author:** Badhusha K · [Portfolio](https://badhusha-dev.vercel.app/) · [GitHub](https://github.com/wazimBadsha) · [LinkedIn](https://www.linkedin.com/in/badhushak) · [X](https://x.com/badhusha0071) · [connectmemba@gmail.com](mailto:connectmemba@gmail.com)
- **License:** [Apache-2.0](LICENSE) (clean-room original implementation — see [NOTICE](NOTICE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md))
- **Protocol:** MCP Streamable HTTP (`2025-03-26`) + JSON-RPC 2.0 + stdio gateway

---

## Why DroidPilot MCP?

Most mobile AI tools pass raw screen-tap loops straight to an LLM with no risk boundaries, no approval binding, and no proof that a tap actually worked. DroidPilot MCP is redesigned from the ground up around **task-oriented UX** and **structural safety**:

1. **Read-only by default** — Plans inspect first; high-blast Android tools (`shell_execute`, `intent_dispatch`, `uri_open`, `file_delete`, `notification_read`) ship disabled.
2. **Cryptographic approval binding** — Every consequential step generates a single-use, expiring approval bound to `SHA-256(canonicalJson(step))`. Changing one character after approval fails closed.
3. **Caller-scoped idempotency & bounded retries** — `READ_ONLY` calls retry at most twice; mutations execute **at most once** with `(callerId, stepId)` conflict detection.
4. **Verified outcomes, never silent guesses** — Screen-state fingerprinting detects `STALE_UI` and refuses to mark unverified actions as succeeded.
5. **Redacted local-first audit trails** — Bearer tokens, JWTs, API keys, OTPs, emails, and phone numbers are scrubbed before JSONL logging or report generation.
6. **Zero-dependency core packages** — `@droidpilot/orchestrator`, `@droidpilot/cli`, `packages/config-tools`, and `apps/web` run on Node.js 20+ built-ins alone.

---

## Architecture at a Glance

```text
brand/                       Single source of truth: identity.json, design-tokens.json, SVG mark
contracts/                   Shared JSON Schemas: mcp-tools, workflow, error-codes
packages/
  orchestrator/              Zero-dep Node 20+ workflow planner, policy, approvals, verifier, audit, transports
  cli/                       Developer CLI (`droidpilot plan | workflows | devices | health | stdio`)
  config-tools/              Design-token compiler (Web CSS + Android Kotlin) & repo integrity checker
android/
  privacy-core/              Pure-JVM Kotlin PII redaction & pseudonym vault
  app/                       Clean-room Kotlin + Jetpack Compose + Ktor CIO app (`dev.badhusha.droidpilot`)
apps/
  web/                       Landing page, interactive NL planner preview & 17-section docs portal
docs/                        UX spec, design system, architecture, ADRs, security model, guides, roadmap
```

See [docs/architecture/SYSTEM_ARCHITECTURE.md](docs/architecture/SYSTEM_ARCHITECTURE.md), [docs/design/UX_SPEC.md](docs/design/UX_SPEC.md), [docs/design/DESIGN_SYSTEM.md](docs/design/DESIGN_SYSTEM.md), and [docs/architecture/SECURITY_MODEL.md](docs/architecture/SECURITY_MODEL.md).

---

## Quick Start

### 1. Run Orchestrator, CLI & Integrity Tests (Node.js 20+)

```powershell
# Sync design tokens -> Web CSS & Android Kotlin
node packages/config-tools/generate-theme.mjs

# Run all Node.js test suites (uses local mock MCP server; zero real device mutations)
node --test packages/orchestrator/test/*.test.mjs packages/cli/test/*.test.mjs packages/config-tools/test/*.test.mjs

# Build & validate the landing page + 17-section docs portal
node apps/web/scripts/build.mjs
node --test apps/web/test/*.test.mjs

# Run repository integrity, link, brand & secret scan
node packages/config-tools/check-integrity.mjs
```

### 2. Plan a Workflow & Explore the CLI

```powershell
node packages/cli/bin/droidpilot.mjs workflows
node packages/cli/bin/droidpilot.mjs plan "Review WhatsApp messages, draft a reply, and check calendar conflicts"
```

### 3. Connect to a Live Android MCP Endpoint (Never Commit Secrets)

```powershell
$env:DROIDPILOT_MCP_URL = "https://<your-tunnel-or-lan-host>"
$env:DROIDPILOT_MCP_TOKEN = "<your-rotated-token>"
node packages/cli/bin/droidpilot.mjs health
```

### 4. Attach to Claude Code / Gemini CLI / Cursor via Stdio MCP

```json
{
  "mcpServers": {
    "droidpilot": {
      "command": "node",
      "args": ["packages/cli/bin/droidpilot.mjs", "stdio"]
    }
  }
}
```

### 5. Android Build (`android/`)

The clean-room Android app (`dev.badhusha.droidpilot`) and pure-JVM `:privacy-core` module require **JDK 17+**, **Android SDK (API 35)**, and **Gradle 8.11+** to compile and execute JUnit tests. On machines without `ANDROID_HOME`, see [docs/guides/ANDROID_SETUP.md](docs/guides/ANDROID_SETUP.md) and [docs/roadmap/ROADMAP.md](docs/roadmap/ROADMAP.md) for current verification boundaries.

---

## Documentation

- [UX Specification & Information Architecture](docs/design/UX_SPEC.md)
- [Design System ("Precision Instrument")](docs/design/DESIGN_SYSTEM.md)
- [System Architecture & ADRs](docs/architecture/SYSTEM_ARCHITECTURE.md)
- [Capability Inventory](docs/architecture/CAPABILITY_INVENTORY.md)
- [Security Model & STRIDE Analysis](docs/architecture/SECURITY_MODEL.md)
- [AI Client Integrations](docs/guides/AI_CLIENTS.md)
- [Local & Remote Connectivity](docs/guides/CONNECTIVITY.md)
- [Android Setup Guide](docs/guides/ANDROID_SETUP.md)
- [Roadmap & Known Limitations](docs/roadmap/ROADMAP.md)

---

## Contributing & Security

See [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [CHANGELOG.md](CHANGELOG.md).
