// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

import dev.badhusha.droidpilot.contracts.InstalledAppSummary

data class BridgeOutcome(
    val ok: Boolean,
    val text: String,
    val errorCode: String? = null,
)

/**
 * Clean abstraction between the Ktor MCP server and Android Accessibility / PackageManager APIs.
 * Enables deterministic JVM integration tests without requiring Robolectric or an emulator.
 */
interface AccessibilityBridge {
    fun isConnected(): Boolean
    fun activePackage(): String
    fun snapshot(includeHidden: Boolean = false): BridgeOutcome
    fun findNodes(query: String): BridgeOutcome
    fun inspectNode(nodeIdOrLabel: String): BridgeOutcome
    fun waitForIdle(timeoutMs: Long = 2_000L): BridgeOutcome
    fun listApps(): List<InstalledAppSummary>
    fun launchApp(packageName: String): BridgeOutcome
    fun tap(label: String? = null, nodeId: String? = null, x: Float? = null, y: Float? = null): BridgeOutcome
    fun scroll(direction: String): BridgeOutcome
    fun draftText(text: String, targetLabel: String? = null): BridgeOutcome
    fun pressBack(): BridgeOutcome
    fun pressHome(): BridgeOutcome
}

object DisconnectedAccessibilityBridge : AccessibilityBridge {
    private val offline = BridgeOutcome(
        ok = false,
        text = "DroidPilot Accessibility Service is not enabled. Enable it in Android Settings -> Accessibility.",
        errorCode = "DP_ACCESSIBILITY_OFFLINE",
    )
    override fun isConnected(): Boolean = false
    override fun activePackage(): String = ""
    override fun snapshot(includeHidden: Boolean): BridgeOutcome = offline
    override fun findNodes(query: String): BridgeOutcome = offline
    override fun inspectNode(nodeIdOrLabel: String): BridgeOutcome = offline
    override fun waitForIdle(timeoutMs: Long): BridgeOutcome = offline
    override fun listApps(): List<InstalledAppSummary> = emptyList()
    override fun launchApp(packageName: String): BridgeOutcome = offline
    override fun tap(label: String?, nodeId: String?, x: Float?, y: Float?): BridgeOutcome = offline
    override fun scroll(direction: String): BridgeOutcome = offline
    override fun draftText(text: String, targetLabel: String?): BridgeOutcome = offline
    override fun pressBack(): BridgeOutcome = offline
    override fun pressHome(): BridgeOutcome = offline
}
