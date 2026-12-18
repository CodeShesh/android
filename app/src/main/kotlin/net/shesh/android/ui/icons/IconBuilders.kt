package net.shesh.android.ui.icons

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val ICON_VIEWPORT = 24f
private const val LOGO_VIEWPORT = 256f
private const val LOGO_GLYPH_SHIFT = -26f
private const val LOGO_GLYPH_TOP = 32f
private const val LOGO_GLYPH_BOTTOM = 222f

private const val LOGO_TILE_PATH =
    "M 44 0 h 168 a 44 44 0 0 1 44 44 v 168 a 44 44 0 0 1 -44 44 h -168 a 44 44 0 0 1 -44 -44 v -168 a 44 44 0 0 1 44 -44 Z"

private const val LOGO_GLYPH_PATH =
    "M 162 32 C 132 32 105 50 92 76 C 80 100 76 122 76 144 C 76 192 110 222 154 222 " +
        "C 200 222 232 192 232 152 C 232 116 206 90 168 90 C 148 90 132 96 122 106 " +
        "C 126 90 134 76 146 68 C 156 62 168 60 176 62 Z " +
        "M 154 138 C 132 138 116 154 116 174 C 116 196 132 212 154 212 " +
        "C 176 212 192 196 192 174 C 192 154 176 138 154 138 Z"

private val LogoGradientTop = Color(0xFF2E7DFA)
private val LogoGradientBottom = Color(0xFF1F4FCC)

internal fun strokeIcon(
    name: String,
    vararg paths: String,
    autoMirror: Boolean = false,
    strokeWidth: Float = 2f,
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = ICON_VIEWPORT.dp,
        defaultHeight = ICON_VIEWPORT.dp,
        viewportWidth = ICON_VIEWPORT,
        viewportHeight = ICON_VIEWPORT,
        autoMirror = autoMirror,
    )
    paths.forEach { path ->
        builder.addPath(
            pathData = addPathNodes(path),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

val SheshLogo: ImageVector by lazy {
    ImageVector.Builder(
        name = "SheshLogo",
        defaultWidth = LOGO_VIEWPORT.dp,
        defaultHeight = LOGO_VIEWPORT.dp,
        viewportWidth = LOGO_VIEWPORT,
        viewportHeight = LOGO_VIEWPORT,
    ).apply {
        addPath(pathData = addPathNodes(LOGO_TILE_PATH), fill = SolidColor(Color.White))
        addGroup(translationX = LOGO_GLYPH_SHIFT)
        addPath(
            pathData = addPathNodes(LOGO_GLYPH_PATH),
            pathFillType = PathFillType.EvenOdd,
            fill = Brush.verticalGradient(
                colors = listOf(LogoGradientTop, LogoGradientBottom),
                startY = LOGO_GLYPH_TOP,
                endY = LOGO_GLYPH_BOTTOM,
            ),
        )
        clearGroup()
    }.build()
}
