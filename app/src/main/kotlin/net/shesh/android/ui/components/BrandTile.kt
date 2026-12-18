package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.theme.SheshTheme

private const val LOGO_FILL = 0.66f
private const val INITIAL_FILL = 0.4f
private const val MISSING_INITIAL = "?"

fun brandInitial(label: String): String =
    label.trim().firstOrNull()?.uppercase() ?: MISSING_INITIAL

@Composable
fun BrandTile(
    logo: String?,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.logoTile
    val drawable = BrandLogos.drawableFor(logo)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (drawable != null) colors.brandTileBg else colors.accentBg)
            .border(1.dp, if (drawable != null) colors.brandTileBorder else colors.accentBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (drawable != null) {
            Icon(
                painter = painterResource(drawable),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(LOGO_FILL),
                tint = colors.brandTileInk,
            )
        } else {
            val initialSize = with(LocalDensity.current) { (size * INITIAL_FILL).toSp() }
            Text(
                text = brandInitial(label),
                style = SheshTheme.type.cardLabel.copy(fontSize = initialSize, fontWeight = FontWeight.Bold),
                color = colors.accentLight,
                maxLines = 1,
            )
        }
    }
}
