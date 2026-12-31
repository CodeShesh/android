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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme
import kotlin.math.roundToInt

private const val RING_STEP_MILLIS = 400
private const val RING_COLOR_MILLIS = 300
private const val FIXED_SLOT_MAX_FONT_SCALE = 1.5f
private const val RING_START_ANGLE = -90f
private const val FULL_TURN = 360f
private const val DESCRIPTION_SEPARATOR = ", "
private const val NEXT_SEPARATOR = " "
private val RingSize = 28.dp
private val RingStroke = 3.dp
private val RingText = 11.dp
private val DoneGlyph = 16.dp
private val AccountTagGap = 8.dp
private val SlotGap = 12.dp
private val StackedCodeGap = 4.dp
private val NumberSize = 17.dp
private val NumberText = 10.dp
private val NumberSidePadding = 4.dp
private val NumberOutline = 1.5.dp
private val NumberAboveLogo = 4.dp
private val NumberBesideLogo = 5.dp
private const val NAME_FLOOR_IN_FONT_SIZES = 4

private enum class RowSlot { CHECK, TILE, NAME, DIGITS, UNDER, RING }

@Composable
private fun fixedSlotScale(): Float = LocalDensity.current.fontScale.coerceIn(1f, FIXED_SLOT_MAX_FONT_SCALE)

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
    val scale = fixedSlotScale()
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
    val scale = fixedSlotScale()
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
private fun CodeNumber(number: Int, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val scale = fixedSlotScale()
    val textSize = with(LocalDensity.current) { (NumberText * scale).toSp() }
    Box(
        modifier = modifier
            .offset(x = NumberBesideLogo + NumberOutline, y = -(NumberAboveLogo + NumberOutline))
            .background(colors.onAccent, shape)
            .padding(NumberOutline)
            .background(colors.accent, shape)
            .height(NumberSize * scale)
            .widthIn(min = NumberSize * scale)
            .padding(horizontal = NumberSidePadding * scale),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = SheshTheme.type.codeNumber.copy(fontSize = textSize),
            color = colors.onAccent,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun CodeUnderLine(nextCode: String?, copiedLabel: String?, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    if (copiedLabel != null) {
        Text(text = copiedLabel, modifier = modifier, style = type.codeNote, color = colors.ok, maxLines = 1, softWrap = false)
    } else if (!nextCode.isNullOrBlank()) {
        Text(
            text = stringResource(R.string.codes_next) + NEXT_SEPARATOR + groupCode(nextCode).ltrIsolated(),
            modifier = modifier,
            style = type.codeNext,
            color = colors.ink3,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AccountText(account: String) {
    Text(
        text = account.bidiIsolated(),
        style = SheshTheme.type.rowAccount,
        color = SheshTheme.colors.ink2,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AccountLine(account: String, tag: (@Composable () -> Unit)?) {
    when {
        tag == null -> if (account.isNotBlank()) AccountText(account)
        account.isBlank() -> tag()
        else -> Layout(
            content = {
                AccountText(account)
                tag()
            },
        ) { measurables, constraints ->
            val gap = AccountTagGap.roundToPx()
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val tagSlot = measurables[1].measure(loose.copy(maxWidth = constraints.maxWidth / 2))
            val accountSlot = measurables[0].measure(
                loose.copy(maxWidth = (constraints.maxWidth - tagSlot.width - gap).coerceAtLeast(0)),
            )
            val height = maxOf(accountSlot.height, tagSlot.height)
            layout(accountSlot.width + gap + tagSlot.width, height) {
                accountSlot.placeRelative(0, (height - accountSlot.height) / 2)
                tagSlot.placeRelative(accountSlot.width + gap, (height - tagSlot.height) / 2)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    number: Int? = null,
    onLongClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    longClickLabel: String? = null,
    selecting: Boolean = false,
    selected: Boolean = false,
    copiedLabel: String? = null,
    organizationTag: String? = null,
    collectionNames: List<String> = emptyList(),
    warningTag: String? = null,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val spacing = SheshTheme.spacing
    val urgency = otpUrgency(secondsLeft)
    val picked = selecting && selected
    val spokenCode = code?.let { stringResource(R.string.a11y_code_value, spokenDigits(it)) }
    val spokenTimeLeft = pluralStringResource(R.plurals.a11y_code_seconds_left, secondsLeft, secondsLeft)
    val description = listOfNotNull(
        number?.toString(),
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
            .padding(start = spacing.rowInset, top = 11.dp, bottom = 11.dp, end = spacing.rowInset),
        contentAlignment = Alignment.Center,
    ) {
        val nameFontSize = type.rowName.fontSize
        val markerWidth = if (warningTag != null) warningTagWidth(warningTag) else 0
        Layout(
            content = {
                if (selecting) SelectionCheck(checked = selected, modifier = Modifier.layoutId(RowSlot.CHECK))
                Box(modifier = Modifier.layoutId(RowSlot.TILE)) {
                    BrandSlot(logo = logo, label = label)
                    if (number != null) CodeNumber(number = number, modifier = Modifier.align(Alignment.TopEnd))
                }
                Column(modifier = Modifier.layoutId(RowSlot.NAME), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(text = label, style = type.rowName, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    AccountLine(
                        account = account,
                        tag = if (organizationTag != null) ({ PillTag(text = organizationTag, icon = SheshIcons.Building) }) else null,
                    )
                    if (warningTag != null) WarningTag(text = warningTag)
                    collectionNames.forEach { name ->
                        PillTag(text = name, icon = SheshIcons.Folder, tone = TagTone.MUTED)
                    }
                }
                CodeDigits(code = code, urgency = urgency, modifier = Modifier.layoutId(RowSlot.DIGITS))
                CodeUnderLine(nextCode = nextCode, copiedLabel = copiedLabel, modifier = Modifier.layoutId(RowSlot.UNDER))
                if (copiedLabel != null) {
                    CopiedMark(modifier = Modifier.layoutId(RowSlot.RING))
                } else {
                    CountdownRing(secondsLeft = secondsLeft, period = period, urgency = urgency, modifier = Modifier.layoutId(RowSlot.RING))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { },
        ) { measurables, constraints ->
            val slots = measurables.associateBy { it.layoutId }
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val gap = SlotGap.roundToPx()
            val check = slots[RowSlot.CHECK]?.measure(loose)
            val tile = slots.getValue(RowSlot.TILE).measure(loose)
            val ring = slots.getValue(RowSlot.RING).measure(loose)
            val digits = slots.getValue(RowSlot.DIGITS).measure(Constraints())
            val under = slots[RowSlot.UNDER]?.measure(Constraints())
            val codeWidth = maxOf(digits.width, under?.width ?: 0)
            val codeHeight = digits.height + (under?.height ?: 0)
            val nameStart = (check?.let { it.width + gap } ?: 0) + tile.width + gap
            val besideName = constraints.maxWidth - nameStart - gap - ring.width
            val nameFloor = maxOf((nameFontSize.toPx() * NAME_FLOOR_IN_FONT_SIZES).roundToInt(), markerWidth)
            val inline = besideName - codeWidth - gap >= nameFloor
            val nameWidth = (if (inline) besideName - codeWidth - gap else besideName).coerceAtLeast(0)
            val name = slots.getValue(RowSlot.NAME).measure(loose.copy(minWidth = nameWidth, maxWidth = nameWidth))
            val lineHeight = listOfNotNull(check?.height, tile.height, name.height, ring.height, codeHeight.takeIf { inline }).max()
            val height = if (inline) lineHeight else lineHeight + StackedCodeGap.roundToPx() + codeHeight
            layout(constraints.maxWidth, height) {
                fun centred(slotHeight: Int) = (lineHeight - slotHeight) / 2
                check?.placeRelative(0, centred(check.height))
                tile.placeRelative(nameStart - gap - tile.width, centred(tile.height))
                name.placeRelative(nameStart, centred(name.height))
                ring.placeRelative(constraints.maxWidth - ring.width, centred(ring.height))
                if (inline) {
                    val codeEnd = constraints.maxWidth - ring.width - gap
                    val top = centred(codeHeight)
                    digits.placeRelative(codeEnd - digits.width, top)
                    under?.placeRelative(codeEnd - under.width, top + digits.height)
                } else {
                    val top = lineHeight + StackedCodeGap.roundToPx()
                    digits.placeRelative(0, top)
                    under?.placeRelative(0, top + digits.height)
                }
            }
        }
    }
}
