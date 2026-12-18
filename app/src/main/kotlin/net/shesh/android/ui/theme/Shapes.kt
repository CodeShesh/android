package net.shesh.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SheshShapes(
    val radius: Dp = 16.dp,
    val radiusSm: Dp = 12.dp,
    val radiusXs: Dp = 8.dp,
    val card: Shape = RoundedCornerShape(16.dp),
    val control: Shape = RoundedCornerShape(12.dp),
    val small: Shape = RoundedCornerShape(8.dp),
    val pill: Shape = CircleShape,
    val circle: Shape = CircleShape,
    val logoTile: Shape = RoundedCornerShape(12.dp),
    val tag: Shape = RoundedCornerShape(8.dp),
    val badge: Shape = RoundedCornerShape(6.dp),
    val check: Shape = RoundedCornerShape(7.dp),
    val emptyIcon: Shape = RoundedCornerShape(24.dp),
    val dialogIcon: Shape = RoundedCornerShape(18.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
)

val LocalSheshShapes = staticCompositionLocalOf { SheshShapes() }

fun materialShapes(shapes: SheshShapes): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(shapes.radiusXs),
        small = RoundedCornerShape(shapes.radiusSm),
        medium = RoundedCornerShape(shapes.radius),
        large = RoundedCornerShape(shapes.radius),
        extraLarge = RoundedCornerShape(shapes.radius),
    )
