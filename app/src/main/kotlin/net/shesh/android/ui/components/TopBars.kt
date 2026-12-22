package net.shesh.android.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.LOGO_MARK_ASPECT
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.icons.SheshLogoMark
import net.shesh.android.ui.theme.SheshTheme

private val NavigationBarHeight = 42.dp
private val NavigationBarEdge = 6.dp
private val BackGlyph = 22.dp
private val HeaderLogoHeight = 30.dp

@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = HeaderLogoHeight,
) {
    Image(
        imageVector = SheshLogoMark,
        contentDescription = null,
        modifier = modifier.size(width = size * LOGO_MARK_ASPECT, height = size),
    )
}

@Composable
private fun BackControl(label: String?, labelShown: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val shownLabel = label.takeIf { labelShown }
    val description = label ?: stringResource(R.string.common_back)
    Row(
        modifier = modifier
            .clip(SheshTheme.shapes.search)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (shownLabel == null) contentDescription = description }
            .heightIn(min = NavigationBarHeight)
            .widthIn(min = SheshTheme.spacing.touchTarget)
            .padding(start = 6.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = SheshIcons.Back, contentDescription = null, modifier = Modifier.size(BackGlyph), tint = colors.accentText)
        if (shownLabel != null) {
            Text(
                text = shownLabel,
                style = SheshTheme.type.backLabel,
                color = colors.accentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NavigationHeader(
    title: String,
    modifier: Modifier = Modifier,
    backLabel: String? = null,
    backLabelShown: Boolean = true,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SheshTheme.colors
    val inset = SheshTheme.spacing.rowInset
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.page),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (onBack != null) NavigationBarHeight else NavigationBarEdge)
                .padding(horizontal = NavigationBarEdge),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BackControl(label = backLabel, labelShown = backLabelShown, onClick = onBack, modifier = Modifier.weight(1f, fill = false))
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        Text(
            text = title,
            modifier = Modifier
                .padding(start = inset, end = inset, bottom = 6.dp)
                .semantics { heading() },
            style = SheshTheme.type.pageTitle,
            color = colors.ink,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                modifier = Modifier.padding(start = inset, end = inset, bottom = 8.dp),
                style = SheshTheme.type.bodySmall,
                color = colors.ink2,
            )
        }
    }
}
