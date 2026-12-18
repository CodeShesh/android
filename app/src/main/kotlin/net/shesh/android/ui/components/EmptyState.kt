package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.theme.SheshTheme

private val EmptyIconTile = 84.dp
private val EmptyIconGlyph = 40.dp
private val EmptyTextMaxWidth = 280.dp

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionLoading: Boolean = false,
    onAction: (() -> Unit)? = null,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = SheshTheme.colors
    val iconShape = SheshTheme.shapes.emptyIcon
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .size(EmptyIconTile)
                .clip(iconShape)
                .background(colors.accentBg)
                .border(1.dp, colors.accentBorder, iconShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(EmptyIconGlyph), tint = colors.accentLight)
        }
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = SheshTheme.type.emptyTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Text(
                text = description,
                modifier = Modifier.widthIn(max = EmptyTextMaxWidth),
                style = SheshTheme.type.emptyText,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
        if (extra != null) extra()
        if (actionLabel != null && onAction != null) {
            PrimaryButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.padding(top = 8.dp),
                icon = actionIcon,
                loading = actionLoading,
            )
        }
    }
}

@Composable
fun DashedNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .dashedBorder(colors.border, SheshTheme.shapes.radiusSm)
            .padding(14.dp),
        style = SheshTheme.type.emptyText,
        color = colors.textMuted,
        textAlign = TextAlign.Center,
    )
}
