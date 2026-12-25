package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import net.shesh.android.R
import net.shesh.android.ui.theme.SheshTheme

private val DialogMaxWidth = 340.dp
private val DialogElevation = 24.dp
private val DialogIconTile = 56.dp
private val DialogIconGlyph = 28.dp

enum class DialogIconTone { ACCENT, DANGER }

@Composable
fun SheshDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    text: String? = null,
    icon: ImageVector? = null,
    iconTone: DialogIconTone = DialogIconTone.ACCENT,
    dismissible: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.dialog
    val centered = icon != null
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            securePolicy = screenCapturePolicy(),
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dim = colors.dim.alpha
        SideEffect { dialogWindow?.setDimAmount(dim) }
        Column(
            modifier = modifier
                .widthIn(max = DialogMaxWidth)
                .fillMaxWidth()
                .shadow(DialogElevation, shape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(colors.surface)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(DialogIconTile)
                        .clip(SheshTheme.shapes.dialogIcon)
                        .background(if (iconTone == DialogIconTone.DANGER) colors.urgentTint else colors.accentTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(DialogIconGlyph),
                        tint = if (iconTone == DialogIconTone.DANGER) colors.urgent else colors.accentText,
                    )
                }
            }
            if (title != null) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = SheshTheme.type.barTitle,
                    color = colors.ink,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
            if (text != null) {
                Text(
                    text = text,
                    style = SheshTheme.type.sheetDescription,
                    color = colors.ink2,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
            if (content != null) {
                CompositionLocalProvider(LocalGroupContainerColor provides colors.fill) { content() }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Composable
fun ConfirmDialog(
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    secondaryText: String? = null,
    danger: Boolean = false,
    dismissLabel: String = stringResource(R.string.common_cancel),
) {
    SheshDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = title,
        text = text,
        content = if (secondaryText != null) {
            {
                Text(text = secondaryText, style = SheshTheme.type.sheetDescription, color = SheshTheme.colors.ink2)
            }
        } else {
            null
        },
    ) {
        GhostButton(text = dismissLabel, onClick = onDismiss, modifier = Modifier.weight(1f))
        if (danger) {
            DangerButton(text = confirmLabel, onClick = onConfirm, modifier = Modifier.weight(1f))
        } else {
            PrimaryButton(text = confirmLabel, onClick = onConfirm, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun InfoDialog(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    dismissLabel: String = stringResource(R.string.common_ok),
) {
    SheshDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = title,
        text = text,
        icon = icon,
    ) {
        PrimaryButton(text = dismissLabel, onClick = onDismiss, modifier = Modifier.weight(1f))
    }
}
