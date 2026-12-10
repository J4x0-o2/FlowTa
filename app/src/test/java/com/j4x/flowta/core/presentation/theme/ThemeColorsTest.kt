package com.j4x.flowta.core.presentation.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeColorsTest {

    @Test
    fun darkSchemeUsesTheMiCuadreNightPalette() {
        val dark = colorSchemeFor(darkTheme = true)
        assertEquals(Color(0xFF0B0F0E), dark.background)
        assertEquals(Color(0xFF151B19), dark.surface)
        assertEquals(Color(0xFF1D2522), dark.surfaceVariant)
        assertEquals(Color(0xFFF2F5F3), dark.onSurface)
        assertEquals(Color(0xFF9AA8A2), dark.onSurfaceVariant)
        assertEquals(Color(0xFF3DDC97), dark.primary)
        assertEquals(Color(0xFF04140D), dark.onPrimary)
        assertEquals(Color(0xFFE8C27A), dark.tertiary)
        assertEquals(Color(0xFF2A3430), dark.outline)
    }

    @Test
    fun lightSchemeKeepsTheIndigoBrand() {
        val light = colorSchemeFor(darkTheme = false)
        assertEquals(Indigo500, light.primary)
        assertEquals(LightBackground, light.background)
    }
}
