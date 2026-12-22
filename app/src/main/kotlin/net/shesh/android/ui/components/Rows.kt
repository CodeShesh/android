package net.shesh.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.45f
private val SwitchWidth = 46.dp
private val SwitchHeight = 28.dp
private val SwitchThumb = 24.dp
private val SwitchInset = 2.dp
private val SwitchTravel = 18.dp
private val SwitchThumbElevation = 2.dp
private val TopicTileSize = 32.dp
private val TopicGlyph = 18.dp
private val RowChevron = 18.dp
private val ValueChevron = 15.dp
private val ValueMaxWidth = 168.dp

enum class SettingTone { PLAIN, ACTION, DANGER }

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        style = SheshTheme.type.sectionLabel,
        color = SheshTheme.colors.ink2,
    )
}

@Composable
fun SheshSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = SheshTheme.colors
    val travel by animateDpAsState(targetValue = if (checked) SwitchTravel else 0.dp)
    val track by animateColorAsState(targetValue = if (checked) colors.accent else colors.fill2)
    val minimum = SheshTheme.spacing.touchTarget
    val toggle = if (onCheckedChange != null) {
        Modifier
            .defaultMinSize(minWidth = minimum, minHeight = minimum)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(toggle)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = SwitchWidth, height = SwitchHeight)
                .clip(SheshTheme.shapes.pill)
                .background(track),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(start = SwitchInset)
                    .offset(x = travel)
                    .size(SwitchThumb)
                    .shadow(SwitchThumbElevation, SheshTheme.shapes.circle)
                    .background(colors.switchThumb, SheshTheme.shapes.circle),
            )
        }
    }
}

@Composable
private fun TopicTile(icon: ImageVector, danger: Boolean) {
    val colors = SheshTheme.colors
    Box(
        modifier = Modifier
            .size(TopicTileSize)
            .clip(SheshTheme.shapes.topicTile)
            .background(if (danger) colors.urgentTint else colors.accentTint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(TopicGlyph),
            tint = if (danger) colors.urgent else colors.accentText,
        )
    }
}

@Composable
private fun SettingRowLayout(
    title: String,
    description: String?,
    leadingIcon: ImageVector?,
    tone: SettingTone,
    enabled: Boolean,
    modifier: Modifier,
    horizontalInset: Boolean = true,
    trailing: @Composable RowScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    val topic = leadingIcon != null
    val titleColor = when (tone) {
        SettingTone.PLAIN -> colors.ink
        SettingTone.ACTION -> colors.accentText
        SettingTone.DANGER -> colors.urgent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = if (topic) spacing.topicRowMinHeight else spacing.settingRowMinHeight)
            .padding(horizontal = if (horizontalInset) spacing.rowInset else 0.dp, vertical = if (topic) 9.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) TopicTile(icon = leadingIcon, danger = tone == SettingTone.DANGER)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = if (topic) type.topicLabel else type.settingLabel, color = titleColor)
            if (description != null) {
                Text(text = description, style = type.settingDescription, color = colors.ink2)
            }
        }
        trailing()
    }
}

@Composable
private fun RowChevronGlyph(compact: Boolean = false, icon: ImageVector = SheshIcons.ChevronForward) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(if (compact) ValueChevron else RowChevron),
        tint = SheshTheme.colors.ink3,
    )
}

@Composable
fun SettingRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    leadingIcon: ImageVector? = null,
    tone: SettingTone = SettingTone.PLAIN,
    showChevron: Boolean = onClick != null && tone == SettingTone.PLAIN,
    enabled: Boolean = true,
    chevronIcon: ImageVector = SheshIcons.ChevronForward,
    onClickLabel: String? = null,
) {
    val click = if (onClick != null) {
        Modifier.clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    SettingRowLayout(
        title = title,
        description = description,
        leadingIcon = leadingIcon,
        tone = tone,
        enabled = enabled,
        modifier = modifier.then(click),
    ) {
        if (value != null || showChevron) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (value != null) {
                    Text(
                        text = value,
                        modifier = Modifier.widthIn(max = ValueMaxWidth),
                        style = SheshTheme.type.settingValue,
                        color = SheshTheme.colors.ink2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showChevron) RowChevronGlyph(compact = value != null, icon = chevronIcon)
            }
        }
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    SettingRowLayout(
        title = title,
        description = description,
        leadingIcon = leadingIcon,
        tone = SettingTone.PLAIN,
        enabled = enabled,
        modifier = modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        SheshSwitch(checked = checked)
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
    SettingRowLayout(
        title = title,
        description = description,
        leadingIcon = null,
        tone = SettingTone.PLAIN,
        enabled = enabled,
        modifier = modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalInset = false,
    ) {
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
    val click = if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier
    val container: Color = groupContainerColor()
    SettingRowLayout(
        title = title,
        description = description,
        leadingIcon = icon,
        tone = if (danger) SettingTone.DANGER else SettingTone.PLAIN,
        enabled = enabled,
        modifier = modifier
            .clip(SheshTheme.shapes.group)
            .background(container)
            .then(click),
    ) {
        if (trailing != null) trailing()
        if (showChevron) RowChevronGlyph()
    }
}
