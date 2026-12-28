// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.audit

import dev.badhusha.droidpilot.contracts.AuditRecord
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.privacy.PatternRedactor
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Bounded, redacted in-memory audit event buffer preventing secrets from entering UI or logs.
 */
class AuditEventLog(
    private val maxEntries: Int = 250,
    private val redactor: PatternRedactor = PatternRedactor(),
) {
    private val entries = CopyOnWriteArrayList<AuditRecord>()

    fun append(event: String, summary: String, status: VerificationStatus) {
        val cleanSummary = redactor.redact(summary).sanitizedText
        entries += AuditRecord(
            timestamp = Instant.now().toString(),
            event = event,
            summary = cleanSummary,
            status = status,
        )
        while (entries.size > maxEntries) {
            entries.removeAt(0)
        }
    }

    fun snapshot(): List<AuditRecord> = entries.toList().asReversed()
}
