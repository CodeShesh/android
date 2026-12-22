package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.shesh.android.ui.theme.SheshTheme

private const val DISABLED_ALPHA = 0.38f
private const val SIDE_SLOT_SHARE = 0.4f
private val BarMinHeight = 52.dp
private val BarEdge = 4.dp
private val BarActionInset = 12.dp
private val ActionMinHeight = 56.dp
private val ActionGlyph = 22.dp
private val BarTitleMinSize = 11.sp
private val ActionLabelMinSize = 6.sp

@Composable
internal fun BarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    strong: Boolean = false,
) {
    val minimum = SheshTheme.spacing.touchTarget
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(SheshTheme.shapes.search)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = minimum, minHeight = minimum)
            .padding(horizontal = BarActionInset),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = if (strong) SheshTheme.type.textButtonStrong else SheshTheme.type.barAction,
            color = SheshTheme.colors.accentText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ThreeSlotBar(
    title: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = BarMinHeight,
    start: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
) {
    Layout(
        content = {
            Box { start?.invoke() }
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = SheshTheme.type.barTitle,
                color = SheshTheme.colors.ink,
                autoSize = TextAutoSize.StepBased(minFontSize = BarTitleMinSize, maxFontSize = SheshTheme.type.barTitle.fontSize),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Box { end?.invoke() }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(horizontal = BarEdge),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val sideConstraints = constraints.copy(minWidth = 0, minHeight = 0, maxWidth = (width * SIDE_SLOT_SHARE).toInt())
        val startSlot = measurables[0].measure(sideConstraints)
        val endSlot = measurables[2].measure(sideConstraints)
        val side = maxOf(startSlot.width, endSlot.width)
        val titleSlot = measurables[1].measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxWidth = (width - side * 2).coerceAtLeast(0)),
        )
        val height = maxOf(startSlot.height, endSlot.height, titleSlot.height, constraints.minHeight)
        layout(width, height) {
            startSlot.placeRelative(0, (height - startSlot.height) / 2)
            titleSlot.placeRelative((width - titleSlot.width) / 2, (height - titleSlot.height) / 2)
            endSlot.placeRelative(width - endSlot.width, (height - endSlot.height) / 2)
        }
    }
}

@Composable
fun SelectionTopBar(
    title: String,
    doneLabel: String,
    onDone: () -> Unit,
    selectAllLabel: String,
    onSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    selectAllEnabled: Boolean = true,
) {
    ThreeSlotBar(
        title = title,
        modifier = modifier,
        start = { BarTextAction(text = doneLabel, onClick = onDone) },
        end = { BarTextAction(text = selectAllLabel, onClick = onSelectAll, enabled = selectAllEnabled) },
    )
}

@Immutable
data class BarAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val danger: Boolean = false,
)

@Composable
fun BottomActionBar(
    actions: List<BarAction>,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.page)
            .topDivider(colors.line)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = BarEdge),
        verticalAlignment = Alignment.Top,
    ) {
        actions.forEach { action ->
            val contentColor = if (action.danger) colors.urgent else colors.accentText
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (action.enabled) 1f else DISABLED_ALPHA)
                    .clip(SheshTheme.shapes.search)
                    .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
                    .heightIn(min = ActionMinHeight)
                    .padding(start = 2.dp, end = 2.dp, top = 7.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(imageVector = action.icon, contentDescription = null, modifier = Modifier.size(ActionGlyph), tint = contentColor)
                Text(
                    text = action.label,
                    style = SheshTheme.type.actionLabel,
                    color = contentColor,
                    autoSize = TextAutoSize.StepBased(minFontSize = ActionLabelMinSize, maxFontSize = SheshTheme.type.actionLabel.fontSize),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
