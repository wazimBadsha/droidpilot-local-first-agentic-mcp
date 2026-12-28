# DroidPilot MCP — Security Model & Threat Analysis

## 1. Core Security Thesis

Prompt warnings alone do **not** prevent indirect prompt injection or rogue agent loops. DroidPilot MCP enforces security structurally at the **policy**, **cryptographic approval**, **transport**, and **Android runtime** boundaries.

## 2. STRIDE Threat Matrix

| Threat | Example Attack | Mitigation Enforced in Code |
| :--- | :--- | :--- |
| **Spoofing** | Replayed or brute-forced Bearer token / forged OAuth loopback redirect | `TokenAuthenticator` uses SHA-256 constant-time comparison and live token rotation snapshot; `OAuthCore` enforces PKCE S256 and rejects `userInfo` / `fragment` in loopback redirects. |
| **Tampering (TOCTOU)** | Agent swaps message recipient or amount after human approves draft | `ApprovalVault` binds every approval to `SHA-256(canonicalJson({stepId, tool, targetApp, args}))`, verified timing-safely and consumed atomically on use. |
| **Repudiation** | Unclear record of which agent triggered a phone action | `AuditTrail` records timestamped, redacted JSONL events for plan creation, approvals, blocks, executions, stale halts, and cancellations. |
| **Information Disclosure** | Logs leak tokens/OTPs; `ShareReceiver` reads `file://`; cross-caller idempotency leak | `AuditTrail` & `PatternRedactor` scrub secrets/PII; `ShareUriGuard` allows `content://` only with batch cap; `IdempotencyGuard` scopes keys by `(callerId, tool, key)`; `data_extraction_rules.xml` blocks cloud/D2D extraction of secrets. |
| **Denial of Service** | Flooded `/mcp` or `/token` requests; infinite retry loop on failing phone action | `RateLimiter` enforces sliding-window per-caller limits; `HttpMcpClient` enforces request timeouts, `AbortController` cancellation, max 2 retries on `READ_ONLY`, and **max 1 attempt** on mutations. |
| **Elevation of Privilege** | Indirect prompt injection instructs agent to tap banking app, self-disable security, or dispatch internal Intent | `PolicyEngine` blocks sensitive/banking/authenticator/self (`dev.badhusha.droidpilot`) packages; `IntentGuard` blocks same-package targets; `ShellGuard` refuses auto-elevation when `envs` or `workdir` are set; high-blast tools default OFF. |

## 3. Indirect Prompt Injection Defenses

1. Every tool result read from Android UI is wrapped by `wrapUntrustedData()` with explicit boundary tags warning consuming models to treat screen text strictly as passive data.
2. Mutating tools (`DRAFT`, `STATE_CHANGE`, `EXTERNAL_SEND`, `DESTRUCTIVE`) require payload-bound human approval — injected text inside a chat message cannot self-authorize sending or deleting.
3. Sensitive views (`ApprovalSheet`, credential cards) carry `FLAG_SECURE` and `accessibilityDataSensitive` flags so screen capture/accessibility loops cannot read or spoof approval codes.
4. `NotificationGuard` excludes notifications emitted by `dev.badhusha.droidpilot` itself.

## 4. Non-Negotiable Safety Invariants

- Read-only default on planning and fresh Android tool configuration.
- Zero automatic retries on non-`READ_ONLY` operations.
- Never report `VERIFIED` unless postcondition text matches or screen fingerprint changes.
- Zero secrets, device IDs, or private tunnel URLs in Git history, logs, or reports.
- `blockLocalNetworkDownloads = true` by default to prevent SSRF.
