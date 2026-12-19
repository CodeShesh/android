package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.theme.SheshTheme

private const val CHOICE_DISABLED_ALPHA = 0.65f
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp
private val ChoiceIconTile = 40.dp
private val ChoiceIconGlyph = 20.dp
private val MenuIconGlyph = 16.dp

@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .width(HandleWidth)
            .height(HandleHeight)
            .clip(SheshTheme.shapes.pill)
            .background(SheshTheme.colors.track),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheshBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = SheshTheme.shapes.sheet,
        containerColor = colors.bgSecondary,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = colors.bgOverlay,
        dragHandle = { SheetHandle() },
        properties = ModalBottomSheetProperties(securePolicy = screenCapturePolicy()),
    ) {
        SheetContent(content = content)
    }
}

@Composable
fun SheetContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun SheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
) {
    val colors = SheshTheme.colors
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentLight)
            }
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = SheshTheme.type.dialogTitle,
                color = colors.textPrimary,
            )
        }
        if (description != null) {
            Text(text = description, style = SheshTheme.type.dialogText, color = colors.textSecondary)
        }
    }
}

@Composable
fun ChoiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else CHOICE_DISABLED_ALPHA)
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.border, shape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(ChoiceIconTile)
                .clip(SheshTheme.shapes.logoTile)
                .background(colors.accentBg),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                Spinner(color = colors.accentLight)
            } else {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ChoiceIconGlyph), tint = colors.accentLight)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = SheshTheme.type.rowTitle,
                    color = colors.textPrimary,
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        modifier = Modifier
                            .clip(SheshTheme.shapes.badge)
                            .background(colors.accent)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        style = SheshTheme.type.miniBadge,
                        color = colors.onAccent,
                        maxLines = 1,
                    )
                }
            }
            Text(text = description, style = SheshTheme.type.rowText, color = colors.textMuted)
        }
    }
}

@Composable
fun MenuHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 3.dp)
            .semantics { heading() },
        style = SheshTheme.type.menuHeader,
        color = SheshTheme.colors.textMuted,
    )
}

@Composable
fun MenuSeparator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .height(1.dp)
            .background(SheshTheme.colors.border),
    )
}

@Composable
fun MenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    hint: String? = null,
    enabled: Boolean = true,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else CHOICE_DISABLED_ALPHA)
            .clip(SheshTheme.shapes.small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(MenuIconGlyph),
            tint = if (danger) colors.danger else colors.textSecondary,
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = SheshTheme.type.menuItem,
            color = if (danger) colors.danger else colors.textPrimary,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = SheshTheme.type.menuHeader,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
