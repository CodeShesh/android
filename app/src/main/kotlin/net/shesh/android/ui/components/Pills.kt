package net.shesh.android.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private val PillToggleInset = 6.dp
private val PillToggleSegmentInset = 9.dp

enum class BadgeTone { ACCENT, SUCCESS, DANGER, WARNING }

@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    organization: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val background = when {
        organization && selected -> colors.accent
        organization -> colors.orgPillBg
        selected -> colors.accentBg
        else -> colors.surfaceSubtle
    }
    val borderColor = when {
        organization && selected -> colors.accent
        organization -> colors.orgPillBorder
        selected -> colors.accentLight
        else -> colors.border
    }
    val contentColor = when {
        organization && selected -> colors.onAccent
        organization -> colors.orgPillText
        selected -> colors.accentTintFg
        else -> colors.textSecondary
    }
    TouchTarget(onClick = onClick, modifier = modifier, role = Role.Tab, selected = selected) { source ->
        Row(
            modifier = Modifier
                .clip(shape)
                .background(background)
                .border(1.dp, borderColor, shape)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (organization) {
                Icon(imageVector = SheshIcons.Building, contentDescription = null, modifier = Modifier.size(13.dp), tint = contentColor)
            }
            Text(text = text, style = SheshTheme.type.pill, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun PillTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    muted: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.tag
    val contentColor = if (muted) colors.textSecondary else colors.accentTintFg
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (muted) colors.surfaceSubtle else colors.accentBg)
            .border(1.dp, if (muted) colors.border else colors.accentBorderStrong, shape)
            .padding(horizontal = 7.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(11.dp), tint = contentColor)
        }
        Text(text = text, style = SheshTheme.type.tag, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MiniBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.ACCENT,
    icon: ImageVector? = null,
) {
    val colors = SheshTheme.colors
    val background = when (tone) {
        BadgeTone.ACCENT -> colors.accentBg
        BadgeTone.SUCCESS -> colors.successBg
        BadgeTone.DANGER -> colors.dangerBg
        BadgeTone.WARNING -> colors.warningBg
    }
    val contentColor = when (tone) {
        BadgeTone.ACCENT -> colors.accentLight
        BadgeTone.SUCCESS -> colors.success
        BadgeTone.DANGER -> colors.danger
        BadgeTone.WARNING -> colors.noticeWarningText
    }
    Row(
        modifier = modifier
            .clip(SheshTheme.shapes.badge)
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(10.dp), tint = contentColor)
        }
        Text(text = text, style = SheshTheme.type.miniBadge, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
            .clip(SheshTheme.shapes.pill)
            .background(colors.accent)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = count.toString(), style = SheshTheme.type.countBadge, color = colors.onAccent, maxLines = 1)
    }
}

@Immutable
data class PillOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
)

@Composable
fun <T> PillToggle(
    options: List<PillOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val minimum = SheshTheme.spacing.touchTarget
    val trackColor = colors.surfaceSubtle
    val trackBorder = colors.border
    Row(
        modifier = modifier
            .drawBehind {
                val inset = PillToggleInset.toPx()
                val height = size.height - inset * 2f
                val radius = CornerRadius(height / 2f, height / 2f)
                drawRoundRect(color = trackColor, topLeft = Offset(0f, inset), size = Size(size.width, height), cornerRadius = radius)
                drawRoundRect(
                    color = trackBorder,
                    topLeft = Offset(0f, inset),
                    size = Size(size.width, height),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(horizontal = 3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val source = remember { MutableInteractionSource() }
            val contentColor: Color = if (isSelected) colors.accentLight else colors.textSecondary
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = minimum, minHeight = minimum)
                    .selectable(
                        selected = isSelected,
                        interactionSource = source,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.value) },
                    )
                    .semantics { if (option.icon != null) contentDescription = option.label }
                    .padding(vertical = PillToggleSegmentInset),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(SheshTheme.shapes.pill)
                        .background(if (isSelected) colors.accentBg else Color.Transparent)
                        .indication(source, LocalIndication.current)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (option.icon != null) {
                        Icon(imageVector = option.icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = contentColor)
                    } else {
                        Text(text = option.label, style = SheshTheme.type.pillToggle, color = contentColor, maxLines = 1)
                    }
                }
            }
        }
    }
}
