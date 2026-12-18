package net.shesh.android.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice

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
    val onThemeChange: (ThemeChoice) -> Unit,
    val onLanguageChange: (LanguageChoice) -> Unit,
    val onAnalyticsChange: (Boolean) -> Unit,
    val onCrashReportsChange: (Boolean) -> Unit,
    val onPolicy: () -> Unit,
    val onAbout: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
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
    Box(modifier.fillMaxSize())
}

@Composable
fun PolicyScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

@Composable
fun AboutScreen(
    state: SettingsUiState,
    scenarios: List<FakeScenario>,
    onScenario: (FakeScenario) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
