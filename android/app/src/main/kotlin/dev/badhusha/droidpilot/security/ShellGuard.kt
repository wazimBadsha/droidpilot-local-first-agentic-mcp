// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

/**
 * Prevents auto-elevation when custom environment variables or working directories are supplied.
 */
object ShellGuard {
    fun allowsAutoElevation(
        command: String,
        allowlist: Set<String>,
        envVars: Map<String, String> = emptyMap(),
        workingDirectory: String? = null,
    ): Boolean {
        if (envVars.isNotEmpty()) return false
        if (!workingDirectory.isNullOrBlank()) return false
        return command.trim() in allowlist
    }
}
