// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.brand.ProductIdentity
import dev.badhusha.droidpilot.ui.components.InstrumentCard

@Composable
fun DeveloperHubScreen(
    accessibilityConnected: Boolean,
    maskedToken: String,
    fullTokenProvider: () -> String,
    onRotateToken: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var reveal by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Developer Hub", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "MCP endpoint, encrypted Bearer token controls, diagnostics, and ownership.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Streamable HTTP Endpoint", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "POST http://${ProductIdentity.DEFAULT_BIND_ADDRESS}:${ProductIdentity.DEFAULT_PORT}/mcp\nGET  http://${ProductIdentity.DEFAULT_BIND_ADDRESS}:${ProductIdentity.DEFAULT_PORT}/health\nProtocol: ${ProductIdentity.MCP_PROTOCOL_VERSION}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "ADB forward: adb forward tcp:${ProductIdentity.DEFAULT_PORT} tcp:${ProductIdentity.DEFAULT_PORT}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onOpenAccessibilitySettings, modifier = Modifier.fillMaxWidth()) {
                        Text(if (accessibilityConnected) "Accessibility Connected (Manage)" else "Enable Accessibility Service")
                    }
                }
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bearer Token (AndroidKeyStore AES-256-GCM)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (reveal) fullTokenProvider() else maskedToken,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { reveal = !reveal }, modifier = Modifier.weight(1f)) {
                            Text(if (reveal) "Hide" else "Reveal")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(fullTokenProvider())) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Copy")
                        }
                        Button(onClick = { onRotateToken(); reveal = false }, modifier = Modifier.weight(1f)) {
                            Text("Rotate")
                        }
                    }
                    Text(
                        "Protected by FLAG_SECURE. Rotation applies immediately with zero restart.",
                        style = MaterialTheme.typography.labelSmall,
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
