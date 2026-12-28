// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.privacy

enum class RedactionCategory {
    BEARER_TOKEN,
    JWT,
    API_KEY,
    OTP_CODE,
    EMAIL,
    PHONE,
    CARD_NUMBER,
}

data class RedactionFinding(
    val category: RedactionCategory,
    val token: String,
    val start: Int,
    val end: Int,
)

data class RedactionResult(
    val sanitizedText: String,
    val findings: List<RedactionFinding>,
) {
    val redactedCount: Int get() = findings.size
}
