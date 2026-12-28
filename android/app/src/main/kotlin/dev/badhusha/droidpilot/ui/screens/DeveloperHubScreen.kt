// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.brand.ProductIdentity
import dev.badhusha.droidpilot.ui.components.InstrumentCard

@Composable
fun DeveloperHubScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Developer Hub", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "MCP protocol configuration, diagnostics, and product ownership.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Streamable HTTP Endpoint", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "POST http://${ProductIdentity.DEFAULT_BIND_ADDRESS}:${ProductIdentity.DEFAULT_PORT}/mcp\nProtocol: ${ProductIdentity.MCP_PROTOCOL_VERSION}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Use ADB port forwarding for local access or Cloudflare Tunnel / ngrok for HTTPS remote clients.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About ${ProductIdentity.PRODUCT_NAME}", style = MaterialTheme.typography.titleMedium)
                    Text("Version ${ProductIdentity.VERSION} · ${ProductIdentity.LICENSE}")
                    Text("Package: ${ProductIdentity.PACKAGE_NAME}", fontFamily = FontFamily.Monospace)
                    Text("Owner: ${ProductIdentity.OWNER_NAME} (${ProductIdentity.OWNER_EMAIL})")
                    Text("GitHub: ${ProductIdentity.REPO_URL}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Portfolio: ${ProductIdentity.PORTFOLIO_URL}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
