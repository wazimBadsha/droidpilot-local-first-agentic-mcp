// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.contracts.ServerConfigState
import dev.badhusha.droidpilot.contracts.VerificationStatus

private enum class Destination(val label: String, val icon: ImageVector) {
    CENTER("Center", Icons.Outlined.Dashboard),
    COMMAND("Command", Icons.Outlined.AutoAwesome),
    WORKFLOWS("Workflows", Icons.Outlined.PlaylistPlay),
    SECURITY("Security", Icons.Outlined.Security),
    DEVELOPER("Dev Hub", Icons.Outlined.Code),
}

@Composable
fun DroidPilotShell(auditLog: AuditEventLog) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var serverState by remember { mutableStateOf(ServerConfigState()) }
    val destination = Destination.entries[selectedTab]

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
                pendingApprovalCount = 0,
                recentRuns = emptyList(),
                onToggleServer = {
                    val next = !serverState.running
                    serverState = serverState.copy(running = next)
                    auditLog.append(
                        if (next) "SERVER_ENABLED" else "SERVER_PAUSED",
                        if (next) "User toggled MCP server ON" else "User paused MCP server",
                        VerificationStatus.VERIFIED,
                    )
                },
                onStartTask = { selectedTab = Destination.COMMAND.ordinal },
                modifier = mod,
            )
            Destination.COMMAND -> AssistantCommandScreen(modifier = mod)
            Destination.WORKFLOWS -> WorkflowsScreen(
                approvals = emptyList(),
                auditEntries = auditLog.snapshot(),
                onApprove = { _, _ -> },
                onDeny = { },
                modifier = mod,
            )
            Destination.SECURITY -> SecurityCenterScreen(modifier = mod)
            Destination.DEVELOPER -> DeveloperHubScreen(modifier = mod)
        }
    }
}
