package net.shesh.android.ui.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.Folder
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.DialogIconTone
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.PlainIconButton
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.ScreenHeader
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshIconButton
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class FoldersActions(
    val onCreate: () -> Unit,
    val onRename: (Folder) -> Unit,
    val onDelete: (Folder) -> Unit,
    val onNameChange: (String) -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val onBack: () -> Unit,
)

private val FolderGlyphSize = 18.dp

@Composable
fun FoldersScreen(
    state: FoldersUiState,
    actions: FoldersActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.codes_manage_folders), onBack = actions.onBack) {
            if (state.folders.isNotEmpty()) {
                SheshIconButton(
                    icon = SheshIcons.FolderPlus,
                    contentDescription = stringResource(R.string.folders_add),
                    onClick = actions.onCreate,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.screenEdge, end = spacing.screenEdge, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (state.folders.isEmpty()) {
                EmptyState(
                    icon = SheshIcons.Folder,
                    title = stringResource(R.string.folders_empty),
                    description = stringResource(R.string.folders_empty_desc),
                    actionLabel = stringResource(R.string.folders_add),
                    actionIcon = SheshIcons.FolderPlus,
                    onAction = actions.onCreate,
                )
            } else {
                Text(
                    text = stringResource(R.string.folders_desc),
                    modifier = Modifier.padding(bottom = spacing.md),
                    style = SheshTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
                state.folders.forEach { row ->
                    FolderItem(row = row, onRename = actions.onRename, onDelete = actions.onDelete)
                }
                PrimaryButton(
                    text = stringResource(R.string.folders_add),
                    onClick = actions.onCreate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.md),
                    icon = SheshIcons.FolderPlus,
                )
            }
        }
    }
    when (val dialog = state.dialog) {
        FolderDialog.None -> Unit
        is FolderDialog.Create -> FolderNameDialog(
            title = stringResource(R.string.folders_add),
            name = dialog.name,
            confirmLabel = stringResource(R.string.folders_add),
            state = state,
            actions = actions,
        )
        is FolderDialog.Rename -> FolderNameDialog(
            title = stringResource(R.string.folders_rename_title),
            name = dialog.name,
            confirmLabel = stringResource(R.string.folders_save),
            state = state,
            actions = actions,
        )
        is FolderDialog.ConfirmDelete -> DeleteFolderDialog(folder = dialog.folder, state = state, actions = actions)
    }
}

@Composable
private fun FolderItem(
    row: FolderRow,
    onRename: (Folder) -> Unit,
    onDelete: (Folder) -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val spokenName = row.folder.name.bidiIsolated()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.border, shape)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(start = SheshTheme.spacing.lg, end = SheshTheme.spacing.xs, top = SheshTheme.spacing.xs, bottom = SheshTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = SheshIcons.Folder,
            contentDescription = null,
            modifier = Modifier.size(FolderGlyphSize),
            tint = colors.accentLight,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = SheshTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.xxs),
        ) {
            Text(text = row.folder.name, style = SheshTheme.type.rowTitle, color = colors.textPrimary)
            Text(
                text = if (row.codeCount == 0) {
                    stringResource(R.string.folders_no_codes)
                } else {
                    pluralStringResource(R.plurals.folders_code_count, row.codeCount, row.codeCount)
                },
                style = SheshTheme.type.rowText,
                color = colors.textMuted,
            )
        }
        PlainIconButton(
            icon = SheshIcons.Edit,
            contentDescription = stringResource(R.string.folders_rename_a11y, spokenName),
            onClick = { onRename(row.folder) },
            tint = colors.textSecondary,
        )
        PlainIconButton(
            icon = SheshIcons.Trash,
            contentDescription = stringResource(R.string.folders_delete_a11y, spokenName),
            onClick = { onDelete(row.folder) },
            tint = colors.danger,
        )
    }
}

@Composable
private fun DialogError(errorCode: String?) {
    if (errorCode != null) {
        InlineMessage(
            text = stringResource(ErrorText.of(errorCode)),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    name: String,
    confirmLabel: String,
    state: FoldersUiState,
    actions: FoldersActions,
) {
    val focusRequester = remember { FocusRequester() }
    SheshDialog(
        onDismissRequest = actions.onDismiss,
        title = title,
        content = {
            Text(
                text = stringResource(R.string.folders_name_label).uppercase(),
                style = SheshTheme.type.fieldLabel,
                color = SheshTheme.colors.textMuted,
            )
            SheshTextField(
                value = name,
                onValueChange = actions.onNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = stringResource(R.string.folders_name_placeholder),
                enabled = !state.busy,
                isError = state.errorCode != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onAny = { actions.onConfirm() }),
            )
            DialogError(errorCode = state.errorCode)
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
    ) {
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onDismiss,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = confirmLabel,
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            enabled = name.isNotBlank(),
            loading = state.busy,
        )
    }
}

@Composable
private fun DeleteFolderDialog(
    folder: Folder,
    state: FoldersUiState,
    actions: FoldersActions,
) {
    SheshDialog(
        onDismissRequest = actions.onDismiss,
        title = stringResource(R.string.folders_delete_title),
        text = stringResource(R.string.folders_delete_confirm, folder.name.bidiIsolated()),
        icon = SheshIcons.Trash,
        iconTone = DialogIconTone.DANGER,
        content = { DialogError(errorCode = state.errorCode) },
    ) {
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onDismiss,
            modifier = Modifier.weight(1f),
        )
        DangerButton(
            text = stringResource(R.string.folders_delete),
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            loading = state.busy,
        )
    }
}
