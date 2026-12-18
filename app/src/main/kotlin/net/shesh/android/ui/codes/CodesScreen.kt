package net.shesh.android.ui.codes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.BulkAction

data class CodesActions(
    val onCopy: (CodeRow) -> Unit,
    val onCardAction: (CodeRow, CardAction) -> Unit,
    val onLongPress: (CodeRow) -> Unit,
    val onToggleSelected: (CodeRow) -> Unit,
    val onSelectAll: () -> Unit,
    val onStopSelecting: () -> Unit,
    val onStartSelecting: () -> Unit,
    val onBulk: (BulkAction, String?) -> Unit,
    val onConfirmBulk: () -> Unit,
    val onCancelBulk: () -> Unit,
    val onDismissBulkResult: () -> Unit,
    val onLoadPhones: () -> Unit,
    val onAdd: () -> Unit,
    val onToggleSearch: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onFilter: (CodesFilter) -> Unit,
    val onSetCollectionsHidden: (Boolean) -> Unit,
    val onManageFolders: () -> Unit,
    val onRefresh: () -> Unit,
    val onLock: () -> Unit,
    val onSettings: () -> Unit,
    val onReconnect: () -> Unit,
    val onConnect: () -> Unit,
    val onRetryLocked: () -> Unit,
    val onDismissCopied: () -> Unit,
    val onDismissError: () -> Unit,
)

@Composable
fun CodesScreen(
    state: CodesUiState,
    actions: CodesActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

data class AddCodeActions(
    val onScan: () -> Unit,
    val onPickImage: () -> Unit,
    val onPasteLink: () -> Unit,
    val onTypeIn: () -> Unit,
    val onImport: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun AddCodeSheet(
    actions: AddCodeActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
