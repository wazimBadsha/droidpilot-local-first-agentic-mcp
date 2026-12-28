// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.contracts

import kotlinx.serialization.Serializable

enum class RiskTier {
    READ_ONLY,
    DRAFT,
    STATE_CHANGE,
    EXTERNAL_SEND,
    DESTRUCTIVE,
    SENSITIVE_APP,
}

enum class VerificationStatus {
    VERIFIED,
    UNVERIFIED,
    STALE_UI,
    AWAITING_APPROVAL,
    BLOCKED,
    FAILED,
}

@Serializable
data class ToolDescriptor(
    val name: String,
    val description: String,
    val riskTier: String,
    val defaultEnabled: Boolean,
    val requiresApprovalByDefault: Boolean = false,
)

@Serializable
data class InstalledAppSummary(
    val packageName: String,
    val label: String,
)

data class PendingApproval(
    val id: String,
    val stepTitle: String,
    val toolName: String,
    val targetApp: String,
    val riskTier: RiskTier,
    val payloadHash: String,
    val canonicalSummary: String,
    val expiresAtEpochMs: Long,
    val status: ApprovalStatus = ApprovalStatus.PENDING,
) {
    fun remainingSeconds(nowEpochMs: Long = System.currentTimeMillis()): Int =
        ((expiresAtEpochMs - nowEpochMs).coerceAtLeast(0L) / 1000L).toInt()
}

enum class ApprovalStatus {
    PENDING,
    APPROVED,
    DENIED,
    CONSUMED,
    EXPIRED,
}

data class WorkflowStepPlan(
    val id: String,
    val tool: String,
    val targetApp: String?,
    val riskTier: RiskTier,
    val summary: String,
    val args: Map<String, String> = emptyMap(),
)

data class WorkflowPlan(
    val id: String,
    val goal: String,
    val steps: List<WorkflowStepPlan>,
    val readOnlyDefault: Boolean = true,
)

data class WorkflowRunSummary(
    val id: String,
    val goal: String,
    val status: VerificationStatus,
    val completedSteps: Int,
    val totalSteps: Int,
    val timestampLabel: String,
)

data class ServerConfigState(
    val bindAddress: String = "127.0.0.1",
    val port: Int = 8787,
    val running: Boolean = false,
    val accessibilityConnected: Boolean = false,
    val activePackage: String = "",
    val privacyModeEnabled: Boolean = true,
    val requireApprovalForMutations: Boolean = true,
    val blockLocalNetworkDownloads: Boolean = true,
    val autoStopMinutes: Int = 30,
)

data class AuditRecord(
    val timestamp: String,
    val event: String,
    val summary: String,
    val status: VerificationStatus,
)
