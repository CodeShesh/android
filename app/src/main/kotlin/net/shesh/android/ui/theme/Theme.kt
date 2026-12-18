package net.shesh.android.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private const val SELECTION_ALPHA = 0.4f

object SheshTheme {
    val colors: SheshColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSheshColors.current

    val type: SheshTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalSheshTypography.current

    val shapes: SheshShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalSheshShapes.current

    val spacing: SheshSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSheshSpacing.current
}

@Composable
fun SheshTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) DesktopTokens.Dark else DesktopTokens.Light
    val type = remember { SheshTypography() }
    val shapes = remember { SheshShapes() }
    val spacing = remember { SheshSpacing() }
    val colorScheme = remember(colors) { materialColorScheme(colors) }
    val typography = remember(type) { materialTypography(type) }
    val materialShapes = remember(shapes) { materialShapes(shapes) }
    val selection = remember(colors) {
        TextSelectionColors(
            handleColor = colors.accentLight,
            backgroundColor = colors.accentLight.copy(alpha = SELECTION_ALPHA),
        )
    }

    val window = LocalActivity.current?.window
    val view = LocalView.current
    if (window != null && !view.isInEditMode) {
        SideEffect {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalSheshColors provides colors,
        LocalSheshTypography provides type,
        LocalSheshShapes provides shapes,
        LocalSheshSpacing provides spacing,
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = materialShapes) {
            CompositionLocalProvider(
                LocalContentColor provides colors.textPrimary,
                LocalTextStyle provides type.body,
                LocalTextSelectionColors provides selection,
                content = content,
            )
        }
    }
}
