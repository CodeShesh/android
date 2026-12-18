package net.shesh.android.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun UpdateRequiredWall(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize())
}

@Composable
fun UnlinkedByServerDialog(onDismiss: () -> Unit) {
}

@Composable
fun CrashConsentDialog(onSend: () -> Unit, onDontSend: () -> Unit) {
}

@Composable
fun PreviewBanner(modifier: Modifier = Modifier) {
}
