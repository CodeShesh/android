package net.shesh.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

@Immutable
data class SheshColors(
    val isDark: Boolean,
    val page: Color,
    val surface: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val fill: Color,
    val fill2: Color,
    val tile: Color,
    val accent: Color,
    val accentText: Color,
    val accentTint: Color,
    val onAccent: Color,
    val warn: Color,
    val warnTint: Color,
    val urgent: Color,
    val urgentTint: Color,
    val ok: Color,
    val okTint: Color,
    val segmentThumb: Color,
    val switchThumb: Color,
    val sheet: Color,
    val sheetGroup: Color,
    val dim: Color,
    val shadow: Color,
    val accentShadow: Color,
) {
    val bgPrimary: Color get() = page
    val bgSecondary: Color get() = surface
    val bgCard: Color get() = surface
    val bgInput: Color get() = fill
    val textPrimary: Color get() = ink
    val textSecondary: Color get() = ink2
    val textMuted: Color get() = ink3
    val accentLight: Color get() = accentText
    val accentBg: Color get() = accentTint
    val accentTintFg: Color get() = accentText
    val success: Color get() = ok
    val successBg: Color get() = okTint
    val danger: Color get() = urgent
    val dangerBg: Color get() = urgentTint
    val warning: Color get() = warn
    val warningBg: Color get() = warnTint
    val noticeWarningText: Color get() = warn
    val surfaceSubtle: Color get() = fill
    val surfaceHover: Color get() = fill2
    val track: Color get() = fill2
    val border: Color get() = line
    val borderHover: Color get() = line
    val accentBorder: Color get() = Color.Transparent
    val accentBorderStrong: Color get() = Color.Transparent
    val successBorder: Color get() = Color.Transparent
    val dangerBorder: Color get() = Color.Transparent
    val warningBorder: Color get() = Color.Transparent
    val backgroundGlow: Color get() = Color.Transparent
    val accentGradient: Brush get() = SolidColor(accent)
}

private fun rgba(red: Int, green: Int, blue: Int, alpha: Float): Color = Color(red, green, blue).copy(alpha = alpha)

object DesignTokens {
    private val White = Color(0xFFFFFFFF)

    val Light = SheshColors(
        isDark = false,
        page = Color(0xFFF2F2F6),
        surface = White,
        ink = Color(0xFF0B0D12),
        ink2 = Color(0xFF636875),
        ink3 = Color(0xFF9499A6),
        line = rgba(12, 18, 34, 0.10f),
        fill = rgba(118, 122, 138, 0.12f),
        fill2 = rgba(118, 122, 138, 0.26f),
        tile = Color(0xFFF1F2F5),
        accent = Color(0xFF2563EB),
        accentText = Color(0xFF2563EB),
        accentTint = rgba(37, 99, 235, 0.10f),
        onAccent = White,
        warn = Color(0xFFC96A04),
        warnTint = rgba(201, 106, 4, 0.10f),
        urgent = Color(0xFFD92D20),
        urgentTint = rgba(217, 45, 32, 0.10f),
        ok = Color(0xFF0D8F63),
        okTint = rgba(13, 143, 99, 0.10f),
        segmentThumb = White,
        switchThumb = White,
        sheet = Color(0xFFF2F2F6),
        sheetGroup = White,
        dim = rgba(8, 10, 18, 0.38f),
        shadow = rgba(0, 0, 0, 0.14f),
        accentShadow = rgba(37, 99, 235, 0.30f),
    )

    val Dark = SheshColors(
        isDark = true,
        page = Color(0xFF000000),
        surface = Color(0xFF17191E),
        ink = Color(0xFFF4F5F7),
        ink2 = Color(0xFF9DA2AE),
        ink3 = Color(0xFF6A6F7B),
        line = rgba(255, 255, 255, 0.12f),
        fill = rgba(124, 128, 144, 0.22f),
        fill2 = rgba(124, 128, 144, 0.38f),
        tile = Color(0xFF262931),
        accent = Color(0xFF2F6BFF),
        accentText = Color(0xFF6EA8FF),
        accentTint = rgba(64, 128, 255, 0.20f),
        onAccent = White,
        warn = Color(0xFFF5A524),
        warnTint = rgba(245, 165, 36, 0.20f),
        urgent = Color(0xFFFF5A4F),
        urgentTint = rgba(255, 90, 79, 0.20f),
        ok = Color(0xFF34C98E),
        okTint = rgba(52, 201, 142, 0.20f),
        segmentThumb = Color(0xFF3A3D47),
        switchThumb = White,
        sheet = Color(0xFF1B1D23),
        sheetGroup = Color(0xFF282B33),
        dim = rgba(0, 0, 0, 0.62f),
        shadow = rgba(0, 0, 0, 0.50f),
        accentShadow = rgba(37, 99, 235, 0.30f),
    )
}

val LocalSheshColors = staticCompositionLocalOf { DesignTokens.Light }
