package net.shesh.android.ui.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.ImportItem
import net.shesh.android.core.ImportPreview
import net.shesh.android.core.ImportResult
import net.shesh.android.core.ImportSource
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.OptionRow
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillTag
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.components.SettingSwitchRow
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.components.topDivider
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class ImportActions(
    val onSource: (ImportSource) -> Unit,
    val onPickFile: () -> Unit,
    val onPickImage: () -> Unit,
    val onPastedChange: (String) -> Unit,
    val onUsePasted: () -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onSubmitPassword: () -> Unit,
    val onToggleItem: (Int) -> Unit,
    val onSelectAll: (Boolean) -> Unit,
    val onSkipDuplicatesChange: (Boolean) -> Unit,
    val onImport: () -> Unit,
    val onBack: () -> Unit,
    val onDone: () -> Unit,
)

private val RowChevron = 18.dp
private val SelectionRowInset = 50.dp
private val SelectionGap = 12.dp
private val PastedTextMinHeight = 96.dp
private val ResultTile = 84.dp
private val ResultGlyph = 40.dp
private val ResultTextMaxWidth = 280.dp

private fun ImportSource.nameRes(): Int = when (this) {
    ImportSource.GOOGLE -> R.string.import_source_google
    ImportSource.AEGIS -> R.string.import_source_aegis
    ImportSource.ENTE -> R.string.import_source_ente
    ImportSource.TWOFAS -> R.string.import_source_twofas
    ImportSource.ANDOTP -> R.string.import_source_andotp
    ImportSource.BITWARDEN -> R.string.import_source_bitwarden
    ImportSource.RAIVO -> R.string.import_source_raivo
    ImportSource.LASTPASS -> R.string.import_source_lastpass
    ImportSource.SHESH -> R.string.import_source_shesh
    ImportSource.PLAIN -> R.string.import_source_plain
}

private fun ImportSource.instructionsRes(): Int = when (this) {
    ImportSource.GOOGLE -> R.string.import_source_google_desc
    ImportSource.AEGIS -> R.string.import_source_aegis_desc
    ImportSource.ENTE -> R.string.import_source_ente_desc
    ImportSource.TWOFAS -> R.string.import_source_twofas_desc
    ImportSource.ANDOTP -> R.string.import_source_andotp_desc
    ImportSource.BITWARDEN -> R.string.import_source_bitwarden_desc
    ImportSource.RAIVO -> R.string.import_source_raivo_desc
    ImportSource.LASTPASS -> R.string.import_source_lastpass_desc
    ImportSource.SHESH -> R.string.import_source_shesh_desc
    ImportSource.PLAIN -> R.string.import_source_plain_desc
}

private fun ImportSource.readsQrImages(): Boolean = this == ImportSource.GOOGLE || this == ImportSource.PLAIN

private fun ImportSource.acceptsPastedText(): Boolean = this == ImportSource.PLAIN

@Composable
fun ImportScreen(
    state: ImportUiState,
    actions: ImportActions,
    modifier: Modifier = Modifier,
    parentLabel: String = stringResource(R.string.common_back),
) {
    val leave = if (state.step == ImportStep.DONE) actions.onDone else actions.onBack
    val leaveLabel = when (state.step) {
        ImportStep.SOURCE -> parentLabel
        ImportStep.DONE -> stringResource(R.string.nav_codes)
        else -> stringResource(R.string.common_back)
    }
    val preview = state.preview
    val result = state.result
    val source = state.source

    BackHandler(enabled = state.step != ImportStep.SOURCE, onBack = leave)

    TransferPage(
        title = stringResource(R.string.import_title),
        backLabel = leaveLabel,
        onBack = leave,
        modifier = modifier,
        bottomBar = {
            if (state.step == ImportStep.PREVIEW && preview != null && preview.items.isNotEmpty()) {
                ImportBar(state = state, onImport = actions.onImport)
            }
        },
    ) {
        when (state.step) {
            ImportStep.SOURCE -> SourceStep(onSource = actions.onSource)
            ImportStep.INPUT -> if (source != null) InputStep(source = source, state = state, actions = actions)
            ImportStep.PASSWORD -> if (source != null) PasswordStep(source = source, state = state, actions = actions)
            ImportStep.PREVIEW -> if (preview != null) PreviewStep(preview = preview, state = state, actions = actions)
            ImportStep.DONE -> if (result != null) DoneStep(result = result, onDone = actions.onDone)
        }
    }
}

@Composable
private fun ImportBar(state: ImportUiState, onImport: () -> Unit) {
    val colors = SheshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.page)
            .topDivider(colors.line)
            .padding(horizontal = SheshTheme.spacing.groupMargin, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm),
    ) {
        if (state.selectedCount == 0) {
            Text(
                text = stringResource(R.string.import_select_none),
                modifier = Modifier.fillMaxWidth(),
                style = SheshTheme.type.caption,
                color = colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
        PrimaryButton(
            text = pluralStringResource(R.plurals.import_confirm, state.selectedCount, state.selectedCount),
            onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.selectedCount > 0,
            loading = state.busy,
            icon = SheshIcons.Upload,
        )
    }
}

@Composable
private fun SourceTile(source: ImportSource) {
    val colors = SheshTheme.colors
    Box(
        modifier = Modifier
            .size(TransferTile)
            .clip(SheshTheme.shapes.tile)
            .background(if (source == ImportSource.SHESH) colors.tile else colors.accentTint),
        contentAlignment = Alignment.Center,
    ) {
        if (source == ImportSource.SHESH) {
            LogoMark(size = TransferGlyph)
        } else {
            Icon(
                imageVector = SheshIcons.File,
                contentDescription = null,
                modifier = Modifier.size(TransferGlyph),
                tint = colors.accentText,
            )
        }
    }
}

@Composable
private fun SourceStep(onSource: (ImportSource) -> Unit) {
    TransferSection(label = stringResource(R.string.import_source_title), isHeading = true) {
        GroupedSurface(hairlineInset = SheshTheme.spacing.hairlineInsetOption) {
            ImportSource.entries.forEach { source ->
                SourceRow(source = source, onClick = { onSource(source) })
            }
        }
    }
}

@Composable
private fun SourceRow(source: ImportSource, onClick: () -> Unit) {
    val colors = SheshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceTile(source = source)
        Text(
            text = stringResource(source.nameRes()),
            modifier = Modifier.weight(1f),
            style = SheshTheme.type.optionTitle,
            color = colors.ink,
        )
        Icon(
            imageVector = SheshIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(RowChevron),
            tint = colors.ink3,
        )
    }
}

@Composable
private fun ChosenSource(source: ImportSource) {
    GroupedSurface {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SourceTile(source = source)
            Text(
                text = stringResource(source.nameRes()),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = SheshTheme.type.optionTitle,
                color = SheshTheme.colors.ink,
            )
        }
    }
}

@Composable
private fun BusyRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SheshTheme.spacing.xs)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spinner()
        Text(text = text, style = SheshTheme.type.caption, color = SheshTheme.colors.ink2)
    }
}

@Composable
private fun InputStep(
    source: ImportSource,
    state: ImportUiState,
    actions: ImportActions,
) {
    ChosenSource(source = source)
    Banner(
        text = stringResource(source.instructionsRes()),
        title = stringResource(R.string.import_instructions_title),
    )
    GroupedSurface(hairlineInset = SheshTheme.spacing.hairlineInsetOption) {
        if (source.readsQrImages()) {
            OptionRow(
                icon = SheshIcons.QrCode,
                title = stringResource(R.string.import_image_title),
                description = stringResource(R.string.import_image_desc),
                onClick = actions.onPickImage,
                enabled = !state.busy,
            )
            OptionRow(
                icon = SheshIcons.Upload,
                title = stringResource(R.string.import_text_file_title),
                description = stringResource(R.string.import_text_file_desc),
                onClick = actions.onPickFile,
                enabled = !state.busy,
            )
        } else {
            OptionRow(
                icon = SheshIcons.Upload,
                title = stringResource(R.string.import_file_title),
                description = stringResource(R.string.import_file_desc),
                onClick = actions.onPickFile,
                enabled = !state.busy,
            )
        }
    }
    if (source.acceptsPastedText()) {
        TransferSection(label = stringResource(R.string.import_paste_label)) {
            SheshTextField(
                value = state.pasted,
                onValueChange = actions.onPastedChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = PastedTextMinHeight),
                placeholder = stringResource(R.string.import_paste_placeholder),
                enabled = !state.busy,
                singleLine = false,
                leftToRight = true,
                textStyle = SheshTheme.type.mono,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                containerColor = SheshTheme.colors.surface,
            )
            SecondaryButton(
                text = stringResource(R.string.import_use_pasted),
                onClick = actions.onUsePasted,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.pasted.isNotBlank() && !state.busy,
                icon = SheshIcons.Clipboard,
            )
        }
    }
    if (state.busy) BusyRow(text = stringResource(R.string.import_reading))
    TransferError(code = state.errorCode)
}

@Composable
private fun PasswordStep(
    source: ImportSource,
    state: ImportUiState,
    actions: ImportActions,
) {
    ChosenSource(source = source)
    Banner(
        text = stringResource(R.string.import_encrypted_desc),
        title = stringResource(R.string.import_encrypted_title),
        icon = SheshIcons.Lock,
    )
    TransferSection(label = stringResource(R.string.import_encrypted_password_label)) {
        PasswordField(
            value = state.password,
            onValueChange = actions.onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.import_encrypted_password_label),
            enabled = !state.busy,
            isError = state.errorCode != null,
            onImeAction = actions.onSubmitPassword,
            containerColor = SheshTheme.colors.surface,
        )
    }
    TransferError(code = state.errorCode)
    PrimaryButton(
        text = stringResource(R.string.import_encrypted_submit),
        onClick = actions.onSubmitPassword,
        modifier = Modifier.fillMaxWidth(),
        enabled = state.password.isNotEmpty(),
        loading = state.busy,
    )
    GhostButton(
        text = stringResource(R.string.import_encrypted_pick_another),
        onClick = actions.onBack,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.busy,
    )
}

@Composable
private fun PreviewStep(
    preview: ImportPreview,
    state: ImportUiState,
    actions: ImportActions,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val items = preview.items
    val allSelected = items.isNotEmpty() && items.all { it.index in state.selected }
    val quota = state.quota
    Text(
        text = pluralStringResource(R.plurals.import_preview_count, items.size, items.size),
        modifier = Modifier
            .padding(horizontal = spacing.rowInset)
            .semantics { heading() },
        style = SheshTheme.type.rowName,
        color = colors.ink,
    )
    if (quota != null && state.overQuota > 0) {
        NoteBlock(
            text = if (quota.left == 0) {
                stringResource(R.string.import_quota_full, quota.max)
            } else {
                pluralStringResource(R.plurals.import_quota_note, quota.left, quota.left, quota.max)
            },
            tone = BannerTone.WARNING,
        )
    }
    if (preview.skippedUnsupported > 0) {
        TransferNote(
            text = pluralStringResource(
                R.plurals.import_skipped_unsupported,
                preview.skippedUnsupported,
                preview.skippedUnsupported,
            ),
        )
    }
    if (items.isEmpty()) {
        Text(
            text = stringResource(R.string.import_no_data),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.xxl),
            style = SheshTheme.type.emptyText,
            color = colors.ink2,
            textAlign = TextAlign.Center,
        )
    } else {
        GroupedSurface(hairlineInset = SelectionRowInset) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = allSelected, role = Role.Checkbox, onValueChange = actions.onSelectAll)
                    .heightIn(min = spacing.settingRowMinHeight)
                    .padding(horizontal = spacing.rowInset, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(SelectionGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionCheck(checked = allSelected)
                Text(
                    text = stringResource(R.string.import_select_all),
                    modifier = Modifier.weight(1f),
                    style = SheshTheme.type.settingLabel,
                    color = colors.ink,
                )
            }
            items.forEach { item ->
                ImportItemRow(
                    item = item,
                    checked = item.index in state.selected,
                    onToggle = { actions.onToggleItem(item.index) },
                )
            }
        }
        GroupedSurface {
            SettingSwitchRow(
                title = stringResource(R.string.import_skip_duplicates),
                checked = state.skipDuplicates,
                onCheckedChange = actions.onSkipDuplicatesChange,
                description = stringResource(R.string.import_skip_duplicates_desc),
            )
        }
    }
    TransferError(code = state.errorCode)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportItemRow(
    item: ImportItem,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = spacing.touchTarget)
            .padding(horizontal = spacing.rowInset, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(SelectionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheck(checked = checked)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.label,
                style = SheshTheme.type.rowName,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.account.isNotEmpty()) {
                Text(
                    text = item.account.ltrIsolated(),
                    style = SheshTheme.type.rowAccount,
                    color = colors.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.maskedSecret.ltrIsolated(),
                style = SheshTheme.type.mono.copy(textDirection = TextDirection.Ltr),
                color = colors.ink3,
            )
            if (item.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    item.tags.forEach { tag -> PillTag(text = tag, icon = SheshIcons.Folder) }
                }
            }
        }
    }
}

@Composable
private fun DoneStep(
    result: ImportResult,
    onDone: () -> Unit,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = SheshTheme.spacing.xs)
                .size(ResultTile)
                .clip(SheshTheme.shapes.emptyIcon)
                .background(colors.okTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(ResultGlyph), tint = colors.ok)
        }
        Text(
            text = if (result.imported == 0) {
                stringResource(R.string.import_success_none)
            } else {
                pluralStringResource(R.plurals.import_success, result.imported, result.imported)
            },
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = SheshTheme.type.emptyTitle,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        if (result.skipped > 0) {
            Text(
                text = pluralStringResource(R.plurals.import_skipped, result.skipped, result.skipped),
                modifier = Modifier.widthIn(max = ResultTextMaxWidth),
                style = SheshTheme.type.emptyText,
                color = colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
        if (result.skippedOverQuota > 0) {
            NoteBlock(
                text = pluralStringResource(R.plurals.import_limit_skipped, result.skippedOverQuota, result.skippedOverQuota),
                tone = BannerTone.WARNING,
            )
        }
    }
    PrimaryButton(text = stringResource(R.string.import_done), onClick = onDone, modifier = Modifier.fillMaxWidth())
}
