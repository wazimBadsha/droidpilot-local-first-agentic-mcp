// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

/**
 * Restricts shared incoming URIs strictly to content:// and enforces a batch cap.
 */
object ShareUriGuard {
    const val MAX_SHARED_ITEMS = 20

    fun filterAllowedSchemes(schemes: List<String?>): List<String> {
        if (schemes.size > MAX_SHARED_ITEMS) return emptyList()
        return schemes.filterNotNull().filter { it.equals("content", ignoreCase = true) }
    }

    fun isAllowedScheme(scheme: String?): Boolean = scheme.equals("content", ignoreCase = true)
}
