package net.shesh.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun SheshTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}
