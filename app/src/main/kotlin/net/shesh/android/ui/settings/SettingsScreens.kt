package net.shesh.android.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.LinkInfo
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.DialogIconTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SettingRow
import net.shesh.android.ui.components.SettingTone
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class SettingsActions(
    val onConnect: () -> Unit,
    val onAccount: () -> Unit,
    val onTopic: (SettingsTopic) -> Unit,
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

enum class SettingsTopic { DATA, SECURITY, DISPLAY, ABOUT }

@StringRes
internal fun SettingsTopic.titleRes(): Int = when (this) {
    SettingsTopic.DATA -> R.string.settings_section_data
    SettingsTopic.SECURITY -> R.string.settings_section_security
    SettingsTopic.DISPLAY -> R.string.settings_section_display
    SettingsTopic.ABOUT -> R.string.settings_section_about
}

private fun SettingsTopic.icon(): ImageVector = when (this) {
    SettingsTopic.DATA -> SheshIcons.Database
    SettingsTopic.SECURITY -> SheshIcons.Shield
    SettingsTopic.DISPLAY -> SheshIcons.Sun
    SettingsTopic.ABOUT -> SheshIcons.Info
}

private val AvatarSize = 44.dp
private val AvatarGlyph = 22.dp
private val StatusDot = 6.dp
private val IdentityChevron = 18.dp

@Composable
internal fun SettingsPage(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backLabelShown: Boolean = true,
    errorCode: String? = null,
    onDismissError: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SheshTheme.colors.page)
            .navigationBarsPadding(),
    ) {
        NavigationHeader(title = title, backLabel = backLabel, backLabelShown = backLabelShown, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.groupMargin, end = spacing.groupMargin, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.groupGap),
        ) {
            if (errorCode != null) {
                Banner(
                    text = stringResource(ErrorText.of(errorCode)),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    tone = BannerTone.ERROR,
                    onDismiss = onDismissError,
                )
            }
            content()
        }
    }
}

@Composable
internal fun GroupNote(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.WARNING,
) {
    val inset = SheshTheme.spacing.rowInset
    NoteBlock(text = text, modifier = modifier.padding(start = inset, end = inset, bottom = 12.dp), tone = tone)
}

@Composable
internal fun GroupFootnote(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = SheshTheme.spacing.rowInset),
        style = SheshTheme.type.settingDescription,
        color = SheshTheme.colors.ink2,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ValueRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .heightIn(min = spacing.settingRowMinHeight)
            .padding(horizontal = spacing.rowInset, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = label,
            modifier = Modifier
                .padding(end = 12.dp)
                .align(Alignment.CenterVertically),
            style = type.settingLabel,
            color = colors.ink,
        )
        Text(
            text = value.ltrIsolated(),
            modifier = Modifier.align(Alignment.CenterVertically),
            style = (if (mono) type.mono else type.settingValue).copy(textDirection = TextDirection.Ltr),
            color = colors.ink2,
        )
    }
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    val link = state.link
    SettingsPage(
        title = stringResource(R.string.settings_title),
        backLabel = stringResource(R.string.nav_codes),
        onBack = actions.onBack,
        modifier = modifier,
        backLabelShown = false,
        errorCode = state.errorCode,
        onDismissError = actions.onDismissError,
    ) {
        GroupedSurface {
            if (link != null) {
                AccountRow(link = link, onClick = actions.onAccount)
            } else {
                LocalOnlyRow(onConnect = actions.onConnect)
            }
        }
        GroupedSurface(hairlineInset = SheshTheme.spacing.hairlineInsetTopic) {
            SettingsTopic.entries.forEach { topic ->
                SettingRow(
                    title = stringResource(topic.titleRes()),
                    onClick = { actions.onTopic(topic) },
                    leadingIcon = topic.icon(),
                )
            }
        }
        if (link == null) {
            DeleteAppDataGroup(
                exportForbidden = state.policy?.forbidExport == true,
                onExport = actions.onExport,
                onDeleteAppData = actions.onDeleteAppData,
            )
        }
        SettingsFooter(version = state.appVersion, installId = state.installId)
    }
}

@Composable
private fun IdentityRow(
    title: String,
    clickLabel: String,
    onClick: () -> Unit,
    titleMaxLines: Int,
    avatar: @Composable () -> Unit,
    status: @Composable () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
            .heightIn(min = spacing.touchTarget)
            .padding(horizontal = spacing.rowInset, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(AvatarSize)
                .clip(SheshTheme.shapes.circle)
                .background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            avatar()
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = SheshTheme.type.rowName,
                color = colors.ink,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            status()
        }
        Icon(
            imageVector = SheshIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(IdentityChevron),
            tint = colors.ink3,
        )
    }
}

@Composable
private fun AccountRow(
    link: LinkInfo,
    onClick: () -> Unit,
) {
    val colors = SheshTheme.colors
    val organization = link.organization
    IdentityRow(
        title = link.email.ltrIsolated(),
        clickLabel = stringResource(R.string.settings_open_account),
        onClick = onClick,
        titleMaxLines = 1,
        avatar = {
            Text(
                text = link.email.take(1).uppercase(),
                modifier = Modifier.clearAndSetSemantics {},
                style = SheshTheme.type.brandName,
                color = colors.accentText,
                maxLines = 1,
            )
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!link.needsReauth) {
                Box(
                    modifier = Modifier
                        .size(StatusDot)
                        .background(colors.ok, SheshTheme.shapes.circle),
                )
            }
            Text(
                text = when {
                    link.needsReauth -> stringResource(R.string.sync_reauth)
                    organization != null -> organization
                    else -> stringResource(R.string.settings_account_connected)
                },
                style = SheshTheme.type.rowAccount,
                color = if (link.needsReauth) colors.warn else colors.ink2,
                maxLines = if (link.needsReauth || organization == null) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LocalOnlyRow(onConnect: () -> Unit) {
    val colors = SheshTheme.colors
    IdentityRow(
        title = stringResource(R.string.settings_local_only),
        clickLabel = stringResource(R.string.settings_connect_account),
        onClick = onConnect,
        titleMaxLines = Int.MAX_VALUE,
        avatar = {
            Icon(
                imageVector = SheshIcons.Phone,
                contentDescription = null,
                modifier = Modifier.size(AvatarGlyph),
                tint = colors.accentText,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.settings_local_only_desc),
            style = SheshTheme.type.settingDescription,
            color = colors.ink2,
        )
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
private fun SettingsFooter(
    version: String,
    installId: String,
) {
    Text(
        text = stringResource(R.string.settings_footer, version.ltrIsolated(), installId.ltrIsolated()),
        modifier = Modifier.fillMaxWidth(),
        style = SheshTheme.type.settingDescription,
        color = SheshTheme.colors.ink2,
        textAlign = TextAlign.Center,
    )
}
