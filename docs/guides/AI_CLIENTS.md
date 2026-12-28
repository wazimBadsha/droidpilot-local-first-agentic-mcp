# AI Client Integration Guides

Capabilities differ across AI providers. Verify each client's authentication flow and grant only the minimum Android tools required.

| Client | Transport | Auth | Setup |
| :--- | :--- | :--- | :--- |
| **Claude Code / Gemini CLI / Cursor** | Stdio MCP (`@droidpilot/cli`) | Local process + env vars | Configure `node packages/cli/bin/droidpilot.mjs stdio` |
| **Custom Local / Cloud Agents** | Streamable HTTP (`POST /mcp`) | Bearer token header | Pass `Authorization: Bearer <TOKEN>` via environment variables |
| **ChatGPT** | Streamable HTTP (`POST /mcp`) | OAuth 2.1 + PKCE S256 | Register custom MCP connector over HTTPS tunnel |
| **Gemini** | Streamable HTTP (`POST /mcp`) | OAuth 2.1 + PKCE S256 | Add custom connector in Gemini settings over HTTPS tunnel |
| **Claude.ai** | Streamable HTTP (`POST /mcp`) | OAuth 2.1 + PKCE S256 | Add custom connector with on-device approval verification |
| **Kimi** | Streamable HTTP (`POST /mcp`) | OAuth 2.1 | Configure via plugin builder (verify on target account) |

## Local Stdio Gateway Configuration

Keep credentials exclusively in environment variables — never commit them to JSON config files:

```json
{
  "mcpServers": {
    "droidpilot": {
      "command": "node",
      "args": ["packages/cli/bin/droidpilot.mjs", "stdio"],
      "env": {
        "DROIDPILOT_MCP_URL": "https://your-tunnel-host.example",
        "DROIDPILOT_MCP_TOKEN": "your-rotated-token"
      }
    }
  }
}
```
