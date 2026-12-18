package net.shesh.android.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.components.bottomDivider
import net.shesh.android.ui.theme.SheshTheme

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
    val colors = SheshTheme.colors
    Box(
        modifier = modifier
            .background(colors.bgSecondary)
            .background(colors.accentBg)
            .bottomDivider(colors.accentLight)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.preview_banner),
            style = SheshTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}
