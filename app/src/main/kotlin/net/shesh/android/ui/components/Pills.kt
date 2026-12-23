package net.shesh.android.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private val SegmentTrackInset = 7.dp
private val SegmentTrackRadius = 10.dp
private val SegmentTrackPadding = 2.dp
private val SegmentElevation = 1.dp
private val SegmentGlyph = 16.dp
private val FolderGlyph = 15.dp
private val TagGlyph = 12.dp
private val TagGlyphGap = 3.dp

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
    val contentColor = if (selected) colors.accentText else colors.ink2
    TouchTarget(onClick = onClick, modifier = modifier, role = Role.Tab, selected = selected) { source ->
        Row(
            modifier = Modifier
                .clip(SheshTheme.shapes.pill)
                .background(if (selected) colors.accentTint else Color.Transparent)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (organization) {
                Icon(imageVector = SheshIcons.Building, contentDescription = null, modifier = Modifier.size(FolderGlyph), tint = contentColor)
            }
            Text(
                text = text,
                style = if (selected) SheshTheme.type.folderPillSelected else SheshTheme.type.folderPill,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

enum class TagTone { ACCENT, MUTED }

@Composable
fun PillTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: TagTone = TagTone.ACCENT,
) {
    val colors = SheshTheme.colors
    val contentColor = when (tone) {
        TagTone.ACCENT -> colors.accentText
        TagTone.MUTED -> colors.ink2
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(TagGlyphGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(TagGlyph), tint = contentColor)
        }
        Text(text = text, style = SheshTheme.type.rowTag, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun warningTagWidth(text: String): Int {
    val measurer = rememberTextMeasurer()
    val style = SheshTheme.type.rowTag
    val density = LocalDensity.current
    return remember(text, style, density, measurer) {
        with(density) { TagGlyph.roundToPx() + TagGlyphGap.roundToPx() } + measurer.measure(text = text, style = style).size.width
    }
}

@Composable
fun WarningTag(text: String, modifier: Modifier = Modifier) {
    val color = SheshTheme.colors.urgent
    Layout(
        content = {
            Icon(imageVector = SheshIcons.AlertTriangle, contentDescription = null, modifier = Modifier.size(TagGlyph), tint = color)
            Text(text = text, style = SheshTheme.type.rowTag, color = color)
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val gap = TagGlyphGap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val icon = measurables[0].measure(loose)
        val label = measurables[1].measure(loose.copy(maxWidth = (constraints.maxWidth - icon.width - gap).coerceAtLeast(0)))
        val firstLineHeight = label.height - (label[LastBaseline] - label[FirstBaseline])
        layout(icon.width + gap + label.width, maxOf(icon.height, label.height)) {
            icon.placeRelative(0, Alignment.CenterVertically.align(icon.height, firstLineHeight).coerceAtLeast(0))
            label.placeRelative(icon.width + gap, 0)
        }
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
        BadgeTone.ACCENT -> colors.accentTint
        BadgeTone.SUCCESS -> colors.okTint
        BadgeTone.DANGER -> colors.urgentTint
        BadgeTone.WARNING -> colors.warnTint
    }
    val contentColor = when (tone) {
        BadgeTone.ACCENT -> colors.accentText
        BadgeTone.SUCCESS -> colors.ok
        BadgeTone.DANGER -> colors.urgent
        BadgeTone.WARNING -> colors.warn
    }
    Row(
        modifier = modifier
            .clip(SheshTheme.shapes.pill)
            .background(background)
            .padding(horizontal = 8.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(TagGlyph), tint = contentColor)
        }
        Text(text = text, style = SheshTheme.type.pillLabel, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Immutable
data class PillOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
)

@Composable
fun <T> SegmentedToggle(
    options: List<PillOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val minimum = SheshTheme.spacing.touchTarget
    val trackColor = colors.fill
    Row(
        modifier = modifier
            .drawBehind {
                val inset = SegmentTrackInset.toPx()
                val radius = SegmentTrackRadius.toPx()
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, inset),
                    size = Size(size.width, size.height - inset * 2f),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
            .padding(horizontal = SegmentTrackPadding)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val source = remember { MutableInteractionSource() }
            val contentColor = if (isSelected) colors.ink else colors.ink2
            val thumb = if (isSelected) {
                Modifier
                    .shadow(SegmentElevation, SheshTheme.shapes.segment)
                    .background(colors.segmentThumb, SheshTheme.shapes.segment)
            } else {
                Modifier
            }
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
                    .padding(vertical = SegmentTrackInset + SegmentTrackPadding),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .then(thumb)
                        .clip(SheshTheme.shapes.segment)
                        .indication(source, LocalIndication.current)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (option.icon != null) {
                        Icon(imageVector = option.icon, contentDescription = null, modifier = Modifier.size(SegmentGlyph), tint = contentColor)
                    } else {
                        Text(
                            text = option.label,
                            style = if (isSelected) type.segmentSelected else type.segment,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
