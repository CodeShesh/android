package net.shesh.android.ui.components

import androidx.compose.ui.graphics.Color
import net.shesh.android.ui.theme.DesignTokens
import net.shesh.android.ui.theme.SheshColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CountdownColorsTest {
    private val themes = listOf(DesignTokens.Light, DesignTokens.Dark)

    @Test
    fun urgencyFollowsTheSecondsLeft() {
        assertEquals(OtpUrgency.CALM, otpUrgency(30))
        assertEquals(OtpUrgency.CALM, otpUrgency(OTP_WARNING_SECONDS + 1))
        assertEquals(OtpUrgency.WARNING, otpUrgency(OTP_WARNING_SECONDS))
        assertEquals(OtpUrgency.WARNING, otpUrgency(OTP_URGENT_SECONDS + 1))
        assertEquals(OtpUrgency.URGENT, otpUrgency(OTP_URGENT_SECONDS))
        assertEquals(OtpUrgency.URGENT, otpUrgency(0))
    }

    @Test
    fun ringIsAccentThenWarnThenUrgent() = themes.forEach { colors ->
        assertEquals(colors.accent, countdownColor(OtpUrgency.CALM, colors))
        assertEquals(colors.warn, countdownColor(OtpUrgency.WARNING, colors))
        assertEquals(colors.urgent, countdownColor(OtpUrgency.URGENT, colors))
    }

    @Test
    fun digitsTurnUrgentOnlyInTheLastSeconds() = themes.forEach { colors ->
        assertEquals(colors.ink, digitsColor(OtpUrgency.CALM, colors))
        assertEquals(colors.ink, digitsColor(OtpUrgency.WARNING, colors))
        assertEquals(colors.urgent, digitsColor(OtpUrgency.URGENT, colors))
    }

    @Test
    fun everyRingStateHasItsOwnColorInBothThemes() = themes.forEach { colors ->
        val states = OtpUrgency.entries.map { countdownColor(it, colors) } + colors.ok
        assertEquals(states.size, states.toSet().size)
    }

    @Test
    fun stateColorsMatchTheApprovedPalette() {
        assertStateColors(DesignTokens.Light, accent = 0xFF2563EB, warn = 0xFFC96A04, urgent = 0xFFD92D20, ok = 0xFF0D8F63)
        assertStateColors(DesignTokens.Dark, accent = 0xFF2F6BFF, warn = 0xFFF5A524, urgent = 0xFFFF5A4F, ok = 0xFF34C98E)
    }

    @Test
    fun framesKeptForOldScreensDrawNothing() = themes.forEach { colors ->
        listOf(
            colors.accentBorder,
            colors.accentBorderStrong,
            colors.successBorder,
            colors.dangerBorder,
            colors.warningBorder,
            colors.backgroundGlow,
        ).forEach { assertEquals(Color.Transparent, it) }
        assertEquals(colors.line, colors.border)
        assertNotEquals(Color.Transparent, colors.line)
    }

    private fun assertStateColors(colors: SheshColors, accent: Long, warn: Long, urgent: Long, ok: Long) {
        assertEquals(Color(accent), colors.accent)
        assertEquals(Color(warn), colors.warn)
        assertEquals(Color(urgent), colors.urgent)
        assertEquals(Color(ok), colors.ok)
    }
}
