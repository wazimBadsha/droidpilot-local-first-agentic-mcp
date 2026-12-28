// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.mcp.ToolRegistry
import dev.badhusha.droidpilot.ui.components.InstrumentCard
import dev.badhusha.droidpilot.ui.components.RiskBadge

@Composable
fun SecurityCenterScreen(
    enabledTools: Set<String>,
    requireApprovalForMutations: Boolean,
    onToggleTool: (String, Boolean) -> Unit,
    onToggleRequireApproval: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Security Center", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Persistent least-privilege tool policy. Banking, authenticator, and self-UI packages remain blocked.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Require SHA-256 Approval for Mutations", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Pauses gesture_tap, input_draft_text, and high-blast actions until approved on-device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = requireApprovalForMutations, onCheckedChange = onToggleRequireApproval)
                }
            }
        }
        items(ToolRegistry.defaultTools.size) { i ->
            val tool = ToolRegistry.defaultTools[i]
            val enabled = tool.name in enabledTools
            val tier = runCatching { RiskTier.valueOf(tool.riskTier) }.getOrDefault(RiskTier.STATE_CHANGE)
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RiskBadge(tier)
                        Text(tool.name, style = MaterialTheme.typography.titleMedium)
                        Text(tool.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggleTool(tool.name, it) },
                    )
                }
            }
        }
    }
}
