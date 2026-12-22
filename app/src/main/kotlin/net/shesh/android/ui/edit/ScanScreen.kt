package net.shesh.android.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.LinkButton
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.icons.SetupIcons
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

enum class ScanState { NEEDS_PERMISSION, DENIED, SCANNING, UNAVAILABLE }

data class ScanActions(
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onPickImage: () -> Unit,
    val onTypeIn: () -> Unit,
    val onBack: () -> Unit,
)

private const val SCAN_BACKDROP_ALPHA = 1f
private const val SCAN_FRAME_FILL_ALPHA = 0.05f
private const val SCAN_ACTION_FILL_ALPHA = 0.14f
private val ScanFrameMaxSize = 260.dp
private val ScanCornerLength = 34.dp
private val ScanCornerRadius = 16.dp
private val ScanCornerStroke = 3.dp
private val ScanActionGlyph = 18.dp

@Composable
fun ScanScreen(
    state: ScanState,
    actions: ScanActions,
    modifier: Modifier = Modifier,
    camera: @Composable (Modifier) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SheshTheme.colors.page)
            .navigationBarsPadding(),
    ) {
        NavigationHeader(
            title = stringResource(R.string.add_scan),
            backLabel = stringResource(R.string.nav_codes),
            onBack = actions.onBack,
        )
        when (state) {
            ScanState.NEEDS_PERMISSION -> ScanNotice(
                icon = SetupIcons.Camera,
                title = stringResource(R.string.scan_permission_title),
                description = stringResource(R.string.scan_permission_text),
                actionLabel = stringResource(R.string.scan_permission_allow),
                onAction = actions.onRequestPermission,
                onTypeIn = actions.onTypeIn,
            )
            ScanState.DENIED -> ScanNotice(
                icon = SheshIcons.AlertTriangle,
                title = stringResource(R.string.scan_denied_title),
                description = stringResource(R.string.scan_denied_text),
                actionLabel = stringResource(R.string.scan_open_settings),
                onAction = actions.onOpenSettings,
                onTypeIn = actions.onTypeIn,
            )
            ScanState.SCANNING -> ScanSurface(onTypeIn = actions.onTypeIn, camera = camera)
            ScanState.UNAVAILABLE -> ScanNotice(
                icon = SheshIcons.AlertTriangle,
                title = stringResource(R.string.scan_unavailable_title),
                description = stringResource(R.string.scan_unavailable_text),
                actionLabel = stringResource(R.string.add_image),
                onAction = actions.onPickImage,
                onTypeIn = actions.onTypeIn,
            )
        }
    }
}

@Composable
private fun ColumnScope.ScanNotice(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    onTypeIn: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = SheshTheme.spacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            icon = icon,
            title = title,
            description = description,
            actionLabel = actionLabel,
            onAction = onAction,
        )
        LinkButton(
            text = stringResource(R.string.add_manual),
            onClick = onTypeIn,
            icon = SetupIcons.Keyboard,
        )
    }
}

@Composable
private fun ColumnScope.ScanSurface(onTypeIn: () -> Unit, camera: @Composable (Modifier) -> Unit) {
    val colors = SheshTheme.colors
    val frameColor = colors.accentText
    val frameFill = colors.onAccent.copy(alpha = SCAN_FRAME_FILL_ALPHA)
    val frameDescription = stringResource(R.string.scan_frame_a11y)
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(colors.dim.copy(alpha = SCAN_BACKDROP_ALPHA))
            .verticalScroll(rememberScrollState())
            .padding(SheshTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = ScanFrameMaxSize)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(SheshTheme.shapes.group)
                .background(frameFill)
                .drawWithContent {
                    drawContent()
                    drawScanCorners(frameColor)
                }
                .semantics { contentDescription = frameDescription },
        ) {
            camera(Modifier.fillMaxSize())
        }
        Text(
            text = stringResource(R.string.scan_hint),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = SheshTheme.type.bodySmall,
            color = colors.onAccent,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier
                .clip(SheshTheme.shapes.pill)
                .background(colors.onAccent.copy(alpha = SCAN_ACTION_FILL_ALPHA))
                .clickable(role = Role.Button, onClick = onTypeIn)
                .heightIn(min = SheshTheme.spacing.touchTarget)
                .padding(horizontal = 18.dp, vertical = SheshTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = SetupIcons.Keyboard,
                contentDescription = null,
                modifier = Modifier.size(ScanActionGlyph),
                tint = colors.onAccent,
            )
            Text(
                text = stringResource(R.string.add_manual),
                style = SheshTheme.type.textButton,
                color = colors.onAccent,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun DrawScope.drawScanCorners(color: Color) {
    val stroke = ScanCornerStroke.toPx()
    val inset = stroke / 2f
    val radius = ScanCornerRadius.toPx()
    val length = ScanCornerLength.toPx()
    val corners = listOf(
        Offset(inset, inset) to Offset(1f, 1f),
        Offset(size.width - inset, inset) to Offset(-1f, 1f),
        Offset(inset, size.height - inset) to Offset(1f, -1f),
        Offset(size.width - inset, size.height - inset) to Offset(-1f, -1f),
    )
    corners.forEach { (origin, direction) ->
        val path = Path().apply {
            moveTo(origin.x, origin.y + direction.y * length)
            lineTo(origin.x, origin.y + direction.y * radius)
            quadraticTo(origin.x, origin.y, origin.x + direction.x * radius, origin.y)
            lineTo(origin.x + direction.x * length, origin.y)
        }
        drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}
