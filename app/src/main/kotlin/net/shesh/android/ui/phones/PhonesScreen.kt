package net.shesh.android.ui.phones

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.shesh.android.core.Phone

data class PhonesActions(
    val onEditCodes: (Phone) -> Unit,
    val onCodesModeChange: (PhoneCodesMode) -> Unit,
    val onToggleCode: (String) -> Unit,
    val onSetPin: (Phone) -> Unit,
    val onPinChange: (String) -> Unit,
    val onRevealPin: (Phone) -> Unit,
    val onHidePin: () -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
fun PhonesScreen(
    state: PhonesUiState,
    actions: PhonesActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}
