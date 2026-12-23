package net.shesh.android.ui.settings

import android.icu.text.RelativeDateTimeFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Locale
import net.shesh.android.R
import net.shesh.android.core.PolicyStatus
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SettingRow
import net.shesh.android.ui.components.SettingTone
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.groupContainerColor
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private const val LINE_BREAK = "\n"
private const val MILLIS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L
private const val MINUTES_PER_DAY = 1_440L
private val AboutLogo = 76.dp
private val OrganizationGlyph = 18.dp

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
    val fieldColor = SheshTheme.colors.surface
    val complete = state.current.isNotEmpty() && state.new.isNotEmpty() && state.confirmation.isNotEmpty()
    SettingsPage(
        title = stringResource(R.string.password_title),
        backLabel = stringResource(R.string.settings_section_security),
        onBack = actions.onBack,
        modifier = modifier.imePadding(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LabelledField(label = stringResource(R.string.password_current)) {
                PasswordField(
                    value = state.current,
                    onValueChange = actions.onCurrentChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.password_current),
                    enabled = !busy,
                    containerColor = fieldColor,
                )
            }
            LabelledField(label = stringResource(R.string.password_new)) {
                PasswordField(
                    value = state.new,
                    onValueChange = actions.onNewChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.password_new_placeholder),
                    enabled = !busy,
                    isError = state.mismatch,
                    containerColor = fieldColor,
                )
            }
            LabelledField(label = stringResource(R.string.password_confirm)) {
                PasswordField(
                    value = state.confirmation,
                    onValueChange = actions.onConfirmationChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.password_confirm_placeholder),
                    enabled = !busy,
                    isError = state.mismatch,
                    onImeAction = { if (complete) actions.onSubmit() },
                    containerColor = fieldColor,
                )
            }
            val message = when {
                state.mismatch -> stringResource(R.string.password_mismatch)
                errorCode != null -> stringResource(ErrorText.of(errorCode))
                else -> null
            }
            if (message != null) {
                InlineMessage(text = message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        NoteBlock(text = stringResource(R.string.password_forget_warning), tone = BannerTone.WARNING)
        PrimaryButton(
            text = stringResource(if (busy) R.string.password_submitting else R.string.password_submit),
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = complete,
            loading = busy,
        )
    }
}

@Composable
private fun LabelledField(
    label: String,
    field: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = SheshTheme.spacing.rowInset),
            style = SheshTheme.type.sectionLabel,
            color = SheshTheme.colors.ink2,
        )
        field()
    }
}

@Composable
fun PolicyScreen(
    state: SettingsUiState,
    openedFromAccount: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val policy = state.policy
    SettingsPage(
        title = stringResource(R.string.policy_title),
        backLabel = stringResource(if (openedFromAccount) R.string.nav_account else R.string.settings_section_security),
        onBack = onBack,
        modifier = modifier,
    ) {
        if (policy == null) {
            EmptyState(
                icon = SheshIcons.Building,
                title = stringResource(R.string.policy_none_title),
                description = stringResource(R.string.policy_none_desc),
            )
        } else {
            PolicyRules(policy = policy)
        }
    }
}

@Composable
private fun PolicyRules(policy: PolicyStatus) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Column(
        modifier = Modifier.padding(horizontal = spacing.rowInset),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = SheshIcons.Building,
                contentDescription = null,
                modifier = Modifier.size(OrganizationGlyph),
                tint = colors.accentText,
            )
            Text(
                text = policy.organization,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = SheshTheme.type.brandName,
                color = colors.ink,
            )
        }
        Text(text = stringResource(R.string.policy_intro), style = SheshTheme.type.bodySmall, color = colors.ink2)
    }
    if (policy.failClosed) {
        NoteBlock(text = stringResource(R.string.policy_fail_closed), tone = BannerTone.WARNING)
    }
    GroupedSurface(hairlineInset = spacing.hairlineInsetTopic) {
        SettingRow(
            title = stringResource(R.string.policy_server_check),
            onClick = null,
            description = stringResource(
                if (policy.requireServerCheck) R.string.policy_server_check_required else R.string.policy_not_required,
            ),
            leadingIcon = SheshIcons.Wifi,
        )
        if (policy.requireServerCheck) {
            val graceLeft = policy.graceLeftHours
            SettingRow(
                title = stringResource(R.string.policy_offline_grace),
                onClick = null,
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
                leadingIcon = SheshIcons.Retry,
                tone = if (graceLeft != null && graceLeft <= 0) SettingTone.DANGER else SettingTone.PLAIN,
            )
            SettingRow(
                title = stringResource(R.string.policy_last_check),
                onClick = null,
                description = policy.lastServerCheck?.let { relativeTime(it) } ?: stringResource(R.string.policy_never_checked),
                leadingIcon = SheshIcons.Sync,
            )
        }
        SettingRow(
            title = stringResource(R.string.policy_export),
            onClick = null,
            description = stringResource(if (policy.forbidExport) R.string.policy_export_forbidden else R.string.policy_export_allowed),
            leadingIcon = SheshIcons.Download,
        )
        SettingRow(
            title = stringResource(R.string.policy_auto_lock),
            onClick = null,
            description = policy.autoLockCeilingMinutes?.let {
                pluralStringResource(R.plurals.policy_auto_lock_ceiling, it, it)
            } ?: stringResource(R.string.policy_auto_lock_free),
            leadingIcon = SheshIcons.Lock,
        )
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

@Composable
fun AboutScreen(
    state: SettingsUiState,
    onLicences: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    SettingsPage(
        title = stringResource(R.string.settings_about),
        backLabel = stringResource(R.string.settings_section_about),
        onBack = onBack,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogoMark(size = AboutLogo)
            Text(text = stringResource(R.string.app_name), style = SheshTheme.type.appName, color = colors.ink)
            Text(
                text = stringResource(R.string.about_tagline),
                style = SheshTheme.type.authText,
                color = colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
        GroupedSurface {
            ValueRow(label = stringResource(R.string.settings_version), value = state.appVersion)
            ValueRow(label = stringResource(R.string.about_install_id), value = state.installId, mono = true)
        }
        GroupedSurface {
            SettingRow(title = stringResource(R.string.about_licences), onClick = onLicences)
        }
    }
}

@Composable
fun LicencesScreen(text: String?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    SettingsPage(
        title = stringResource(R.string.about_licences),
        backLabel = stringResource(R.string.about_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        if (text == null) {
            Spinner(modifier = Modifier.padding(SheshTheme.spacing.rowInset))
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SheshTheme.shapes.group)
                        .background(groupContainerColor())
                        .padding(SheshTheme.spacing.rowInset),
                    style = SheshTheme.type.caption,
                    color = SheshTheme.colors.ink2,
                )
            }
        }
    }
}
