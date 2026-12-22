package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshColors
import net.shesh.android.ui.theme.SheshTheme

private val NoteGlyph = 18.dp

enum class BannerTone { INFO, WARNING, ERROR, SUCCESS }

private fun toneTint(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.accentTint
    BannerTone.WARNING -> colors.warnTint
    BannerTone.ERROR -> colors.urgentTint
    BannerTone.SUCCESS -> colors.okTint
}

private fun toneInk(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.accentText
    BannerTone.WARNING -> colors.warn
    BannerTone.ERROR -> colors.urgent
    BannerTone.SUCCESS -> colors.ok
}

private fun bannerIcon(tone: BannerTone): ImageVector = when (tone) {
    BannerTone.INFO -> SheshIcons.Info
    BannerTone.WARNING -> SheshIcons.AlertTriangle
    BannerTone.ERROR -> SheshIcons.AlertTriangle
    BannerTone.SUCCESS -> SheshIcons.Check
}

@Composable
fun Banner(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.INFO,
    title: String? = null,
    icon: ImageVector? = bannerIcon(tone),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = SheshTheme.colors
    val toneColor = toneInk(tone, colors)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.field)
            .background(toneTint(tone, colors))
            .padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = if (onDismiss != null) 0.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(NoteGlyph),
                tint = toneColor,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title != null) {
                Text(text = title, style = SheshTheme.type.sectionLabel, color = colors.ink)
            }
            Text(text = text, style = SheshTheme.type.caption, color = colors.ink)
            if (actionLabel != null && onAction != null) {
                PillButton(text = actionLabel, onClick = onAction, filled = true)
            }
        }
        if (onDismiss != null) {
            PlainIconButton(
                icon = SheshIcons.Close,
                contentDescription = stringResource(R.string.common_close),
                onClick = onDismiss,
                tint = colors.ink2,
                iconSize = 16.dp,
            )
        }
    }
}

@Composable
fun NoteBlock(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.INFO,
    icon: ImageVector? = bannerIcon(tone),
) {
    Banner(text = text, modifier = modifier, tone = tone, icon = icon)
}

@Composable
fun InlineMessage(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.ERROR,
) {
    val colors = SheshTheme.colors
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.search)
            .background(toneTint(tone, colors))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        style = SheshTheme.type.caption,
        color = if (tone == BannerTone.INFO) colors.ink else toneInk(tone, colors),
        textAlign = TextAlign.Center,
    )
}
