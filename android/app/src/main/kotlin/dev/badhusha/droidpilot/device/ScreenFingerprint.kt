// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

import java.security.MessageDigest

/**
 * Deterministic whitespace-normalized SHA-256 UI snapshot fingerprint for stale-UI detection.
 */
object ScreenFingerprint {
    fun compute(snapshotText: String): String {
        val normalized = snapshotText
            .replace("\r\n", "\n")
            .replace(Regex("[ \\t]+"), " ")
            .trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
