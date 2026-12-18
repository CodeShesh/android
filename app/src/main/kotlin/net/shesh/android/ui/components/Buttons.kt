package net.shesh.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.6f
private const val MINI_DISABLED_ALPHA = 0.45f
private val ButtonIconSize = 18.dp
private val ButtonSpinnerSize = 16.dp
private val GlowElevation = 8.dp
private val FabSize = 52.dp
private val FabIconSize = 22.dp
private val FabElevation = 10.dp
private val IconButtonVisual = 40.dp
private val IconButtonGlyph = 17.dp
private val RoundButtonVisual = 34.dp

@Composable
private fun ButtonFrame(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    icon: ImageVector?,
    background: Brush,
    border: BorderStroke?,
    contentColor: Color,
    textStyle: TextStyle,
    glow: Boolean,
    verticalPadding: Dp,
) {
    val shape = SheshTheme.shapes.control
    val colors = SheshTheme.colors
    val glowModifier = if (glow && enabled) {
        Modifier.shadow(GlowElevation, shape, clip = false, ambientColor = colors.accent, spotColor = colors.accent)
    } else {
        Modifier
    }
    val borderModifier = if (border != null) Modifier.border(border, shape) else Modifier
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .then(glowModifier)
            .clip(shape)
            .background(background)
            .then(borderModifier)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Spinner(color = contentColor, size = ButtonSpinnerSize)
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonIconSize), tint = contentColor)
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = textStyle,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = SheshTheme.colors
    ButtonFrame(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        icon = icon,
        background = colors.accentGradient,
        border = null,
        contentColor = colors.onAccent,
        textStyle = SheshTheme.type.button,
        glow = true,
        verticalPadding = 12.dp,
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = SheshTheme.colors
    ButtonFrame(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        icon = icon,
        background = SolidColor(colors.bgCard),
        border = BorderStroke(1.dp, colors.border),
        contentColor = colors.textPrimary,
        textStyle = SheshTheme.type.buttonSmall,
        glow = false,
        verticalPadding = 11.dp,
    )
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = SheshTheme.colors
    ButtonFrame(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = false,
        icon = icon,
        background = SolidColor(Color.Transparent),
        border = BorderStroke(1.dp, colors.border),
        contentColor = colors.textSecondary,
        textStyle = SheshTheme.type.buttonSmall,
        glow = false,
        verticalPadding = 11.dp,
    )
}

@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = SheshTheme.colors
    ButtonFrame(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        icon = icon,
        background = SolidColor(colors.dangerBg),
        border = BorderStroke(1.dp, colors.dangerBorder),
        contentColor = colors.danger,
        textStyle = SheshTheme.type.buttonSmall,
        glow = false,
        verticalPadding = 12.dp,
    )
}

@Composable
fun SheshIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    round: Boolean = false,
    visualSize: Dp = if (round) RoundButtonVisual else IconButtonVisual,
) {
    val colors = SheshTheme.colors
    val shape = if (round) SheshTheme.shapes.circle else SheshTheme.shapes.small
    TouchTarget(onClick = onClick, modifier = modifier, enabled = enabled, contentDescription = contentDescription) { source ->
        Box(
            modifier = Modifier
                .size(visualSize)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clip(shape)
                .background(if (active) colors.accentBg else colors.surfaceSubtle)
                .border(1.dp, if (active) colors.accentLight else colors.border, shape)
                .indication(source, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(IconButtonGlyph),
                tint = if (active) colors.accentLight else colors.textSecondary,
            )
        }
    }
}

@Composable
fun PlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = SheshTheme.colors.textMuted,
    iconSize: Dp = 18.dp,
) {
    TouchTarget(onClick = onClick, modifier = modifier, contentDescription = contentDescription) { source ->
        Box(
            modifier = Modifier
                .size(IconButtonVisual)
                .clip(SheshTheme.shapes.circle)
                .indication(source, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
        }
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val background = if (filled) colors.accentLight else colors.accentBg
    val borderColor = if (filled) colors.accentLight else colors.borderHover
    val contentColor = when {
        filled -> colors.onAccent
        colors.isDark -> colors.accentLight
        else -> colors.accent
    }
    TouchTarget(onClick = onClick, modifier = modifier) { source ->
        Box(
            modifier = Modifier
                .clip(shape)
                .background(background)
                .border(1.dp, borderColor, shape)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = SheshTheme.type.chip, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MiniButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    TouchTarget(onClick = onClick, modifier = modifier, enabled = enabled) { source ->
        Box(
            modifier = Modifier
                .alpha(if (enabled) 1f else MINI_DISABLED_ALPHA)
                .clip(shape)
                .background(colors.surfaceSubtle)
                .border(1.dp, colors.border, shape)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = SheshTheme.type.buttonMini, color = colors.textSecondary, maxLines = 1)
        }
    }
}

@Composable
fun ToolbarButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    opensMenu: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    val background = if (danger) colors.dangerSolid else colors.surfaceSubtle
    val borderColor = if (danger) colors.dangerSolid else colors.border
    val contentColor = if (danger) colors.onAccent else colors.textPrimary
    val iconColor = if (danger) colors.onAccent else colors.accentLight
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else MINI_DISABLED_ALPHA)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = iconColor)
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = SheshTheme.type.bulkButton,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (opensMenu) {
            Icon(
                imageVector = SheshIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (danger) colors.onAccent else colors.textMuted,
            )
        }
    }
}

@Composable
fun AddFab(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.circle
    TouchTarget(onClick = onClick, modifier = modifier, contentDescription = contentDescription) { source ->
        Box(
            modifier = Modifier
                .size(FabSize)
                .shadow(FabElevation, shape, clip = false, ambientColor = colors.accent, spotColor = colors.accent)
                .clip(shape)
                .background(colors.accentGradient)
                .indication(source, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = SheshIcons.Plus, contentDescription = null, modifier = Modifier.size(FabIconSize), tint = colors.onAccent)
        }
    }
}
