package net.shesh.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val RING_STEP_MILLIS = 400
private const val RING_COLOR_MILLIS = 300
private const val RING_MAX_FONT_SCALE = 1.5f
private const val RING_START_ANGLE = -90f
private const val FULL_TURN = 360f
private const val DESCRIPTION_SEPARATOR = ", "
private const val NEXT_SEPARATOR = " "
private val RingSize = 28.dp
private val RingStroke = 3.dp
private val RingText = 11.dp
private val DoneGlyph = 16.dp
private val TagMaxWidth = 132.dp

@Composable
private fun ringScale(): Float = LocalDensity.current.fontScale.coerceIn(1f, RING_MAX_FONT_SCALE)

@Composable
fun CountdownRing(
    secondsLeft: Int,
    period: Int,
    urgency: OtpUrgency,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val target = if (period > 0) (secondsLeft.toFloat() / period).coerceIn(0f, 1f) else 0f
    val previous = remember { floatArrayOf(target) }
    val refilling = target > previous[0]
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (refilling) snap<Float>() else tween<Float>(RING_STEP_MILLIS),
    )
    previous[0] = target
    val arcColor by animateColorAsState(targetValue = countdownColor(urgency, colors), animationSpec = tween(RING_COLOR_MILLIS))
    val textColor by animateColorAsState(
        targetValue = if (urgency == OtpUrgency.CALM) colors.ink2 else countdownColor(urgency, colors),
        animationSpec = tween(RING_COLOR_MILLIS),
    )
    val trackColor = colors.fill2
    val scale = ringScale()
    val textSize = with(LocalDensity.current) { (RingText * scale).toSp() }
    Box(
        modifier = modifier
            .size(RingSize * scale)
            .drawBehind {
                val stroke = RingStroke.toPx() * scale
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(color = trackColor, startAngle = 0f, sweepAngle = FULL_TURN, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
                drawArc(
                    color = arcColor,
                    startAngle = RING_START_ANGLE,
                    sweepAngle = FULL_TURN * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = secondsLeft.toString(),
            style = SheshTheme.type.ringSeconds.copy(fontSize = textSize),
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun CopiedMark(modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val scale = ringScale()
    Box(
        modifier = modifier
            .size(RingSize * scale)
            .clip(SheshTheme.shapes.circle)
            .background(colors.ok),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(DoneGlyph * scale), tint = colors.onAccent)
    }
}

@Composable
private fun CodeUnderLine(nextCode: String?, copiedLabel: String?) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    if (copiedLabel != null) {
        Text(text = copiedLabel, style = type.codeNote, color = colors.ok, maxLines = 1, softWrap = false)
    } else if (!nextCode.isNullOrBlank()) {
        Text(
            text = stringResource(R.string.codes_next) + NEXT_SEPARATOR + groupCode(nextCode).ltrIsolated(),
            style = type.codeNext,
            color = colors.ink3,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun WarningTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = SheshTheme.type.rowTag,
        color = SheshTheme.colors.urgent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CodeRowFrame(
    label: String,
    account: String,
    logo: String?,
    code: String?,
    nextCode: String?,
    secondsLeft: Int,
    period: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    clickLabel: String?,
    longClickLabel: String?,
    stacked: Boolean,
    selecting: Boolean,
    selected: Boolean,
    copiedLabel: String?,
    organizationTag: String?,
    warningTag: String?,
    collectionNames: List<String>,
    accessibilityActions: List<CustomAccessibilityAction>,
    containerShape: Shape,
    containerColor: Color,
    modifier: Modifier = Modifier,
    menu: (@Composable () -> Unit)? = null,
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val spacing = SheshTheme.spacing
    val urgency = otpUrgency(secondsLeft)
    val picked = selecting && selected
    val spokenCode = code?.let { stringResource(R.string.a11y_code_value, spokenDigits(it)) }
    val spokenTimeLeft = pluralStringResource(R.plurals.a11y_code_seconds_left, secondsLeft, secondsLeft)
    val description = listOfNotNull(
        label,
        account.takeIf { it.isNotBlank() },
        organizationTag,
        warningTag,
        spokenCode,
        spokenTimeLeft.takeIf { code != null && copiedLabel == null },
        copiedLabel,
    ).joinToString(DESCRIPTION_SEPARATOR)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(containerColor)
            .background(if (picked) colors.accentTint else Color.Transparent)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                if (selecting) this.selected = selected
                if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
            }
            .combinedClickable(
                role = Role.Button,
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .heightIn(min = spacing.codeRowMinHeight)
            .padding(start = spacing.rowInset, top = 11.dp, bottom = 11.dp, end = if (menu != null) 4.dp else spacing.rowInset),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selecting) SelectionCheck(checked = selected)
                BrandTile(logo = logo, label = label)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(text = label, style = type.rowName, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (account.isNotBlank() || organizationTag != null || warningTag != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (account.isNotBlank()) {
                                Text(
                                    text = account.bidiIsolated(),
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = type.rowAccount,
                                    color = colors.ink2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (organizationTag != null) {
                                PillTag(text = organizationTag, modifier = Modifier.widthIn(max = TagMaxWidth), icon = SheshIcons.Building)
                            } else if (warningTag != null) {
                                WarningTag(text = warningTag, modifier = Modifier.widthIn(max = TagMaxWidth))
                            }
                        }
                    }
                    if (organizationTag != null && warningTag != null) WarningTag(text = warningTag)
                    collectionNames.forEach { name ->
                        PillTag(text = name, icon = SheshIcons.Folder, muted = true)
                    }
                }
                if (!stacked) {
                    Column(horizontalAlignment = Alignment.End) {
                        CodeDigits(code = code, urgency = urgency)
                        CodeUnderLine(nextCode = nextCode, copiedLabel = copiedLabel)
                    }
                }
                if (copiedLabel != null) {
                    CopiedMark()
                } else {
                    CountdownRing(secondsLeft = secondsLeft, period = period, urgency = urgency)
                }
                if (menu != null) menu()
            }
            if (stacked) {
                Column(modifier = Modifier.padding(end = if (menu != null) 12.dp else 0.dp)) {
                    CodeDigits(code = code, urgency = urgency)
                    CodeUnderLine(nextCode = nextCode, copiedLabel = copiedLabel)
                }
            }
        }
    }
}

@Composable
fun CodeRow(
    label: String,
    account: String,
    logo: String?,
    code: String?,
    nextCode: String?,
    secondsLeft: Int,
    period: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    longClickLabel: String? = null,
    stacked: Boolean = false,
    selecting: Boolean = false,
    selected: Boolean = false,
    copiedLabel: String? = null,
    organizationTag: String? = null,
    collectionNames: List<String> = emptyList(),
    warningTag: String? = null,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
) {
    CodeRowFrame(
        label = label,
        account = account,
        logo = logo,
        code = code,
        nextCode = nextCode,
        secondsLeft = secondsLeft,
        period = period,
        onClick = onClick,
        onLongClick = onLongClick,
        clickLabel = clickLabel,
        longClickLabel = longClickLabel,
        stacked = stacked,
        selecting = selecting,
        selected = selected,
        copiedLabel = copiedLabel,
        organizationTag = organizationTag,
        warningTag = warningTag,
        collectionNames = collectionNames,
        accessibilityActions = accessibilityActions,
        containerShape = RectangleShape,
        containerColor = Color.Transparent,
        modifier = modifier,
    )
}
