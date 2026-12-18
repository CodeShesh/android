package net.shesh.android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val LEFT_TO_RIGHT_ISOLATE = '\u2066'
private const val FIRST_STRONG_ISOLATE = '\u2068'
private const val POP_DIRECTIONAL_ISOLATE = '\u2069'
private val DashLength = 4.dp
private val DashGap = 3.dp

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

fun Modifier.dashedBorder(color: Color, cornerRadius: Dp, width: Dp = 1.dp): Modifier = drawBehind {
    val stroke = width.toPx()
    val radius = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashGap.toPx())),
        ),
    )
}
