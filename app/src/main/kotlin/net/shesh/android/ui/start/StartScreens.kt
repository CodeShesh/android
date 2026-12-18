package net.shesh.android.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
    Box(modifier.fillMaxSize())
}

@Composable
fun WelcomeScreen(
    onConnect: () -> Unit,
    onUseLocally: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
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
    Box(modifier.fillMaxSize())
}
