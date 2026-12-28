// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.mcp

import dev.badhusha.droidpilot.contracts.ToolDescriptor

/**
 * Least-privilege Android MCP tool registry.
 * High-blast tools (shell, raw intents, URI dispatch, file delete, notifications) default OFF.
 */
object ToolRegistry {
    val defaultTools: List<ToolDescriptor> = listOf(
        ToolDescriptor("screen_snapshot", "Read semantic UI hierarchy of active window.", "READ_ONLY", true),
        ToolDescriptor("node_find", "Find visible UI nodes by label or role.", "READ_ONLY", true),
        ToolDescriptor("node_inspect", "Inspect bounds and actions for a UI node.", "READ_ONLY", true),
        ToolDescriptor("screen_wait_idle", "Wait for UI hierarchy to stabilize.", "READ_ONLY", true),
        ToolDescriptor("app_list", "List launchable non-sensitive installed apps.", "READ_ONLY", true),
        ToolDescriptor("app_launch", "Launch an allowlisted app by package name.", "READ_ONLY", true),
        ToolDescriptor("gesture_tap", "Tap a verified UI node or coordinate.", "STATE_CHANGE", true),
        ToolDescriptor("gesture_scroll", "Scroll vertically or horizontally.", "READ_ONLY", true),
        ToolDescriptor("input_draft_text", "Insert draft text without sending or submitting.", "DRAFT", true),
        ToolDescriptor("nav_back", "Perform Android Back navigation.", "READ_ONLY", true),
        ToolDescriptor("nav_home", "Navigate to Android Home screen.", "READ_ONLY", true),
        ToolDescriptor("intent_dispatch", "Send explicit external Intent (self-package blocked).", "STATE_CHANGE", false),
        ToolDescriptor("uri_open", "Open external HTTPS/HTTP URI after SSRF checks.", "STATE_CHANGE", false),
        ToolDescriptor("shell_execute", "Run guarded shell command (off by default).", "DESTRUCTIVE", false),
        ToolDescriptor("file_delete", "Delete user-scoped file after approval.", "DESTRUCTIVE", false),
        ToolDescriptor("notification_read", "Read non-self notifications (OTP risk; opt-in).", "READ_ONLY", false),
    )

    val offByDefaultTools: Set<String> = defaultTools.filterNot { it.defaultEnabled }.map { it.name }.toSet()

    fun isEnabledByDefault(toolName: String): Boolean =
        defaultTools.firstOrNull { it.name == toolName }?.defaultEnabled ?: false
}
