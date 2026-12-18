package net.shesh.android.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.icons.SheshLogo
import net.shesh.android.ui.theme.SheshTheme

private const val LOGO_CORNER_RATIO = 0.235f
private val LogoGlowElevation = 14.dp

@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    glow: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(size * LOGO_CORNER_RATIO)
    val glowModifier = if (glow) {
        Modifier.shadow(LogoGlowElevation, shape, clip = false, ambientColor = colors.accent, spotColor = colors.accent)
    } else {
        Modifier
    }
    Image(
        imageVector = SheshLogo,
        contentDescription = null,
        modifier = modifier
            .size(size)
            .then(glowModifier)
            .clip(shape),
    )
}

@Composable
fun GradientText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(brush = SheshTheme.colors.titleGradient),
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
    )
}

@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogoMark()
        GradientText(
            text = stringResource(R.string.app_name),
            style = SheshTheme.type.headerTitle,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { heading() },
            maxLines = 1,
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bgPrimary)
            .bottomDivider(colors.border)
            .heightIn(min = 56.dp)
            .padding(horizontal = if (onBack != null) 6.dp else 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            SheshIconButton(icon = SheshIcons.Back, contentDescription = stringResource(R.string.common_back), onClick = onBack)
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = SheshTheme.type.screenTitle,
            color = colors.textPrimary,
        )
        actions()
    }
}

@Composable
fun TabHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bgPrimary)
            .bottomDivider(colors.border)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.accentLight)
            GradientText(
                text = title,
                style = SheshTheme.type.headerTitle,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (subtitle != null) {
            Text(text = subtitle, style = SheshTheme.type.caption, color = colors.textMuted)
        }
    }
}
