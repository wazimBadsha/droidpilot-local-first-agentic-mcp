// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import java.util.concurrent.ConcurrentHashMap

/**
 * Caller-scoped idempotency store preventing cross-client replay disclosure or DoS.
 */
class IdempotencyGuard {
    private data class Cached(val payloadHash: String, val response: String)
    private val store = ConcurrentHashMap<String, Cached>()

    fun lookup(callerId: String, toolName: String, idempotencyKey: String, payloadHash: String): LookupResult {
        val key = "$callerId::$toolName::$idempotencyKey"
        val existing = store[key] ?: return LookupResult.Miss
        return if (existing.payloadHash == payloadHash) {
            LookupResult.Hit(existing.response)
        } else {
            LookupResult.Conflict
        }
    }

    fun record(callerId: String, toolName: String, idempotencyKey: String, payloadHash: String, response: String) {
        store["$callerId::$toolName::$idempotencyKey"] = Cached(payloadHash, response)
    }

    sealed interface LookupResult {
        data object Miss : LookupResult
        data class Hit(val response: String) : LookupResult
        data object Conflict : LookupResult
    }
}
