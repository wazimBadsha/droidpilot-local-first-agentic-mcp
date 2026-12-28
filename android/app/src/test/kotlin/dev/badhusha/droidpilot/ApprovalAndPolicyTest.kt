// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.security.ApprovalStore
import dev.badhusha.droidpilot.security.IdempotencyGuard
import dev.badhusha.droidpilot.security.SensitivePackagePolicy
import dev.badhusha.droidpilot.workflow.AndroidWorkflowPlanner
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApprovalAndPolicyTest {
    @Test
    fun approvalStoreEnforcesHashExpiryWrongAppAndConcurrentSingleUse() {
        var now = 10_000L
        val store = ApprovalStore(ttlMs = 500L, clockMs = { now })
        val req = store.issue("Tap Send", "gesture_tap", "com.whatsapp", RiskTier.EXTERNAL_SEND, "label=Send", "Send msg")

        assertTrue(store.approve(req.id, "deadbeef").isFailure)

        val req2 = store.issue("Tap Send", "gesture_tap", "com.whatsapp", RiskTier.EXTERNAL_SEND, "label=Send", "Send msg")
        assertTrue(store.approve(req2.id, req2.payloadHash).isSuccess)
        // Wrong targetApp must fail closed
        assertTrue(store.consume(req2.id, "gesture_tap", "com.other.app", "label=Send").isFailure)

        // Concurrent consume: exactly 1 of 8 threads succeeds
        val reqConcurrent = store.issue("Tap Send", "gesture_tap", "com.whatsapp", RiskTier.EXTERNAL_SEND, "label=Send", "Send msg")
        assertTrue(store.approve(reqConcurrent.id, reqConcurrent.payloadHash).isSuccess)
        val pool = Executors.newFixedThreadPool(8)
        val start = CountDownLatch(1)
        val done = CountDownLatch(8)
        val winners = AtomicInteger(0)
        repeat(8) {
            pool.submit {
                start.await()
                if (store.consume(reqConcurrent.id, "gesture_tap", "com.whatsapp", "label=Send").isSuccess) {
                    winners.incrementAndGet()
                }
                done.countDown()
            }
        }
        start.countDown()
        done.await()
        pool.shutdown()
        assertEquals(1, winners.get())

        val req3 = store.issue("Tap Send", "gesture_tap", "com.whatsapp", RiskTier.EXTERNAL_SEND, "label=Send", "Send msg")
        now += 1_000L
        assertTrue(store.approve(req3.id, req3.payloadHash).isFailure)
    }

    @Test
    fun idempotencyGuardEvictsOldestAndExpiresByTtl() {
        var now = 1_000L
        val guard = IdempotencyGuard(maxEntries = 2, ttlMs = 500L, clockMs = { now })
        guard.record("c1", "tap", "k1", "h1", "r1")
        now += 10
        guard.record("c1", "tap", "k2", "h2", "r2")
        now += 10
        guard.record("c1", "tap", "k3", "h3", "r3")
        // k1 evicted due to maxEntries = 2
        assertEquals(IdempotencyGuard.LookupResult.Miss, guard.lookup("c1", "tap", "k1", "h1"))
        assertTrue(guard.lookup("c1", "tap", "k3", "h3") is IdempotencyGuard.LookupResult.Hit)
        // TTL expiry clears remaining entries
        now += 600L
        assertEquals(IdempotencyGuard.LookupResult.Miss, guard.lookup("c1", "tap", "k3", "h3"))
    }

    @Test
    fun sensitivePackagePolicyBlocksSelfAndFinanceApps() {
        assertTrue(SensitivePackagePolicy.isBlocked("dev.badhusha.droidpilot"))
        assertTrue(SensitivePackagePolicy.isBlocked("dev.badhusha.droidpilot.debug"))
        assertTrue(SensitivePackagePolicy.isBlocked("com.example.bankapp"))
        assertTrue(SensitivePackagePolicy.isBlocked("com.google.android.apps.authenticator2"))
        assertFalse(SensitivePackagePolicy.isBlocked("com.example.notes"))
    }

    @Test
    fun plannerStartsReadOnlyAndGatesExternalSend() {
        val plan = AndroidWorkflowPlanner.plan("Draft a WhatsApp reply and check calendar conflicts")
        assertEquals(RiskTier.READ_ONLY, plan.steps.first().riskTier)
        assertTrue(plan.steps.any { it.riskTier == RiskTier.DRAFT })
        assertTrue(plan.steps.any { it.riskTier == RiskTier.EXTERNAL_SEND })
    }
}
