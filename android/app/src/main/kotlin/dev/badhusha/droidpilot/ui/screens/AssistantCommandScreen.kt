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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.ui.components.InstrumentCard
import dev.badhusha.droidpilot.ui.components.RiskBadge

private data class PreviewStep(val summary: String, val tier: RiskTier)

@Composable
fun AssistantCommandScreen(
    modifier: Modifier = Modifier,
) {
    var goal by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf<List<PreviewStep>>(emptyList()) }

    val quickPrompts = listOf(
        "Check calendar conflicts today",
        "Draft a reply to latest message",
        "Inspect settings for battery usage",
    )

    fun buildPreview(input: String) {
        val lower = input.lowercase()
        steps = when {
            lower.contains("reply") || lower.contains("message") -> listOf(
                PreviewStep("Read visible conversation list (read-only)", RiskTier.READ_ONLY),
                PreviewStep("Insert drafted reply without sending", RiskTier.DRAFT),
                PreviewStep("Tap Send (requires explicit SHA-256 approval)", RiskTier.EXTERNAL_SEND),
            )
            lower.contains("delete") || lower.contains("clean") -> listOf(
                PreviewStep("Scan visible items to list cleanup candidates", RiskTier.READ_ONLY),
                PreviewStep("Apply destructive cleanup (requires approval)", RiskTier.DESTRUCTIVE),
            )
            else -> listOf(
                PreviewStep("Capture active screen snapshot (read-only)", RiskTier.READ_ONLY),
                PreviewStep("Summarize structured findings with untrusted-data framing", RiskTier.READ_ONLY),
            )
        }
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Command", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Describe a goal in plain language. DroidPilot plans read-only steps first.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                label = { Text("What should your agent do?") },
                placeholder = { Text("e.g., Check calendar conflicts and draft a reply") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
        }
        item {
            Button(
                onClick = { if (goal.isNotBlank()) buildPreview(goal) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Generate Safe Plan")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPrompts.take(2).forEach { prompt ->
                    OutlinedButton(
                        onClick = {
                            goal = prompt
                            buildPreview(prompt)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(prompt, maxLines = 2)
                    }
                }
            }
        }
        items(steps.size) { index ->
            val step = steps[index]
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Step ${index + 1}", style = MaterialTheme.typography.titleMedium)
                        RiskBadge(step.tier)
                    }
                    Text(step.summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
