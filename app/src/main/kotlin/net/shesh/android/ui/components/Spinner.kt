package net.shesh.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.theme.SheshTheme

private const val TURN_MILLIS = 700
private const val FULL_TURN = 360f
private const val ARC_SWEEP = 90f
private const val TRACK_ALPHA = 0.4f

@Composable
fun Spinner(
    modifier: Modifier = Modifier,
    color: Color = SheshTheme.colors.accentLight,
    trackColor: Color = color.copy(alpha = TRACK_ALPHA),
    size: Dp = 16.dp,
    strokeWidth: Dp = 2.dp,
) {
    val transition = rememberInfiniteTransition()
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(durationMillis = TURN_MILLIS, easing = LinearEasing)),
    )
    Canvas(modifier.size(size)) {
        val width = strokeWidth.toPx()
        val topLeft = Offset(width / 2f, width / 2f)
        val arcSize = Size(this.size.width - width, this.size.height - width)
        val stroke = Stroke(width = width, cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = FULL_TURN,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = ARC_SWEEP,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
    }
}
