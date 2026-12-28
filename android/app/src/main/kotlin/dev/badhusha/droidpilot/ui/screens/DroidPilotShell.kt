// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import dev.badhusha.droidpilot.mcp.McpForegroundService
import dev.badhusha.droidpilot.runtime.DroidPilotRuntime

private enum class Destination(val label: String, val icon: ImageVector) {
    CENTER("Center", Icons.Outlined.Dashboard),
    COMMAND("Command", Icons.Outlined.AutoAwesome),
    WORKFLOWS("Workflows", Icons.AutoMirrored.Outlined.PlaylistPlay),
    SECURITY("Security", Icons.Outlined.Security),
    DEVELOPER("Dev Hub", Icons.Outlined.Code),
}

@Composable
fun DroidPilotShell(runtime: DroidPilotRuntime) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val serverState by runtime.serverState.collectAsState()
    val enabledTools by runtime.enabledTools.collectAsState()
    val pendingApprovals by runtime.pendingApprovals.collectAsState()
    val auditEntries by runtime.auditEntries.collectAsState()
    val workflowRuns by runtime.workflowRuns.collectAsState()
    val destination = Destination.entries[selectedTab]

    val openA11ySettings = {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = index == selectedTab,
                        onClick = { selectedTab = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val mod = Modifier.padding(innerPadding)
        when (destination) {
            Destination.CENTER -> CommandCenterScreen(
                serverState = serverState,
                enabledToolCount = enabledTools.size,
                pendingApprovalCount = pendingApprovals.size,
                recentRuns = workflowRuns,
                onToggleServer = {
                    if (serverState.running) McpForegroundService.stop(context)
                    else McpForegroundService.start(context)
                },
                onOpenAccessibilitySettings = openA11ySettings,
                onStartTask = { selectedTab = Destination.COMMAND.ordinal },
                modifier = mod,
            )
            Destination.COMMAND -> AssistantCommandScreen(
                onPlanRecorded = { goal, count -> runtime.recordPlannedRun(goal, count) },
                modifier = mod,
            )
            Destination.WORKFLOWS -> WorkflowsScreen(
                approvals = pendingApprovals,
                auditEntries = auditEntries,
                onApprove = { id, hash -> runtime.approve(id, hash) },
                onDeny = { id -> runtime.deny(id) },
                modifier = mod,
            )
            Destination.SECURITY -> SecurityCenterScreen(
                enabledTools = enabledTools,
                requireApprovalForMutations = serverState.requireApprovalForMutations,
                onToggleTool = { name, on -> runtime.setToolEnabled(name, on) },
                onToggleRequireApproval = { on -> runtime.setRequireApprovalForMutations(on) },
                modifier = mod,
            )
            Destination.DEVELOPER -> DeveloperHubScreen(
                accessibilityConnected = serverState.accessibilityConnected,
                maskedToken = runtime.maskedTokenPreview(),
                fullTokenProvider = { runtime.bearerTokenForDisplay() },
                onRotateToken = { runtime.rotateBearerToken() },
                onOpenAccessibilitySettings = openA11ySettings,
                modifier = mod,
            )
        }
    }
}
