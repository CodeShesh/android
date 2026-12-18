package net.shesh.android.ui.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.ImportItem
import net.shesh.android.core.ImportPreview
import net.shesh.android.core.ImportResult
import net.shesh.android.core.ImportSource
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.BadgeTone
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillTag
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.ScreenHeader
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.ToggleRow
import net.shesh.android.ui.components.dashedBorder
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.components.topDivider
import net.shesh.android.ui.icons.ManageIcons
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

private const val LARGE_TEXT_SCALE = 1.3f
private const val SOURCE_COLUMNS = 3
private const val SOURCE_COLUMNS_LARGE_TEXT = 2
private const val FORMAT_COLUMNS = 2
private const val SKIPPED_ITEM_ALPHA = 0.55f
private const val DISABLED_FORM_ALPHA = 0.55f
private val ScreenEdge = 14.dp
private val SourceLogo = 34.dp
private val SourceGlyph = 26.dp
private val BannerLogoTile = 36.dp
private val DropzoneIconTile = 44.dp
private val FormatIconTile = 30.dp
private val WarnIconTile = 26.dp
private val ResultIconTile = 72.dp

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
) {
    val colors = SheshTheme.colors
    val leave = if (state.step == ImportStep.DONE) actions.onDone else actions.onBack
    val preview = state.preview
    val result = state.result
    val source = state.source

    BackHandler(enabled = state.step != ImportStep.SOURCE, onBack = leave)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.import_title), onBack = leave)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenEdge, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Banner(text = stringResource(R.string.import_preview_note), tone = BannerTone.INFO)
            when {
                state.step == ImportStep.SOURCE || source == null -> SourceStep(onSource = actions.onSource)
                state.step == ImportStep.INPUT -> InputStep(source = source, state = state, actions = actions)
                state.step == ImportStep.PASSWORD -> PasswordStep(source = source, state = state, actions = actions)
                state.step == ImportStep.PREVIEW && preview != null -> PreviewStep(preview = preview, state = state, actions = actions)
                state.step == ImportStep.DONE && result != null -> DoneStep(result = result, onDone = actions.onDone)
            }
        }
        if (state.step == ImportStep.PREVIEW && preview != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgPrimary)
                    .topDivider(colors.border)
                    .padding(horizontal = ScreenEdge, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (state.selectedCount == 0) {
                    Text(
                        text = stringResource(R.string.import_select_none),
                        modifier = Modifier.fillMaxWidth(),
                        style = SheshTheme.type.hint,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                PrimaryButton(
                    text = pluralStringResource(R.plurals.import_confirm, state.selectedCount, state.selectedCount),
                    onClick = actions.onImport,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.selectedCount > 0,
                    loading = state.busy,
                    icon = SheshIcons.Upload,
                )
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text = text.uppercase(), modifier = modifier, style = SheshTheme.type.fieldLabel, color = SheshTheme.colors.textMuted)
}

@Composable
private fun FieldHint(text: String) {
    Text(text = text, style = SheshTheme.type.caption, color = SheshTheme.colors.textMuted)
}

@Composable
private fun ErrorMessage(code: String?) {
    if (code != null) {
        InlineMessage(
            text = stringResource(ErrorText.of(code)),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun SourceLogoMark(
    source: ImportSource,
    glyphTint: Color,
) {
    if (source == ImportSource.SHESH) {
        LogoMark(size = SourceGlyph)
    } else {
        Icon(imageVector = SheshIcons.File, contentDescription = null, modifier = Modifier.size(SourceGlyph), tint = glyphTint)
    }
}

@Composable
private fun SourceStep(onSource: (ImportSource) -> Unit) {
    val columns = if (LocalDensity.current.fontScale > LARGE_TEXT_SCALE) SOURCE_COLUMNS_LARGE_TEXT else SOURCE_COLUMNS
    FieldLabel(text = stringResource(R.string.import_source_title), modifier = Modifier.semantics { heading() })
    ImportSource.entries.chunked(columns).forEach { rowSources ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rowSources.forEach { source ->
                SourceCard(
                    source = source,
                    onClick = { onSource(source) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            repeat(columns - rowSources.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun SourceCard(
    source: ImportSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(SourceLogo), contentAlignment = Alignment.Center) {
            SourceLogoMark(source = source, glyphTint = colors.textMuted)
        }
        Text(
            text = stringResource(source.nameRes()),
            style = SheshTheme.type.cardAccount.copy(fontWeight = FontWeight.Bold),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SourceBanner(source: ImportSource) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(BannerLogoTile)
                .clip(SheshTheme.shapes.small)
                .background(colors.bgSecondary)
                .border(1.dp, colors.border, SheshTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            SourceLogoMark(source = source, glyphTint = colors.textMuted)
        }
        Text(
            text = stringResource(source.nameRes()),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = SheshTheme.type.body.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector,
    title: String,
    text: String,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.accentBg)
            .border(1.dp, colors.accentBorder, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
            tint = colors.accentLight,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = SheshTheme.type.hint.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            Text(text = text, style = SheshTheme.type.hint, color = colors.textSecondary)
        }
    }
}

@Composable
private fun Dropzone(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceSubtle)
            .dashedBorder(colors.borderHover, SheshTheme.shapes.radiusSm, width = 2.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(DropzoneIconTile)
                .clip(SheshTheme.shapes.control)
                .background(colors.accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = colors.accentLight)
        }
        Text(
            text = title,
            style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(text = description, style = SheshTheme.type.hint, color = colors.textSecondary, textAlign = TextAlign.Center)
        Text(
            text = actionLabel,
            modifier = Modifier.padding(top = 2.dp),
            style = SheshTheme.type.caption.copy(fontWeight = FontWeight.Bold),
            color = colors.accentLight,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BusyRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spinner()
        Text(text = text, style = SheshTheme.type.caption, color = SheshTheme.colors.textSecondary)
    }
}

@Composable
private fun ColumnScope.InputStep(
    source: ImportSource,
    state: ImportUiState,
    actions: ImportActions,
) {
    SourceBanner(source = source)
    InfoCard(
        icon = SheshIcons.Info,
        title = stringResource(R.string.import_instructions_title),
        text = stringResource(source.instructionsRes()),
    )
    if (source.readsQrImages()) {
        Dropzone(
            icon = SheshIcons.QrCode,
            title = stringResource(R.string.import_image_title),
            description = stringResource(R.string.import_image_desc),
            actionLabel = stringResource(R.string.import_select_image),
            enabled = !state.busy,
            onClick = actions.onPickImage,
        )
        Dropzone(
            icon = SheshIcons.Upload,
            title = stringResource(R.string.import_text_file_title),
            description = stringResource(R.string.import_text_file_desc),
            actionLabel = stringResource(R.string.import_select_file),
            enabled = !state.busy,
            onClick = actions.onPickFile,
        )
    } else {
        Dropzone(
            icon = SheshIcons.Upload,
            title = stringResource(R.string.import_file_title),
            description = stringResource(R.string.import_file_desc),
            actionLabel = stringResource(R.string.import_select_file),
            enabled = !state.busy,
            onClick = actions.onPickFile,
        )
    }
    if (source.acceptsPastedText()) {
        FieldLabel(text = stringResource(R.string.import_paste_label))
        SheshTextField(
            value = state.pasted,
            onValueChange = actions.onPastedChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp),
            placeholder = stringResource(R.string.import_paste_placeholder),
            enabled = !state.busy,
            singleLine = false,
            leftToRight = true,
            textStyle = SheshTheme.type.mono,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
        )
        SecondaryButton(
            text = stringResource(R.string.import_use_pasted),
            onClick = actions.onUsePasted,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.pasted.isNotBlank() && !state.busy,
            icon = SheshIcons.Clipboard,
        )
    }
    if (state.busy) BusyRow(text = stringResource(R.string.import_reading))
    ErrorMessage(code = state.errorCode)
}

@Composable
private fun ColumnScope.PasswordStep(
    source: ImportSource,
    state: ImportUiState,
    actions: ImportActions,
) {
    SourceBanner(source = source)
    InfoCard(
        icon = SheshIcons.Lock,
        title = stringResource(R.string.import_encrypted_title),
        text = stringResource(R.string.import_encrypted_desc),
    )
    FieldLabel(text = stringResource(R.string.import_encrypted_password_label))
    PasswordField(
        value = state.password,
        onValueChange = actions.onPasswordChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = stringResource(R.string.import_encrypted_password_label),
        enabled = !state.busy,
        isError = state.errorCode != null,
        onImeAction = actions.onSubmitPassword,
    )
    ErrorMessage(code = state.errorCode)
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
private fun WarningNote(text: String) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.warningBg)
            .border(1.dp, colors.warningBorder, shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        style = SheshTheme.type.caption.copy(fontWeight = FontWeight.Bold),
        color = colors.noticeWarningText,
    )
}

@Composable
private fun ColumnScope.PreviewStep(
    preview: ImportPreview,
    state: ImportUiState,
    actions: ImportActions,
) {
    val colors = SheshTheme.colors
    val items = preview.items
    val allSelected = items.isNotEmpty() && items.all { it.index in state.selected }
    val quota = state.quota
    Text(
        text = pluralStringResource(R.plurals.import_preview_count, items.size, items.size),
        modifier = Modifier.semantics { heading() },
        style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
    )
    if (quota != null && state.overQuota > 0) {
        WarningNote(
            text = if (quota.left == 0) {
                stringResource(R.string.import_quota_full, quota.max)
            } else {
                pluralStringResource(R.plurals.import_quota_note, quota.left, quota.left, quota.max)
            },
        )
    }
    if (preview.skippedUnsupported > 0) {
        FieldHint(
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
                .padding(vertical = 24.dp),
            style = SheshTheme.type.emptyText,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheshTheme.shapes.small)
                .toggleable(value = allSelected, role = Role.Checkbox, onValueChange = actions.onSelectAll)
                .heightIn(min = SheshTheme.spacing.touchTarget)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionCheck(checked = allSelected)
            Text(
                text = stringResource(R.string.import_select_all),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.caption.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
        }
        items.forEach { item ->
            ImportItemRow(
                item = item,
                checked = item.index in state.selected,
                skipped = state.skipDuplicates && item.duplicate,
                onToggle = { actions.onToggleItem(item.index) },
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.control)
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, SheshTheme.shapes.control)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        ToggleRow(
            title = stringResource(R.string.import_skip_duplicates),
            checked = state.skipDuplicates,
            onCheckedChange = actions.onSkipDuplicatesChange,
            description = stringResource(R.string.import_skip_duplicates_desc),
        )
    }
    ErrorMessage(code = state.errorCode)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportItemRow(
    item: ImportItem,
    checked: Boolean,
    skipped: Boolean,
    onToggle: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val active = checked && !skipped
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (skipped) SKIPPED_ITEM_ALPHA else 1f)
            .clip(shape)
            .background(if (active) colors.accentBg else colors.bgCard)
            .border(1.dp, if (active) colors.accentLight else colors.border, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheck(checked = checked)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = item.label, style = SheshTheme.type.cardLabel, color = colors.textPrimary)
            if (item.account.isNotEmpty()) {
                Text(text = item.account.ltrIsolated(), style = SheshTheme.type.cardAccount, color = colors.textMuted)
            }
            Text(
                text = item.maskedSecret.ltrIsolated(),
                style = SheshTheme.type.mono.copy(textDirection = TextDirection.Ltr),
                color = colors.textMuted,
            )
            if (item.tags.isNotEmpty() || item.duplicate) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.duplicate) {
                        MiniBadge(text = stringResource(R.string.import_duplicate), tone = BadgeTone.WARNING)
                    }
                    item.tags.forEach { tag -> PillTag(text = tag, icon = SheshIcons.Folder) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.DoneStep(
    result: ImportResult,
    onDone: () -> Unit,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(ResultIconTile)
                .clip(SheshTheme.shapes.emptyIcon)
                .background(colors.successBg)
                .border(1.dp, colors.successBorder, SheshTheme.shapes.emptyIcon),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(34.dp), tint = colors.success)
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
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (result.skippedDuplicates > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.import_skipped_duplicates,
                    result.skippedDuplicates,
                    result.skippedDuplicates,
                ),
                style = SheshTheme.type.emptyText,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
        if (result.skippedOverQuota > 0) {
            WarningNote(
                text = pluralStringResource(
                    R.plurals.import_limit_skipped,
                    result.skippedOverQuota,
                    result.skippedOverQuota,
                ),
            )
        }
    }
    PrimaryButton(text = stringResource(R.string.import_done), onClick = onDone, modifier = Modifier.fillMaxWidth())
}

data class ExportActions(
    val onFormatChange: (ExportFormat) -> Unit,
    val onAcknowledgedChange: (Boolean) -> Unit,
    val onFilePasswordChange: (String) -> Unit,
    val onMasterPasswordChange: (String) -> Unit,
    val onExportWithPassword: () -> Unit,
    val onExportWithShortcut: () -> Unit,
    val onBack: () -> Unit,
)

private fun ExportFormat.icon(): ImageVector = when (this) {
    ExportFormat.AEGIS_ENCRYPTED -> SheshIcons.ShieldCheck
    ExportFormat.JSON -> ManageIcons.FileJson
    ExportFormat.URI -> SheshIcons.Link
    ExportFormat.CSV -> ManageIcons.FileTable
}

private fun ExportFormat.nameRes(): Int = when (this) {
    ExportFormat.AEGIS_ENCRYPTED -> R.string.export_format_encrypted
    ExportFormat.JSON -> R.string.export_format_json
    ExportFormat.URI -> R.string.export_format_uri
    ExportFormat.CSV -> R.string.export_format_csv
}

private fun ExportFormat.descriptionRes(): Int = when (this) {
    ExportFormat.AEGIS_ENCRYPTED -> R.string.export_format_encrypted_desc
    ExportFormat.JSON -> R.string.export_format_json_desc
    ExportFormat.URI -> R.string.export_format_uri_desc
    ExportFormat.CSV -> R.string.export_format_csv_desc
}

private val ExportFormatOrder = listOf(ExportFormat.AEGIS_ENCRYPTED, ExportFormat.JSON, ExportFormat.URI, ExportFormat.CSV)

@Composable
fun ExportScreen(
    state: ExportUiState,
    actions: ExportActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val available = !state.forbidden && !state.locked
    val editable = available && !state.busy
    val filePasswordTooShort = state.needsFilePassword &&
        state.filePassword.isNotEmpty() &&
        state.filePassword.length < ExportUiState.MIN_FILE_PASSWORD

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.export_title), onBack = actions.onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenEdge, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Banner(text = stringResource(R.string.export_preview_note), tone = BannerTone.INFO)
            if (state.forbidden) {
                Banner(
                    text = stringResource(R.string.error_export_forbidden_by_org),
                    tone = BannerTone.WARNING,
                    icon = SheshIcons.Building,
                )
            } else if (state.locked) {
                Banner(text = stringResource(R.string.error_server_check_required_by_org), tone = BannerTone.WARNING)
            }
            Column(
                modifier = Modifier.alpha(if (available) 1f else DISABLED_FORM_ALPHA),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExportWarning(
                    encrypted = state.needsFilePassword,
                    acknowledged = state.acknowledged,
                    enabled = editable,
                    onAcknowledgedChange = actions.onAcknowledgedChange,
                )
                FieldLabel(text = stringResource(R.string.export_format_label))
                Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormatOrder.chunked(FORMAT_COLUMNS).forEach { rowFormats ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowFormats.forEach { format ->
                                FormatCard(
                                    format = format,
                                    selected = state.format == format,
                                    enabled = editable,
                                    onSelect = { actions.onFormatChange(format) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
                FieldHint(
                    text = stringResource(
                        if (state.needsFilePassword) R.string.export_format_encrypted_note else R.string.export_format_plain_note,
                    ),
                )
                if (state.needsFilePassword) {
                    FieldLabel(text = stringResource(R.string.export_file_password_label))
                    PasswordField(
                        value = state.filePassword,
                        onValueChange = actions.onFilePasswordChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.export_file_password_placeholder),
                        enabled = editable,
                        isError = filePasswordTooShort,
                    )
                    if (filePasswordTooShort) {
                        Text(
                            text = stringResource(R.string.export_file_password_too_short, ExportUiState.MIN_FILE_PASSWORD),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = SheshTheme.type.caption,
                            color = colors.danger,
                        )
                    }
                    FieldHint(text = stringResource(R.string.export_file_password_hint))
                }
                FieldLabel(text = stringResource(R.string.export_master_password_label))
                if (state.needsFilePassword) {
                    FieldHint(text = stringResource(R.string.export_master_password_note))
                }
                PasswordField(
                    value = state.masterPassword,
                    onValueChange = actions.onMasterPasswordChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.unlock_password_placeholder),
                    enabled = editable,
                    isError = state.errorCode != null,
                    onImeAction = { if (state.canExport && state.masterPassword.isNotEmpty()) actions.onExportWithPassword() },
                )
            }
            ErrorMessage(code = state.errorCode)
            PrimaryButton(
                text = stringResource(R.string.export_confirm),
                onClick = actions.onExportWithPassword,
                modifier = Modifier.fillMaxWidth(),
                enabled = (state.canExport || state.busy) && state.masterPassword.isNotEmpty(),
                loading = state.busy && state.masterPassword.isNotEmpty(),
                icon = SheshIcons.Download,
            )
            if (state.shortcutAvailable) {
                SecondaryButton(
                    text = stringResource(R.string.export_confirm_shortcut),
                    onClick = actions.onExportWithShortcut,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.canExport,
                    loading = state.busy && state.masterPassword.isEmpty(),
                    icon = SheshIcons.ShieldCheck,
                )
            }
        }
    }
}

@Composable
private fun ExportWarning(
    encrypted: Boolean,
    acknowledged: Boolean,
    enabled: Boolean,
    onAcknowledgedChange: (Boolean) -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.dangerBg)
            .border(1.dp, colors.dangerBorder, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(WarnIconTile)
                    .clip(SheshTheme.shapes.small)
                    .background(colors.dangerBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SheshIcons.AlertTriangle,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = colors.danger,
                )
            }
            Text(
                text = stringResource(if (encrypted) R.string.export_warning_encrypted else R.string.export_warning),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.danger,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheshTheme.shapes.small)
                .background(colors.dangerBg)
                .border(1.dp, colors.dangerBorder, SheshTheme.shapes.small)
                .toggleable(value = acknowledged, enabled = enabled, role = Role.Checkbox, onValueChange = onAcknowledgedChange)
                .heightIn(min = SheshTheme.spacing.touchTarget)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionCheck(checked = acknowledged)
            Text(
                text = stringResource(R.string.export_ack),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.hint.copy(fontWeight = FontWeight.Bold),
                color = colors.danger,
            )
        }
    }
}

@Composable
private fun FormatCard(
    format: ExportFormat,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.accentBg else colors.surfaceSubtle)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accentLight else colors.border, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(FormatIconTile)
                .clip(SheshTheme.shapes.small)
                .background(if (selected) colors.accentBorderStrong else colors.accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = format.icon(), contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accentLight)
        }
        Text(
            text = stringResource(format.nameRes()),
            style = SheshTheme.type.caption.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(format.descriptionRes()),
            style = SheshTheme.type.tag.copy(fontWeight = FontWeight.Normal),
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}
