package net.shesh.android.ui.start

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.icons.SetupIcons
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class ConnectActions(
    val onServerUrlChange: (String) -> Unit,
    val onToggleAdvanced: () -> Unit,
    val onStart: () -> Unit,
    val onOpenBrowser: (String) -> Unit,
    val onCancel: () -> Unit,
    val onRetry: () -> Unit,
    val onDone: () -> Unit,
    val onBack: () -> Unit,
    val onDisconnectAndConnect: () -> Unit,
)

private enum class OutcomeTone { SUCCESS, WARNING, ERROR }

private const val CHEVRON_OPEN_DEGREES = 180f
private val AdvancedChevron = 18.dp
private val ConnectSpinnerSize = 44.dp
private val ConnectSpinnerStroke = 3.dp
private val OutcomeTile = 64.dp
private val OutcomeGlyph = 28.dp

@Composable
fun ConnectScreen(
    state: ConnectUiState,
    actions: ConnectActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        when (state.step) {
            ConnectStep.FORM -> actions.onBack()
            ConnectStep.WAITING -> actions.onCancel()
            else -> actions.onDone()
        }
    }
    AuthPage(appearance = appearance, modifier = modifier) {
        AuthHead(
            title = stringResource(R.string.connect_title),
            subtitle = if (state.step == ConnectStep.FORM) stringResource(R.string.connect_subtitle) else null,
        )
        AuthForm {
            when (state.step) {
                ConnectStep.FORM -> ConnectForm(state = state, actions = actions)
                ConnectStep.WAITING -> ConnectWaiting(approvalUrl = state.approvalUrl, offline = state.offline, actions = actions)
                ConnectStep.APPROVED -> ConnectOutcome(
                    tone = OutcomeTone.SUCCESS,
                    title = stringResource(R.string.connect_approved_title),
                    text = stringResource(R.string.connect_approved_text),
                    primaryLabel = stringResource(R.string.common_continue),
                    onPrimary = actions.onDone,
                )
                ConnectStep.EXPIRED -> ConnectOutcome(
                    tone = OutcomeTone.WARNING,
                    title = stringResource(R.string.connect_expired_title),
                    text = stringResource(R.string.connect_expired_text),
                    primaryLabel = stringResource(R.string.connect_retry),
                    onPrimary = actions.onRetry,
                    onBack = actions.onBack,
                )
                ConnectStep.ACCOUNT_MISMATCH -> ConnectOutcome(
                    tone = OutcomeTone.ERROR,
                    title = stringResource(R.string.connect_mismatch_title),
                    text = stringResource(R.string.error_link_account_mismatch),
                    primaryLabel = stringResource(R.string.connect_retry),
                    onPrimary = actions.onRetry,
                    onBack = actions.onBack,
                )
                ConnectStep.ACCOUNT_UNKNOWN -> ConnectOutcome(
                    tone = OutcomeTone.ERROR,
                    title = stringResource(R.string.connect_unknown_title),
                    text = stringResource(R.string.connect_unknown_text),
                    primaryLabel = stringResource(R.string.connect_unknown_action),
                    onPrimary = actions.onDisconnectAndConnect,
                    onBack = actions.onDone,
                )
            }
        }
    }
}

@Composable
private fun ConnectForm(state: ConnectUiState, actions: ConnectActions) {
    val advancedOpen = state.showAdvanced || (state.errorCode != null && state.serverUrl.isNotEmpty())
    AdvancedToggle(
        text = stringResource(R.string.connect_advanced),
        open = advancedOpen,
        onClick = actions.onToggleAdvanced,
    )
    if (advancedOpen) {
        LabeledField(label = stringResource(R.string.connect_server_label)) {
            SheshTextField(
                value = state.serverUrl,
                onValueChange = actions.onServerUrlChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.connect_server_placeholder),
                isError = state.errorCode != null,
                leftToRight = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(onAny = { actions.onStart() }),
                containerColor = SheshTheme.colors.surface,
            )
        }
    }
    state.errorCode?.let { code ->
        AnnouncedError(text = stringResource(ErrorText.of(code)))
    }
    PrimaryButton(
        text = stringResource(R.string.connect_start),
        onClick = actions.onStart,
        modifier = Modifier.fillMaxWidth(),
        icon = SetupIcons.ExternalLink,
    )
    GhostButton(
        text = stringResource(R.string.common_back),
        onClick = actions.onBack,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConnectWaiting(approvalUrl: String?, offline: Boolean, actions: ConnectActions) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Spinner(
        modifier = Modifier.padding(vertical = spacing.md),
        trackColor = colors.fill2,
        size = ConnectSpinnerSize,
        strokeWidth = ConnectSpinnerStroke,
    )
    AuthText(
        text = stringResource(R.string.connect_waiting),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    AuthNote(text = stringResource(R.string.connect_waiting_hint))
    if (offline) {
        Text(
            text = stringResource(R.string.connect_offline_title),
            style = SheshTheme.type.caption,
            color = colors.warn,
            textAlign = TextAlign.Center,
        )
    }
    if (approvalUrl != null) {
        LabeledField(label = stringResource(R.string.connect_address_label)) {
            Text(
                text = approvalUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SheshTheme.shapes.field)
                    .background(colors.surface)
                    .padding(horizontal = spacing.rowInset, vertical = spacing.lg),
                style = SheshTheme.type.mono.copy(textDirection = TextDirection.Ltr),
                color = colors.ink2,
            )
        }
        PrimaryButton(
            text = stringResource(R.string.connect_open_browser),
            onClick = { actions.onOpenBrowser(approvalUrl) },
            modifier = Modifier.fillMaxWidth(),
            icon = SetupIcons.ExternalLink,
        )
    }
    GhostButton(
        text = stringResource(R.string.common_cancel),
        onClick = actions.onCancel,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConnectOutcome(
    tone: OutcomeTone,
    title: String,
    text: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val colors = SheshTheme.colors
    val tileColor = when (tone) {
        OutcomeTone.SUCCESS -> colors.okTint
        OutcomeTone.WARNING -> colors.warnTint
        OutcomeTone.ERROR -> colors.urgentTint
    }
    val glyphColor = when (tone) {
        OutcomeTone.SUCCESS -> colors.ok
        OutcomeTone.WARNING -> colors.warn
        OutcomeTone.ERROR -> colors.urgent
    }
    Box(
        modifier = Modifier
            .size(OutcomeTile)
            .clip(SheshTheme.shapes.dialogIcon)
            .background(tileColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (tone == OutcomeTone.SUCCESS) SheshIcons.Check else SheshIcons.AlertTriangle,
            contentDescription = null,
            modifier = Modifier.size(OutcomeGlyph),
            tint = glyphColor,
        )
    }
    Text(
        text = title,
        modifier = Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        },
        style = SheshTheme.type.barTitle,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    AuthText(text = text)
    PrimaryButton(text = primaryLabel, onClick = onPrimary, modifier = Modifier.fillMaxWidth())
    if (onBack != null) {
        GhostButton(text = stringResource(R.string.common_back), onClick = onBack, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun AdvancedToggle(
    text: String,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = modifier
            .clip(SheshTheme.shapes.field)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = spacing.touchTarget)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = SheshTheme.type.link,
            color = colors.accentText,
            textAlign = TextAlign.Center,
        )
        Icon(
            imageVector = SheshIcons.ChevronDown,
            contentDescription = null,
            modifier = Modifier
                .size(AdvancedChevron)
                .rotate(if (open) CHEVRON_OPEN_DEGREES else 0f),
            tint = colors.accentText,
        )
    }
}
