// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.privacy

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Session-scoped pseudonym map preventing raw PII from leaving the Android device.
 * Callers must never echo resolved plaintext values in error messages or logs.
 */
class PseudonymVault {
    private val forward = ConcurrentHashMap<String, String>()
    private val reverse = ConcurrentHashMap<String, String>()
    private val counters = ConcurrentHashMap<String, AtomicInteger>()

    fun pseudonymize(category: RedactionCategory, rawValue: String): String {
        val key = "${category.name}:$rawValue"
        return forward.computeIfAbsent(key) {
            val next = counters.computeIfAbsent(category.name) { AtomicInteger(0) }.incrementAndGet()
            val alias = "[${category.name}_$next]"
            reverse[alias] = rawValue
            alias
        }
    }

    fun resolveOrNull(alias: String): String? = reverse[alias]

    fun clear() {
        forward.clear()
        reverse.clear()
        counters.clear()
    }
}
