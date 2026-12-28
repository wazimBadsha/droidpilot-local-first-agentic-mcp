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
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.AuditRecord
import dev.badhusha.droidpilot.contracts.PendingApproval
import dev.badhusha.droidpilot.ui.components.ApprovalSheet
import dev.badhusha.droidpilot.ui.components.InstrumentCard
import dev.badhusha.droidpilot.ui.components.StatusPill

@Composable
fun WorkflowsScreen(
    approvals: List<PendingApproval>,
    auditEntries: List<AuditRecord>,
    onApprove: (String, String) -> Unit,
    onDeny: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Workflows", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Pending payload-bound approvals and redacted execution timeline.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Text("Pending Approvals (${approvals.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (approvals.isEmpty()) {
            item {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No actions waiting for approval.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(approvals.size) { i ->
                ApprovalSheet(approval = approvals[i], onApprove = onApprove, onDeny = onDeny)
            }
        }
        item {
            Text("Audit Timeline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        }
        items(auditEntries.size) { i ->
            val entry = auditEntries[i]
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(entry.status)
                    Text(entry.event, style = MaterialTheme.typography.titleMedium)
                    Text(entry.summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(entry.timestamp, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
