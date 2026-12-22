package net.shesh.android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private const val LEFT_TO_RIGHT_ISOLATE = '\u2066'
private const val FIRST_STRONG_ISOLATE = '\u2068'
private const val POP_DIRECTIONAL_ISOLATE = '\u2069'

fun String.ltrIsolated(): String = buildString {
    append(LEFT_TO_RIGHT_ISOLATE)
    append(this@ltrIsolated)
    append(POP_DIRECTIONAL_ISOLATE)
}

fun String.bidiIsolated(): String = buildString {
    append(FIRST_STRONG_ISOLATE)
    append(this@bidiIsolated)
    append(POP_DIRECTIONAL_ISOLATE)
}

fun Modifier.bottomDivider(color: Color, thickness: Dp = 1.dp): Modifier = drawBehind {
    val height = thickness.toPx()
    drawRect(color = color, topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
}

fun Modifier.topDivider(color: Color, thickness: Dp = 1.dp): Modifier = drawBehind {
    drawRect(color = color, topLeft = Offset.Zero, size = Size(size.width, thickness.toPx()))
}

fun Modifier.startInsetHairline(color: Color, startInset: Dp, thickness: Dp = 1.dp): Modifier = drawWithContent {
    drawContent()
    val inset = startInset.toPx().coerceAtMost(size.width)
    val left = if (layoutDirection == LayoutDirection.Ltr) inset else 0f
    drawRect(color = color, topLeft = Offset(left, 0f), size = Size(size.width - inset, thickness.toPx()))
}

fun Modifier.dashedBorder(color: Color, cornerRadius: Dp, width: Dp = 1.dp): Modifier = drawBehind {
    val inset = width.toPx() / 2f
    val radius = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(radius, radius),
    )
}
