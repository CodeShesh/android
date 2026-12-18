package net.shesh.android.ui.start

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice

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

@Composable
fun UnlockScreen(
    state: UnlockUiState,
    actions: UnlockActions,
    appearance: AppearancePickers,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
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
