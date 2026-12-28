# Security Policy

## Reporting a Vulnerability

Please report security issues privately to **Badhusha K** at [connectmemba@gmail.com](mailto:connectmemba@gmail.com) with reproduction steps and affected component. Do not open public issues containing live tokens, device identifiers, or exploit payloads.

## Security Defaults

- Read-only-first workflow planning and Android tool defaults.
- High-blast tools (`shell_execute`, `intent_dispatch`, `uri_open`, `file_delete`, `notification_read`) are disabled by default.
- Sensitive packages (banking, wallets, authenticators, password managers, and `dev.badhusha.droidpilot`) are denylisted from automated interaction.
- Human approval tokens are single-use, expiring, and bound to SHA-256 canonical payload hashes.
- `blockLocalNetworkDownloads` defaults to `true` to prevent SSRF.
- Audit trails automatically redact Bearer tokens, JWTs, API keys, OTPs, emails, and phone numbers.

See [docs/architecture/SECURITY_MODEL.md](docs/architecture/SECURITY_MODEL.md) for the full threat model.
