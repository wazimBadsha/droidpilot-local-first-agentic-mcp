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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.ServerConfigState
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.contracts.WorkflowRunSummary
import dev.badhusha.droidpilot.ui.components.InstrumentCard
import dev.badhusha.droidpilot.ui.components.MetricTile
import dev.badhusha.droidpilot.ui.components.StatusPill
import dev.badhusha.droidpilot.ui.theme.LocalSemanticColors

@Composable
fun CommandCenterScreen(
    serverState: ServerConfigState,
    pendingApprovalCount: Int,
    recentRuns: List<WorkflowRunSummary>,
    onToggleServer: () -> Unit,
    onStartTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Command Center", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Local-first Android AI control — read-only defaults and verified actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MCP Endpoint", style = MaterialTheme.typography.titleMedium)
                        StatusPill(if (serverState.running) VerificationStatus.VERIFIED else VerificationStatus.UNVERIFIED)
                    }
                    Text(
                        "${serverState.bindAddress}:${serverState.port}/mcp",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onToggleServer) {
                            Text(if (serverState.running) "Stop Server" else "Start Server")
                        }
                        Button(onClick = onStartTask) {
                            Text("Start a Task")
                        }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "POLICY",
                    value = "RO-1st",
                    hint = "5 high-blast tools off",
                    accent = semantic.telemetry,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "APPROVALS",
                    value = pendingApprovalCount.toString(),
                    hint = "SHA-256 bound queue",
                    accent = if (pendingApprovalCount > 0) semantic.approval else semantic.verified,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Text("Recent Activity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        }
        if (recentRuns.isEmpty()) {
            item {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No workflows executed yet. Use Command to preview a read-only plan.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(recentRuns.size) { index ->
                val run = recentRuns[index]
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(run.goal, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${run.completedSteps}/${run.totalSteps} verified · ${run.timestampLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(run.status)
                    }
                }
            }
        }
    }
}
