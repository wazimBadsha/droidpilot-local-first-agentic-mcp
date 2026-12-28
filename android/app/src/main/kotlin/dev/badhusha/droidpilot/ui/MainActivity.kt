// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.badhusha.droidpilot.DroidPilotApp
import dev.badhusha.droidpilot.ui.screens.DroidPilotShell
import dev.badhusha.droidpilot.ui.theme.DroidPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Protect approval cards and Bearer token UI from automated screen capture.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        val runtime = (application as DroidPilotApp).runtime
        setContent {
            DroidPilotTheme {
                DroidPilotShell(runtime = runtime)
            }
        }
    }
}
