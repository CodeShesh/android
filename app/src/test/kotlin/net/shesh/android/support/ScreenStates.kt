package net.shesh.android.support

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import net.shesh.android.core.CodeValue
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.ui.codes.CardAction
import net.shesh.android.ui.codes.CodeRow
import net.shesh.android.ui.codes.CodesActions
import net.shesh.android.ui.codes.CodesUiState
import net.shesh.android.ui.codes.CodesViewModel

const val CURRENT_DIGITS = "12345678"
const val NEXT_DIGITS = "87654321"
const val SECONDS_LEFT = 20

fun codesStateFrom(core: FakeCore, labels: Set<String>? = null): CodesUiState {
    val snapshot = requireNotNull(core.snapshot.value)
    val linked = core.link.value != null
    val shown = snapshot.codes.filter { labels == null || it.label in labels }
    return CodesUiState(
        rows = shown.map { code ->
            CodeRow(
                code = code,
                value = CodeValue(CURRENT_DIGITS.take(code.digits), NEXT_DIGITS.take(code.digits), SECONDS_LEFT, code.period),
                actions = CodesViewModel.actionsFor(code, linked),
                collectionNames = emptyList(),
            )
        },
        folders = snapshot.folders,
        collections = snapshot.collections,
        linked = linked,
        quota = snapshot.quota,
        totalCodes = shown.size,
    )
}

fun recordingCodesActions(onCardAction: (CodeRow, CardAction) -> Unit = { _, _ -> }) = CodesActions(
    onCopy = {},
    onCardAction = onCardAction,
    onCopySelected = {},
    onEditSelected = {},
    onLongPress = {},
    onToggleSelected = {},
    onSelectAll = {},
    onStopSelecting = {},
    onStartSelecting = {},
    onBulk = { _, _ -> },
    onConfirmBulk = {},
    onCancelBulk = {},
    onDismissBulkResult = {},
    onLoadPhones = {},
    onAdd = {},
    onToggleSearch = {},
    onQueryChange = {},
    onFilter = {},
    onSetCollectionsHidden = {},
    onManageFolders = {},
    onRefresh = {},
    onLock = {},
    onSettings = {},
    onReconnect = {},
    onConnect = {},
    onRetryLocked = {},
    onDismissCopied = {},
    onDismissError = {},
)

@Composable
fun WithFontScale(fontScale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
}
