package net.shesh.android.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.55f
private val SwitchWidth = 44.dp
private val SwitchHeight = 26.dp
private val SwitchThumb = 18.dp
private val SwitchInset = 4.dp
private val SwitchTravel = 18.dp
private val RowIconTile = 40.dp
private val RowIconGlyph = 20.dp

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        modifier = modifier.semantics { heading() },
        style = SheshTheme.type.fieldLabel,
        color = SheshTheme.colors.textMuted,
    )
}

@Composable
fun SheshSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val travel by animateDpAsState(targetValue = if (checked) SwitchTravel else 0.dp)
    Box(
        modifier = modifier
            .size(width = SwitchWidth, height = SwitchHeight)
            .clip(shape)
            .background(if (checked) colors.accent else colors.switchBg)
            .border(1.dp, if (checked) colors.accentLight else colors.border, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(start = SwitchInset)
                .offset(x = travel)
                .size(SwitchThumb)
                .clip(SheshTheme.shapes.circle)
                .background(if (checked) colors.onAccent else colors.textSecondary),
        )
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = SheshTheme.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.textPrimary)
            if (description != null) {
                Text(text = description, style = SheshTheme.type.cardAccount, color = colors.textMuted)
            }
        }
        SheshSwitch(checked = checked)
    }
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    showChevron: Boolean = onClick != null && enabled,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val clickModifier = if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier
    val titleColor: Color = if (danger) colors.danger else colors.textPrimary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.border, shape)
            .then(clickModifier)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(RowIconTile)
                    .clip(SheshTheme.shapes.logoTile)
                    .background(if (danger) colors.dangerBg else colors.accentBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(RowIconGlyph),
                    tint = if (danger) colors.danger else colors.accentLight,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = SheshTheme.type.rowTitle, color = titleColor)
            if (description != null) {
                Text(text = description, style = SheshTheme.type.rowText, color = colors.textMuted)
            }
        }
        if (trailing != null) trailing()
        if (showChevron) {
            Icon(
                imageVector = SheshIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.textMuted,
            )
        }
    }
}
