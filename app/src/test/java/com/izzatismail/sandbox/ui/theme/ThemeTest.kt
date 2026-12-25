package com.izzatismail.sandbox.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/** The token table in DESIGN section 3. */
class ThemeTest {
    private fun tokens(scheme: ColorScheme) = listOf(
        scheme.background,
        scheme.onBackground,
        scheme.onSurfaceVariant,
        scheme.primary,
        scheme.outline,
        scheme.onPrimary
    )

    private fun colors(vararg values: Long) = values.map { Color(it) }

    @Test
    fun lightPalette() {
        val expected =
            colors(0xFFFAFAFA, 0xFF1A1A1A, 0xFF666666, 0xFF2B6A58, 0xFF8A8A8A, 0xFFFFFFFF)

        assertEquals(expected, tokens(LightColors))
    }

    @Test
    fun darkPalette() {
        val expected =
            colors(0xFF141414, 0xFFECECEC, 0xFFA0A0A0, 0xFF6FC4AA, 0xFF7A7A7A, 0xFF141414)

        assertEquals(expected, tokens(DarkColors))
    }
}
