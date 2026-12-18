package net.shesh.android.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.Device

data class AccountActions(
    val onSyncNow: () -> Unit,
    val onRevoke: (Device) -> Unit,
    val onConfirmRevoke: () -> Unit,
    val onCancelRevoke: () -> Unit,
    val onDisconnect: () -> Unit,
    val onConfirmDisconnect: () -> Unit,
    val onCancelDisconnect: () -> Unit,
    val onDismissDisconnectResult: () -> Unit,
    val onPolicy: () -> Unit,
    val onReconnect: () -> Unit,
    val onRetry: () -> Unit,
    val onDismissError: () -> Unit,
)

@Composable
fun AccountScreen(
    state: AccountUiState,
    actions: AccountActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
