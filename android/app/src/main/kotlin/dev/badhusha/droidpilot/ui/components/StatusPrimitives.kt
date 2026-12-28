// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.ui.theme.LocalSemanticColors

@Composable
fun RiskBadge(tier: RiskTier, modifier: Modifier = Modifier) {
    val semantic = LocalSemanticColors.current
    val (bg, fg) = when (tier) {
        RiskTier.READ_ONLY -> semantic.telemetryContainer to semantic.telemetry
        RiskTier.DRAFT, RiskTier.STATE_CHANGE, RiskTier.EXTERNAL_SEND -> semantic.approvalContainer to semantic.approval
        RiskTier.DESTRUCTIVE, RiskTier.SENSITIVE_APP -> semantic.blockedContainer to semantic.blocked
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = tier.name.replace('_', ' '),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun StatusPill(status: VerificationStatus, modifier: Modifier = Modifier) {
    val semantic = LocalSemanticColors.current
    val (bg, fg) = when (status) {
        VerificationStatus.VERIFIED -> semantic.verifiedContainer to semantic.verified
        VerificationStatus.AWAITING_APPROVAL -> semantic.approvalContainer to semantic.approval
        VerificationStatus.UNVERIFIED -> semantic.telemetryContainer to semantic.telemetry
        VerificationStatus.STALE_UI, VerificationStatus.BLOCKED, VerificationStatus.FAILED -> semantic.blockedContainer to semantic.blocked
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(999.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(6.dp).background(fg, CircleShape))
            Text(text = status.name, color = fg, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun InstrumentCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor ?: semantic.border),
        content = content,
    )
}

@Composable
fun MetricTile(label: String, value: String, hint: String, accent: Color, modifier: Modifier = Modifier) {
    InstrumentCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = LocalSemanticColors.current.textMuted)
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent, fontFamily = FontFamily.Monospace)
            Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
