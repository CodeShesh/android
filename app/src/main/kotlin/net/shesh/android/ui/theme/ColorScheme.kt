package net.shesh.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

fun materialColorScheme(colors: SheshColors): ColorScheme {
    val accentContainer = colors.accentTint.compositeOver(colors.surface)
    val errorContainer = colors.urgentTint.compositeOver(colors.surface)
    val filled = colors.fill.compositeOver(colors.surface)
    val hairline = colors.line.compositeOver(colors.surface)
    val scrim = colors.dim.copy(alpha = 1f)
    return if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = colors.accentText,
            inversePrimary = colors.accentText,
            secondary = colors.accentText,
            onSecondary = colors.onAccent,
            secondaryContainer = accentContainer,
            onSecondaryContainer = colors.accentText,
            tertiary = colors.accentText,
            onTertiary = colors.onAccent,
            tertiaryContainer = accentContainer,
            onTertiaryContainer = colors.accentText,
            background = colors.page,
            onBackground = colors.ink,
            surface = colors.page,
            onSurface = colors.ink,
            surfaceVariant = filled,
            onSurfaceVariant = colors.ink2,
            surfaceTint = Color.Transparent,
            inverseSurface = colors.ink,
            inverseOnSurface = colors.page,
            error = colors.urgent,
            onError = colors.onAccent,
            errorContainer = errorContainer,
            onErrorContainer = colors.urgent,
            outline = colors.ink3,
            outlineVariant = hairline,
            scrim = scrim,
            surfaceBright = colors.sheetGroup,
            surfaceDim = colors.page,
            surfaceContainerLowest = colors.page,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.sheet,
            surfaceContainerHighest = colors.sheetGroup,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = colors.accentText,
            inversePrimary = colors.accentText,
            secondary = colors.accentText,
            onSecondary = colors.onAccent,
            secondaryContainer = accentContainer,
            onSecondaryContainer = colors.accentText,
            tertiary = colors.accentText,
            onTertiary = colors.onAccent,
            tertiaryContainer = accentContainer,
            onTertiaryContainer = colors.accentText,
            background = colors.page,
            onBackground = colors.ink,
            surface = colors.page,
            onSurface = colors.ink,
            surfaceVariant = filled,
            onSurfaceVariant = colors.ink2,
            surfaceTint = Color.Transparent,
            inverseSurface = colors.ink,
            inverseOnSurface = colors.page,
            error = colors.urgent,
            onError = colors.onAccent,
            errorContainer = errorContainer,
            onErrorContainer = colors.urgent,
            outline = colors.ink3,
            outlineVariant = hairline,
            scrim = scrim,
            surfaceBright = colors.surface,
            surfaceDim = colors.page,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.sheet,
            surfaceContainerHighest = colors.sheetGroup,
        )
    }
}
