# Local & Remote Connectivity Guide

DroidPilot MCP defaults to binding locally on **`127.0.0.1:8787`** with cleartext HTTP disallowed outside loopback in `network_security_config.xml`.

## Recommended Connectivity Options

1. **USB / ADB Port Forwarding (Lowest Risk, Zero Internet Exposure)**
   ```powershell
   adb forward tcp:8787 tcp:8787
   $env:DROIDPILOT_MCP_URL = "http://127.0.0.1:8787"
   ```
2. **LAN over Private WireGuard / Tailscale VPN** — Keeps traffic encrypted peer-to-peer without public DNS exposure.
3. **Cloudflare Tunnel (`cloudflared`)** — Recommended HTTPS option for remote AI connectors (ChatGPT, Gemini, Claude.ai). Pair with short Bearer rotation and least-privilege tool toggles.
4. **ngrok HTTPS Tunnel** — Alternative HTTPS tunnel for temporary development sessions; disable immediately after testing.

Never expose port `8787` directly to the public internet without TLS and active Bearer/OAuth authentication.
