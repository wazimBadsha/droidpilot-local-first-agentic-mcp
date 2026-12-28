// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

/**
 * Sliding-window per-caller rate limiter protecting MCP endpoints from floods.
 */
class RateLimiter(
    private val maxRequests: Int = 60,
    private val windowMs: Long = 60_000L,
    private val clockMs: () -> Long = System::currentTimeMillis,
) {
    private val buckets = ConcurrentHashMap<String, ArrayDeque<Long>>()

    fun allow(key: String): Boolean {
        val now = clockMs()
        val cutoff = now - windowMs
        val deque = buckets.computeIfAbsent(key) { ArrayDeque() }
        synchronized(deque) {
            while (deque.isNotEmpty() && deque.first() <= cutoff) {
                deque.removeFirst()
            }
            if (deque.size >= maxRequests) return false
            deque.addLast(now)
            return true
        }
    }
}
