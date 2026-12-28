// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import java.util.concurrent.ConcurrentHashMap

/**
 * Caller-scoped, TTL-bounded idempotency store preventing cross-client replay disclosure,
 * duplicate side effects, and unbounded memory growth.
 */
class IdempotencyGuard(
    private val maxEntries: Int = 1_000,
    private val ttlMs: Long = 24 * 60 * 60 * 1000L,
    private val clockMs: () -> Long = System::currentTimeMillis,
) {
    private data class Cached(val payloadHash: String, val response: String, val recordedAtMs: Long)
    private val store = ConcurrentHashMap<String, Cached>()

    fun lookup(callerId: String, toolName: String, idempotencyKey: String, payloadHash: String): LookupResult {
        prune()
        val key = "$callerId::$toolName::$idempotencyKey"
        val existing = store[key] ?: return LookupResult.Miss
        return if (existing.payloadHash == payloadHash) {
            LookupResult.Hit(existing.response)
        } else {
            LookupResult.Conflict
        }
    }

    fun record(callerId: String, toolName: String, idempotencyKey: String, payloadHash: String, response: String) {
        prune()
        if (store.size >= maxEntries) {
            val oldest = store.entries.minByOrNull { it.value.recordedAtMs }?.key
            if (oldest != null) store.remove(oldest)
        }
        store["$callerId::$toolName::$idempotencyKey"] = Cached(payloadHash, response, clockMs())
    }

    private fun prune() {
        val cutoff = clockMs() - ttlMs
        store.entries.removeIf { it.value.recordedAtMs <= cutoff }
    }

    sealed interface LookupResult {
        data object Miss : LookupResult
        data class Hit(val response: String) : LookupResult
        data object Conflict : LookupResult
    }
}
