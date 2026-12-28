// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import java.net.URI
import java.security.MessageDigest
import java.util.Base64

/**
 * Pure-JVM OAuth 2.1 validation primitives: PKCE S256 & strict loopback redirect checking.
 */
object OAuthCore {
    fun verifyPkceS256(codeVerifier: String, expectedChallenge: String): Boolean {
        if (codeVerifier.length !in 43..128) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        val computed = Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.US_ASCII),
            expectedChallenge.toByteArray(Charsets.US_ASCII),
        )
    }

    fun isSafeLoopbackRedirect(rawUri: String): Boolean {
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return false
        if (uri.scheme != "http") return false
        if (uri.rawUserInfo != null || uri.rawFragment != null) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "127.0.0.1" || host == "localhost" || host == "::1" || host == "[::1]"
    }
}
