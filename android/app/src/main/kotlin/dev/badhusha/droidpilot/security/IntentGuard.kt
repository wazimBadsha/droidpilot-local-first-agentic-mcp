// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

/**
 * Blocks same-package internal Intent dispatch and dangerous URI permission grant flags.
 */
class IntentGuard(private val ownPackageName: String) {
    private val sensitiveGrantFlags = 0x00000001 or 0x00000002 or 0x00000040 or 0x00000080

    fun isAllowed(targetPackage: String?, flags: Int = 0): Boolean {
        if (!targetPackage.isNullOrBlank() && targetPackage.equals(ownPackageName, ignoreCase = true)) {
            return false
        }
        if ((flags and sensitiveGrantFlags) != 0 && targetPackage.isNullOrBlank()) {
            return false
        }
        return true
    }
}
