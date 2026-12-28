// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.PendingApproval
import dev.badhusha.droidpilot.ui.theme.LocalSemanticColors

/**
 * Payload-hash-bound approval sheet.
 * Host Activity must apply FLAG_SECURE while this component is visible so automated capture cannot spoof approval.
 */
@Composable
fun ApprovalSheet(
    approval: PendingApproval,
    onApprove: (String, String) -> Unit,
    onDeny: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    InstrumentCard(
        modifier = modifier.fillMaxWidth().semantics { testTag = "approval_sheet_sensitive" },
        borderColor = semantic.approval,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RiskBadge(tier = approval.riskTier)
                Text(
                    text = "EXPIRES ${approval.expiresInSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.approval,
                )
            }
            Text(text = approval.stepTitle, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Target: ${approval.targetApp} · ${approval.canonicalSummary}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "SHA-256: ${approval.payloadHash.take(24)}…",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = semantic.textMuted,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onDeny(approval.id) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Deny")
                }
                Button(
                    onClick = { onApprove(approval.id, approval.payloadHash) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.approval),
                ) {
                    Text("Approve Exact Step")
                }
            }
        }
    }
}
