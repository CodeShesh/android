package net.shesh.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.shesh.android.ui.theme.SheshTheme

const val TOAST_DEFAULT_MILLIS = 2200L

enum class ToastTone { SUCCESS, ERROR }

@Composable
fun SheshToast(
    message: String,
    modifier: Modifier = Modifier,
    tone: ToastTone = ToastTone.SUCCESS,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    Text(
        text = message,
        modifier = modifier
            .shadow(12.dp, shape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(if (tone == ToastTone.SUCCESS) colors.success else colors.dangerSolid)
            .padding(horizontal = 22.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = SheshTheme.type.toast,
        color = colors.onAccent,
        textAlign = TextAlign.Center,
    )
}

@Composable
fun SheshToastHost(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ToastTone = ToastTone.SUCCESS,
    durationMillis: Long = TOAST_DEFAULT_MILLIS,
) {
    val lastMessage = remember { arrayOfNulls<String>(1) }
    if (message != null) lastMessage[0] = message
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message) {
        if (message != null) {
            delay(durationMillis)
            dismiss()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        SheshToast(message = lastMessage[0].orEmpty(), tone = tone)
    }
}
