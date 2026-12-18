package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

enum class BannerTone { INFO, WARNING, ERROR, SUCCESS }

private fun bannerBackground(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.accentBg
    BannerTone.WARNING -> colors.warningBg
    BannerTone.ERROR -> colors.dangerBg
    BannerTone.SUCCESS -> colors.successBg
}

private fun bannerBorder(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.accentBorder
    BannerTone.WARNING -> colors.warningBorder
    BannerTone.ERROR -> colors.dangerBorder
    BannerTone.SUCCESS -> colors.successBorder
}

private fun bannerText(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.textSecondary
    BannerTone.WARNING -> colors.noticeWarningText
    BannerTone.ERROR -> colors.danger
    BannerTone.SUCCESS -> colors.success
}

private fun bannerIconTint(tone: BannerTone, colors: SheshColors): Color = when (tone) {
    BannerTone.INFO -> colors.accentLight
    else -> bannerText(tone, colors)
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
    val shape = SheshTheme.shapes.control
    val textColor = bannerText(tone, colors)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBackground(tone, colors))
            .border(1.dp, bannerBorder(tone, colors), shape)
            .padding(start = 13.dp, top = 11.dp, bottom = 11.dp, end = if (onDismiss != null) 0.dp else 13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(17.dp),
                tint = bannerIconTint(tone, colors),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = SheshTheme.type.bannerTitle,
                    color = if (tone == BannerTone.INFO) colors.textPrimary else textColor,
                )
            }
            Text(text = text, style = SheshTheme.type.banner, color = textColor)
            if (actionLabel != null && onAction != null) {
                PillButton(text = actionLabel, onClick = onAction, filled = true)
            }
        }
        if (onDismiss != null) {
            PlainIconButton(
                icon = SheshIcons.Close,
                contentDescription = stringResource(R.string.common_close),
                onClick = onDismiss,
                tint = textColor,
                iconSize = 14.dp,
            )
        }
    }
}

@Composable
fun InlineMessage(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.ERROR,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBackground(tone, colors))
            .border(1.dp, bannerBorder(tone, colors), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        style = SheshTheme.type.caption,
        color = bannerText(tone, colors),
        textAlign = TextAlign.Center,
    )
}
