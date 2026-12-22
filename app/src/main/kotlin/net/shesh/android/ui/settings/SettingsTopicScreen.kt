package net.shesh.android.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.CrashConsent
import net.shesh.android.settings.DEFAULT_CLIPBOARD_CLEAR_SECONDS
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.DialogIconTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SettingRow
import net.shesh.android.ui.components.SettingSwitchRow
import net.shesh.android.ui.components.SettingTone
import net.shesh.android.ui.components.SheetHeadRow
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private enum class SettingsPicker { AUTO_LOCK, THEME, LANGUAGE }

private val PickerCheck = 18.dp

@Composable
fun SettingsTopicScreen(
    topic: SettingsTopic,
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable { mutableStateOf<SettingsPicker?>(null) }
    SettingsPage(
        title = stringResource(topic.titleRes()),
        backLabel = stringResource(R.string.settings_title),
        onBack = actions.onBack,
        modifier = modifier,
        errorCode = state.errorCode,
        onDismissError = actions.onDismissError,
    ) {
        when (topic) {
            SettingsTopic.DATA -> DataTopic(state = state, actions = actions)
            SettingsTopic.SECURITY -> SecurityTopic(
                state = state,
                actions = actions,
                onPickAutoLock = { picker = SettingsPicker.AUTO_LOCK },
            )
            SettingsTopic.DISPLAY -> DisplayTopic(
                state = state,
                onPickTheme = { picker = SettingsPicker.THEME },
                onPickLanguage = { picker = SettingsPicker.LANGUAGE },
            )
            SettingsTopic.ABOUT -> AboutTopic(state = state, actions = actions)
        }
    }

    val security = state.security
    when (picker) {
        SettingsPicker.AUTO_LOCK -> if (security != null) {
            PickerSheet(
                title = stringResource(R.string.settings_auto_lock),
                options = security.autoLockChoices,
                selected = security.autoLockMinutes,
                label = { autoLockLabel(it) },
                onSelect = {
                    picker = null
                    actions.onAutoLockChange(it)
                },
                onDismiss = { picker = null },
            )
        }
        SettingsPicker.THEME -> PickerSheet(
            title = stringResource(R.string.settings_theme),
            options = listOf(ThemeChoice.SYSTEM, ThemeChoice.DARK, ThemeChoice.LIGHT),
            selected = state.theme,
            label = { stringResource(it.labelRes()) },
            onSelect = {
                picker = null
                actions.onThemeChange(it)
            },
            onDismiss = { picker = null },
        )
        SettingsPicker.LANGUAGE -> PickerSheet(
            title = stringResource(R.string.settings_language),
            options = listOf(LanguageChoice.FOLLOW_ACCOUNT, LanguageChoice.HEBREW, LanguageChoice.ENGLISH),
            selected = state.language,
            label = { stringResource(it.labelRes()) },
            onSelect = {
                picker = null
                actions.onLanguageChange(it)
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }

    if (topic == SettingsTopic.SECURITY) {
        SecurityConfirmations(state = state, actions = actions)
    }
}

@StringRes
private fun ThemeChoice.labelRes(): Int = when (this) {
    ThemeChoice.SYSTEM -> R.string.settings_theme_system
    ThemeChoice.DARK -> R.string.settings_theme_dark
    ThemeChoice.LIGHT -> R.string.settings_theme_light
}

@StringRes
private fun LanguageChoice.labelRes(): Int = when (this) {
    LanguageChoice.FOLLOW_ACCOUNT -> R.string.settings_language_follow_account
    LanguageChoice.HEBREW -> R.string.appearance_language_hebrew
    LanguageChoice.ENGLISH -> R.string.appearance_language_english
}

@Composable
private fun autoLockLabel(minutes: Int?): String =
    if (minutes == null) {
        stringResource(R.string.settings_auto_lock_never)
    } else {
        pluralStringResource(R.plurals.settings_auto_lock_after, minutes, minutes)
    }

@Composable
private fun DataTopic(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val exportForbidden = state.policy?.forbidExport == true
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSurface {
            Column {
                SettingRow(
                    title = stringResource(R.string.settings_export),
                    onClick = actions.onExport,
                    enabled = !exportForbidden,
                )
                if (exportForbidden) {
                    GroupNote(text = stringResource(R.string.error_export_forbidden_by_org))
                }
            }
            SettingRow(title = stringResource(R.string.settings_import), onClick = actions.onImport)
        }
        GroupFootnote(text = stringResource(R.string.settings_export_import_desc))
    }
    GroupedSurface {
        SettingRow(
            title = stringResource(R.string.codes_manage_folders),
            onClick = actions.onFolders,
            description = stringResource(R.string.settings_folders_desc),
        )
    }
    if (state.link == null) {
        DeleteAppDataGroup(exportForbidden = exportForbidden, onExport = actions.onExport, onDeleteAppData = actions.onDeleteAppData)
    }
}

private enum class DeleteAppDataDialog { ASKING, REFUSED }

@Composable
private fun DeleteAppDataGroup(
    exportForbidden: Boolean,
    onExport: () -> Unit,
    onDeleteAppData: () -> Boolean,
) {
    var dialog by rememberSaveable { mutableStateOf<DeleteAppDataDialog?>(null) }
    GroupedSurface {
        SettingRow(
            title = stringResource(R.string.settings_delete_app_data),
            onClick = { dialog = DeleteAppDataDialog.ASKING },
            description = stringResource(R.string.settings_delete_app_data_desc),
            tone = SettingTone.DANGER,
        )
    }
    val shown = dialog ?: return
    SheshDialog(
        onDismissRequest = { dialog = null },
        title = stringResource(R.string.settings_delete_app_data_title),
        text = stringResource(R.string.settings_delete_app_data_text),
        icon = SheshIcons.Trash,
        iconTone = DialogIconTone.DANGER,
        content = {
            if (shown == DeleteAppDataDialog.REFUSED) {
                Banner(
                    text = stringResource(R.string.settings_delete_app_data_failed),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    tone = BannerTone.ERROR,
                )
            }
            SecondaryButton(
                text = stringResource(R.string.settings_delete_app_data_export),
                onClick = {
                    dialog = null
                    onExport()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !exportForbidden,
                icon = SheshIcons.Download,
            )
        },
    ) {
        GhostButton(text = stringResource(R.string.common_cancel), onClick = { dialog = null }, modifier = Modifier.weight(1f))
        DangerButton(
            text = stringResource(R.string.settings_delete_app_data_confirm),
            onClick = { dialog = if (onDeleteAppData()) null else DeleteAppDataDialog.REFUSED },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SecurityTopic(
    state: SettingsUiState,
    actions: SettingsActions,
    onPickAutoLock: () -> Unit,
) {
    val security = state.security
    val policy = state.policy
    val clearSeconds = state.clipboardClearSeconds ?: DEFAULT_CLIPBOARD_CLEAR_SECONDS
    GroupedSurface {
        SettingRow(title = stringResource(R.string.settings_change_password), onClick = actions.onChangePassword)
        Column {
            if (security == null) {
                SettingRow(
                    title = stringResource(R.string.settings_auto_lock),
                    onClick = null,
                    value = stringResource(R.string.settings_loading),
                )
            } else {
                SettingRow(
                    title = stringResource(R.string.settings_auto_lock),
                    onClick = onPickAutoLock,
                    value = autoLockLabel(security.autoLockMinutes),
                    enabled = !state.busy,
                    chevronIcon = SheshIcons.UpDown,
                    onClickLabel = stringResource(R.string.settings_select_change),
                )
            }
            policy?.autoLockCeilingMinutes?.let { ceiling ->
                GroupNote(text = pluralStringResource(R.plurals.settings_auto_lock_ceiling, ceiling, ceiling))
            }
        }
        SettingSwitchRow(
            title = stringResource(R.string.settings_clipboard_clear),
            checked = state.clipboardClearSeconds != null,
            onCheckedChange = { on -> actions.onClipboardClearChange(if (on) DEFAULT_CLIPBOARD_CLEAR_SECONDS else null) },
            description = pluralStringResource(R.plurals.settings_clipboard_clear_desc, clearSeconds, clearSeconds),
        )
        Column {
            SettingSwitchRow(
                title = stringResource(R.string.settings_screen_capture),
                checked = state.allowScreenCapture,
                onCheckedChange = actions.onScreenCaptureChange,
                description = stringResource(R.string.settings_screen_capture_desc),
            )
            if (state.screenCaptureNotSaved) {
                GroupNote(
                    text = stringResource(R.string.settings_screen_capture_not_saved),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Column {
            SettingSwitchRow(
                title = stringResource(R.string.settings_shortcut),
                checked = state.shortcut == ShortcutState.ON,
                onCheckedChange = actions.onShortcutChange,
                description = stringResource(R.string.settings_shortcut_desc),
                enabled = !state.busy,
            )
            if (state.shortcut == ShortcutState.INVALIDATED) {
                GroupNote(text = stringResource(R.string.settings_shortcut_invalidated))
            }
        }
    }
    if (policy != null) {
        GroupedSurface {
            SettingRow(
                title = stringResource(R.string.settings_policy),
                onClick = actions.onPolicy,
                description = stringResource(R.string.policy_by_org, policy.organization.bidiIsolated()),
                leadingIcon = SheshIcons.Building,
            )
        }
    }
}

@Composable
private fun DisplayTopic(
    state: SettingsUiState,
    onPickTheme: () -> Unit,
    onPickLanguage: () -> Unit,
) {
    val change = stringResource(R.string.settings_select_change)
    GroupedSurface {
        SettingRow(
            title = stringResource(R.string.settings_theme),
            onClick = onPickTheme,
            value = stringResource(state.theme.labelRes()),
            chevronIcon = SheshIcons.UpDown,
            onClickLabel = change,
        )
        SettingRow(
            title = stringResource(R.string.settings_language),
            onClick = onPickLanguage,
            value = stringResource(state.language.labelRes()),
            chevronIcon = SheshIcons.UpDown,
            onClickLabel = change,
        )
    }
}

@Composable
private fun AboutTopic(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    GroupedSurface {
        ValueRow(label = stringResource(R.string.settings_version), value = state.appVersion)
        SettingRow(title = stringResource(R.string.settings_about), onClick = actions.onAbout)
    }
    GroupedSurface {
        SettingSwitchRow(
            title = stringResource(R.string.settings_analytics),
            checked = state.analyticsEnabled,
            onCheckedChange = actions.onAnalyticsChange,
            description = stringResource(R.string.settings_analytics_desc),
            enabled = !state.busy,
        )
        SettingSwitchRow(
            title = stringResource(R.string.settings_crash),
            checked = state.crashConsent == CrashConsent.SEND,
            onCheckedChange = actions.onCrashReportsChange,
            description = stringResource(R.string.settings_crash_desc),
        )
    }
}

@Composable
private fun SecurityConfirmations(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    if (state.shortcutExplainOpen) {
        SheshDialog(
            onDismissRequest = actions.onCancelShortcut,
            title = stringResource(R.string.settings_shortcut_explain_title),
            text = stringResource(R.string.settings_shortcut_explain_text),
            icon = SheshIcons.ShieldCheck,
        ) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onCancelShortcut,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.settings_shortcut_turn_on),
                onClick = actions.onConfirmShortcut,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (state.screenCaptureConfirmOpen) {
        SheshDialog(
            onDismissRequest = actions.onCancelScreenCapture,
            title = stringResource(R.string.settings_screen_capture_confirm_title),
            text = stringResource(R.string.settings_screen_capture_confirm_text),
            icon = SheshIcons.ShieldCheck,
        ) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onCancelScreenCapture,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.settings_screen_capture_allow),
                onClick = actions.onConfirmScreenCapture,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun <T> PickerSheet(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    SheshBottomSheet(onDismissRequest = onDismiss) {
        SheetHeadRow(title = title, cancelLabel = stringResource(R.string.common_cancel), onCancel = onDismiss)
        GroupedSurface(modifier = Modifier.selectableGroup()) {
            options.forEach { option ->
                PickerOption(text = label(option), selected = option == selected, onClick = { onSelect(option) })
            }
        }
    }
}

@Composable
private fun PickerOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = spacing.settingRowMinHeight)
            .padding(horizontal = spacing.rowInset, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, modifier = Modifier.weight(1f), style = SheshTheme.type.settingLabel, color = colors.ink)
        if (selected) {
            Icon(
                imageVector = SheshIcons.Check,
                contentDescription = null,
                modifier = Modifier.size(PickerCheck),
                tint = colors.accentText,
            )
        }
    }
}
