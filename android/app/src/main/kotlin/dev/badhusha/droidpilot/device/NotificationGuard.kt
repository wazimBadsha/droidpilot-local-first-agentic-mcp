// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

/**
 * Prevents exposing DroidPilot's own approval or status notifications to AI agents.
 */
class NotificationGuard(private val ownPackageName: String) {
    fun isVisibleToAgent(sourcePackage: String?): Boolean =
        !sourcePackage.isNullOrBlank() && !sourcePackage.equals(ownPackageName, ignoreCase = true)
}
