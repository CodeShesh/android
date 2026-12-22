package net.shesh.android.ui.account

import android.icu.text.RelativeDateTimeFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import net.shesh.android.R
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.Device
import net.shesh.android.core.DisconnectCode
import net.shesh.android.core.DisconnectPreview
import net.shesh.android.core.DisconnectResult
import net.shesh.android.core.SyncStatus
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.ConfirmDialog
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.DialogIconTone
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.MiniButton
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SectionHeader
import net.shesh.android.ui.components.SettingRow
import net.shesh.android.ui.components.SettingTone
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.groupContainerColor
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class AccountActions(
    val onSyncNow: () -> Unit,
    val onRevoke: (Device) -> Unit,
    val onConfirmRevoke: () -> Unit,
    val onCancelRevoke: () -> Unit,
    val onDisconnect: () -> Unit,
    val onConfirmDisconnect: () -> Unit,
    val onCancelDisconnect: () -> Unit,
    val onDismissDisconnectResult: () -> Unit,
    val onPolicy: () -> Unit,
    val onReconnect: () -> Unit,
    val onRetry: () -> Unit,
    val onDismissError: () -> Unit,
    val onDeleteAccount: () -> Unit,
)

private const val NOT_LINKED_ERROR = "not_linked"
private const val PREVIEW_LABELS = 5
private const val MILLIS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L
private const val MINUTES_PER_DAY = 1_440L
private const val UNLIMITED_BAR_ALPHA = 0.28f
private val UsageBarHeight = 6.dp
private val DeviceTile = 40.dp
private val DeviceGlyph = 22.dp
private val DeviceRowVertical = 11.dp
private val LoadingSpinner = 28.dp
private val LoadingSpinnerStroke = 3.dp
private val LoadingVertical = 48.dp

@Composable
fun AccountScreen(
    state: AccountUiState,
    actions: AccountActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val link = state.link
    val info = state.info
    val errorCode = state.errorCode?.takeIf { it != NOT_LINKED_ERROR || link != null }
    val bottomInset = if (link == null) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val retry = {
        actions.onDismissError()
        actions.onRetry()
    }
    val canDisconnect = link != null && (info != null || state.loadErrorCode != null)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page),
    ) {
        NavigationHeader(title = stringResource(R.string.account_title), modifier = Modifier.padding(top = spacing.md))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.groupMargin, end = spacing.groupMargin, top = spacing.md, bottom = spacing.xxl + bottomInset),
            verticalArrangement = Arrangement.spacedBy(spacing.groupGap),
        ) {
            if (link?.needsReauth == true) {
                Banner(
                    text = stringResource(R.string.codes_reauth_text),
                    tone = BannerTone.WARNING,
                    actionLabel = stringResource(R.string.codes_reauth_action),
                    onAction = actions.onReconnect,
                )
            }
            when {
                link == null -> EmptyState(
                    icon = SheshIcons.User,
                    title = stringResource(R.string.account_not_linked_title),
                    description = stringResource(R.string.account_not_linked_desc),
                    actionLabel = stringResource(R.string.account_connect),
                    onAction = actions.onReconnect,
                )
                info == null && state.loadErrorCode != null -> {
                    LoadErrorState(onRetry = retry)
                    ErrorBanner(errorCode = errorCode, onDismiss = actions.onDismissError)
                }
                info == null -> LoadingState()
                else -> {
                    ErrorBanner(errorCode = errorCode, onDismiss = actions.onDismissError)
                    IdentityGroup(
                        email = info.email,
                        organization = info.organization ?: link.organization,
                        policyOrganization = state.policy?.organization,
                        onPolicy = actions.onPolicy,
                    )
                    LimitsSection(info = info)
                    SyncSection(state = state, onSyncNow = actions.onSyncNow)
                    DevicesSection(devices = state.devices, busy = state.busy, onRevoke = actions.onRevoke)
                }
            }
            ClosingGroup(
                canDisconnect = canDisconnect,
                busy = state.busy,
                organization = info?.organization ?: link?.organization,
                onDisconnect = actions.onDisconnect,
                onDeleteAccount = actions.onDeleteAccount,
            )
        }
    }

    state.confirmRevoke?.let { device ->
        ConfirmDialog(
            title = stringResource(R.string.account_revoke_title),
            text = stringResource(R.string.account_revoke_confirm, deviceName(device).bidiIsolated()),
            confirmLabel = stringResource(R.string.account_revoke),
            onConfirm = actions.onConfirmRevoke,
            onDismiss = actions.onCancelRevoke,
            danger = true,
        )
    }
    state.disconnectPreview?.let { preview ->
        DisconnectPreviewDialog(
            preview = preview,
            changed = state.disconnectChanged,
            onConfirm = actions.onConfirmDisconnect,
            onCancel = actions.onCancelDisconnect,
        )
    }
    state.disconnected?.let { result ->
        DisconnectResultDialog(result = result, onDismiss = actions.onDismissDisconnectResult)
    }
}

@Composable
private fun ErrorBanner(errorCode: String?, onDismiss: () -> Unit) {
    if (errorCode != null) {
        Banner(
            text = stringResource(ErrorText.of(errorCode)),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            tone = BannerTone.ERROR,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun LoadingState() {
    val label = stringResource(R.string.account_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LoadingVertical)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Spinner(size = LoadingSpinner, strokeWidth = LoadingSpinnerStroke)
    }
}

@Composable
private fun LoadErrorState(onRetry: () -> Unit) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.rowInset, vertical = LoadingVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InlineMessage(
            text = stringResource(R.string.account_load_error),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        SecondaryButton(text = stringResource(R.string.account_retry), onClick = onRetry, icon = SheshIcons.Retry)
    }
}

@Composable
private fun Section(
    title: String,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SectionHeader(text = title, modifier = Modifier.padding(horizontal = spacing.rowInset))
        content()
        if (footer != null) {
            Text(
                text = footer,
                modifier = Modifier.padding(horizontal = spacing.rowInset),
                style = SheshTheme.type.settingDescription,
                color = SheshTheme.colors.ink2,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = SheshTheme.colors.ink2,
    leftToRight: Boolean = false,
) {
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.settingRowMinHeight)
            .padding(horizontal = spacing.rowInset, vertical = spacing.lg)
            .semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.CenterStart,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(end = spacing.lg),
                style = type.settingLabel,
                color = SheshTheme.colors.ink,
            )
            Text(
                text = if (leftToRight) value.ltrIsolated() else value,
                style = type.settingValue.copy(textDirection = if (leftToRight) TextDirection.Ltr else TextDirection.Content),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IdentityGroup(
    email: String,
    organization: String?,
    policyOrganization: String?,
    onPolicy: () -> Unit,
) {
    GroupedSurface {
        DetailRow(label = stringResource(R.string.account_email), value = email, leftToRight = true)
        if (organization != null) {
            DetailRow(label = stringResource(R.string.account_organization), value = organization)
        }
        if (policyOrganization != null) {
            SettingRow(
                title = stringResource(R.string.account_policy),
                onClick = onPolicy,
                description = stringResource(R.string.account_policy_desc, policyOrganization.bidiIsolated()),
            )
        }
    }
}

@Composable
private fun LimitsSection(info: AccountInfo) {
    Section(title = stringResource(R.string.account_limits_usage)) {
        GroupedSurface {
            UsageRow(
                label = stringResource(R.string.account_limit_codes),
                used = info.codesUsed,
                max = info.codesMax,
                overNote = info.codesMax?.takeIf { info.codesUsed > it }?.let { max ->
                    stringResource(R.string.account_limit_over, info.codesUsed, max)
                },
            )
            UsageRow(
                label = stringResource(R.string.account_limit_phones),
                used = info.phonesUsed,
                max = info.phonesMax,
                overNote = null,
            )
        }
    }
}

@Composable
private fun UsageRow(
    label: String,
    used: Int,
    max: Int?,
    overNote: String?,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    val over = overNote != null
    val fraction = when {
        max == null -> 1f
        max <= 0 -> 0f
        else -> (used.toFloat() / max).coerceIn(0f, 1f)
    }
    val value = if (max == null) {
        stringResource(R.string.account_usage_unlimited, used, stringResource(R.string.account_unlimited))
    } else {
        stringResource(R.string.account_usage_of, used, max).ltrIsolated()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (over) colors.urgentTint else Color.Transparent)
            .padding(horizontal = spacing.rowInset, vertical = spacing.lg)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, modifier = Modifier.weight(1f), style = type.settingLabel, color = colors.ink)
            Text(text = value, style = type.settingValue, color = if (over) colors.urgent else colors.ink2)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(UsageBarHeight)
                .clip(SheshTheme.shapes.pill)
                .background(colors.fill2),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .alpha(if (max == null) UNLIMITED_BAR_ALPHA else 1f)
                    .clip(SheshTheme.shapes.pill)
                    .background(if (over) colors.urgent else colors.accent),
            )
        }
        if (overNote != null) {
            Text(text = overNote, style = type.settingDescription, color = colors.urgent)
        }
    }
}

@Composable
private fun SyncSection(
    state: AccountUiState,
    onSyncNow: () -> Unit,
) {
    val colors = SheshTheme.colors
    val link = state.link
    val syncing = state.syncStatus == SyncStatus.SYNCING
    val statusText = stringResource(
        when {
            link?.needsReauth == true -> R.string.sync_reauth
            state.syncStatus == SyncStatus.SYNCING -> R.string.sync_syncing
            state.syncStatus == SyncStatus.OFFLINE -> R.string.sync_offline
            state.syncStatus == SyncStatus.ERROR -> R.string.sync_error
            else -> R.string.account_linked
        },
    )
    val statusColor = when {
        link?.needsReauth == true -> colors.warn
        state.syncStatus == SyncStatus.SYNCING -> colors.accentText
        state.syncStatus == SyncStatus.OFFLINE -> colors.warn
        state.syncStatus == SyncStatus.ERROR -> colors.urgent
        else -> colors.ok
    }
    Section(
        title = stringResource(R.string.account_sync_title),
        footer = if (state.syncStatus == SyncStatus.OFFLINE) stringResource(R.string.account_offline_hint) else null,
    ) {
        GroupedSurface {
            DetailRow(label = stringResource(R.string.account_status), value = statusText, valueColor = statusColor)
            DetailRow(
                label = stringResource(R.string.account_last_sync),
                value = link?.lastSyncAt?.let { relativeTime(it) } ?: stringResource(R.string.account_never_synced),
            )
            SettingRow(
                title = stringResource(if (syncing) R.string.sync_syncing else R.string.account_sync_now),
                onClick = onSyncNow,
                tone = SettingTone.ACTION,
                enabled = !syncing && link?.needsReauth != true,
            )
        }
    }
}

@Composable
private fun DevicesSection(
    devices: List<Device>,
    busy: Boolean,
    onRevoke: (Device) -> Unit,
) {
    val spacing = SheshTheme.spacing
    Section(
        title = stringResource(R.string.account_devices_title),
        footer = stringResource(R.string.account_devices_desc),
    ) {
        GroupedSurface(hairlineInset = spacing.hairlineInsetCode) {
            if (devices.isEmpty()) {
                Text(
                    text = stringResource(R.string.account_devices_empty),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.rowInset, vertical = spacing.xl),
                    style = SheshTheme.type.emptyText,
                    color = SheshTheme.colors.ink2,
                )
            }
            devices.forEach { device ->
                DeviceRow(device = device, busy = busy, onRevoke = { onRevoke(device) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceRow(
    device: Device,
    busy: Boolean,
    onRevoke: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.codeRowMinHeight)
            .padding(
                start = spacing.rowInset,
                end = if (device.isThisDevice) spacing.rowInset else spacing.md,
                top = DeviceRowVertical,
                bottom = DeviceRowVertical,
            ),
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(DeviceTile)
                .clip(SheshTheme.shapes.tile)
                .background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SheshIcons.Phone,
                contentDescription = null,
                modifier = Modifier.size(DeviceGlyph),
                tint = colors.accentText,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = deviceName(device),
                    modifier = Modifier.align(Alignment.CenterVertically),
                    style = type.rowName,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (device.isThisDevice) {
                    MiniBadge(
                        text = stringResource(R.string.account_device_this),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
            device.appVersion?.let { version ->
                Text(
                    text = stringResource(R.string.account_device_version, version.ltrIsolated()),
                    style = type.rowAccount,
                    color = colors.ink2,
                )
            }
            Text(
                text = device.lastSeenAt?.let { stringResource(R.string.account_device_last_seen, relativeTime(it)) }
                    ?: stringResource(R.string.account_device_never_seen),
                style = type.rowAccount,
                color = colors.ink2,
            )
        }
        if (!device.isThisDevice) {
            MiniButton(
                text = stringResource(R.string.account_revoke),
                onClick = onRevoke,
                enabled = !busy,
            )
        }
    }
}

@Composable
private fun ClosingGroup(
    canDisconnect: Boolean,
    busy: Boolean,
    organization: String?,
    onDisconnect: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    GroupedSurface {
        if (canDisconnect) {
            SettingRow(
                title = stringResource(R.string.account_disconnect),
                onClick = onDisconnect,
                tone = SettingTone.DANGER,
                enabled = !busy,
            )
        }
        SettingRow(
            title = stringResource(R.string.account_delete),
            onClick = onDeleteAccount,
            description = if (organization == null) {
                stringResource(R.string.account_delete_desc)
            } else {
                stringResource(R.string.account_delete_org_desc, organization.bidiIsolated())
            },
            tone = SettingTone.DANGER,
            enabled = organization == null,
        )
    }
}

@Composable
internal fun DisconnectPreviewDialog(
    preview: DisconnectPreview,
    changed: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    SheshDialog(
        onDismissRequest = onCancel,
        title = stringResource(R.string.account_disconnect_title),
        text = stringResource(R.string.account_disconnect_intro),
        content = {
            if (changed) {
                NoteBlock(text = stringResource(R.string.account_disconnect_changed), tone = BannerTone.WARNING)
            }
            if (preview.pendingChanges > 0) {
                NoteBlock(
                    text = pluralStringResource(R.plurals.account_disconnect_pending, preview.pendingChanges, preview.pendingChanges),
                    tone = BannerTone.WARNING,
                )
            }
            if (preview.deletedCount > 0) {
                PreviewGroup(
                    summary = pluralStringResource(R.plurals.account_disconnect_removed, preview.deletedCount, preview.deletedCount),
                    codes = preview.deleted,
                )
            }
            if (preview.keptCount > 0) {
                PreviewGroup(
                    summary = pluralStringResource(R.plurals.account_disconnect_kept, preview.keptCount, preview.keptCount),
                    codes = preview.kept,
                )
            }
            Text(
                text = stringResource(R.string.account_disconnect_others_stay),
                style = SheshTheme.type.settingDescription,
                color = SheshTheme.colors.ink2,
            )
        },
    ) {
        GhostButton(text = stringResource(R.string.common_cancel), onClick = onCancel, modifier = Modifier.weight(1f))
        DangerButton(
            text = stringResource(R.string.account_disconnect_confirm),
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PreviewGroup(summary: String, codes: List<DisconnectCode>) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.field)
            .background(groupContainerColor())
            .padding(horizontal = spacing.lg, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(text = summary, style = type.sheetDescription.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
        codes.take(PREVIEW_LABELS).forEach { code ->
            Text(
                text = listOfNotNull(code.label, code.account).joinToString(" · ") { it.bidiIsolated() },
                style = type.settingDescription,
                color = colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (codes.size > PREVIEW_LABELS) {
            val more = codes.size - PREVIEW_LABELS
            Text(
                text = pluralStringResource(R.plurals.account_disconnect_more, more, more),
                style = type.settingDescription,
                color = colors.ink2,
            )
        }
    }
}

@Composable
private fun deviceName(device: Device): String = device.name ?: stringResource(R.string.account_device_unnamed)

@Composable
internal fun DisconnectResultDialog(
    result: DisconnectResult.Disconnected,
    onDismiss: () -> Unit,
) {
    SheshDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.account_disconnected_title),
        text = stringResource(
            if (result.serverReached) R.string.account_disconnected_text else R.string.account_disconnected_offline,
        ),
        icon = SheshIcons.Power,
        iconTone = DialogIconTone.ACCENT,
    ) {
        PrimaryButton(text = stringResource(R.string.common_ok), onClick = onDismiss, modifier = Modifier.weight(1f))
    }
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
