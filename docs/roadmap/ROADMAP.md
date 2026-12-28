# Roadmap & Known Limitations

## v2.0.0 — Clean-Room Foundation (Current)

- [x] Independent Apache-2.0 repository with fresh Git history under Badhusha K.
- [x] Precision Instrument design system (`brand/design-tokens.json`) + automated Web/Android token sync + original SVG brand mark.
- [x] Shared JSON Schema contracts (`contracts/`).
- [x] Zero-dependency `@droidpilot/orchestrator` with planner, policy engine, SHA-256 approval vault, caller-scoped idempotency, state verifier, redacted audit trail, multi-device registry, health diagnostics, HTTP MCP client, and stdio MCP gateway.
- [x] Zero-dependency `@droidpilot/cli` and `packages/config-tools` integrity checker.
- [x] Clean-room Android project structure (`android/privacy-core` + `android/app` under `dev.badhusha.droidpilot`).
- [x] Redesigned landing page with interactive client-side NL planner preview + 17-section searchable docs portal (`apps/web`).
- [x] GitHub Actions CI & Security workflows.

## Known Limitations (Honest Status)

- **Android Gradle compilation not yet executed on this workstation:** `ANDROID_HOME` (Android SDK API 35) and standalone `gradle` are not installed in this local environment. All Kotlin source, XML resources, and JUnit tests are cleanly written and structurally audited, and must be compiled/executed in GitHub Actions or an Android Studio environment before APK release.
- **On-device OAuth 2.1 consent UI & CIMD fetcher:** `OAuthCore` implements PKCE S256 verification and strict loopback redirect validation; full dynamic client registration routes and browser consent screen flow are scheduled for v2.1.
- **Accessibility gesture execution:** `DroidPilotAccessibilityService` implements snapshot capture, SHA-256 screen fingerprinting, and safe text-drafting hooks; rich multi-window scroll/swipe/node-cache tuning is scheduled for v2.1.
- **Web interactive planner preview:** Demonstrates real client-side deterministic planning logic (`workflow-planner` behavior) in the browser without claiming to control a live connected phone.

## Upcoming Milestones

- **v2.1 — Android Runtime Verification:** Run `:privacy-core:test`, `:app:testDebugUnitTest`, `:app:assembleDebug`, ktlint/detekt, and real-device Pixel testing via CI & Android Studio.
- **v2.2 — Full OAuth 2.1 Server & Persistent Audit Export:** Complete `/register`, `/authorize`, `/token` Ktor routes with persistent encrypted DataStore/Keystore storage and live audit viewer export.
- **v2.3 — MCP `2025-11-25` Elicitation & Tasks:** Adopt native MCP Elicitation for interactive human approvals across compliant AI clients.
- **v2.4 — Vision-Assisted Privacy Shield:** Add optional offline OCR bounding-box redaction for screenshots before transmitting to remote LLMs.
