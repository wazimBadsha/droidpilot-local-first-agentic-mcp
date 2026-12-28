// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import dev.badhusha.droidpilot.contracts.ApprovalStatus
import dev.badhusha.droidpilot.contracts.PendingApproval
import dev.badhusha.droidpilot.contracts.RiskTier
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure-JVM human-in-the-loop approval store with CSPRNG IDs, SHA-256 payload binding,
 * TTL expiration, timing-safe comparison, and atomic single-use consumption.
 */
class ApprovalStore(
    private val ttlMs: Long = 5 * 60 * 1000L,
    private val clockMs: () -> Long = System::currentTimeMillis,
) {
    private val random = SecureRandom()
    private val records = ConcurrentHashMap<String, PendingApproval>()

    fun computePayloadHash(toolName: String, targetApp: String, canonicalArgs: String): String {
        val canonical = "$toolName|$targetApp|$canonicalArgs"
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun issue(
        stepTitle: String,
        toolName: String,
        targetApp: String,
        riskTier: RiskTier,
        canonicalArgs: String,
        canonicalSummary: String,
    ): PendingApproval {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        val id = bytes.joinToString("") { "%02x".format(it) }
        val approval = PendingApproval(
            id = id,
            stepTitle = stepTitle,
            toolName = toolName,
            targetApp = targetApp,
            riskTier = riskTier,
            payloadHash = computePayloadHash(toolName, targetApp, canonicalArgs),
            canonicalSummary = canonicalSummary,
            expiresAtEpochMs = clockMs() + ttlMs,
            status = ApprovalStatus.PENDING,
        )
        records[id] = approval
        return approval
    }

    fun approve(approvalId: String, expectedPayloadHash: String): Result<PendingApproval> {
        val current = records[approvalId] ?: return Result.failure(IllegalArgumentException("Approval not found"))
        if (clockMs() > current.expiresAtEpochMs) {
            records[approvalId] = current.copy(status = ApprovalStatus.EXPIRED)
            return Result.failure(IllegalStateException("Approval expired"))
        }
        if (current.status != ApprovalStatus.PENDING) {
            return Result.failure(IllegalStateException("Approval state is ${current.status}"))
        }
        if (!constantTimeEquals(current.payloadHash, expectedPayloadHash)) {
            records[approvalId] = current.copy(status = ApprovalStatus.DENIED)
            return Result.failure(SecurityException("Payload hash mismatch"))
        }
        val approved = current.copy(status = ApprovalStatus.APPROVED)
        records[approvalId] = approved
        return Result.success(approved)
    }

    fun deny(approvalId: String): Boolean {
        val current = records[approvalId] ?: return false
        if (current.status == ApprovalStatus.CONSUMED) return false
        records[approvalId] = current.copy(status = ApprovalStatus.DENIED)
        return true
    }

    fun consume(approvalId: String, toolName: String, targetApp: String, canonicalArgs: String): Result<PendingApproval> {
        val current = records[approvalId] ?: return Result.failure(IllegalArgumentException("Approval not found"))
        if (clockMs() > current.expiresAtEpochMs) {
            records[approvalId] = current.copy(status = ApprovalStatus.EXPIRED)
            return Result.failure(IllegalStateException("Approval expired"))
        }
        if (current.status != ApprovalStatus.APPROVED) {
            return Result.failure(IllegalStateException("Approval status is ${current.status}"))
        }
        val expectedHash = computePayloadHash(toolName, targetApp, canonicalArgs)
        if (!constantTimeEquals(current.payloadHash, expectedHash)) {
            records[approvalId] = current.copy(status = ApprovalStatus.DENIED)
            return Result.failure(SecurityException("Approval payload hash mismatch"))
        }
        val consumed = current.copy(status = ApprovalStatus.CONSUMED)
        if (!records.replace(approvalId, current, consumed)) {
            return Result.failure(IllegalStateException("Approval already consumed concurrently"))
        }
        return Result.success(consumed)
    }

    fun listPending(): List<PendingApproval> {
        val now = clockMs()
        return records.values
            .filter { it.status == ApprovalStatus.PENDING && now <= it.expiresAtEpochMs }
            .sortedBy { it.expiresAtEpochMs }
    }

    fun listAll(): List<PendingApproval> {
        val now = clockMs()
        return records.values.map {
            if (it.status == ApprovalStatus.PENDING && now > it.expiresAtEpochMs) it.copy(status = ApprovalStatus.EXPIRED) else it
        }.sortedByDescending { it.expiresAtEpochMs }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}
