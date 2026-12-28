// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.ui.screens.DroidPilotShell
import dev.badhusha.droidpilot.ui.theme.DroidPilotTheme

class MainActivity : ComponentActivity() {
    private val auditLog = AuditEventLog().apply {
        append("APP_INITIALIZED", "Least-privilege defaults active (5 high-blast tools OFF).", VerificationStatus.VERIFIED)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Protect approval cards and developer secrets from automated screenshot capture.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            DroidPilotTheme {
                DroidPilotShell(auditLog = auditLog)
            }
        }
    }
}
