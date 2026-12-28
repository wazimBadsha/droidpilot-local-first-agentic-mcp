// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import dev.badhusha.droidpilot.privacy.PatternRedactor
import java.util.concurrent.atomic.AtomicReference

/**
 * Clean-room AccessibilityService capturing compact, privacy-redacted UI snapshots.
 * Explicitly skips DroidPilot's own package to prevent self-inspection or approval spoofing.
 */
class DroidPilotAccessibilityService : AccessibilityService() {
    private val redactor = PatternRedactor()
    private val latestSnapshot = AtomicReference<String>("")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg.equals(packageName, ignoreCase = true)) return
        val root = rootInActiveWindow ?: return
        latestSnapshot.set(captureCompactTree(root, maxNodes = 80))
    }

    override fun onInterrupt() {
        // No-op: service remains responsive to explicit stop controls.
    }

    fun readLatestRedactedSnapshot(): String {
        val raw = latestSnapshot.get()
        return if (raw.isBlank()) "" else redactor.redact(raw).sanitizedText
    }

    private fun captureCompactTree(root: AccessibilityNodeInfo, maxNodes: Int): String {
        val sb = StringBuilder()
        var count = 0
        fun visit(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || count >= maxNodes || depth > 12) return
            val label = node.text?.toString() ?: node.contentDescription?.toString()
            if (!label.isNullOrBlank() || node.isClickable || node.isEditable) {
                sb.append("  ".repeat(depth))
                    .append(node.className?.toString()?.substringAfterLast('.') ?: "Node")
                if (!label.isNullOrBlank()) sb.append(" \"").append(label.replace("\n", " ")).append('"')
                if (node.isClickable) sb.append(" [click]")
                if (node.isEditable) sb.append(" [edit]")
                sb.append('\n')
                count++
            }
            for (i in 0 until node.childCount) {
                visit(node.getChild(i), depth + 1)
            }
        }
        visit(root, 0)
        return sb.toString().trimEnd()
    }
}
