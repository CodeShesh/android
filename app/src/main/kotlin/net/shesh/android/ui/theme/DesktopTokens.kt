package net.shesh.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class SheshColors(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val bgCard: Color,
    val bgCardHover: Color,
    val bgInput: Color,
    val bgOverlay: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentLight: Color,
    val accentBg: Color,
    val onAccent: Color,
    val success: Color,
    val successBg: Color,
    val successBorder: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val dangerSolid: Color,
    val warning: Color,
    val warningBg: Color,
    val warningBorder: Color,
    val otpCalm: Color,
    val otpWarn: Color,
    val otpUrgent: Color,
    val border: Color,
    val borderHover: Color,
    val borderFocus: Color,
    val focusGlow: Color,
    val accentBorder: Color,
    val accentBorderStrong: Color,
    val surfaceSubtle: Color,
    val surfaceHover: Color,
    val track: Color,
    val accentTintFg: Color,
    val switchBg: Color,
    val noticeWarningText: Color,
    val nextCodeAccent: Color,
    val shadow: Color,
    val shadowGlow: Color,
    val orgPillBg: Color,
    val orgPillBorder: Color,
    val orgPillText: Color,
    val brandTileBg: Color,
    val brandTileBorder: Color,
    val brandTileInk: Color,
    val backgroundGlow: Color,
) {
    val accentGradient: Brush get() = Brush.linearGradient(listOf(accent, accentLight))
    val titleGradient: Brush get() = Brush.linearGradient(listOf(textPrimary, accentLight))
    val bgCardOpaque: Color get() = bgCard.over(bgPrimary)
    val accentBgOpaque: Color get() = accentBg.over(bgSecondary)
    val dangerBgOpaque: Color get() = dangerBg.over(bgSecondary)
    val borderOpaque: Color get() = border.over(bgSecondary)
}

private fun rgba(red: Int, green: Int, blue: Int, alpha: Float): Color = Color(red, green, blue).copy(alpha = alpha)

private fun Color.over(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1f - a),
        green = green * a + background.green * (1f - a),
        blue = blue * a + background.blue * (1f - a),
        alpha = 1f,
    )
}

object DesktopTokens {
    private val Accent = Color(0xFF2563EB)
    private val AccentLight = Color(0xFF3B82F6)
    private val Success = Color(0xFF10B981)
    private val Warning = Color(0xFFF59E0B)
    private val White = Color(0xFFFFFFFF)

    val Dark = SheshColors(
        isDark = true,
        bgPrimary = Color(0xFF080C14),
        bgSecondary = Color(0xFF0F131F),
        bgCard = rgba(22, 28, 45, 0.55f),
        bgCardHover = rgba(30, 38, 60, 0.7f),
        bgInput = Color(0xFF121826),
        bgOverlay = rgba(8, 12, 20, 0.9f),
        textPrimary = Color(0xFFF3F4F6),
        textSecondary = Color(0xFF9CA3AF),
        textMuted = Color(0xFF6B7280),
        accent = Accent,
        accentLight = AccentLight,
        accentBg = rgba(37, 99, 235, 0.15f),
        onAccent = White,
        success = Success,
        successBg = rgba(16, 185, 129, 0.12f),
        successBorder = rgba(16, 185, 129, 0.15f),
        danger = Color(0xFFEF4444),
        dangerBg = rgba(239, 68, 68, 0.12f),
        dangerBorder = rgba(239, 68, 68, 0.2f),
        dangerSolid = Color(0xFFDC2626),
        warning = Warning,
        warningBg = rgba(245, 158, 11, 0.09f),
        warningBorder = rgba(245, 158, 11, 0.22f),
        otpCalm = Color(0xFF3B82F6),
        otpWarn = Color(0xFFF59E0B),
        otpUrgent = Color(0xFFEF4444),
        border = rgba(255, 255, 255, 0.08f),
        borderHover = rgba(37, 99, 235, 0.25f),
        borderFocus = rgba(37, 99, 235, 0.5f),
        focusGlow = rgba(37, 99, 235, 0.15f),
        accentBorder = rgba(37, 99, 235, 0.15f),
        accentBorderStrong = rgba(37, 99, 235, 0.25f),
        surfaceSubtle = rgba(255, 255, 255, 0.03f),
        surfaceHover = rgba(255, 255, 255, 0.05f),
        track = rgba(255, 255, 255, 0.08f),
        accentTintFg = White,
        switchBg = Color(0xFF121826),
        noticeWarningText = Color(0xFFFCD34D),
        nextCodeAccent = Color(0xFF60A5FA),
        shadow = rgba(0, 0, 0, 0.5f),
        shadowGlow = rgba(37, 99, 235, 0.2f),
        orgPillBg = rgba(59, 130, 246, 0.1f),
        orgPillBorder = rgba(59, 130, 246, 0.25f),
        orgPillText = Color(0xFF93C5FD),
        brandTileBg = rgba(255, 255, 255, 0.92f),
        brandTileBorder = rgba(255, 255, 255, 0.12f),
        brandTileInk = Color(0xFF000000),
        backgroundGlow = rgba(37, 99, 235, 0.14f),
    )

    val Light = Dark.copy(
        isDark = false,
        bgPrimary = Color(0xFFF1F5F9),
        bgSecondary = Color(0xFFFFFFFF),
        bgCard = Color(0xFFFFFFFF),
        bgCardHover = Color(0xFFF8FAFC),
        bgInput = Color(0xFFF8FAFC),
        bgOverlay = rgba(15, 23, 42, 0.35f),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF94A3B8),
        accentBg = rgba(37, 99, 235, 0.1f),
        danger = Color(0xFFB91C1C),
        dangerBg = rgba(239, 68, 68, 0.1f),
        dangerSolid = Color(0xFFB91C1C),
        otpCalm = Color(0xFF2563EB),
        otpWarn = Color(0xFFD97706),
        otpUrgent = Color(0xFFDC2626),
        nextCodeAccent = Color(0xFF2563EB),
        border = rgba(15, 23, 42, 0.1f),
        borderHover = rgba(37, 99, 235, 0.35f),
        surfaceSubtle = rgba(15, 23, 42, 0.03f),
        surfaceHover = rgba(15, 23, 42, 0.06f),
        track = rgba(15, 23, 42, 0.1f),
        accentTintFg = Accent,
        switchBg = Color(0xFFCBD5E1),
        noticeWarningText = Color(0xFFB45309),
        shadow = rgba(15, 23, 42, 0.12f),
        orgPillBg = rgba(59, 130, 246, 0.06f),
        orgPillText = Color(0xFF1D4ED8),
    )
}

val LocalSheshColors = staticCompositionLocalOf { DesktopTokens.Light }
