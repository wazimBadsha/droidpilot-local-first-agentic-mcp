// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import dev.badhusha.droidpilot.device.NotificationGuard
import dev.badhusha.droidpilot.security.IdempotencyGuard
import dev.badhusha.droidpilot.security.IntentGuard
import dev.badhusha.droidpilot.security.OAuthCore
import dev.badhusha.droidpilot.security.RateLimiter
import dev.badhusha.droidpilot.security.ShareUriGuard
import dev.badhusha.droidpilot.security.ShellGuard
import dev.badhusha.droidpilot.security.TokenAuthenticator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityGuardsTest {
    @Test
    fun bearerRotationAppliesImmediately() {
        val auth = TokenAuthenticator("initial-token-value-123456")
        assertTrue(auth.authenticateHeader("Bearer initial-token-value-123456"))
        auth.rotateToken("rotated-token-value-654321")
        assertFalse(auth.authenticateHeader("Bearer initial-token-value-123456"))
        assertTrue(auth.authenticateHeader("Bearer rotated-token-value-654321"))
    }

    @Test
    fun intentGuardBlocksSelfPackage() {
        val guard = IntentGuard("dev.badhusha.droidpilot")
        assertFalse(guard.isAllowed("dev.badhusha.droidpilot"))
        assertTrue(guard.isAllowed("com.example.reader"))
    }

    @Test
    fun shareUriGuardAllowsContentOnlyAndCapsCount() {
        assertTrue(ShareUriGuard.isAllowedScheme("content"))
        assertFalse(ShareUriGuard.isAllowedScheme("file"))
        assertEquals(1, ShareUriGuard.filterAllowedSchemes(listOf("content", "file")).size)
    }

    @Test
    fun shellGuardBlocksAutoElevationWithEnvOrWorkdir() {
        val allow = setOf("ls")
        assertTrue(ShellGuard.allowsAutoElevation("ls", allow))
        assertFalse(ShellGuard.allowsAutoElevation("ls", allow, envVars = mapOf("LD_PRELOAD" to "/x")))
        assertFalse(ShellGuard.allowsAutoElevation("ls", allow, workingDirectory = "/tmp"))
    }

    @Test
    fun oauthCoreRejectsUserInfoAndFragmentInLoopback() {
        assertTrue(OAuthCore.isSafeLoopbackRedirect("http://127.0.0.1:4321/cb"))
        assertFalse(OAuthCore.isSafeLoopbackRedirect("http://user:pass@127.0.0.1:4321/cb"))
        assertFalse(OAuthCore.isSafeLoopbackRedirect("http://127.0.0.1:4321/cb#frag"))
    }

    @Test
    fun idempotencyGuardScopesByCaller() {
        val guard = IdempotencyGuard()
        guard.record("alice", "tap", "k1", "hashA", "ok")
        assertEquals(IdempotencyGuard.LookupResult.Miss, guard.lookup("bob", "tap", "k1", "hashA"))
        assertEquals(IdempotencyGuard.LookupResult.Conflict, guard.lookup("alice", "tap", "k1", "hashB"))
    }

    @Test
    fun rateLimiterEnforcesWindow() {
        var now = 1000L
        val limiter = RateLimiter(maxRequests = 2, windowMs = 1000L, clockMs = { now })
        assertTrue(limiter.allow("c1"))
        assertTrue(limiter.allow("c1"))
        assertFalse(limiter.allow("c1"))
        now += 1500L
        assertTrue(limiter.allow("c1"))
    }

    @Test
    fun notificationGuardExcludesSelfPackage() {
        val guard = NotificationGuard("dev.badhusha.droidpilot")
        assertFalse(guard.isVisibleToAgent("dev.badhusha.droidpilot"))
        assertTrue(guard.isVisibleToAgent("com.example.chat"))
    }
}
