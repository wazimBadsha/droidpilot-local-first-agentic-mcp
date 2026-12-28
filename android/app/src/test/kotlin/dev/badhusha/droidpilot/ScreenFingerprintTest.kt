// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import dev.badhusha.droidpilot.device.ScreenFingerprint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ScreenFingerprintTest {
    @Test
    fun normalizesWhitespaceAndDetectsRealTransitions() {
        val a = ScreenFingerprint.compute("Inbox   Header\r\n  Unread: 2 ")
        val b = ScreenFingerprint.compute("Inbox Header\n Unread: 2")
        val c = ScreenFingerprint.compute("Inbox Header\n Unread: 3")
        assertEquals(a, b)
        assertNotEquals(a, c)
    }
}
