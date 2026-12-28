# Changelog

All notable changes to **DroidPilot MCP** are recorded in this file.

## [2.0.0] — 2026-12-29

Clean-room independent rebuild under **Apache-2.0** by **Badhusha K**.

### Added
- **Clean-room monorepo foundation** (`brand/`, `contracts/`, `packages/`, `android/`, `apps/web/`, `docs/`, `.github/`).
- **Precision Instrument Design System** (`brand/design-tokens.json`), original geometric vector logo mark (`brand/droidpilot-mark.svg`), and automated token compiler generating Web CSS and Android Compose tokens.
- **`@droidpilot/orchestrator`** zero-dependency Node.js 20+ workflow platform:
  - Natural-language planner covering 10 everyday Android workflows.
  - Server-side policy engine with read-only default, risk tiers, allowlist, sensitive-app denylist, and untrusted-data framing.
  - Cryptographic approval vault (CSPRNG IDs, canonical JSON SHA-256 payload binding, TTL, timing-safe verification, atomic single-use consume).
  - Caller-scoped idempotency ledger and bounded retries (`READ_ONLY` max 2 retries, mutations max 1 attempt).
  - Screen-fingerprint verifier and `STALE_UI` detector.
  - Redacted JSONL audit trail and evidence-backed execution reports.
  - Multi-device target registry (`device-registry.mjs`) and endpoint diagnostics (`health-check.mjs`).
  - Streamable HTTP MCP client (`2025-03-26`) and stdio MCP gateway (`workflow_plan`, `workflow_approve`, `workflow_execute`, `workflow_cancel`, `workflow_report`, `device_list`).
- **`@droidpilot/cli`** (`plan`, `workflows`, `devices`, `health`, `stdio`).
- **`packages/config-tools`** token generator and repo integrity checker (brand consistency, links, zero-secret scan, license check).
- **Clean-room Android project** (`android/privacy-core` pure-JVM PII redactor + `android/app` Kotlin/Compose/Ktor CIO under `dev.badhusha.droidpilot`) with 8 security guards, least-privilege tool registry, `FLAG_SECURE` approval sheet, and 5 task-oriented screens (Command Center, Command, Workflows, Security Center, Developer Hub).
- **Redesigned Web Platform** (`apps/web`): dark/light landing page with live client-side interactive workflow planner preview, architecture diagram, AI client matrix, and 17-section searchable documentation portal.
- **GitHub Actions CI & Security workflows** (`.github/workflows/ci.yml`, `security.yml`).
