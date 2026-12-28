// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import dev.badhusha.droidpilot.mcp.ToolRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolRegistryTest {
    @Test
    fun highBlastToolsAreDisabledByDefault() {
        for (tool in listOf("shell_execute", "intent_dispatch", "uri_open", "file_delete", "notification_read")) {
            assertFalse("$tool must default OFF", ToolRegistry.isEnabledByDefault(tool))
        }
        assertTrue(ToolRegistry.isEnabledByDefault("screen_snapshot"))
        assertTrue(ToolRegistry.isEnabledByDefault("input_draft_text"))
    }
}
