// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.privacy

/**
 * Deterministic pure-JVM PII and credential redactor.
 * Designed to fail safe: callers receive redacted text even if no ML model is present.
 */
class PatternRedactor {
    private data class Rule(val category: RedactionCategory, val regex: Regex, val tag: String)

    private val rules = listOf(
        Rule(RedactionCategory.BEARER_TOKEN, Regex("""Bearer\s+[A-Za-z0-9._~+/=-]+""", RegexOption.IGNORE_CASE), "Bearer <REDACTED_TOKEN>"),
        Rule(RedactionCategory.JWT, Regex("""\beyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\b"""), "<REDACTED_JWT>"),
        Rule(RedactionCategory.API_KEY, Regex("""\b(?:sk|pk|ghp|gho|xoxb|xoxp|AIza)[A-Za-z0-9_-]{16,}\b"""), "<REDACTED_API_KEY>"),
        Rule(RedactionCategory.OTP_CODE, Regex("""\b(?:otp|code|pin|passcode|verification)\s*[:=-]?\s*\d{4,8}\b""", RegexOption.IGNORE_CASE), "<REDACTED_OTP>"),
        Rule(RedactionCategory.EMAIL, Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b"""), "<REDACTED_EMAIL>"),
        Rule(RedactionCategory.CARD_NUMBER, Regex("""\b(?:\d[ -]*?){13,19}\b"""), "<REDACTED_CARD>"),
        Rule(RedactionCategory.PHONE, Regex("""(?<!\w)(?:\+\d{1,3}[\s.-]?)?(?:\(\d{2,4}\)[\s.-]?)?\d{3,4}[\s.-]\d{3,4}(?:[\s.-]\d{2,4})?(?!\w)"""), "<REDACTED_PHONE>"),
    )

    fun redact(input: String): RedactionResult {
        var current = input
        val findings = mutableListOf<RedactionFinding>()
        for (rule in rules) {
            val matches = rule.regex.findAll(current).toList()
            if (matches.isEmpty()) continue
            for (match in matches) {
                if (rule.category == RedactionCategory.CARD_NUMBER && !passesLuhn(match.value)) {
                    continue
                }
                findings += RedactionFinding(
                    category = rule.category,
                    token = rule.tag,
                    start = match.range.first,
                    end = match.range.last + 1,
                )
            }
            current = rule.regex.replace(current) { match ->
                if (rule.category == RedactionCategory.CARD_NUMBER && !passesLuhn(match.value)) {
                    match.value
                } else {
                    rule.tag
                }
            }
        }
        return RedactionResult(sanitizedText = current, findings = findings)
    }

    private fun passesLuhn(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        if (digits.length !in 13..19) return false
        var sum = 0
        var doubleDigit = false
        for (i in digits.lastIndex downTo 0) {
            var n = digits[i] - '0'
            if (doubleDigit) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }
}
