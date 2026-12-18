package net.shesh.android.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InfoDialog
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.bottomDivider
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.start.AuthBackground
import net.shesh.android.ui.theme.SheshTheme

private val WallCardMaxWidth = 340.dp
private val WallCardElevation = 24.dp
private val WallIconTile = 56.dp
private val WallIconGlyph = 28.dp

@Composable
fun UpdateRequiredWall(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.card
    AuthBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = WallCardMaxWidth)
                    .fillMaxWidth()
                    .shadow(WallCardElevation, shape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)
                    .clip(shape)
                    .background(colors.bgSecondary)
                    .border(1.dp, colors.border, shape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(WallIconTile)
                        .clip(SheshTheme.shapes.dialogIcon)
                        .background(colors.dangerBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SheshIcons.AlertTriangle,
                        contentDescription = null,
                        modifier = Modifier.size(WallIconGlyph),
                        tint = colors.danger,
                    )
                }
                Text(
                    text = stringResource(R.string.wall_update_title),
                    modifier = Modifier.semantics { heading() },
                    style = SheshTheme.type.dialogTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.wall_update_text),
                    style = SheshTheme.type.dialogText,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                PrimaryButton(
                    text = stringResource(R.string.common_close),
                    onClick = onClose,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun UnlinkedByServerDialog(onDismiss: () -> Unit) {
    InfoDialog(
        text = stringResource(R.string.wall_unlinked_text),
        onDismiss = onDismiss,
        title = stringResource(R.string.wall_unlinked_title),
        icon = SheshIcons.Power,
    )
}

@Composable
fun CrashConsentDialog(onSend: () -> Unit, onDontSend: () -> Unit) {
    SheshDialog(
        onDismissRequest = {},
        title = stringResource(R.string.wall_crash_title),
        text = stringResource(R.string.wall_crash_text),
        icon = SheshIcons.Info,
        dismissible = false,
        content = {
            Text(
                text = stringResource(R.string.wall_crash_remembered),
                style = SheshTheme.type.hint,
                color = SheshTheme.colors.textMuted,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        GhostButton(
            text = stringResource(R.string.wall_crash_dont_send),
            onClick = onDontSend,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = stringResource(R.string.wall_crash_send),
            onClick = onSend,
            modifier = Modifier.weight(1f),
        )
    }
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
