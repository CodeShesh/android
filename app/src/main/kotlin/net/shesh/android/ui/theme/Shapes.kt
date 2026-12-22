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
    val groupRadius: Dp = 16.dp,
    val fieldRadius: Dp = 14.dp,
    val searchRadius: Dp = 12.dp,
    val group: Shape = RoundedCornerShape(16.dp),
    val tile: Shape = RoundedCornerShape(11.dp),
    val topicTile: Shape = RoundedCornerShape(9.dp),
    val field: Shape = RoundedCornerShape(14.dp),
    val search: Shape = RoundedCornerShape(12.dp),
    val segmentTrack: Shape = RoundedCornerShape(10.dp),
    val segment: Shape = RoundedCornerShape(8.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    val dialog: Shape = RoundedCornerShape(22.dp),
    val grabHandle: Shape = RoundedCornerShape(3.dp),
    val pill: Shape = CircleShape,
    val circle: Shape = CircleShape,
    val emptyIcon: Shape = RoundedCornerShape(24.dp),
    val dialogIcon: Shape = RoundedCornerShape(18.dp),
) {
    val radiusSm: Dp get() = searchRadius
    val card: Shape get() = group
    val control: Shape get() = this.field
    val small: Shape get() = segmentTrack
    val logoTile: Shape get() = tile
    val badge: Shape get() = pill
}

val LocalSheshShapes = staticCompositionLocalOf { SheshShapes() }

fun materialShapes(shapes: SheshShapes): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(shapes.searchRadius),
        small = RoundedCornerShape(shapes.searchRadius),
        medium = RoundedCornerShape(shapes.fieldRadius),
        large = RoundedCornerShape(shapes.groupRadius),
        extraLarge = RoundedCornerShape(shapes.groupRadius),
    )
