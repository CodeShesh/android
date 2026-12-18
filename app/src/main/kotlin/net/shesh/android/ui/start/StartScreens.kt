package net.shesh.android.ui.start

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GradientText
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillOption
import net.shesh.android.ui.components.PillToggle
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.icons.SetupIcons
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class AppearancePickers(
    val theme: ThemeChoice,
    val language: LanguageChoice,
    val onThemeChange: (ThemeChoice) -> Unit,
    val onLanguageChange: (LanguageChoice) -> Unit,
)

data class CreateVaultActions(
    val onPasswordChange: (String) -> Unit,
    val onConfirmationChange: (String) -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
fun CreateVaultScreen(
    state: CreateVaultUiState,
    actions: CreateVaultActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    val spacing = SheshTheme.spacing
    val focusManager = LocalFocusManager.current
    AuthBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            AppearanceToggles(
                appearance = appearance,
                modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.xs),
            )
            AuthColumn(modifier = Modifier.weight(1f)) {
                AuthBrand(modifier = Modifier.padding(bottom = spacing.xs))
                AuthTitle(text = stringResource(R.string.create_title))
                AuthSubtitle(text = stringResource(R.string.create_subtitle))
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .widthIn(max = spacing.contentMaxWidth)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LabeledField(label = stringResource(R.string.create_password_label)) {
                        PasswordField(
                            value = state.password,
                            onValueChange = actions.onPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = stringResource(R.string.create_password_placeholder),
                            enabled = !state.busy,
                            isError = state.tooShort,
                            imeAction = ImeAction.Next,
                            onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                        )
                        StrengthMeter(strength = state.strength)
                    }
                    if (state.tooShort) {
                        AnnouncedError(text = stringResource(R.string.error_password_too_short))
                    }
                    LabeledField(label = stringResource(R.string.create_confirm_label)) {
                        PasswordField(
                            value = state.confirmation,
                            onValueChange = actions.onConfirmationChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = stringResource(R.string.create_confirm_placeholder),
                            enabled = !state.busy,
                            isError = state.mismatch,
                            onImeAction = actions.onSubmit,
                        )
                    }
                    if (state.mismatch) {
                        AnnouncedError(text = stringResource(R.string.create_mismatch))
                    }
                    Banner(text = stringResource(R.string.create_warning), tone = BannerTone.WARNING)
                    state.errorCode?.let { code ->
                        AnnouncedError(text = stringResource(ErrorText.of(code)))
                    }
                    PrimaryButton(
                        text = stringResource(if (state.busy) R.string.create_creating else R.string.create_submit),
                        onClick = actions.onSubmit,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.password.isNotEmpty(),
                        loading = state.busy,
                    )
                }
                Spacer(Modifier.padding(bottom = spacing.xxl))
            }
        }
    }
}

@Composable
fun WelcomeScreen(
    onConnect: () -> Unit,
    onUseLocally: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    AuthBackground(modifier = modifier) {
        AuthColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            AuthBrand(modifier = Modifier.padding(bottom = spacing.xs))
            AuthTitle(text = stringResource(R.string.welcome_title))
            AuthSubtitle(text = stringResource(R.string.welcome_subtitle))
            Column(
                modifier = Modifier
                    .padding(top = spacing.md)
                    .widthIn(max = spacing.contentMaxWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                PrimaryButton(
                    text = stringResource(R.string.welcome_connect),
                    onClick = onConnect,
                    modifier = Modifier.fillMaxWidth(),
                    icon = SheshIcons.User,
                )
                SecondaryButton(
                    text = stringResource(R.string.welcome_local),
                    onClick = onUseLocally,
                    modifier = Modifier.fillMaxWidth(),
                    icon = SheshIcons.Lock,
                )
            }
            Text(
                text = stringResource(R.string.welcome_hint),
                modifier = Modifier
                    .padding(top = spacing.xl)
                    .widthIn(max = spacing.contentMaxWidth),
                style = SheshTheme.type.caption,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

data class UnlockActions(
    val onPasswordChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onOpenShortcut: () -> Unit,
    val onShortcutAccepted: () -> Unit,
    val onShortcutCancelled: () -> Unit,
    val onTurnShortcutOnAgain: () -> Unit,
)

private const val HEBREW_LANGUAGE = "he"
private const val HEBREW_LEGACY_LANGUAGE = "iw"
private val GlowRadius = 150.dp
private val GlowCenterY = 60.dp
private val UnlockLogoSize = 76.dp

@Composable
fun AppearanceToggles(
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    val shownTheme = when (appearance.theme) {
        ThemeChoice.SYSTEM -> if (SheshTheme.colors.isDark) ThemeChoice.DARK else ThemeChoice.LIGHT
        else -> appearance.theme
    }
    val currentLanguage = LocalConfiguration.current.locales[0].language
    val shownLanguage = when (appearance.language) {
        LanguageChoice.FOLLOW_ACCOUNT ->
            if (currentLanguage == HEBREW_LANGUAGE || currentLanguage == HEBREW_LEGACY_LANGUAGE) {
                LanguageChoice.HEBREW
            } else {
                LanguageChoice.ENGLISH
            }
        else -> appearance.language
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillToggle(
            options = listOf(
                PillOption(ThemeChoice.LIGHT, stringResource(R.string.appearance_theme_light), SheshIcons.Sun),
                PillOption(ThemeChoice.DARK, stringResource(R.string.appearance_theme_dark), SheshIcons.Moon),
            ),
            selected = shownTheme,
            onSelect = appearance.onThemeChange,
        )
        PillToggle(
            options = listOf(
                PillOption(LanguageChoice.HEBREW, stringResource(R.string.appearance_language_hebrew)),
                PillOption(LanguageChoice.ENGLISH, stringResource(R.string.appearance_language_english)),
            ),
            selected = shownLanguage,
            onSelect = appearance.onLanguageChange,
        )
    }
}

@Composable
fun AuthBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = SheshTheme.colors
    val glow = colors.backgroundGlow
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .drawBehind {
                val center = Offset(size.width / 2f, GlowCenterY.toPx())
                val radius = GlowRadius.toPx()
                drawCircle(
                    brush = Brush.radialGradient(colors = listOf(glow, Color.Transparent), center = center, radius = radius),
                    radius = radius,
                    center = center,
                )
            },
    ) {
        content()
    }
}

@Composable
fun AuthBrand(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoMark(size = UnlockLogoSize, glow = true)
        GradientText(text = stringResource(R.string.app_name), style = SheshTheme.type.brandTitle)
    }
}

@Composable
fun UnlockScreen(
    state: UnlockUiState,
    actions: UnlockActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    val spacing = SheshTheme.spacing
    val submit = if (state.shortcut == ShortcutState.INVALIDATED) actions.onTurnShortcutOnAgain else actions.onSubmit
    AuthBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            AppearanceToggles(
                appearance = appearance,
                modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.xs),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.authEdge, vertical = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuthBrand(modifier = Modifier.padding(bottom = spacing.xs))
                Text(
                    text = stringResource(R.string.unlock_title),
                    modifier = Modifier.semantics { heading() },
                    style = type.authTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.unlock_subtitle),
                    modifier = Modifier.widthIn(max = 320.dp),
                    style = type.authSubtitle,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .widthIn(max = spacing.contentMaxWidth)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (state.shortcut == ShortcutState.INVALIDATED) {
                        Banner(text = stringResource(R.string.unlock_shortcut_invalidated), tone = BannerTone.WARNING)
                    }
                    PasswordField(
                        value = state.password,
                        onValueChange = actions.onPasswordChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.unlock_password_placeholder),
                        enabled = !state.busy,
                        isError = state.errorCode != null,
                        onImeAction = submit,
                    )
                    state.errorCode?.let { code ->
                        InlineMessage(text = stringResource(ErrorText.of(code)))
                    }
                    PrimaryButton(
                        text = stringResource(if (state.busy) R.string.unlock_unlocking else R.string.unlock_submit),
                        onClick = submit,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.password.isNotEmpty(),
                        loading = state.busy,
                    )
                    if (state.shortcut == ShortcutState.ON) {
                        SecondaryButton(
                            text = stringResource(R.string.unlock_shortcut_button),
                            onClick = actions.onOpenShortcut,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.busy,
                            icon = SheshIcons.ShieldCheck,
                        )
                    }
                }
                Spacer(Modifier.padding(bottom = spacing.xxl))
            }
        }
    }
    if (state.shortcutPromptOpen) {
        SheshDialog(
            onDismissRequest = actions.onShortcutCancelled,
            title = stringResource(R.string.unlock_shortcut_prompt_title),
            text = stringResource(R.string.unlock_shortcut_prompt_text),
            icon = SheshIcons.ShieldCheck,
        ) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onShortcutCancelled,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.common_continue),
                onClick = actions.onShortcutAccepted,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

data class ConnectActions(
    val onServerUrlChange: (String) -> Unit,
    val onToggleAdvanced: () -> Unit,
    val onStart: () -> Unit,
    val onOpenBrowser: (String) -> Unit,
    val onCancel: () -> Unit,
    val onRetry: () -> Unit,
    val onDone: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ConnectScreen(
    state: ConnectUiState,
    actions: ConnectActions,
    modifier: Modifier = Modifier,
) {
    val spacing = SheshTheme.spacing
    var openedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = state.step == ConnectStep.WAITING, onBack = actions.onCancel)
    LaunchedEffect(state.approvalUrl) {
        val url = state.approvalUrl
        if (url != null && url != openedUrl) {
            openedUrl = url
            actions.onOpenBrowser(url)
        }
    }
    AuthBackground(modifier = modifier) {
        AuthColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            AuthBrand(modifier = Modifier.padding(bottom = spacing.xs))
            AuthTitle(text = stringResource(R.string.connect_title))
            when (state.step) {
                ConnectStep.FORM -> ConnectForm(state = state, actions = actions)
                ConnectStep.WAITING -> ConnectWaiting(approvalUrl = state.approvalUrl, actions = actions)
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
                ConnectStep.OFFLINE -> ConnectOutcome(
                    tone = OutcomeTone.WARNING,
                    title = stringResource(R.string.connect_offline_title),
                    text = stringResource(R.string.error_network_error),
                    primaryLabel = stringResource(R.string.connect_retry),
                    onPrimary = actions.onRetry,
                    onBack = actions.onBack,
                )
            }
            Spacer(Modifier.padding(bottom = spacing.xxl))
        }
    }
}

private enum class OutcomeTone { SUCCESS, WARNING, ERROR }

@Composable
private fun ConnectStepColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = SheshTheme.spacing.contentMaxWidth)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun ConnectForm(state: ConnectUiState, actions: ConnectActions) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val advancedOpen = state.showAdvanced || (state.errorCode != null && state.serverUrl.isNotEmpty())
    ConnectStepColumn {
        AuthSubtitle(text = stringResource(R.string.connect_subtitle))
        AdvancedToggle(
            text = stringResource(R.string.connect_advanced),
            open = advancedOpen,
            onClick = actions.onToggleAdvanced,
        )
        if (advancedOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.bgSecondary)
                    .border(1.dp, colors.border, shape)
                    .padding(SheshTheme.spacing.lg),
            ) {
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
                    )
                }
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
}

@Composable
private fun ConnectWaiting(approvalUrl: String?, actions: ConnectActions) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    ConnectStepColumn {
        Spinner(
            modifier = Modifier.padding(vertical = SheshTheme.spacing.md),
            trackColor = colors.border,
            size = ConnectSpinnerSize,
            strokeWidth = 3.dp,
        )
        AuthSubtitle(
            text = stringResource(R.string.connect_waiting),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = stringResource(R.string.connect_waiting_hint),
            style = SheshTheme.type.caption,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
        if (approvalUrl != null) {
            LabeledField(label = stringResource(R.string.connect_address_label)) {
                Text(
                    text = approvalUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.bgInput)
                        .border(1.dp, colors.border, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    style = SheshTheme.type.mono.copy(textDirection = TextDirection.Ltr),
                    color = colors.textSecondary,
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
    val tileShape = SheshTheme.shapes.dialogIcon
    val tileBackground = when (tone) {
        OutcomeTone.SUCCESS -> colors.successBg
        OutcomeTone.WARNING -> colors.warningBg
        OutcomeTone.ERROR -> colors.dangerBg
    }
    val tileBorder = when (tone) {
        OutcomeTone.SUCCESS -> colors.successBorder
        OutcomeTone.WARNING -> colors.warningBorder
        OutcomeTone.ERROR -> colors.dangerBorder
    }
    val glyphColor = when (tone) {
        OutcomeTone.SUCCESS -> colors.success
        OutcomeTone.WARNING -> colors.noticeWarningText
        OutcomeTone.ERROR -> colors.danger
    }
    val glyph = if (tone == OutcomeTone.SUCCESS) SheshIcons.Check else SheshIcons.AlertTriangle
    ConnectStepColumn {
        Box(
            modifier = Modifier
                .padding(top = SheshTheme.spacing.xs)
                .size(OutcomeTile)
                .clip(tileShape)
                .background(tileBackground)
                .border(1.dp, tileBorder, tileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = glyph, contentDescription = null, modifier = Modifier.size(OutcomeGlyph), tint = glyphColor)
        }
        Text(
            text = title,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = SheshTheme.type.dialogTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        AuthSubtitle(text = text)
        PrimaryButton(text = primaryLabel, onClick = onPrimary, modifier = Modifier.fillMaxWidth())
        if (onBack != null) {
            GhostButton(text = stringResource(R.string.common_back), onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(vertical = SheshTheme.spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = SheshTheme.type.buttonSmall,
            color = colors.accentLight,
        )
        Icon(
            imageVector = SheshIcons.ChevronDown,
            contentDescription = null,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (open) CHEVRON_OPEN_DEGREES else 0f),
            tint = colors.accentLight,
        )
    }
}

private val StrengthSegmentHeight = 5.dp
private val StrengthSegmentShape = RoundedCornerShape(3.dp)
private val StrengthHintMinWidth = 44.dp
private val ConnectSpinnerSize = 44.dp
private val OutcomeTile = 64.dp
private val OutcomeGlyph = 28.dp
private const val STRENGTH_SEGMENTS = 4
private const val CHEVRON_OPEN_DEGREES = 180f

@Composable
private fun AuthColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.authEdge, vertical = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun AuthTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        style = SheshTheme.type.authTitle,
        color = SheshTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun AuthSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.widthIn(max = 320.dp),
        style = SheshTheme.type.authSubtitle,
        color = SheshTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.fillMaxWidth(),
        style = SheshTheme.type.fieldLabel,
        color = SheshTheme.colors.textMuted,
    )
}

@Composable
private fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md)) {
        FieldLabel(text = label)
        content()
    }
}

@Composable
private fun AnnouncedError(text: String, modifier: Modifier = Modifier) {
    InlineMessage(text = text, modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun StrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val level = when (strength) {
        PasswordStrength.EMPTY -> 0
        PasswordStrength.WEAK -> 1
        PasswordStrength.FAIR -> 2
        PasswordStrength.GOOD -> 3
        PasswordStrength.STRONG -> 4
    }
    val levelColor = when (strength) {
        PasswordStrength.EMPTY -> colors.track
        PasswordStrength.WEAK -> colors.danger
        PasswordStrength.FAIR -> colors.warning
        PasswordStrength.GOOD -> colors.warning
        PasswordStrength.STRONG -> colors.success
    }
    val label = when (strength) {
        PasswordStrength.EMPTY -> null
        PasswordStrength.WEAK -> stringResource(R.string.create_strength_weak)
        PasswordStrength.FAIR -> stringResource(R.string.create_strength_fair)
        PasswordStrength.GOOD -> stringResource(R.string.create_strength_good)
        PasswordStrength.STRONG -> stringResource(R.string.create_strength_strong)
    }
    val spoken = label?.let { stringResource(R.string.create_strength_a11y, it) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                if (spoken != null) {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
            },
        horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(STRENGTH_SEGMENTS) { index ->
                val segmentColor by animateColorAsState(
                    targetValue = if (index < level) levelColor else colors.track,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(StrengthSegmentHeight)
                        .clip(StrengthSegmentShape)
                        .background(segmentColor),
                )
            }
        }
        Text(
            text = label.orEmpty(),
            modifier = Modifier.widthIn(min = StrengthHintMinWidth),
            style = SheshTheme.type.buttonMini,
            color = if (strength == PasswordStrength.WEAK) colors.danger else colors.textSecondary,
            textAlign = TextAlign.End,
        )
    }
}
