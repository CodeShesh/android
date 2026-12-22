package net.shesh.android.ui.start

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.LinkButton
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillOption
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SegmentedToggle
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

data class UnlockActions(
    val onPasswordChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onOpenShortcut: () -> Unit,
)

private const val HEBREW_LANGUAGE = "he"
private const val HEBREW_LEGACY_LANGUAGE = "iw"
private const val STRENGTH_SEGMENTS = 4
private val AuthLogoHeight = 84.dp
private val AuthTopGap = 40.dp
private val AuthBottomGap = 24.dp
private val AppNameGap = 10.dp
private val HeadingGap = 30.dp
private val SubtitleGap = 6.dp
private val FormGap = 26.dp
private val FormSpacing = 12.dp
private val LinkGap = 6.dp
private val AuthTextMaxWidth = 320.dp
private val StrengthSegmentHeight = 5.dp
private val StrengthSegmentGap = 5.dp
private val StrengthSegmentShape = RoundedCornerShape(3.dp)
private val StrengthHintMinWidth = 44.dp

@Composable
fun shownLanguage(choice: LanguageChoice): LanguageChoice {
    if (choice != LanguageChoice.FOLLOW_ACCOUNT) return choice
    val currentLanguage = LocalConfiguration.current.locales[0].language
    return if (currentLanguage == HEBREW_LANGUAGE || currentLanguage == HEBREW_LEGACY_LANGUAGE) {
        LanguageChoice.HEBREW
    } else {
        LanguageChoice.ENGLISH
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceToggles(
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    val shownTheme = when (appearance.theme) {
        ThemeChoice.SYSTEM -> if (SheshTheme.colors.isDark) ThemeChoice.DARK else ThemeChoice.LIGHT
        else -> appearance.theme
    }
    val shownLanguage = shownLanguage(appearance.language)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SegmentedToggle(
            options = listOf(
                PillOption(LanguageChoice.HEBREW, stringResource(R.string.appearance_language_hebrew)),
                PillOption(LanguageChoice.ENGLISH, stringResource(R.string.appearance_language_english)),
            ),
            selected = shownLanguage,
            onSelect = appearance.onLanguageChange,
        )
        SegmentedToggle(
            options = listOf(
                PillOption(ThemeChoice.LIGHT, stringResource(R.string.appearance_theme_light), SheshIcons.Sun),
                PillOption(ThemeChoice.DARK, stringResource(R.string.appearance_theme_dark), SheshIcons.Moon),
            ),
            selected = shownTheme,
            onSelect = appearance.onThemeChange,
        )
    }
}

@Composable
fun AuthBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SheshTheme.colors.page),
    ) {
        content()
    }
}

@Composable
internal fun AuthPage(
    modifier: Modifier = Modifier,
    appearance: AppearancePickers? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SheshTheme.spacing
    AuthBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (appearance != null) {
                AppearanceToggles(
                    appearance = appearance,
                    modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.xs),
                )
            } else {
                Spacer(Modifier.height(spacing.touchTarget + spacing.xs * 2))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = spacing.authEdge, end = spacing.authEdge, top = AuthTopGap, bottom = AuthBottomGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

@Composable
internal fun ColumnScope.AuthHead(
    title: String,
    subtitle: String? = null,
) {
    val colors = SheshTheme.colors
    val type = SheshTheme.type
    LogoMark(size = AuthLogoHeight)
    Text(
        text = stringResource(R.string.app_name),
        modifier = Modifier.padding(top = AppNameGap),
        style = type.appName,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    Text(
        text = title,
        modifier = Modifier
            .padding(top = HeadingGap)
            .semantics { heading() },
        style = type.authHeading,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    if (subtitle != null) {
        AuthText(text = subtitle, modifier = Modifier.padding(top = SubtitleGap))
    }
}

@Composable
internal fun AuthText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.widthIn(max = AuthTextMaxWidth),
        style = SheshTheme.type.authText,
        color = SheshTheme.colors.ink2,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal fun AuthNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.widthIn(max = AuthTextMaxWidth),
        style = SheshTheme.type.caption,
        color = SheshTheme.colors.ink2,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal fun AuthForm(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .padding(top = FormGap)
            .widthIn(max = SheshTheme.spacing.contentMaxWidth)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FormSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
internal fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.rowInset),
            style = SheshTheme.type.sectionLabel,
            color = SheshTheme.colors.ink2,
        )
        content()
    }
}

@Composable
internal fun AnnouncedError(text: String, modifier: Modifier = Modifier) {
    InlineMessage(text = text, modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
fun CreateVaultScreen(
    state: CreateVaultUiState,
    actions: CreateVaultActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    val fieldColor = SheshTheme.colors.surface
    val focusManager = LocalFocusManager.current
    AuthPage(modifier = modifier, appearance = appearance) {
        AuthHead(
            title = stringResource(R.string.create_title),
            subtitle = stringResource(R.string.create_subtitle),
        )
        AuthForm {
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
                    containerColor = fieldColor,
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
                    containerColor = fieldColor,
                )
            }
            if (state.mismatch) {
                AnnouncedError(text = stringResource(R.string.create_mismatch))
            }
            NoteBlock(text = stringResource(R.string.create_warning), tone = BannerTone.WARNING)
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
    }
}

@Composable
fun WelcomeScreen(
    onConnect: () -> Unit,
    onUseLocally: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthPage(modifier = modifier) {
        AuthHead(
            title = stringResource(R.string.welcome_title),
            subtitle = stringResource(R.string.welcome_subtitle),
        )
        AuthForm {
            PrimaryButton(
                text = stringResource(R.string.welcome_connect),
                onClick = onConnect,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = stringResource(R.string.welcome_local),
                onClick = onUseLocally,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AuthNote(
            text = stringResource(R.string.welcome_hint),
            modifier = Modifier.padding(top = SheshTheme.spacing.xl),
        )
    }
}

@Composable
fun UnlockScreen(
    state: UnlockUiState,
    actions: UnlockActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    AuthPage(modifier = modifier, appearance = appearance) {
        AuthHead(
            title = stringResource(R.string.unlock_title),
            subtitle = stringResource(R.string.unlock_subtitle),
        )
        AuthForm {
            if (state.shortcut == ShortcutState.INVALIDATED) {
                NoteBlock(text = stringResource(R.string.unlock_shortcut_invalidated), tone = BannerTone.WARNING)
            }
            PasswordField(
                value = state.password,
                onValueChange = actions.onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.unlock_password_placeholder),
                enabled = !state.busy,
                isError = state.errorCode != null,
                onImeAction = actions.onSubmit,
                containerColor = SheshTheme.colors.surface,
            )
            state.errorCode?.let { code ->
                InlineMessage(text = stringResource(ErrorText.of(code)))
            }
            PrimaryButton(
                text = stringResource(if (state.busy) R.string.unlock_unlocking else R.string.unlock_submit),
                onClick = actions.onSubmit,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.password.isNotEmpty(),
                loading = state.busy,
            )
        }
        if (state.shortcut == ShortcutState.ON) {
            LinkButton(
                text = stringResource(R.string.unlock_shortcut_button),
                onClick = actions.onOpenShortcut,
                modifier = Modifier.padding(top = LinkGap),
                icon = SheshIcons.Fingerprint,
                enabled = !state.busy,
            )
        }
    }
}

@Composable
private fun StrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val level = when (strength) {
        PasswordStrength.EMPTY -> 0
        PasswordStrength.WEAK -> 1
        PasswordStrength.FAIR -> 2
        PasswordStrength.GOOD -> 3
        PasswordStrength.STRONG -> 4
    }
    val levelColor = when (strength) {
        PasswordStrength.EMPTY -> colors.fill2
        PasswordStrength.WEAK -> colors.urgent
        PasswordStrength.FAIR -> colors.warn
        PasswordStrength.GOOD -> colors.warn
        PasswordStrength.STRONG -> colors.ok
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
            .padding(horizontal = spacing.rowInset)
            .clearAndSetSemantics {
                if (spoken != null) {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
            },
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(StrengthSegmentGap)) {
            repeat(STRENGTH_SEGMENTS) { index ->
                val segmentColor by animateColorAsState(
                    targetValue = if (index < level) levelColor else colors.fill2,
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
            style = SheshTheme.type.sectionLabel,
            color = if (strength == PasswordStrength.WEAK) colors.urgent else colors.ink2,
            textAlign = TextAlign.End,
        )
    }
}
