# Contributing to DroidPilot MCP

Thank you for contributing to **DroidPilot MCP**.

## Ownership & Licensing

All original contributions are licensed under **Apache-2.0** (see [LICENSE](LICENSE)). Do not submit GPLv3-derived source code, third-party screenshots, or unattributed assets. List any new external dependency and its license in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Workflow

1. Branch from `main` using a descriptive prefix (`feat/`, `fix/`, `docs/`, `security/`).
2. Keep changes focused and respect module boundaries documented in [docs/architecture/SYSTEM_ARCHITECTURE.md](docs/architecture/SYSTEM_ARCHITECTURE.md).
3. Update `brand/design-tokens.json` (never hand-edit generated `tokens.css` or `DesignTokens.kt`), then run `node packages/config-tools/generate-theme.mjs`.
4. Never commit tokens, `.env`, `*.local.json`, device serials, private tunnel URLs, or personal logs.
5. Run all relevant checks before opening a draft PR:

```powershell
node --test packages/orchestrator/test/*.test.mjs packages/cli/test/*.test.mjs packages/config-tools/test/*.test.mjs
node apps/web/scripts/build.mjs
node --test apps/web/test/*.test.mjs
node packages/config-tools/check-integrity.mjs
```
