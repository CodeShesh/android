package net.shesh.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

const val OTP_WARNING_SECONDS = 10
const val OTP_URGENT_SECONDS = 5

private const val COLOR_FADE_MILLIS = 300
private const val BAR_STEP_MILLIS = 400
private const val NEXT_CODE_ALPHA = 0.6f
private const val ACCOUNT_ALPHA = 0.8f
private const val SHORT_GROUP = 3
private const val LONG_GROUP = 4
private const val GROUP_SEPARATOR = " "
private const val SPOKEN_SEPARATOR = " "
private const val DESCRIPTION_SEPARATOR = ", "
private val ProgressHeight = 4.dp
private val CheckSize = 22.dp
private val CheckGlyph = 14.dp
private val SecondsMinWidth = 34.dp

enum class OtpUrgency { CALM, WARNING, URGENT }

fun otpUrgency(secondsLeft: Int): OtpUrgency = when {
    secondsLeft <= OTP_URGENT_SECONDS -> OtpUrgency.URGENT
    secondsLeft <= OTP_WARNING_SECONDS -> OtpUrgency.WARNING
    else -> OtpUrgency.CALM
}

fun groupCode(code: String): String = when (code.length) {
    6 -> code.take(SHORT_GROUP) + GROUP_SEPARATOR + code.drop(SHORT_GROUP)
    7, 8 -> code.take(LONG_GROUP) + GROUP_SEPARATOR + code.drop(LONG_GROUP)
    else -> code
}

fun spokenDigits(code: String): String = code.toList().joinToString(SPOKEN_SEPARATOR)

@Composable
fun otpColor(urgency: OtpUrgency): Color {
    val colors = SheshTheme.colors
    return when (urgency) {
        OtpUrgency.CALM -> colors.otpCalm
        OtpUrgency.WARNING -> colors.otpWarn
        OtpUrgency.URGENT -> colors.otpUrgent
    }
}

@Composable
fun CodeDigits(
    code: String?,
    urgency: OtpUrgency,
    modifier: Modifier = Modifier,
    style: TextStyle = SheshTheme.type.codeDigits,
) {
    val digitsUrgency = if (urgency == OtpUrgency.URGENT) OtpUrgency.URGENT else OtpUrgency.CALM
    val color by animateColorAsState(targetValue = otpColor(digitsUrgency), animationSpec = tween(COLOR_FADE_MILLIS))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = code?.let(::groupCode) ?: stringResource(R.string.codes_digits_placeholder),
            modifier = modifier,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun CountdownBar(
    secondsLeft: Int,
    period: Int,
    urgency: OtpUrgency,
    modifier: Modifier = Modifier,
) {
    val target = if (period > 0) (secondsLeft.toFloat() / period).coerceIn(0f, 1f) else 0f
    val previous = remember { floatArrayOf(target) }
    val refilling = target > previous[0]
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (refilling) snap<Float>() else tween<Float>(BAR_STEP_MILLIS),
    )
    previous[0] = target
    val color by animateColorAsState(targetValue = otpColor(urgency), animationSpec = tween(COLOR_FADE_MILLIS))
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ProgressHeight)
            .background(SheshTheme.colors.track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .background(color),
        )
    }
}

@Composable
fun SelectionCheck(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.check
    Box(
        modifier = modifier
            .size(CheckSize)
            .clip(shape)
            .background(if (checked) colors.accent else colors.surfaceSubtle)
            .border(2.dp, if (checked) colors.accent else colors.borderHover, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(CheckGlyph), tint = colors.onAccent)
        }
    }
}

@Composable
private fun SecondsLeft(secondsLeft: Int, urgency: OtpUrgency, modifier: Modifier = Modifier) {
    val color by animateColorAsState(targetValue = otpColor(urgency), animationSpec = tween(COLOR_FADE_MILLIS))
    Text(
        text = stringResource(R.string.codes_seconds_short, secondsLeft),
        modifier = modifier.widthIn(min = SecondsMinWidth),
        style = SheshTheme.type.codeSeconds,
        color = color,
        maxLines = 1,
        softWrap = false,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun NextCode(nextCode: String, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val label = stringResource(R.string.codes_next)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = colors.nextCodeAccent, fontWeight = FontWeight.Bold)) { append(label) }
        append(GROUP_SEPARATOR)
        withStyle(type.codeNextDigits.toSpanStyle()) { append(groupCode(nextCode).ltrIsolated()) }
    }
    Text(
        text = text,
        modifier = modifier.alpha(NEXT_CODE_ALPHA),
        style = type.codeNext,
        color = colors.textSecondary,
        maxLines = 1,
        softWrap = false,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CodeCard(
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
    onMenuClick: (() -> Unit)? = null,
    menuContentDescription: String? = null,
    clickLabel: String? = null,
    longClickLabel: String? = null,
    stacked: Boolean = false,
    selecting: Boolean = false,
    selected: Boolean = false,
    organizationTag: String? = null,
    collectionNames: List<String> = emptyList(),
    warningTag: String? = null,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val shapes = SheshTheme.shapes
    val urgency = otpUrgency(secondsLeft)
    val isSelected = selecting && selected
    val showMenu = onMenuClick != null && !selecting
    val spokenCode = code?.let { stringResource(R.string.a11y_code_value, spokenDigits(it)) }
    val description = listOfNotNull(
        label,
        account.takeIf { it.isNotBlank() },
        organizationTag,
        warningTag,
        spokenCode,
    ).joinToString(DESCRIPTION_SEPARATOR)
    val borderModifier = when {
        isSelected -> Modifier.border(1.dp, colors.accentLight, shapes.card)
        selecting -> Modifier.dashedBorder(colors.borderHover, shapes.radius)
        else -> Modifier.border(1.dp, colors.border, shapes.card)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(if (isSelected) colors.accentBg else colors.bgCard)
            .then(borderModifier)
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
            ),
    ) {
        Column(modifier = Modifier.clearAndSetSemantics { }) {
            Row(
                modifier = Modifier.padding(
                    start = 12.dp,
                    top = 12.dp,
                    end = if (showMenu) 0.dp else 12.dp,
                    bottom = if (stacked) 4.dp else 8.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selecting) SelectionCheck(checked = selected)
                BrandTile(logo = logo, label = label)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = type.cardLabel,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (account.isNotBlank()) {
                        Text(
                            text = account.bidiIsolated(),
                            modifier = Modifier.alpha(ACCOUNT_ALPHA),
                            style = type.cardAccount,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (organizationTag != null) {
                        PillTag(text = organizationTag, icon = SheshIcons.Building)
                    }
                    collectionNames.forEach { name ->
                        PillTag(text = name, icon = SheshIcons.Folder, muted = true)
                    }
                    if (warningTag != null) {
                        MiniBadge(text = warningTag, tone = BadgeTone.WARNING, icon = SheshIcons.AlertTriangle)
                    }
                }
                if (stacked) {
                    SecondsLeft(secondsLeft = secondsLeft, urgency = urgency)
                } else {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CodeDigits(code = code, urgency = urgency)
                            SecondsLeft(secondsLeft = secondsLeft, urgency = urgency)
                        }
                        if (!nextCode.isNullOrBlank()) NextCode(nextCode = nextCode)
                    }
                }
                if (showMenu && onMenuClick != null) {
                    PlainIconButton(
                        icon = SheshIcons.MoreVertical,
                        contentDescription = menuContentDescription.orEmpty(),
                        onClick = onMenuClick,
                        tint = colors.textSecondary,
                    )
                }
            }
            if (stacked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CodeDigits(code = code, urgency = urgency)
                    if (!nextCode.isNullOrBlank()) NextCode(nextCode = nextCode)
                }
            }
            CountdownBar(secondsLeft = secondsLeft, period = period, urgency = urgency)
        }
    }
}
