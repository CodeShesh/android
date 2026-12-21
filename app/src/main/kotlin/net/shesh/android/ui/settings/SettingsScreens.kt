package net.shesh.android.ui.settings

import android.icu.text.RelativeDateTimeFormatter
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Locale
import net.shesh.android.R
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.PolicyStatus
import net.shesh.android.core.SecuritySettings
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.CrashConsent
import net.shesh.android.settings.DEFAULT_CLIPBOARD_CLEAR_SECONDS
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.DialogIconTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GradientText
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.ListRow
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.ScreenHeader
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SheetHeader
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshCard
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.ToggleRow
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.components.topDivider
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class SettingsActions(
    val onConnect: () -> Unit,
    val onAccount: () -> Unit,
    val onImport: () -> Unit,
    val onExport: () -> Unit,
    val onFolders: () -> Unit,
    val onChangePassword: () -> Unit,
    val onShortcutChange: (Boolean) -> Unit,
    val onConfirmShortcut: () -> Unit,
    val onCancelShortcut: () -> Unit,
    val onAutoLockChange: (Int?) -> Unit,
    val onClipboardClearChange: (Int?) -> Unit,
    val onScreenCaptureChange: (Boolean) -> Unit,
    val onConfirmScreenCapture: () -> Unit,
    val onCancelScreenCapture: () -> Unit,
    val onThemeChange: (ThemeChoice) -> Unit,
    val onLanguageChange: (LanguageChoice) -> Unit,
    val onAnalyticsChange: (Boolean) -> Unit,
    val onCrashReportsChange: (Boolean) -> Unit,
    val onPolicy: () -> Unit,
    val onAbout: () -> Unit,
    val onBack: () -> Unit,
    val onDeleteAppData: () -> Boolean,
    val onDismissError: () -> Unit = {},
)

private enum class SettingsSection { DATA, SECURITY, DISPLAY, ABOUT }

private enum class SettingsPicker { AUTO_LOCK, THEME, LANGUAGE }

private const val LINE_BREAK = "\n"
private const val MILLIS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L
private const val MINUTES_PER_DAY = 1_440L
private const val CHEVRON_OPEN_DEGREES = 180f
private const val DISABLED_FIELD_ALPHA = 0.55f
private val ScreenEdge = 14.dp
private val AvatarSize = 34.dp
private val AccordionIcon = 17.dp
private val AboutLogo = 76.dp

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    var openSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    var picker by rememberSaveable { mutableStateOf<SettingsPicker?>(null) }
    val toggle = { section: SettingsSection -> openSection = if (openSection == section) null else section }
    val link = state.link
    val security = state.security

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = actions.onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenEdge, end = ScreenEdge, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (link != null) {
                UserCard(link = link, onClick = actions.onAccount)
            } else {
                LocalCard(onConnect = actions.onConnect)
                DeleteAppDataSection(
                    exportForbidden = state.policy?.forbidExport == true,
                    onExport = actions.onExport,
                    onDeleteAppData = actions.onDeleteAppData,
                )
            }
            state.errorCode?.let { code ->
                Banner(
                    text = stringResource(ErrorText.of(code)),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    tone = BannerTone.ERROR,
                    onDismiss = actions.onDismissError,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccordionItem(
                    title = stringResource(R.string.settings_section_data),
                    icon = SheshIcons.Database,
                    open = openSection == SettingsSection.DATA,
                    onToggle = { toggle(SettingsSection.DATA) },
                ) {
                    DataSection(state = state, actions = actions)
                }
                AccordionItem(
                    title = stringResource(R.string.settings_section_security),
                    icon = SheshIcons.Shield,
                    open = openSection == SettingsSection.SECURITY,
                    onToggle = { toggle(SettingsSection.SECURITY) },
                ) {
                    SecuritySection(
                        state = state,
                        security = security,
                        actions = actions,
                        onPickAutoLock = { picker = SettingsPicker.AUTO_LOCK },
                    )
                }
                AccordionItem(
                    title = stringResource(R.string.settings_section_display),
                    icon = SheshIcons.Sun,
                    open = openSection == SettingsSection.DISPLAY,
                    onToggle = { toggle(SettingsSection.DISPLAY) },
                ) {
                    SettingsGroup(first = true) {
                        SettingsLabel(text = stringResource(R.string.settings_theme))
                        SelectField(
                            value = stringResource(state.theme.labelRes()),
                            onClick = { picker = SettingsPicker.THEME },
                        )
                    }
                    SettingsGroup {
                        SettingsLabel(text = stringResource(R.string.settings_language))
                        SelectField(
                            value = stringResource(state.language.labelRes()),
                            onClick = { picker = SettingsPicker.LANGUAGE },
                        )
                    }
                }
                AccordionItem(
                    title = stringResource(R.string.settings_section_about),
                    icon = SheshIcons.Info,
                    open = openSection == SettingsSection.ABOUT,
                    onToggle = { toggle(SettingsSection.ABOUT) },
                ) {
                    AboutSection(state = state, actions = actions)
                }
            }
            SettingsFooter(version = state.appVersion, installId = state.installId)
        }
    }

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

private fun ThemeChoice.labelRes(): Int = when (this) {
    ThemeChoice.SYSTEM -> R.string.settings_theme_system
    ThemeChoice.DARK -> R.string.settings_theme_dark
    ThemeChoice.LIGHT -> R.string.settings_theme_light
}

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
private fun UserCard(
    link: LinkInfo,
    onClick: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.border, shape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.settings_open_account), onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(AvatarSize)
                .clip(SheshTheme.shapes.circle)
                .background(colors.accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = SheshIcons.User, contentDescription = null, modifier = Modifier.size(17.dp), tint = colors.accentLight)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = link.email.ltrIsolated(),
                style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(
                text = when {
                    link.needsReauth -> stringResource(R.string.sync_reauth)
                    link.organization != null -> link.organization
                    else -> stringResource(R.string.settings_account_connected)
                },
                style = SheshTheme.type.cardAccount,
                color = if (link.needsReauth) colors.noticeWarningText else colors.textMuted,
            )
        }
        Icon(
            imageVector = SheshIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.textMuted,
        )
    }
}

@Composable
private fun DeleteAppDataSection(
    exportForbidden: Boolean,
    onExport: () -> Unit,
    onDeleteAppData: () -> Boolean,
) {
    var confirming by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    ListRow(
        title = stringResource(R.string.settings_delete_app_data),
        description = stringResource(R.string.settings_delete_app_data_desc),
        icon = SheshIcons.Trash,
        onClick = {
            failed = false
            confirming = true
        },
        danger = true,
    )
    if (failed) {
        Banner(
            text = stringResource(R.string.settings_delete_app_data_failed),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            tone = BannerTone.ERROR,
            onDismiss = { failed = false },
        )
    }
    if (confirming) {
        SheshDialog(
            onDismissRequest = { confirming = false },
            title = stringResource(R.string.settings_delete_app_data_title),
            text = stringResource(R.string.settings_delete_app_data_text),
            icon = SheshIcons.Trash,
            iconTone = DialogIconTone.DANGER,
            content = {
                SecondaryButton(
                    text = stringResource(R.string.settings_delete_app_data_export),
                    onClick = {
                        confirming = false
                        onExport()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exportForbidden,
                    icon = SheshIcons.Download,
                )
            },
        ) {
            GhostButton(text = stringResource(R.string.common_cancel), onClick = { confirming = false }, modifier = Modifier.weight(1f))
            DangerButton(
                text = stringResource(R.string.settings_delete_app_data_confirm),
                onClick = {
                    confirming = false
                    failed = !onDeleteAppData()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LocalCard(onConnect: () -> Unit) {
    SheshCard(modifier = Modifier.fillMaxWidth(), shape = SheshTheme.shapes.control) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsHint(text = stringResource(R.string.settings_local_only_desc))
            PrimaryButton(
                text = stringResource(R.string.settings_connect_account),
                onClick = onConnect,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AccordionItem(
    title: String,
    icon: ImageVector,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val expandedState = stringResource(if (open) R.string.settings_section_expanded else R.string.settings_section_collapsed)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, if (open) colors.borderHover else colors.border, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    heading()
                    stateDescription = expandedState
                }
                .heightIn(min = SheshTheme.spacing.touchTarget)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(AccordionIcon), tint = colors.accentLight)
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.rowTitle,
                color = colors.textPrimary,
            )
            Icon(
                imageVector = SheshIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(if (open) CHEVRON_OPEN_DEGREES else 0f),
                tint = colors.textMuted,
            )
        }
        AnimatedVisibility(visible = open) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .topDivider(colors.border)
                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    first: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val divider = if (first) Modifier else Modifier.topDivider(SheshTheme.colors.border)
    Column(
        modifier = Modifier
            .padding(top = if (first) 0.dp else 16.dp)
            .fillMaxWidth()
            .then(divider)
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun SettingsLabel(text: String) {
    Text(text = text.uppercase(), style = SheshTheme.type.fieldLabel, color = SheshTheme.colors.textMuted)
}

@Composable
private fun SettingsHint(text: String) {
    Text(text = text, style = SheshTheme.type.hint, color = SheshTheme.colors.textMuted)
}

@Composable
private fun PolicyNote(text: String) {
    val colors = SheshTheme.colors
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(2.dp)
                .background(colors.warning),
        )
        Text(text = text, modifier = Modifier.weight(1f), style = SheshTheme.type.hint, color = colors.textMuted)
    }
}

@Composable
private fun SelectField(
    value: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_FIELD_ALPHA)
            .clip(shape)
            .background(colors.bgInput)
            .border(1.dp, colors.border, shape)
            .clickable(
                enabled = enabled,
                role = Role.DropdownList,
                onClickLabel = stringResource(R.string.settings_select_change),
                onClick = onClick,
            )
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = value, modifier = Modifier.weight(1f), style = SheshTheme.type.input, color = colors.textPrimary)
        Icon(
            imageVector = SheshIcons.ChevronDown,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.textMuted,
        )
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
    val colors = SheshTheme.colors
    SheshBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(title = title)
        Column(modifier = Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SheshTheme.shapes.small)
                        .background(if (isSelected) colors.accentBg else colors.bgSecondary)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .heightIn(min = SheshTheme.spacing.touchTarget)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label(option),
                        modifier = Modifier.weight(1f),
                        style = SheshTheme.type.menuItem,
                        color = if (isSelected) colors.accentTintFg else colors.textPrimary,
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = SheshIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.accentLight,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.DataSection(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val exportForbidden = state.policy?.forbidExport == true
    SettingsGroup(first = true) {
        SettingsHint(text = stringResource(R.string.settings_export_import_desc))
        SecondaryButton(
            text = stringResource(R.string.settings_export),
            onClick = actions.onExport,
            modifier = Modifier.fillMaxWidth(),
            enabled = !exportForbidden,
            icon = SheshIcons.Download,
        )
        if (exportForbidden) {
            PolicyNote(text = stringResource(R.string.error_export_forbidden_by_org))
        }
        SecondaryButton(
            text = stringResource(R.string.settings_import),
            onClick = actions.onImport,
            modifier = Modifier.fillMaxWidth(),
            icon = SheshIcons.Upload,
        )
    }
    SettingsGroup {
        SettingsHint(text = stringResource(R.string.settings_folders_desc))
        SecondaryButton(
            text = stringResource(R.string.codes_manage_folders),
            onClick = actions.onFolders,
            modifier = Modifier.fillMaxWidth(),
            icon = SheshIcons.Folder,
        )
    }
}

@Composable
private fun ColumnScope.SecuritySection(
    state: SettingsUiState,
    security: SecuritySettings?,
    actions: SettingsActions,
    onPickAutoLock: () -> Unit,
) {
    val policy = state.policy
    SettingsGroup(first = true) {
        SecondaryButton(
            text = stringResource(R.string.settings_change_password),
            onClick = actions.onChangePassword,
            modifier = Modifier.fillMaxWidth(),
            icon = SheshIcons.Lock,
        )
    }
    SettingsGroup {
        SettingsLabel(text = stringResource(R.string.settings_auto_lock))
        if (security == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Spinner()
                SettingsHint(text = stringResource(R.string.settings_loading))
            }
        } else {
            SelectField(
                value = autoLockLabel(security.autoLockMinutes),
                onClick = onPickAutoLock,
                enabled = !state.busy,
            )
        }
        policy?.autoLockCeilingMinutes?.let { ceiling ->
            PolicyNote(text = pluralStringResource(R.plurals.settings_auto_lock_ceiling, ceiling, ceiling))
        }
    }
    val clearSeconds = state.clipboardClearSeconds ?: DEFAULT_CLIPBOARD_CLEAR_SECONDS
    SettingsGroup {
        ToggleRow(
            title = stringResource(R.string.settings_clipboard_clear),
            checked = state.clipboardClearSeconds != null,
            onCheckedChange = { on -> actions.onClipboardClearChange(if (on) DEFAULT_CLIPBOARD_CLEAR_SECONDS else null) },
            description = pluralStringResource(R.plurals.settings_clipboard_clear_desc, clearSeconds, clearSeconds),
        )
    }
    SettingsGroup {
        ToggleRow(
            title = stringResource(R.string.settings_screen_capture),
            checked = state.allowScreenCapture,
            onCheckedChange = actions.onScreenCaptureChange,
            description = stringResource(R.string.settings_screen_capture_desc),
        )
        if (state.screenCaptureNotSaved) {
            Banner(
                text = stringResource(R.string.settings_screen_capture_not_saved),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                tone = BannerTone.WARNING,
            )
        }
    }
    SettingsGroup {
        ToggleRow(
            title = stringResource(R.string.settings_shortcut),
            checked = state.shortcut == ShortcutState.ON,
            onCheckedChange = actions.onShortcutChange,
            description = stringResource(R.string.settings_shortcut_desc),
            enabled = !state.busy,
        )
        if (state.shortcut == ShortcutState.INVALIDATED) {
            Banner(text = stringResource(R.string.settings_shortcut_invalidated), tone = BannerTone.WARNING)
        }
    }
    if (policy != null) {
        SettingsGroup {
            ListRow(
                title = stringResource(R.string.settings_policy),
                description = stringResource(R.string.policy_by_org, policy.organization.bidiIsolated()),
                icon = SheshIcons.Building,
                onClick = actions.onPolicy,
            )
        }
    }
}

@Composable
private fun ColumnScope.AboutSection(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    SettingsGroup(first = true) {
        ValueRow(label = stringResource(R.string.settings_version), value = state.appVersion)
        SecondaryButton(
            text = stringResource(R.string.settings_about),
            onClick = actions.onAbout,
            modifier = Modifier.fillMaxWidth(),
            icon = SheshIcons.Info,
        )
    }
    SettingsGroup {
        ToggleRow(
            title = stringResource(R.string.settings_analytics),
            checked = state.analyticsEnabled,
            onCheckedChange = actions.onAnalyticsChange,
            description = stringResource(R.string.settings_analytics_desc),
            enabled = !state.busy,
        )
        ToggleRow(
            title = stringResource(R.string.settings_crash),
            checked = state.crashConsent == CrashConsent.SEND,
            onCheckedChange = actions.onCrashReportsChange,
            description = stringResource(R.string.settings_crash_desc),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ValueRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    val colors = SheshTheme.colors
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier
                .padding(end = 12.dp)
                .align(Alignment.CenterVertically),
            style = SheshTheme.type.hint,
            color = colors.textMuted,
        )
        Text(
            text = value.ltrIsolated(),
            modifier = Modifier.align(Alignment.CenterVertically),
            style = if (mono) {
                SheshTheme.type.mono.copy(textDirection = TextDirection.Ltr)
            } else {
                SheshTheme.type.body.copy(fontWeight = FontWeight.SemiBold, textDirection = TextDirection.Ltr)
            },
            color = if (mono) colors.textSecondary else colors.textPrimary,
        )
    }
}

@Composable
private fun SettingsFooter(
    version: String,
    installId: String,
) {
    Text(
        text = stringResource(R.string.settings_footer, version.ltrIsolated(), installId.ltrIsolated()),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        style = SheshTheme.type.hint,
        color = SheshTheme.colors.textMuted,
        textAlign = TextAlign.Center,
    )
}

data class ChangePasswordActions(
    val onCurrentChange: (String) -> Unit,
    val onNewChange: (String) -> Unit,
    val onConfirmationChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ChangePasswordScreen(
    state: ChangePasswordUiState,
    busy: Boolean,
    errorCode: String?,
    actions: ChangePasswordActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val complete = state.current.isNotEmpty() && state.new.isNotEmpty() && state.confirmation.isNotEmpty()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.password_title), onBack = actions.onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenEdge, end = ScreenEdge, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsLabel(text = stringResource(R.string.password_current))
            PasswordField(
                value = state.current,
                onValueChange = actions.onCurrentChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.password_current),
                enabled = !busy,
            )
            SettingsLabel(text = stringResource(R.string.password_new))
            PasswordField(
                value = state.new,
                onValueChange = actions.onNewChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.password_new_placeholder),
                enabled = !busy,
                isError = state.mismatch,
            )
            SettingsLabel(text = stringResource(R.string.password_confirm))
            PasswordField(
                value = state.confirmation,
                onValueChange = actions.onConfirmationChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.password_confirm_placeholder),
                enabled = !busy,
                isError = state.mismatch,
                onImeAction = { if (complete) actions.onSubmit() },
            )
            val message = when {
                state.mismatch -> stringResource(R.string.password_mismatch)
                errorCode != null -> stringResource(ErrorText.of(errorCode))
                else -> null
            }
            if (message != null) {
                InlineMessage(text = message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Banner(text = stringResource(R.string.password_forget_warning), tone = BannerTone.WARNING)
            PrimaryButton(
                text = stringResource(if (busy) R.string.password_submitting else R.string.password_submit),
                onClick = actions.onSubmit,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth(),
                enabled = complete,
                loading = busy,
            )
        }
    }
}

@Composable
fun PolicyScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val policy = state.policy
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.policy_title), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenEdge, end = ScreenEdge, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (policy == null) {
                EmptyState(
                    icon = SheshIcons.Building,
                    title = stringResource(R.string.policy_none_title),
                    description = stringResource(R.string.policy_none_desc),
                )
            } else {
                PolicyRows(policy = policy)
            }
        }
    }
}

@Composable
private fun ColumnScope.PolicyRows(policy: PolicyStatus) {
    val colors = SheshTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = SheshIcons.Building, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentLight)
        Text(
            text = policy.organization,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = SheshTheme.type.headerTitle,
            color = colors.textPrimary,
        )
    }
    Text(text = stringResource(R.string.policy_intro), style = SheshTheme.type.bodySmall, color = colors.textSecondary)
    if (policy.failClosed) {
        Banner(text = stringResource(R.string.policy_fail_closed), tone = BannerTone.WARNING)
    }
    ListRow(
        title = stringResource(R.string.policy_server_check),
        description = stringResource(
            if (policy.requireServerCheck) R.string.policy_server_check_required else R.string.policy_not_required,
        ),
        icon = SheshIcons.Wifi,
    )
    if (policy.requireServerCheck) {
        val graceLeft = policy.graceLeftHours
        ListRow(
            title = stringResource(R.string.policy_offline_grace),
            description = listOfNotNull(
                pluralStringResource(R.plurals.policy_offline_grace_hours, policy.offlineGraceHours, policy.offlineGraceHours),
                graceLeft?.let {
                    if (it <= 0) {
                        stringResource(R.string.policy_grace_expired)
                    } else {
                        pluralStringResource(R.plurals.policy_grace_left_hours, it, it)
                    }
                },
            ).joinToString(separator = LINE_BREAK),
            icon = SheshIcons.Retry,
            danger = graceLeft != null && graceLeft <= 0,
        )
        ListRow(
            title = stringResource(R.string.policy_last_check),
            description = policy.lastServerCheck?.let { relativeTime(it) } ?: stringResource(R.string.policy_never_checked),
            icon = SheshIcons.Sync,
        )
    }
    ListRow(
        title = stringResource(R.string.policy_export),
        description = stringResource(if (policy.forbidExport) R.string.policy_export_forbidden else R.string.policy_export_allowed),
        icon = SheshIcons.Download,
    )
    ListRow(
        title = stringResource(R.string.policy_auto_lock),
        description = policy.autoLockCeilingMinutes?.let {
            pluralStringResource(R.plurals.policy_auto_lock_ceiling, it, it)
        } ?: stringResource(R.string.policy_auto_lock_free),
        icon = SheshIcons.Lock,
    )
}

@Composable
private fun relativeTime(millis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(millis, locale) { formatRelativeTime(millis, System.currentTimeMillis(), locale) }
}

private fun formatRelativeTime(then: Long, now: Long, locale: Locale): String {
    val formatter = RelativeDateTimeFormatter.getInstance(locale)
    val minutes = (now - then).coerceAtLeast(0L) / MILLIS_PER_MINUTE
    return when {
        minutes < 1L -> formatter.format(RelativeDateTimeFormatter.Direction.PLAIN, RelativeDateTimeFormatter.AbsoluteUnit.NOW)
        minutes < MINUTES_PER_HOUR -> formatter.format(
            minutes.toDouble(),
            RelativeDateTimeFormatter.Direction.LAST,
            RelativeDateTimeFormatter.RelativeUnit.MINUTES,
        )
        minutes < MINUTES_PER_DAY -> formatter.format(
            (minutes / MINUTES_PER_HOUR).toDouble(),
            RelativeDateTimeFormatter.Direction.LAST,
            RelativeDateTimeFormatter.RelativeUnit.HOURS,
        )
        else -> formatter.format(
            (minutes / MINUTES_PER_DAY).toDouble(),
            RelativeDateTimeFormatter.Direction.LAST,
            RelativeDateTimeFormatter.RelativeUnit.DAYS,
        )
    }
}

@Composable
fun AboutScreen(
    state: SettingsUiState,
    onLicences: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.about_title), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenEdge, end = ScreenEdge, top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LogoMark(size = AboutLogo, glow = true)
                GradientText(text = stringResource(R.string.app_name), style = SheshTheme.type.brandTitle)
                Text(
                    text = stringResource(R.string.about_tagline),
                    style = SheshTheme.type.authSubtitle,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            SheshCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ValueRow(label = stringResource(R.string.settings_version), value = state.appVersion)
                    ValueRow(label = stringResource(R.string.about_install_id), value = state.installId, mono = true)
                }
            }
            ListRow(title = stringResource(R.string.about_licences), onClick = onLicences)
        }
    }
}

@Composable
fun LicencesScreen(text: String?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.about_licences), onBack = onBack)
        if (text == null) {
            Spinner(modifier = Modifier.padding(ScreenEdge))
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = text,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = ScreenEdge, vertical = 16.dp),
                    style = SheshTheme.type.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
