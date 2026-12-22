package net.shesh.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshColors
import net.shesh.android.ui.theme.SheshTheme

const val OTP_WARNING_SECONDS = 10
const val OTP_URGENT_SECONDS = 5

private const val COLOR_FADE_MILLIS = 300
private const val SHORT_GROUP = 3
private const val LONG_GROUP = 4
private const val GROUP_SEPARATOR = " "
private const val SPOKEN_SEPARATOR = " "
private val PickSize = 22.dp
private val PickGlyph = 14.dp
private val PickRing = 2.dp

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

fun countdownColor(urgency: OtpUrgency, colors: SheshColors): Color = when (urgency) {
    OtpUrgency.CALM -> colors.accent
    OtpUrgency.WARNING -> colors.warn
    OtpUrgency.URGENT -> colors.urgent
}

fun digitsColor(urgency: OtpUrgency, colors: SheshColors): Color =
    if (urgency == OtpUrgency.URGENT) colors.urgent else colors.ink

@Composable
fun CodeDigits(
    code: String?,
    urgency: OtpUrgency,
    modifier: Modifier = Modifier,
    style: TextStyle = SheshTheme.type.codeDigits,
) {
    val color by animateColorAsState(targetValue = digitsColor(urgency, SheshTheme.colors), animationSpec = tween(COLOR_FADE_MILLIS))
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
fun SelectionCheck(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.circle
    val ring = if (checked) Modifier.background(colors.accent, shape) else Modifier.border(PickRing, colors.fill2, shape)
    Box(
        modifier = modifier
            .size(PickSize)
            .then(ring),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(PickGlyph), tint = colors.onAccent)
        }
    }
}

