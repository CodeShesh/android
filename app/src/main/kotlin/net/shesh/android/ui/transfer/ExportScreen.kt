package net.shesh.android.ui.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.CodesLock
import net.shesh.android.core.ExportFormat
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.icons.ManageIcons
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class ExportActions(
    val onFormatChange: (ExportFormat) -> Unit,
    val onAcknowledgedChange: (Boolean) -> Unit,
    val onFilePasswordChange: (String) -> Unit,
    val onMasterPasswordChange: (String) -> Unit,
    val onExportWithPassword: () -> Unit,
    val onExportWithShortcut: () -> Unit,
    val onDismissSaved: () -> Unit,
    val onBack: () -> Unit,
)

private const val DISABLED_FORM_ALPHA = 0.55f
private val WarningGlyph = 18.dp
private val ChosenGlyph = 20.dp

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

private fun CodesLock.exportBlockRes(): Int = when (this) {
    CodesLock.ACCOUNT_NOT_ACTIVE -> R.string.codes_locked_denied_title
    CodesLock.NEEDS_CONNECTION, CodesLock.NONE -> R.string.error_server_check_required_by_org
}

private val ExportFormatOrder = listOf(ExportFormat.AEGIS_ENCRYPTED, ExportFormat.JSON, ExportFormat.URI, ExportFormat.CSV)

@Composable
fun ExportScreen(
    state: ExportUiState,
    actions: ExportActions,
    modifier: Modifier = Modifier,
    backLabel: String = stringResource(R.string.common_back),
) {
    val colors = SheshTheme.colors
    val available = !state.forbidden && !state.locked
    val editable = available && !state.busy
    val filePasswordTooShort = state.needsFilePassword &&
        state.filePassword.isNotEmpty() &&
        state.filePassword.length < ExportUiState.MIN_FILE_PASSWORD

    BackHandler(enabled = state.busy) {}

    TransferPage(
        title = stringResource(R.string.export_title),
        backLabel = backLabel,
        onBack = actions.onBack,
        modifier = modifier,
    ) {
        if (state.saved) {
            Banner(
                text = stringResource(R.string.export_saved),
                tone = BannerTone.SUCCESS,
                onDismiss = actions.onDismissSaved,
            )
        }
        if (state.forbidden) {
            Banner(
                text = stringResource(R.string.error_export_forbidden_by_org),
                tone = BannerTone.WARNING,
                icon = SheshIcons.Building,
            )
        } else if (state.locked) {
            Banner(text = stringResource(state.codesLock.exportBlockRes()), tone = BannerTone.WARNING)
        }
        Column(
            modifier = Modifier.alpha(if (available) 1f else DISABLED_FORM_ALPHA),
            verticalArrangement = Arrangement.spacedBy(TransferBlockGap),
        ) {
            ExportWarning(
                encrypted = state.needsFilePassword,
                acknowledged = state.acknowledged,
                enabled = editable,
                onAcknowledgedChange = actions.onAcknowledgedChange,
            )
            TransferSection(label = stringResource(R.string.export_format_label)) {
                GroupedSurface(
                    modifier = Modifier.selectableGroup(),
                    hairlineInset = SheshTheme.spacing.hairlineInsetOption,
                ) {
                    ExportFormatOrder.forEach { format ->
                        FormatRow(
                            format = format,
                            selected = state.format == format,
                            enabled = editable,
                            onSelect = { actions.onFormatChange(format) },
                        )
                    }
                }
                TransferNote(
                    text = stringResource(
                        if (state.needsFilePassword) R.string.export_format_encrypted_note else R.string.export_format_plain_note,
                    ),
                )
            }
            if (state.needsFilePassword) {
                TransferSection(label = stringResource(R.string.export_file_password_label)) {
                    PasswordField(
                        value = state.filePassword,
                        onValueChange = actions.onFilePasswordChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.export_file_password_placeholder),
                        enabled = editable,
                        isError = filePasswordTooShort,
                        containerColor = colors.surface,
                    )
                    if (filePasswordTooShort) {
                        Text(
                            text = stringResource(R.string.export_file_password_too_short, ExportUiState.MIN_FILE_PASSWORD),
                            modifier = Modifier
                                .padding(horizontal = SheshTheme.spacing.rowInset)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            style = SheshTheme.type.caption,
                            color = colors.urgent,
                        )
                    }
                    TransferNote(text = stringResource(R.string.export_file_password_hint))
                }
            }
            TransferSection(label = stringResource(R.string.export_master_password_label)) {
                if (state.needsFilePassword) {
                    TransferNote(text = stringResource(R.string.export_master_password_note))
                }
                PasswordField(
                    value = state.masterPassword,
                    onValueChange = actions.onMasterPasswordChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.unlock_password_placeholder),
                    enabled = editable,
                    isError = state.errorCode != null,
                    onImeAction = { if (state.canExport && state.masterPassword.isNotEmpty()) actions.onExportWithPassword() },
                    containerColor = colors.surface,
                )
            }
        }
        TransferError(code = state.errorCode)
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

@Composable
private fun ExportWarning(
    encrypted: Boolean,
    acknowledged: Boolean,
    enabled: Boolean,
    onAcknowledgedChange: (Boolean) -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.group)
            .background(colors.urgentTint),
    ) {
        Row(
            modifier = Modifier.padding(start = spacing.rowInset, end = spacing.rowInset, top = 12.dp, bottom = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = SheshIcons.AlertTriangle,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(WarningGlyph),
                tint = colors.urgent,
            )
            Text(
                text = stringResource(if (encrypted) R.string.export_warning_encrypted else R.string.export_warning),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.bodySmall,
                color = colors.ink,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = acknowledged, enabled = enabled, role = Role.Checkbox, onValueChange = onAcknowledgedChange)
                .heightIn(min = spacing.touchTarget)
                .padding(horizontal = spacing.rowInset, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionCheck(checked = acknowledged)
            Text(
                text = stringResource(R.string.export_ack),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.settingLabel,
                color = colors.ink,
            )
        }
    }
}

@Composable
private fun FormatRow(
    format: ExportFormat,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(TransferTile)
                .clip(SheshTheme.shapes.tile)
                .background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = format.icon(), contentDescription = null, modifier = Modifier.size(TransferGlyph), tint = colors.accentText)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = stringResource(format.nameRes()), style = SheshTheme.type.optionTitle, color = colors.ink)
            Text(text = stringResource(format.descriptionRes()), style = SheshTheme.type.settingDescription, color = colors.ink2)
        }
        Box(modifier = Modifier.size(ChosenGlyph), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(imageVector = SheshIcons.Check, contentDescription = null, modifier = Modifier.size(ChosenGlyph), tint = colors.accentText)
            }
        }
    }
}
