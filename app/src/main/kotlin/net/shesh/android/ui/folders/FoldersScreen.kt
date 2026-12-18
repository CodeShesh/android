package net.shesh.android.ui.folders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.Folder

data class FoldersActions(
    val onCreate: () -> Unit,
    val onRename: (Folder) -> Unit,
    val onDelete: (Folder) -> Unit,
    val onNameChange: (String) -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun FoldersScreen(
    state: FoldersUiState,
    actions: FoldersActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
