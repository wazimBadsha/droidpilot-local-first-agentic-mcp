// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicReference

/**
 * Constant-time SHA-256 Bearer authenticator with live token rotation (zero restart needed).
 */
class TokenAuthenticator(initialToken: String) {
    private val activeTokenHash = AtomicReference<ByteArray>(sha256(initialToken))

    fun rotateToken(newToken: String) {
        require(newToken.length >= 24) { "Bearer token must be at least 24 characters." }
        activeTokenHash.set(sha256(newToken))
    }

    fun authenticateHeader(authorizationHeader: String?): Boolean {
        if (authorizationHeader.isNullOrBlank()) return false
        if (!authorizationHeader.startsWith("Bearer ", ignoreCase = true)) return false
        val supplied = authorizationHeader.substring(7).trim()
        if (supplied.isEmpty()) return false
        return MessageDigest.isEqual(activeTokenHash.get(), sha256(supplied))
    }

    fun callerFingerprint(authorizationHeader: String?): String {
        val raw = authorizationHeader?.trim().orEmpty()
        return sha256(raw).joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun sha256(value: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
}
