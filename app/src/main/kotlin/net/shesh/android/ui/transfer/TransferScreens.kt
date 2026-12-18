package net.shesh.android.ui.transfer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.ImportSource

data class ImportActions(
    val onSource: (ImportSource) -> Unit,
    val onPickFile: () -> Unit,
    val onPickImage: () -> Unit,
    val onPastedChange: (String) -> Unit,
    val onUsePasted: () -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onSubmitPassword: () -> Unit,
    val onToggleItem: (Int) -> Unit,
    val onSelectAll: (Boolean) -> Unit,
    val onSkipDuplicatesChange: (Boolean) -> Unit,
    val onImport: () -> Unit,
    val onBack: () -> Unit,
    val onDone: () -> Unit,
)

@Composable
fun ImportScreen(
    state: ImportUiState,
    actions: ImportActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

data class ExportActions(
    val onFormatChange: (ExportFormat) -> Unit,
    val onAcknowledgedChange: (Boolean) -> Unit,
    val onFilePasswordChange: (String) -> Unit,
    val onMasterPasswordChange: (String) -> Unit,
    val onExportWithPassword: () -> Unit,
    val onExportWithShortcut: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ExportScreen(
    state: ExportUiState,
    actions: ExportActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
