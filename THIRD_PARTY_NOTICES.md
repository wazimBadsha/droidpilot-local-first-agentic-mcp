# Third-Party Notices

DroidPilot MCP is licensed under **Apache-2.0** (see [LICENSE](LICENSE)) and authored independently by **Badhusha K**. No third-party application source code or media assets are vendored inside this repository.

## Zero-Dependency Runtime Packages

| Package | Runtime | Third-Party Dependencies |
| :--- | :--- | :--- |
| `packages/orchestrator` | Node.js `>=20` ESM | **None** (Node.js built-ins only: `node:crypto`, `node:fs`, `node:path`, `node:readline`, `node:url`) |
| `packages/cli` | Node.js `>=20` ESM | **None** (workspace import of `packages/orchestrator`) |
| `packages/config-tools` | Node.js `>=20` ESM | **None** (Node.js built-ins only) |
| `apps/web` | Node.js `>=20` ESM (build-time) | **None** (pure static HTML/CSS/JS output) |

## Android Application & Privacy Core (Declared in `android/gradle/libs.versions.toml`)

These libraries are resolved from Maven Central / Google Maven at build time and remain under their respective licenses:

| Component | Group / Artifact | License | Source |
| :--- | :--- | :--- | :--- |
| Kotlin Standard Library & Coroutines | `org.jetbrains.kotlin`, `org.jetbrains.kotlinx` | Apache-2.0 | https://github.com/JetBrains/kotlin |
| kotlinx.serialization | `org.jetbrains.kotlinx:kotlinx-serialization-json` | Apache-2.0 | https://github.com/Kotlin/kotlinx.serialization |
| AndroidX Core / Activity / Lifecycle / Navigation | `androidx.*` | Apache-2.0 | https://github.com/androidx/androidx |
| Jetpack Compose & Material 3 | `androidx.compose.*` | Apache-2.0 | https://github.com/androidx/androidx |
| Ktor Server (CIO) & Content Negotiation | `io.ktor:*` | Apache-2.0 | https://github.com/ktorio/ktor |
| SLF4J API (transitive via Ktor) | `org.slf4j:slf4j-api` | MIT | https://www.slf4j.org/license.html |
| JUnit 4 (test-only) | `junit:junit` | EPL-1.0 | https://github.com/junit-team/junit4 |

## Public Standards Referenced

| Specification | Publisher | Reference |
| :--- | :--- | :--- |
| Model Context Protocol (`2025-03-26`) | Model Context Protocol | https://modelcontextprotocol.io/specification |
| JSON-RPC 2.0 | JSON-RPC Working Group | https://www.jsonrpc.org/specification |
| OAuth 2.1 / PKCE (RFC 7636) | IETF | https://datatracker.ietf.org/doc/html/rfc7636 |
| WCAG 2.2 AA Contrast & Focus | W3C | https://www.w3.org/TR/WCAG22/ |
