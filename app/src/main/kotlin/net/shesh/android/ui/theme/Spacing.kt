package net.shesh.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SheshSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 6.dp,
    val md: Dp = 8.dp,
    val lg: Dp = 12.dp,
    val xl: Dp = 16.dp,
    val xxl: Dp = 24.dp,
    val screenEdge: Dp = 14.dp,
    val listEdge: Dp = 10.dp,
    val cardPadding: Dp = 12.dp,
    val authEdge: Dp = 28.dp,
    val touchTarget: Dp = 48.dp,
    val contentMaxWidth: Dp = 340.dp,
)

val LocalSheshSpacing = staticCompositionLocalOf { SheshSpacing() }
