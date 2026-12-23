package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.theme.SheshTheme

val LocalGroupContainerColor = compositionLocalOf<Color?> { null }

@Composable
@ReadOnlyComposable
fun groupContainerColor(): Color = LocalGroupContainerColor.current ?: SheshTheme.colors.surface

fun Modifier.groupedItem(
    index: Int,
    count: Int,
    containerColor: Color,
    lineColor: Color,
    cornerRadius: Dp,
    hairlineInset: Dp,
): Modifier {
    val top = if (index == 0) cornerRadius else 0.dp
    val bottom = if (index == count - 1) cornerRadius else 0.dp
    val surface = clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)).background(containerColor)
    return if (index == 0) surface else surface.startInsetHairline(lineColor, hairlineInset)
}

@Composable
fun GroupedSurface(
    modifier: Modifier = Modifier,
    hairlineInset: Dp = SheshTheme.spacing.hairlineInset,
    containerColor: Color = groupContainerColor(),
    content: @Composable () -> Unit,
) {
    val line = SheshTheme.colors.line
    var rowTops by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content = content,
        modifier = modifier
            .clip(SheshTheme.shapes.group)
            .background(containerColor)
            .drawWithContent {
                drawContent()
                val inset = hairlineInset.toPx().coerceAtMost(size.width)
                val left = if (layoutDirection == LayoutDirection.Ltr) inset else 0f
                val thickness = 1.dp.toPx()
                rowTops.forEach { top ->
                    drawRect(color = line, topLeft = Offset(left, top.toFloat()), size = Size(size.width - inset, thickness))
                }
            },
    ) { measurables, constraints ->
        val rowConstraints = constraints.copy(minHeight = 0)
        val rows = measurables.map { it.measure(rowConstraints) }.filter { it.height > 0 }
        val tops = rows.runningFold(0) { top, row -> top + row.height }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else rows.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = tops.last().coerceIn(constraints.minHeight, constraints.maxHeight)
        val boundaries = tops.drop(1).dropLast(1)
        if (boundaries != rowTops) rowTops = boundaries
        layout(width, height) {
            rows.forEachIndexed { index, row -> row.placeRelative(0, tops[index]) }
        }
    }
}
