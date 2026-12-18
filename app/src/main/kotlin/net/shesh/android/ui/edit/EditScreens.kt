package net.shesh.android.ui.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.OtpAlgorithm

data class CodeEditActions(
    val onLabelChange: (String) -> Unit,
    val onAccountChange: (String) -> Unit,
    val onSecretChange: (String) -> Unit,
    val onPasteSecret: () -> Unit,
    val onAlgorithmChange: (OtpAlgorithm) -> Unit,
    val onDigitsChange: (Int) -> Unit,
    val onPeriodChange: (Int) -> Unit,
    val onToggleAdvanced: () -> Unit,
    val onOpenLogoPicker: () -> Unit,
    val onCloseLogoPicker: () -> Unit,
    val onLogoChange: (String?) -> Unit,
    val onToggleFolder: (String) -> Unit,
    val onStartNewFolder: () -> Unit,
    val onNewFolderNameChange: (String) -> Unit,
    val onCreateFolder: () -> Unit,
    val onCancelNewFolder: () -> Unit,
    val onTogglePhone: (String) -> Unit,
    val onSyncForPhones: () -> Unit,
    val onSave: () -> Unit,
    val onRequestDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onCancelDelete: () -> Unit,
    val onRequestReveal: () -> Unit,
    val onReauthPasswordChange: (String) -> Unit,
    val onReauthWithPassword: () -> Unit,
    val onReauthWithShortcut: () -> Unit,
    val onCancelReauth: () -> Unit,
    val onHideSecret: () -> Unit,
    val onDismissError: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun CodeEditScreen(
    state: CodeFormUiState,
    actions: CodeEditActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

enum class ScanState { NEEDS_PERMISSION, DENIED, SCANNING }

data class ScanActions(
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onTypeIn: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ScanScreen(
    state: ScanState,
    actions: ScanActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

data class PasteLinkActions(
    val onLinkChange: (String) -> Unit,
    val onPasteFromClipboard: () -> Unit,
    val onContinue: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun PasteLinkSheet(
    link: String,
    errorCode: String?,
    actions: PasteLinkActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
