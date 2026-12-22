package net.shesh.android.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.4f
private val ButtonGlyph = 18.dp
private val ButtonSpinner = 16.dp
private val AddButtonSize = 54.dp
private val AddButtonGlyph = 24.dp
private val AddButtonElevation = 8.dp
private val GlyphButtonVisual = 38.dp
private val SmallGlyphButtonVisual = 32.dp
private val GlyphSize = 22.dp
private val SmallGlyphSize = 19.dp
private val ActionGlyph = 22.dp
private val MenuHintGlyph = 12.dp

@Composable
private fun ButtonContent(
    text: String,
    loading: Boolean,
    icon: ImageVector?,
    contentColor: Color,
    textStyle: TextStyle,
    modifier: Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Spinner(color = contentColor, size = ButtonSpinner)
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonGlyph), tint = contentColor)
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
private fun TextOnlyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    icon: ImageVector?,
    contentColor: Color,
    textStyle: TextStyle,
) {
    ButtonContent(
        text = text,
        loading = loading,
        icon = icon,
        contentColor = contentColor,
        textStyle = textStyle,
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.field)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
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
    ButtonContent(
        text = text,
        loading = loading,
        icon = icon,
        contentColor = colors.onAccent,
        textStyle = SheshTheme.type.button,
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.field)
            .background(colors.accent)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.fieldHeight)
            .padding(horizontal = 20.dp, vertical = 10.dp),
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
    TextOnlyButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        icon = icon,
        contentColor = SheshTheme.colors.accentText,
        textStyle = SheshTheme.type.textButtonStrong,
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
    TextOnlyButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = false,
        icon = icon,
        contentColor = SheshTheme.colors.accentText,
        textStyle = SheshTheme.type.textButton,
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
    TextOnlyButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        icon = icon,
        contentColor = SheshTheme.colors.urgent,
        textStyle = SheshTheme.type.textButtonStrong,
    )
}

@Composable
fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val color = SheshTheme.colors.accentText
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.field)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonGlyph), tint = color)
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = SheshTheme.type.link,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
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
    visualSize: Dp = if (round) SmallGlyphButtonVisual else GlyphButtonVisual,
) {
    val colors = SheshTheme.colors
    TouchTarget(onClick = onClick, modifier = modifier, enabled = enabled, contentDescription = contentDescription) { source ->
        Box(
            modifier = Modifier
                .size(visualSize)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clip(SheshTheme.shapes.circle)
                .background(if (active) colors.accentTint else Color.Transparent)
                .indication(source, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (visualSize < GlyphButtonVisual) SmallGlyphSize else GlyphSize),
                tint = if (active) colors.accentText else colors.ink2,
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
    tint: Color = SheshTheme.colors.ink2,
    iconSize: Dp = 20.dp,
) {
    TouchTarget(onClick = onClick, modifier = modifier, contentDescription = contentDescription) { source ->
        Box(
            modifier = Modifier
                .size(GlyphButtonVisual)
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
    TouchTarget(onClick = onClick, modifier = modifier) { source ->
        Box(
            modifier = Modifier
                .clip(SheshTheme.shapes.pill)
                .background(if (filled) colors.accent else colors.accentTint)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = SheshTheme.type.buttonMini,
                color = if (filled) colors.onAccent else colors.accentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    TouchTarget(onClick = onClick, modifier = modifier, enabled = enabled) { source ->
        Box(
            modifier = Modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clip(SheshTheme.shapes.pill)
                .indication(source, LocalIndication.current)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = SheshTheme.type.buttonMini, color = SheshTheme.colors.accentText, maxLines = 1)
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
    val contentColor = if (danger) colors.urgent else colors.accentText
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.field)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ActionGlyph), tint = contentColor)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = SheshTheme.type.actionLabel,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (opensMenu) {
                Icon(
                    imageVector = SheshIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(MenuHintGlyph),
                    tint = contentColor,
                )
            }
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
                .size(AddButtonSize)
                .shadow(AddButtonElevation, shape, clip = false, ambientColor = colors.accentShadow, spotColor = colors.accentShadow)
                .clip(shape)
                .background(colors.accent)
                .indication(source, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = SheshIcons.Plus, contentDescription = null, modifier = Modifier.size(AddButtonGlyph), tint = colors.onAccent)
        }
    }
}
