// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.workflow

import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.contracts.WorkflowPlan
import dev.badhusha.droidpilot.contracts.WorkflowStepPlan
import java.util.UUID

/**
 * Pure-JVM on-device workflow planner decomposing plain-language goals into
 * read-only-first steps with explicit risk classifications.
 */
object AndroidWorkflowPlanner {
    fun plan(goal: String): WorkflowPlan {
        val text = goal.trim()
        require(text.isNotEmpty()) { "Goal must not be empty." }
        val lower = text.lowercase()

        val steps = mutableListOf<WorkflowStepPlan>()
        if (listOf("whatsapp", "slack", "message", "reply", "draft", "gmail", "email").any { lower.contains(it) }) {
            val target = when {
                lower.contains("whatsapp") -> "com.whatsapp"
                lower.contains("gmail") || lower.contains("email") -> "com.google.android.gm"
                lower.contains("slack") -> "com.Slack"
                else -> null
            }
            steps += WorkflowStepPlan(
                id = "msg-read",
                tool = "screen_snapshot",
                targetApp = target,
                riskTier = RiskTier.READ_ONLY,
                summary = "Inspect visible inbox or conversation list (read-only).",
            )
            steps += WorkflowStepPlan(
                id = "msg-draft",
                tool = "input_draft_text",
                targetApp = target,
                riskTier = RiskTier.DRAFT,
                summary = "Insert draft reply without pressing Send (approval required).",
                args = mapOf("text" to "<DRAFT_REPLY_TEXT>"),
            )
            steps += WorkflowStepPlan(
                id = "msg-send",
                tool = "gesture_tap",
                targetApp = target,
                riskTier = RiskTier.EXTERNAL_SEND,
                summary = "Send message checkpoint (explicit SHA-256 human approval).",
                args = mapOf("label" to "Send"),
            )
        }
        if (listOf("calendar", "meeting", "schedule", "conflict", "agenda").any { lower.contains(it) }) {
            steps += WorkflowStepPlan(
                id = "cal-open",
                tool = "app_launch",
                targetApp = "com.google.android.calendar",
                riskTier = RiskTier.READ_ONLY,
                summary = "Open Calendar app to review upcoming agenda.",
                args = mapOf("packageName" to "com.google.android.calendar"),
            )
            steps += WorkflowStepPlan(
                id = "cal-read",
                tool = "screen_snapshot",
                targetApp = "com.google.android.calendar",
                riskTier = RiskTier.READ_ONLY,
                summary = "Scan agenda for overlapping meetings (read-only).",
            )
        }
        if (listOf("clean", "delete", "unsubscribe", "spam").any { lower.contains(it) }) {
            steps += WorkflowStepPlan(
                id = "clean-scan",
                tool = "screen_snapshot",
                targetApp = null,
                riskTier = RiskTier.READ_ONLY,
                summary = "Scan visible items for cleanup candidates (read-only).",
            )
            steps += WorkflowStepPlan(
                id = "clean-apply",
                tool = "gesture_tap",
                targetApp = null,
                riskTier = RiskTier.DESTRUCTIVE,
                summary = "Apply delete/unsubscribe batch (explicit human approval).",
                args = mapOf("label" to "Delete"),
            )
        }
        if (listOf("setting", "wifi", "bluetooth", "battery", "storage").any { lower.contains(it) }) {
            steps += WorkflowStepPlan(
                id = "set-open",
                tool = "app_launch",
                targetApp = "com.android.settings",
                riskTier = RiskTier.READ_ONLY,
                summary = "Open Android Settings to inspect requested screen.",
                args = mapOf("packageName" to "com.android.settings"),
            )
            steps += WorkflowStepPlan(
                id = "set-read",
                tool = "screen_snapshot",
                targetApp = "com.android.settings",
                riskTier = RiskTier.READ_ONLY,
                summary = "Explain visible settings options (read-only).",
            )
        }
        if (steps.isEmpty()) {
            steps += WorkflowStepPlan(
                id = "cap-read",
                tool = "screen_snapshot",
                targetApp = null,
                riskTier = RiskTier.READ_ONLY,
                summary = "Capture active screen state and summarize safely (read-only).",
            )
        }

        return WorkflowPlan(
            id = UUID.randomUUID().toString(),
            goal = text,
            steps = steps.distinctBy { it.id },
            readOnlyDefault = true,
        )
    }
}
