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
import dev.badhusha.droidpilot.contracts.WorkflowPlan
import dev.badhusha.droidpilot.ui.components.InstrumentCard
import dev.badhusha.droidpilot.ui.components.RiskBadge
import dev.badhusha.droidpilot.workflow.AndroidWorkflowPlanner

@Composable
fun AssistantCommandScreen(
    onPlanRecorded: (goal: String, stepCount: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var goal by remember { mutableStateOf("") }
    var currentPlan by remember { mutableStateOf<WorkflowPlan?>(null) }

    val quickPrompts = listOf(
        "Check calendar conflicts today",
        "Draft a reply to latest WhatsApp message",
    )

    fun generate(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val plan = AndroidWorkflowPlanner.plan(cleaned)
        currentPlan = plan
        onPlanRecorded(plan.goal, plan.steps.size)
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Command", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Describe a goal in plain language. DroidPilot decomposes it using read-only-first policy.",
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
                onClick = { generate(goal) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Generate Safe Plan")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPrompts.forEach { prompt ->
                    OutlinedButton(
                        onClick = {
                            goal = prompt
                            generate(prompt)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(prompt, maxLines = 2)
                    }
                }
            }
        }
        currentPlan?.let { plan ->
            items(plan.steps.size) { index ->
                val step = plan.steps[index]
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Step ${index + 1} · ${step.tool}", style = MaterialTheme.typography.titleMedium)
                            RiskBadge(step.riskTier)
                        }
                        Text(step.summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
