package com.example.kmp.core.designtokens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KmpThemeConfigTest {
    @Test
    fun defaultsAreLightAndDarkIsDark() {
        assertFalse(KmpThemeConfig().isDark)
        assertTrue(KmpThemeConfig.dark().isDark)
        assertEquals(0xFF123456, KmpThemeConfig.light(primary = 0xFF123456).primary)
    }

    @Test
    fun argbIsSplitIntoComponents() {
        val c = 0x80FF0000L.toRgbaComponents()
        assertEquals(1.0, c.red)
        assertEquals(0.0, c.green)
        assertEquals(0.0, c.blue)
        assertEquals(128 / 255.0, c.alpha)
    }
}
