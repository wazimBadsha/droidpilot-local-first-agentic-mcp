// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternRedactorTest {
    private val redactor = PatternRedactor()

    @Test
    fun redactsCredentialsEmailsOtpsAndPhones() {
        val input = "Bearer abcDEF123 otp: 918273 mail dev@example.com call +1 555-222-3344 sk-1234567890abcdefghij"
        val result = redactor.redact(input)
        assertFalse(result.sanitizedText.contains("abcDEF123"))
        assertFalse(result.sanitizedText.contains("918273"))
        assertFalse(result.sanitizedText.contains("dev@example.com"))
        assertFalse(result.sanitizedText.contains("555-222-3344"))
        assertFalse(result.sanitizedText.contains("sk-123456"))
        assertTrue(result.redactedCount >= 5)
    }

    @Test
    fun pseudonymVaultIsolatesAliases() {
        val vault = PseudonymVault()
        val aliasA = vault.pseudonymize(RedactionCategory.EMAIL, "a@example.com")
        val aliasB = vault.pseudonymize(RedactionCategory.EMAIL, "a@example.com")
        assertEquals(aliasA, aliasB)
        assertEquals("a@example.com", vault.resolveOrNull(aliasA))
        vault.clear()
        assertEquals(null, vault.resolveOrNull(aliasA))
    }
}
