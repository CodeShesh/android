package net.shesh.android.ui.edit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import net.shesh.android.R
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SheetHeadRow
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.theme.SheshTheme
import net.shesh.android.ui.icons.SheshIcons

data class PasteLinkActions(
    val onLinkChange: (String) -> Unit,
    val onPasteFromClipboard: () -> Unit,
    val onContinue: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun PasteLinkSheet(
    link: String,
    errorCode: String?,
    actions: PasteLinkActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val inset = SheshTheme.spacing.rowInset
    SheshBottomSheet(onDismissRequest = actions.onDismiss, modifier = modifier) {
        SheetHeadRow(
            title = stringResource(R.string.add_paste_link),
            cancelLabel = stringResource(R.string.common_cancel),
            onCancel = actions.onDismiss,
        )
        Text(
            text = stringResource(R.string.paste_desc),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = inset),
            style = SheshTheme.type.sheetDescription,
            color = colors.ink2,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.paste_link_label),
            modifier = Modifier.padding(start = inset, end = inset, top = SheshTheme.spacing.md),
            style = SheshTheme.type.sectionLabel,
            color = colors.ink2,
        )
        SheshTextField(
            value = link,
            onValueChange = actions.onLinkChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.paste_placeholder),
            isError = errorCode != null,
            leftToRight = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(onAny = { actions.onContinue() }),
        )
        SecondaryButton(
            text = stringResource(R.string.paste_from_clipboard),
            onClick = actions.onPasteFromClipboard,
            modifier = Modifier.fillMaxWidth(),
            icon = SheshIcons.Clipboard,
        )
        if (errorCode != null) {
            InlineMessage(
                text = stringResource(ErrorText.of(errorCode)),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        PrimaryButton(
            text = stringResource(R.string.common_continue),
            onClick = actions.onContinue,
            modifier = Modifier.fillMaxWidth(),
            enabled = link.isNotBlank(),
        )
    }
}
