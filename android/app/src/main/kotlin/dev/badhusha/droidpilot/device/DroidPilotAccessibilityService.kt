// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import dev.badhusha.droidpilot.DroidPilotApp
import dev.badhusha.droidpilot.contracts.InstalledAppSummary
import dev.badhusha.droidpilot.privacy.PatternRedactor
import dev.badhusha.droidpilot.security.SensitivePackagePolicy
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Clean-room AccessibilityService implementing AccessibilityBridge for DroidPilot MCP.
 * Blocks DroidPilot's own UI and sensitive banking/authenticator/password apps at runtime.
 */
class DroidPilotAccessibilityService : AccessibilityService(), AccessibilityBridge {
    private val redactor = PatternRedactor()
    private val currentPackage = AtomicReference("")
    private val lastSnapshot = AtomicReference("")

    override fun onServiceConnected() {
        super.onServiceConnected()
        (application as? DroidPilotApp)?.runtime?.attachAccessibilityBridge(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        (application as? DroidPilotApp)?.runtime?.detachAccessibilityBridge(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        (application as? DroidPilotApp)?.runtime?.detachAccessibilityBridge(this)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        currentPackage.set(pkg)
        (application as? DroidPilotApp)?.runtime?.updateActivePackage(pkg)
        if (pkg.equals(packageName, ignoreCase = true) || SensitivePackagePolicy.isBlocked(pkg)) {
            return
        }
        val root = rootInActiveWindow ?: return
        lastSnapshot.set(buildCompactTree(root, maxNodes = 90))
    }

    override fun onInterrupt() = Unit

    override fun isConnected(): Boolean = true

    override fun activePackage(): String = rootInActiveWindow?.packageName?.toString() ?: currentPackage.get()

    override fun snapshot(includeHidden: Boolean): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow
        val raw = if (root != null) {
            buildCompactTree(root, maxNodes = 120, includeHidden = includeHidden)
        } else {
            lastSnapshot.get()
        }
        if (raw.isBlank()) {
            return BridgeOutcome(false, "No readable window content available.", "DP_EMPTY_SCREEN")
        }
        lastSnapshot.set(raw)
        val fp = ScreenFingerprint.compute(raw)
        val redacted = redactor.redact(raw).sanitizedText
        return BridgeOutcome(true, "package=$pkg\nfingerprint=$fp\n$redacted")
    }

    override fun findNodes(query: String): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow ?: return BridgeOutcome(false, "No active window.", "DP_EMPTY_SCREEN")
        val needle = query.trim().lowercase()
        val matches = mutableListOf<String>()
        collectNodes(root) { node, id ->
            val label = nodeLabel(node)
            val viewId = node.viewIdResourceName.orEmpty()
            val role = node.className?.toString()?.substringAfterLast('.').orEmpty()
            if (needle.isEmpty() ||
                label.lowercase().contains(needle) ||
                viewId.lowercase().contains(needle) ||
                role.lowercase().contains(needle)
            ) {
                val bounds = Rect().also { node.getBoundsInScreen(it) }
                matches += "$id | $role | \"${redactor.redact(label).sanitizedText}\" | bounds=${bounds.toShortString()} | click=${node.isClickable} | edit=${node.isEditable}"
            }
            matches.size < 40
        }
        return BridgeOutcome(true, if (matches.isEmpty()) "No matching nodes for '$query'." else matches.joinToString("\n"))
    }

    override fun inspectNode(nodeIdOrLabel: String): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow ?: return BridgeOutcome(false, "No active window.", "DP_EMPTY_SCREEN")
        val found = findTargetNode(root, nodeIdOrLabel, null)
            ?: return BridgeOutcome(false, "Node '$nodeIdOrLabel' not found.", "DP_NODE_NOT_FOUND")
        val bounds = Rect().also { found.getBoundsInScreen(it) }
        val text = buildString {
            appendLine("class=${found.className}")
            appendLine("viewId=${found.viewIdResourceName.orEmpty()}")
            appendLine("label=${redactor.redact(nodeLabel(found)).sanitizedText}")
            appendLine("bounds=${bounds.toShortString()}")
            appendLine("clickable=${found.isClickable}")
            appendLine("editable=${found.isEditable}")
            appendLine("enabled=${found.isEnabled}")
            appendLine("focused=${found.isFocused}")
        }.trimEnd()
        return BridgeOutcome(true, text)
    }

    override fun waitForIdle(timeoutMs: Long): BridgeOutcome {
        val bounded = timeoutMs.coerceIn(200L, 5_000L)
        val start = System.currentTimeMillis()
        var previous = snapshot(false)
        if (!previous.ok) return previous
        var prevFp = ScreenFingerprint.compute(previous.text)
        while (System.currentTimeMillis() - start < bounded) {
            Thread.sleep(250L)
            val current = snapshot(false)
            if (!current.ok) return current
            val curFp = ScreenFingerprint.compute(current.text)
            if (curFp == prevFp) {
                return BridgeOutcome(true, "UI stabilized at fingerprint=$curFp")
            }
            prevFp = curFp
            previous = current
        }
        return BridgeOutcome(true, "UI wait window elapsed; latest fingerprint=$prevFp")
    }

    override fun listApps(): List<InstalledAppSummary> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (SensitivePackagePolicy.isBlocked(pkg)) return@mapNotNull null
                InstalledAppSummary(
                    packageName = pkg,
                    label = info.loadLabel(packageManager)?.toString().orEmpty().ifBlank { pkg },
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    override fun launchApp(packageName: String): BridgeOutcome {
        if (SensitivePackagePolicy.isBlocked(packageName)) {
            return BridgeOutcome(false, "Package '$packageName' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: return BridgeOutcome(false, "No launchable activity found for '$packageName'.", "DP_APP_NOT_FOUND")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            startActivity(launchIntent)
            BridgeOutcome(true, "Launched $packageName")
        }.getOrElse { err ->
            BridgeOutcome(false, "Failed to launch '$packageName': ${err.message}", "DP_LAUNCH_FAILED")
        }
    }

    override fun tap(label: String?, nodeId: String?, x: Float?, y: Float?): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow
        if (root != null && (!label.isNullOrBlank() || !nodeId.isNullOrBlank())) {
            val target = findTargetNode(root, nodeId, label)
            if (target != null) {
                if (target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return BridgeOutcome(true, "Tapped node matching '${label ?: nodeId}'.")
                }
                val rect = Rect().also { target.getBoundsInScreen(it) }
                if (!rect.isEmpty) {
                    return dispatchTapGesture(rect.exactCenterX(), rect.exactCenterY())
                }
            }
            return BridgeOutcome(false, "Target node '${label ?: nodeId}' not found.", "DP_NODE_NOT_FOUND")
        }
        if (x != null && y != null && x >= 0f && y >= 0f) {
            return dispatchTapGesture(x, y)
        }
        return BridgeOutcome(false, "Provide label, nodeId, or non-negative x/y coordinates.", "DP_INVALID_ARGS")
    }

    override fun scroll(direction: String): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow ?: return BridgeOutcome(false, "No active window.", "DP_EMPTY_SCREEN")
        val forward = direction.lowercase() in setOf("down", "right", "forward")
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        var scrolled = false
        collectNodes(root) { node, _ ->
            if (node.isScrollable && node.performAction(action)) {
                scrolled = true
                false
            } else {
                true
            }
        }
        return if (scrolled) {
            BridgeOutcome(true, "Scrolled $direction.")
        } else {
            BridgeOutcome(false, "No scrollable container found for direction '$direction'.", "DP_SCROLL_FAILED")
        }
    }

    override fun draftText(text: String, targetLabel: String?): BridgeOutcome {
        val pkg = activePackage()
        if (SensitivePackagePolicy.isBlocked(pkg)) {
            return BridgeOutcome(false, "Active package '$pkg' is blocked by sensitive-app policy.", "DP_POLICY_DENIED")
        }
        val root = rootInActiveWindow ?: return BridgeOutcome(false, "No active window.", "DP_EMPTY_SCREEN")
        var editable: AccessibilityNodeInfo? = null
        collectNodes(root) { node, _ ->
            if (node.isEditable && (targetLabel.isNullOrBlank() || nodeLabel(node).contains(targetLabel, ignoreCase = true) || node.isFocused)) {
                editable = node
                false
            } else {
                true
            }
        }
        val target = editable ?: return BridgeOutcome(false, "No editable field found.", "DP_NODE_NOT_FOUND")
        if (target.isPassword) {
            return BridgeOutcome(false, "Refusing to insert text into a password field.", "DP_POLICY_DENIED")
        }
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return if (target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            BridgeOutcome(true, "Draft inserted (${text.length} chars) without submitting.")
        } else {
            BridgeOutcome(false, "ACTION_SET_TEXT rejected by target field.", "DP_INPUT_FAILED")
        }
    }

    override fun pressBack(): BridgeOutcome =
        if (performGlobalAction(GLOBAL_ACTION_BACK)) BridgeOutcome(true, "Back navigation dispatched.")
        else BridgeOutcome(false, "Back action failed.", "DP_NAV_FAILED")

    override fun pressHome(): BridgeOutcome =
        if (performGlobalAction(GLOBAL_ACTION_HOME)) BridgeOutcome(true, "Home navigation dispatched.")
        else BridgeOutcome(false, "Home action failed.", "DP_NAV_FAILED")

    private fun dispatchTapGesture(x: Float, y: Float): BridgeOutcome {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        val latch = CountDownLatch(1)
        var succeeded = false
        val accepted = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    succeeded = true
                    latch.countDown()
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    latch.countDown()
                }
            },
            null,
        )
        if (!accepted) return BridgeOutcome(false, "Gesture dispatch rejected.", "DP_GESTURE_FAILED")
        latch.await(1_500L, TimeUnit.MILLISECONDS)
        return if (succeeded) BridgeOutcome(true, "Tapped at (${x.toInt()}, ${y.toInt()}).")
        else BridgeOutcome(false, "Tap gesture cancelled or timed out.", "DP_GESTURE_FAILED")
    }

    private fun buildCompactTree(root: AccessibilityNodeInfo, maxNodes: Int, includeHidden: Boolean = false): String {
        val sb = StringBuilder()
        var index = 0
        fun visit(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || index >= maxNodes || depth > 12) return
            if (includeHidden || node.isVisibleToUser) {
                val label = nodeLabel(node)
                if (label.isNotBlank() || node.isClickable || node.isEditable) {
                    val role = node.className?.toString()?.substringAfterLast('.') ?: "Node"
                    sb.append("  ".repeat(depth)).append("#n").append(index).append(' ').append(role)
                    if (label.isNotBlank()) sb.append(" \"").append(label.replace("\n", " ")).append('"')
                    if (node.isClickable) sb.append(" [click]")
                    if (node.isEditable) sb.append(" [edit]")
                    sb.append('\n')
                    index++
                }
            }
            for (i in 0 until node.childCount) {
                visit(node.getChild(i), depth + 1)
            }
        }
        visit(root, 0)
        return sb.toString().trimEnd()
    }

    private fun collectNodes(root: AccessibilityNodeInfo, visitor: (AccessibilityNodeInfo, String) -> Boolean) {
        var idx = 0
        fun walk(node: AccessibilityNodeInfo?): Boolean {
            if (node == null || idx > 250) return true
            val id = "#n${idx++}"
            if (!visitor(node, id)) return false
            for (i in 0 until node.childCount) {
                if (!walk(node.getChild(i))) return false
            }
            return true
        }
        walk(root)
    }

    private fun findTargetNode(root: AccessibilityNodeInfo, nodeId: String?, label: String?): AccessibilityNodeInfo? {
        var matched: AccessibilityNodeInfo? = null
        collectNodes(root) { node, id ->
            val matchesId = !nodeId.isNullOrBlank() && (id == nodeId || node.viewIdResourceName == nodeId)
            val matchesLabel = !label.isNullOrBlank() && nodeLabel(node).contains(label, ignoreCase = true)
            if (matchesId || matchesLabel) {
                matched = node
                false
            } else {
                true
            }
        }
        return matched
    }

    private fun nodeLabel(node: AccessibilityNodeInfo): String {
        if (node.isPassword) return "<REDACTED_PASSWORD>"
        return node.text?.toString()?.ifBlank { null } ?: node.contentDescription?.toString().orEmpty()
    }
}
