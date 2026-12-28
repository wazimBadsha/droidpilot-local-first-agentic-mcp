# DroidPilot MCP — Capability Inventory & Re-Architecture Matrix

Before restructuring from a clean slate, every useful product capability was evaluated and classified independently.

| Capability | Classification | New Location | Rationale |
| :--- | :--- | :--- | :--- |
| Brand & owner identity configuration | **Refactor** | `brand/identity.json`, `android/.../ProductIdentity.kt` | Upgraded to include design tokens, Android package, and Apache-2.0 metadata. |
| Design system & theming | **Replace** | `brand/design-tokens.json`, `packages/config-tools/generate-theme.mjs` | Replaced generic styling with cohesive Precision Instrument dark/light tokens synced to Web & Android. |
| Natural-language workflow planner (10 workflows) | **Refactor** | `packages/orchestrator/src/planner/workflow-planner.mjs` | Domain-modularized, device-aware, supports custom steps while enforcing read-only-first ordering. |
| Server-side policy engine & risk tiers | **Refactor** | `packages/orchestrator/src/policy/policy-engine.mjs` | Self-control-plane updated to `dev.badhusha.droidpilot`; clean allowlist + sensitive-app denylist + untrusted data framing. |
| Cryptographic approval binding (SHA-256, TTL, single-use) | **Refactor** | `packages/orchestrator/src/approval/approval-vault.mjs` | Timing-safe hash compare, atomic consume, structured error codes from `contracts/error-codes.json`. |
| Caller-scoped idempotency & stale-UI verifier | **Refactor** | `packages/orchestrator/src/execution/`, `verification/` | Separated into focused modules with explicit postcondition evidence. |
| Redacted audit trail & evidence reports | **Refactor** | `packages/orchestrator/src/audit/audit-trail.mjs` | Expanded secret/PII redaction patterns + JSONL append-only output + structured counts. |
| Multi-device target registry | **New** | `packages/orchestrator/src/core/device-registry.mjs` | Enables managing multiple phones/emulators with per-device policies and credential-free summaries. |
| Streamable HTTP MCP client & stdio gateway | **Refactor** | `packages/orchestrator/src/transport/` | Switched to `DROIDPILOT_*` env vars, added `device_list` and endpoint diagnostics tool. |
| Endpoint health & security header probe | **New** | `packages/orchestrator/src/diagnostics/health-check.mjs` | Verifies TLS scheme, MCP handshake, protocol version, and response headers without leaking tokens. |
| Android MCP server & foreground lifecycle | **Independently reimplement** | `android/app/.../mcp/` | Clean-room Ktor CIO server under `dev.badhusha.droidpilot` with rate limiter, security headers, live Bearer snapshot, and inactivity auto-stop. |
| Android security guards (Auth, Keystore, OAuth, Intent, Share, Shell, Idempotency) | **Independently reimplement** | `android/app/.../security/` | Clean-room Kotlin implementations with zero inherited GPLv3 source and dedicated unit tests. |
| Accessibility snapshot & notification guard | **Independently reimplement** | `android/app/.../device/` | Minimal semantic snapshot, SHA-256 screen fingerprint, own-package notification exclusion. |
| Pure-JVM PII redaction engine | **Independently reimplement** | `android/privacy-core/` | Clean Kotlin module handling emails, phones, JWTs, Bearer tokens, API keys, OTPs, and card-like sequences. |
| Android UI (5 task-oriented screens) | **Replace** | `android/app/.../ui/screens/` | Rebuilt around Command Center, NL Command, Workflows, Security Center, and Developer Hub with `FLAG_SECURE` approval sheet. |
| Developer CLI | **Refactor** | `packages/cli/bin/droidpilot.mjs` | Added `plan`, `workflows`, `health`, `stdio`, and `devices` subcommands with clear help output. |
| Website & Documentation Portal | **Replace** | `apps/web/` | Original SVG mark, interactive client-side NL planner preview, dark/light theme, mobile drawer, 17 docs sections, zero borrowed GIFs. |
| Upstream `vendor/` Go/Rust tunnel binaries | **Remove** | Documented in `docs/guides/CONNECTIVITY.md` | Avoids complex native cross-compile toolchain bloat and signed-only upstream tunnel lock-in; recommend LAN, Cloudflare Tunnel, or ngrok. |
| Legacy GPLv3 upstream source & demo GIFs | **Remove** | Not imported | Excluded completely to guarantee clean-room Apache-2.0 ownership. |
