// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.device

import kotlinx.serialization.Serializable

@Serializable
data class AccessibilityNodeSnapshot(
    val id: String,
    val role: String,
    val text: String?,
    val contentDescription: String?,
    val clickable: Boolean,
    val editable: Boolean,
    val bounds: String,
)
