package net.shesh.android.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.45f
private val HandleWidth = 36.dp
private val HandleHeight = 5.dp
private val OptionTile = 40.dp
private val OptionGlyph = 22.dp
private val OptionChevron = 18.dp
private val MenuGlyph = 20.dp

@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = 8.dp, bottom = 4.dp)
            .width(HandleWidth)
            .height(HandleHeight)
            .clip(SheshTheme.shapes.grabHandle)
            .background(SheshTheme.colors.fill2),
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
        containerColor = colors.sheet,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        scrimColor = colors.dim,
        dragHandle = { SheetHandle() },
        properties = ModalBottomSheetProperties(securePolicy = screenCapturePolicy()),
    ) {
        CompositionLocalProvider(LocalGroupContainerColor provides colors.sheetGroup) {
            SheetContent(content = content)
        }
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
            .padding(start = SheshTheme.spacing.groupMargin, end = SheshTheme.spacing.groupMargin, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun SheetHeadRow(
    title: String,
    cancelLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
) {
    ThreeSlotBar(
        title = title,
        modifier = modifier,
        start = { BarTextAction(text = cancelLabel, onClick = onCancel) },
        end = if (actionLabel != null && onAction != null) {
            { BarTextAction(text = actionLabel, onClick = onAction, enabled = actionEnabled, strong = true) }
        } else {
            null
        },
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(MenuGlyph), tint = colors.accentText)
            }
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { heading() },
                style = SheshTheme.type.barTitle,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
        }
        if (description != null) {
            Text(text = description, style = SheshTheme.type.sheetDescription, color = colors.ink2, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun OptionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pill: String? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(OptionTile)
                .clip(SheshTheme.shapes.tile)
                .background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                Spinner(color = colors.accentText)
            } else {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(OptionGlyph), tint = colors.accentText)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = SheshTheme.type.optionTitle,
                    color = colors.ink,
                )
                if (pill != null) MiniBadge(text = pill)
            }
            Text(text = description, style = SheshTheme.type.settingDescription, color = colors.ink2)
        }
        Icon(
            imageVector = SheshIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(OptionChevron),
            tint = colors.ink3,
        )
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
    OptionRow(
        icon = icon,
        title = title,
        description = description,
        onClick = onClick,
        modifier = modifier
            .clip(SheshTheme.shapes.group)
            .background(groupContainerColor()),
        pill = badge,
        enabled = enabled,
        loading = loading,
    )
}

@Composable
fun MenuHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SheshTheme.spacing.rowInset, end = SheshTheme.spacing.rowInset, top = 10.dp, bottom = 4.dp)
            .semantics { heading() },
        style = SheshTheme.type.sectionLabel,
        color = SheshTheme.colors.ink2,
    )
}

@Composable
fun MenuSeparator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SheshTheme.spacing.rowInset, top = 3.dp, bottom = 3.dp)
            .height(1.dp)
            .background(SheshTheme.colors.line),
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
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.search)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(MenuGlyph),
            tint = if (danger) colors.urgent else colors.accentText,
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = SheshTheme.type.menuItem,
            color = if (danger) colors.urgent else colors.ink,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = SheshTheme.type.settingValue,
                color = colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
