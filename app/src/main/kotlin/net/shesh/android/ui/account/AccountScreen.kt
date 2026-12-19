package net.shesh.android.ui.account

import android.icu.text.RelativeDateTimeFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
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
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.ListRow
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.MiniButton
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SheshCard
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.TabHeader
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.ManageIcons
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
)

private const val NOT_LINKED_ERROR = "not_linked"
private const val PREVIEW_LABELS = 5
private const val MILLIS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L
private const val MINUTES_PER_DAY = 1_440L
private const val UNLIMITED_BAR_ALPHA = 0.28f
private val ProgressHeight = 7.dp
private val RowIcon = 15.dp
private val SectionIcon = 16.dp
private val DeviceIconTile = 40.dp
private val DeviceIconGlyph = 20.dp

@Composable
fun AccountScreen(
    state: AccountUiState,
    actions: AccountActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
    ) {
        TabHeader(title = stringResource(R.string.account_title), icon = SheshIcons.User)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                    if (errorCode != null) {
                        Banner(
                            text = stringResource(ErrorText.of(errorCode)),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            tone = BannerTone.ERROR,
                            onDismiss = actions.onDismissError,
                        )
                    }
                    DisconnectSection(
                        blockedByPolicy = state.policy?.requireAccountLink == true,
                        busy = state.busy,
                        onDisconnect = actions.onDisconnect,
                    )
                }
                info == null -> LoadingState()
                else -> {
                    if (link.needsReauth) {
                        Banner(
                            text = stringResource(R.string.codes_reauth_text),
                            tone = BannerTone.WARNING,
                            actionLabel = stringResource(R.string.codes_reauth_action),
                            onAction = actions.onReconnect,
                        )
                    }
                    if (errorCode != null) {
                        Banner(
                            text = stringResource(ErrorText.of(errorCode)),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            tone = BannerTone.ERROR,
                            onDismiss = actions.onDismissError,
                        )
                    }
                    IdentityCard(email = info.email, organization = info.organization ?: link.organization)
                    if (state.policy != null) {
                        ListRow(
                            title = stringResource(R.string.account_policy),
                            description = stringResource(R.string.account_policy_desc, state.policy.organization.bidiIsolated()),
                            icon = SheshIcons.ShieldCheck,
                            onClick = actions.onPolicy,
                        )
                    }
                    LimitsSection(info = info)
                    SyncSection(state = state, onSyncNow = actions.onSyncNow)
                    DevicesSection(devices = state.devices, busy = state.busy, onRevoke = actions.onRevoke)
                    DisconnectSection(
                        blockedByPolicy = state.policy?.requireAccountLink == true,
                        busy = state.busy,
                        onDisconnect = actions.onDisconnect,
                    )
                }
            }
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
private fun LoadingState() {
    val label = stringResource(R.string.account_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Spinner(size = 28.dp, strokeWidth = 3.dp)
    }
}

@Composable
private fun LoadErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
private fun SectionTitle(
    text: String,
    icon: ImageVector,
) {
    val colors = SheshTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(SectionIcon), tint = colors.accentLight)
        Text(
            text = text,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = SheshTheme.type.body.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoRow(
    label: String,
    value: String,
    icon: ImageVector? = null,
    valueColor: Color = SheshTheme.colors.textPrimary,
    leftToRight: Boolean = false,
) {
    val colors = SheshTheme.colors
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(RowIcon), tint = colors.accentLight)
            }
            Text(
                text = label,
                style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
        }
        Text(
            text = if (leftToRight) value.ltrIsolated() else value,
            style = SheshTheme.type.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                textDirection = if (leftToRight) TextDirection.Ltr else TextDirection.Content,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun IdentityCard(
    email: String,
    organization: String?,
) {
    SheshCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoRow(
                label = stringResource(R.string.account_email),
                value = email,
                icon = SheshIcons.Mail,
                leftToRight = true,
            )
            if (organization != null) {
                InfoRow(
                    label = stringResource(R.string.account_organization),
                    value = organization,
                    icon = SheshIcons.Building,
                )
            }
        }
    }
}

@Composable
private fun LimitsSection(info: AccountInfo) {
    val colors = SheshTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(text = stringResource(R.string.account_limits_usage), icon = ManageIcons.BarChart)
        LimitCard(
            label = stringResource(R.string.account_limit_codes),
            icon = SheshIcons.Shield,
            iconTint = colors.accentLight,
            used = info.codesUsed,
            max = info.codesMax,
            fill = colors.accentGradient,
            overNote = info.codesMax?.takeIf { info.codesUsed > it }?.let { max ->
                stringResource(R.string.account_limit_over, info.codesUsed, max)
            },
        )
        LimitCard(
            label = stringResource(R.string.account_limit_phones),
            icon = SheshIcons.PhoneCall,
            iconTint = colors.success,
            used = info.phonesUsed,
            max = info.phonesMax,
            fill = SolidColor(colors.success),
            overNote = null,
        )
    }
}

@Composable
private fun LimitCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    used: Int,
    max: Int?,
    fill: Brush,
    overNote: String?,
) {
    val colors = SheshTheme.colors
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
    SheshCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        background = if (over) colors.dangerBg else colors.bgCard,
        borderColor = if (over) colors.dangerBorder else colors.border,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(RowIcon), tint = iconTint)
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = value,
                    style = SheshTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (over) colors.danger else colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ProgressHeight)
                    .clip(SheshTheme.shapes.pill)
                    .background(colors.track),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .alpha(if (max == null) UNLIMITED_BAR_ALPHA else 1f)
                        .clip(SheshTheme.shapes.pill)
                        .background(if (over) SolidColor(colors.danger) else fill),
                )
            }
            if (overNote != null) {
                Text(text = overNote, style = SheshTheme.type.hint, color = colors.danger)
            }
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
        link?.needsReauth == true -> colors.noticeWarningText
        state.syncStatus == SyncStatus.SYNCING -> colors.accentLight
        state.syncStatus == SyncStatus.OFFLINE -> colors.noticeWarningText
        state.syncStatus == SyncStatus.ERROR -> colors.danger
        else -> colors.success
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(text = stringResource(R.string.account_sync_title), icon = SheshIcons.Sync)
        SheshCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoRow(label = stringResource(R.string.account_status), value = statusText, valueColor = statusColor)
                InfoRow(
                    label = stringResource(R.string.account_last_sync),
                    value = link?.lastSyncAt?.let { relativeTime(it) } ?: stringResource(R.string.account_never_synced),
                )
            }
        }
        if (state.syncStatus == SyncStatus.OFFLINE) {
            Text(
                text = stringResource(R.string.account_offline_hint),
                style = SheshTheme.type.hint,
                color = colors.textMuted,
            )
        }
        SecondaryButton(
            text = stringResource(if (syncing) R.string.sync_syncing else R.string.account_sync_now),
            onClick = onSyncNow,
            modifier = Modifier.fillMaxWidth(),
            enabled = !syncing && link?.needsReauth != true,
            loading = syncing,
            icon = SheshIcons.Sync,
        )
    }
}

@Composable
private fun DevicesSection(
    devices: List<Device>,
    busy: Boolean,
    onRevoke: (Device) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(text = stringResource(R.string.account_devices_title), icon = SheshIcons.Phone)
        Text(
            text = stringResource(R.string.account_devices_desc),
            style = SheshTheme.type.hint,
            color = SheshTheme.colors.textMuted,
        )
        if (devices.isEmpty()) {
            Text(
                text = stringResource(R.string.account_devices_empty),
                style = SheshTheme.type.emptyText,
                color = SheshTheme.colors.textMuted,
            )
        }
        devices.forEach { device ->
            DeviceCard(device = device, busy = busy, onRevoke = { onRevoke(device) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceCard(
    device: Device,
    busy: Boolean,
    onRevoke: () -> Unit,
) {
    val colors = SheshTheme.colors
    SheshCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(DeviceIconTile)
                    .clip(SheshTheme.shapes.logoTile)
                    .background(colors.accentBg)
                    .border(1.dp, colors.accentBorder, SheshTheme.shapes.logoTile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SheshIcons.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(DeviceIconGlyph),
                    tint = colors.accentLight,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = deviceName(device),
                        modifier = Modifier.align(Alignment.CenterVertically),
                        style = SheshTheme.type.rowTitle,
                        color = colors.textPrimary,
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
                        style = SheshTheme.type.rowText,
                        color = colors.textMuted,
                    )
                }
                Text(
                    text = device.lastSeenAt?.let { stringResource(R.string.account_device_last_seen, relativeTime(it)) }
                        ?: stringResource(R.string.account_device_never_seen),
                    style = SheshTheme.type.rowText,
                    color = colors.textMuted,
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
}

@Composable
private fun DisconnectSection(
    blockedByPolicy: Boolean,
    busy: Boolean,
    onDisconnect: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (blockedByPolicy) {
            PolicyNote(text = stringResource(R.string.account_link_required))
        }
        DangerButton(
            text = stringResource(R.string.account_disconnect),
            onClick = onDisconnect,
            modifier = Modifier.fillMaxWidth(),
            enabled = !blockedByPolicy && !busy,
            icon = SheshIcons.Power,
        )
    }
}

@Composable
private fun PolicyNote(text: String) {
    val colors = SheshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
private fun DisconnectPreviewDialog(
    preview: DisconnectPreview,
    changed: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = SheshTheme.colors
    SheshDialog(
        onDismissRequest = onCancel,
        title = stringResource(R.string.account_disconnect_title),
        text = stringResource(R.string.account_disconnect_intro),
        content = {
            if (changed) {
                Banner(text = stringResource(R.string.account_disconnect_changed), tone = BannerTone.WARNING)
            }
            if (preview.pendingChanges > 0) {
                Banner(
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
                style = SheshTheme.type.hint,
                color = colors.textMuted,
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PreviewLine(text = summary)
        codes.take(PREVIEW_LABELS).forEach { code ->
            Text(
                text = listOfNotNull(code.label, code.account).joinToString(" · ") { it.bidiIsolated() },
                modifier = Modifier.padding(start = 13.dp),
                style = SheshTheme.type.hint,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (codes.size > PREVIEW_LABELS) {
            val more = codes.size - PREVIEW_LABELS
            Text(
                text = pluralStringResource(R.plurals.account_disconnect_more, more, more),
                modifier = Modifier.padding(start = 13.dp),
                style = SheshTheme.type.hint,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun deviceName(device: Device): String = device.name ?: stringResource(R.string.account_device_unnamed)

@Composable
private fun PreviewLine(
    text: String,
    color: Color = SheshTheme.colors.textSecondary,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(SheshTheme.shapes.circle)
                .background(color),
        )
        Text(text = text, modifier = Modifier.weight(1f), style = SheshTheme.type.dialogText, color = color)
    }
}

@Composable
private fun DisconnectResultDialog(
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
