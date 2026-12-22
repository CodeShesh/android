package net.shesh.android.ui.codes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.core.BulkAction
import net.shesh.android.core.BulkResult
import net.shesh.android.core.CodesLock
import net.shesh.android.core.SyncStatus
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.AddFab
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.BarAction
import net.shesh.android.ui.components.BottomActionBar
import net.shesh.android.ui.components.CodeRow as CodeListRow
import net.shesh.android.ui.components.ConfirmDialog
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.FilterPill
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.InfoDialog
import net.shesh.android.ui.components.LogoMark
import net.shesh.android.ui.components.MenuHeader
import net.shesh.android.ui.components.MenuItem
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.OptionRow
import net.shesh.android.ui.components.PillButton
import net.shesh.android.ui.components.SearchField
import net.shesh.android.ui.components.SelectionTopBar
import net.shesh.android.ui.components.SheetHeadRow
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshIconButton
import net.shesh.android.ui.components.SheshToastHost
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.groupContainerColor
import net.shesh.android.ui.components.groupedItem
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class CodesActions(
    val onCopy: (CodeRow) -> Unit,
    val onCardAction: (CodeRow, CardAction) -> Unit,
    val onCopySelected: () -> Unit,
    val onEditSelected: () -> Unit,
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

private const val INLINE_CARD_MIN_WIDTH = 400f
private const val LARGE_TEXT_SCALE = 1.3f
private const val NOTES_MAX_SHARE = 0.4f
private const val FOLDER_KEY = "folder:"
private const val COLLECTION_KEY = "collection:"
private const val EMPTY_QUERY = ""
private val HeaderStartEdge = 16.dp
private val HeaderEndEdge = 4.dp
private val SearchEdge = 16.dp
private val FilterStartEdge = 8.dp
private val ListTopEdge = 4.dp
private val ListItemGap = 8.dp
private val AddButtonEdge = 16.dp
private val AddButtonLift = 20.dp
private val AddButtonClearance = 96.dp
private val SelectionListClearance = 16.dp
private val ToastLift = 16.dp
private val StatusMinHeight = 26.dp
private val LocalHeaderInlineMinWidth = 360.dp
private val StatusMark = 6.dp
private val StatusSpinner = 10.dp
private val HintGlyph = 13.dp
private val MenuHairlineInset = 48.dp

private enum class BulkMenu { FOLDERS, PHONES }

private enum class SyncLineState { SYNCED, SYNCING, OFFLINE, ERROR, REAUTH }

@Composable
fun CodesScreen(
    state: CodesUiState,
    actions: CodesActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val focusManager = LocalFocusManager.current
    var bulkMenu by rememberSaveable { mutableStateOf<BulkMenu?>(null) }

    BackHandler(enabled = state.searchOpen && !state.selecting) {
        focusManager.clearFocus()
        actions.onToggleSearch()
    }
    BackHandler(enabled = state.selecting) { actions.onStopSelecting() }
    LaunchedEffect(state.selecting, state.linked) {
        if (state.selecting && state.linked) actions.onLoadPhones()
    }
    val nothingSelected = state.selected.isEmpty()
    LaunchedEffect(nothingSelected) {
        if (nothingSelected) bulkMenu = null
    }

    val navigationInset = if (state.linked || state.selecting) {
        0.dp
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
    val locked = state.codesLock != CodesLock.NONE
    val addButtonShown = !state.selecting && !locked
    val bulkResult = state.bulkResult
    val toastMessage = when {
        state.copiedCodeId != null -> stringResource(R.string.codes_copied)
        bulkResult != null -> bulkResultText(bulkResult)
        else -> null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val stacked = maxWidth.value / fontScale < INLINE_CARD_MIN_WIDTH
        val stackedHeader = fontScale > LARGE_TEXT_SCALE || (!state.linked && maxWidth < LocalHeaderInlineMinWidth)
        val notesMaxHeight = maxHeight * NOTES_MAX_SHARE
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.selecting) {
                val count = state.selected.size
                SelectionTopBar(
                    title = pluralStringResource(R.plurals.codes_bulk_selected, count, count),
                    doneLabel = stringResource(R.string.codes_bulk_done),
                    onDone = actions.onStopSelecting,
                    selectAllLabel = stringResource(R.string.codes_bulk_select_all),
                    onSelectAll = actions.onSelectAll,
                )
            } else {
                CodesHeader(state = state, actions = actions, stacked = stackedHeader)
            }
            SearchRow(state = state, actions = actions)
            FilterRow(state = state, actions = actions)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (locked) {
                    LockedWall(
                        lock = state.codesLock,
                        busy = state.busy,
                        onRetry = actions.onRetryLocked,
                        bottomPadding = navigationInset,
                    )
                } else {
                    CodesList(
                        state = state,
                        actions = actions,
                        stacked = stacked,
                        bottomPadding = navigationInset + if (state.selecting) SelectionListClearance else AddButtonClearance,
                    )
                }
                if (addButtonShown) {
                    AddFab(
                        contentDescription = stringResource(R.string.codes_add),
                        onClick = actions.onAdd,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = AddButtonEdge, bottom = AddButtonLift + navigationInset),
                    )
                }
                SheshToastHost(
                    message = toastMessage,
                    onDismiss = {
                        if (state.copiedCodeId != null) actions.onDismissCopied() else actions.onDismissBulkResult()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            bottom = navigationInset + if (addButtonShown) AddButtonClearance else ToastLift,
                        ),
                )
            }
            if (state.selecting) {
                SelectionNotes(row = state.selectedCode, modifier = Modifier.heightIn(max = notesMaxHeight))
                BottomActionBar(actions = selectionBarActions(state = state, actions = actions, onOpenMenu = { bulkMenu = it }))
            }
        }
    }

    when (bulkMenu) {
        BulkMenu.FOLDERS -> BulkFoldersSheet(
            state = state,
            onDismiss = { bulkMenu = null },
            onBulk = { action, target ->
                bulkMenu = null
                actions.onBulk(action, target)
            },
        )
        BulkMenu.PHONES -> if (state.linked) {
            BulkPhonesSheet(
                state = state,
                onDismiss = { bulkMenu = null },
                onBulk = { action, target ->
                    bulkMenu = null
                    actions.onBulk(action, target)
                },
            )
        }
        null -> Unit
    }
    state.pendingBulk?.let { pending ->
        BulkConfirmDialog(pending = pending, onConfirm = actions.onConfirmBulk, onCancel = actions.onCancelBulk)
    }
}

@Composable
private fun CodesHeader(
    state: CodesUiState,
    actions: CodesActions,
    stacked: Boolean,
) {
    val edges = Modifier
        .fillMaxWidth()
        .padding(start = HeaderStartEdge, end = HeaderEndEdge, top = 8.dp, bottom = 2.dp)
    if (stacked) {
        Column(modifier = edges) {
            HeaderBrand(state = state, actions = actions)
            HeaderTools(actions = actions, modifier = Modifier.align(Alignment.End))
        }
    } else {
        Row(modifier = edges, verticalAlignment = Alignment.CenterVertically) {
            HeaderBrand(state = state, actions = actions, modifier = Modifier.weight(1f))
            HeaderTools(actions = actions)
        }
    }
}

@Composable
private fun HeaderBrand(
    state: CodesUiState,
    actions: CodesActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogoMark()
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.semantics { heading() },
                style = SheshTheme.type.brandName,
                color = SheshTheme.colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.linked) {
                AccountSyncLine(state = state, actions = actions)
            } else {
                LocalVaultLine(onConnect = actions.onConnect)
            }
        }
    }
}

@Composable
private fun HeaderTools(
    actions: CodesActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        SheshIconButton(
            icon = SheshIcons.Lock,
            contentDescription = stringResource(R.string.codes_lock_vault),
            onClick = actions.onLock,
        )
        SheshIconButton(
            icon = SheshIcons.SelectMultiple,
            contentDescription = stringResource(R.string.codes_select_mode),
            onClick = actions.onStartSelecting,
        )
        SheshIconButton(
            icon = SheshIcons.Settings,
            contentDescription = stringResource(R.string.codes_settings),
            onClick = actions.onSettings,
        )
    }
}

@Composable
private fun StatusLine(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(SheshTheme.shapes.search)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = StatusMinHeight),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        mark?.invoke()
        Text(text = text, style = SheshTheme.type.brandStatus, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(StatusMark)
            .clip(SheshTheme.shapes.circle)
            .background(color),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalVaultLine(onConnect: () -> Unit) {
    val colors = SheshTheme.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        StatusLine(
            text = stringResource(R.string.sync_local),
            color = colors.ink2,
            onClick = onConnect,
            mark = { StatusDot(color = colors.ink3) },
        )
        PillButton(text = stringResource(R.string.sync_connect), onClick = onConnect, filled = true, prominent = true)
    }
}

@Composable
private fun AccountSyncLine(
    state: CodesUiState,
    actions: CodesActions,
) {
    val colors = SheshTheme.colors
    val line = when {
        state.needsReauth -> SyncLineState.REAUTH
        else -> when (state.syncStatus) {
            SyncStatus.SYNCING -> SyncLineState.SYNCING
            SyncStatus.OFFLINE -> SyncLineState.OFFLINE
            SyncStatus.ERROR -> SyncLineState.ERROR
            SyncStatus.SYNCED, SyncStatus.IDLE -> SyncLineState.SYNCED
        }
    }
    val label = stringResource(
        when (line) {
            SyncLineState.SYNCED -> R.string.sync_synced
            SyncLineState.SYNCING -> R.string.sync_syncing
            SyncLineState.OFFLINE -> R.string.sync_offline
            SyncLineState.ERROR -> R.string.sync_error
            SyncLineState.REAUTH -> R.string.sync_reauth
        },
    )
    val needsAttention = line == SyncLineState.ERROR || line == SyncLineState.REAUTH
    StatusLine(
        text = label,
        color = if (needsAttention) colors.warn else colors.ink2,
        onClick = if (line == SyncLineState.REAUTH) actions.onReconnect else actions.onRefresh,
        mark = {
            when (line) {
                SyncLineState.SYNCING -> Spinner(size = StatusSpinner)
                SyncLineState.SYNCED -> StatusDot(color = colors.ok)
                SyncLineState.OFFLINE -> StatusDot(color = colors.ink3)
                SyncLineState.ERROR, SyncLineState.REAUTH -> StatusDot(color = colors.warn)
            }
        },
    )
}

@Composable
private fun SearchRow(
    state: CodesUiState,
    actions: CodesActions,
) {
    val focusManager = LocalFocusManager.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    LaunchedEffect(focused) {
        if (focused && !state.searchOpen) actions.onToggleSearch()
    }
    Box(modifier = Modifier.padding(start = SearchEdge, end = SearchEdge, top = 4.dp)) {
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.codes_search),
            modifier = Modifier.fillMaxWidth(),
            showClear = state.searchOpen || state.query.isNotEmpty(),
            onClear = {
                focusManager.clearFocus()
                if (state.searchOpen) actions.onToggleSearch() else actions.onQueryChange(EMPTY_QUERY)
            },
            onSearch = { focusManager.clearFocus() },
            interactionSource = source,
        )
    }
}

@Composable
private fun FilterRow(
    state: CodesUiState,
    actions: CodesActions,
) {
    Row(
        modifier = Modifier.padding(start = FilterStartEdge, end = HeaderEndEdge, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                FilterPill(
                    text = stringResource(R.string.codes_all_folders),
                    selected = state.filter == CodesFilter.All,
                    onClick = { actions.onFilter(CodesFilter.All) },
                )
            }
            items(state.folders, key = { FOLDER_KEY + it.id }) { folder ->
                FilterPill(
                    text = folder.name,
                    selected = state.filter == CodesFilter.InFolder(folder.id),
                    onClick = { actions.onFilter(CodesFilter.InFolder(folder.id)) },
                )
            }
            items(state.collections, key = { COLLECTION_KEY + it.id }) { collection ->
                FilterPill(
                    text = collection.name,
                    selected = state.filter == CodesFilter.InCollection(collection.id),
                    onClick = { actions.onFilter(CodesFilter.InCollection(collection.id)) },
                    organization = true,
                )
            }
        }
        if (state.collections.isNotEmpty() || state.collectionsHidden) {
            SheshIconButton(
                icon = if (state.collectionsHidden) SheshIcons.Eye else SheshIcons.EyeOff,
                contentDescription = stringResource(
                    if (state.collectionsHidden) R.string.codes_org_collections_show else R.string.codes_org_collections_hide,
                ),
                onClick = { actions.onSetCollectionsHidden(!state.collectionsHidden) },
                round = true,
            )
        }
        SheshIconButton(
            icon = SheshIcons.FolderEdit,
            contentDescription = stringResource(R.string.codes_manage_folders),
            onClick = actions.onManageFolders,
            round = true,
        )
    }
}

@Composable
private fun CodesList(
    state: CodesUiState,
    actions: CodesActions,
    stacked: Boolean,
    bottomPadding: Dp,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val groupColor = groupContainerColor()
    val groupRadius = SheshTheme.shapes.groupRadius
    val quota = state.quota
    val gapBelow = Modifier.padding(bottom = ListItemGap)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = spacing.groupMargin, end = spacing.groupMargin, top = ListTopEdge, bottom = bottomPadding),
    ) {
        if (state.needsReauth) {
            item {
                Banner(
                    text = stringResource(R.string.codes_reauth_text),
                    modifier = gapBelow,
                    tone = BannerTone.WARNING,
                    title = stringResource(R.string.sync_reauth),
                    actionLabel = stringResource(R.string.codes_reauth_action),
                    onAction = actions.onReconnect,
                )
            }
        }
        if (state.atCodeLimit && quota != null) {
            item {
                Banner(text = stringResource(R.string.codes_limit_reached, quota.max), modifier = gapBelow, tone = BannerTone.WARNING)
            }
        }
        state.errorCode?.let { code ->
            item {
                Banner(
                    text = stringResource(ErrorText.of(code)),
                    modifier = gapBelow,
                    tone = BannerTone.ERROR,
                    onDismiss = actions.onDismissError,
                )
            }
        }
        if (state.filter is CodesFilter.InCollection) {
            item {
                Row(
                    modifier = Modifier.padding(start = spacing.rowInset, end = spacing.rowInset, bottom = ListItemGap),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = SheshIcons.Building,
                        contentDescription = null,
                        modifier = Modifier.size(HintGlyph),
                        tint = colors.accentText,
                    )
                    Text(
                        text = stringResource(R.string.codes_org_collection_hint),
                        style = SheshTheme.type.caption,
                        color = colors.ink2,
                    )
                }
            }
        }
        when {
            state.rows.isNotEmpty() -> itemsIndexed(state.rows, key = { _, row -> row.code.id }) { index, row ->
                CodeListItem(
                    row = row,
                    state = state,
                    actions = actions,
                    stacked = stacked,
                    modifier = Modifier.groupedItem(index, state.rows.size, groupColor, colors.line, groupRadius, spacing.hairlineInsetCode),
                )
            }
            state.totalCodes == 0 -> item {
                EmptyState(
                    icon = SheshIcons.Lock,
                    title = stringResource(R.string.codes_empty),
                    description = stringResource(R.string.codes_empty_desc),
                    actionLabel = stringResource(R.string.codes_add),
                    actionIcon = SheshIcons.Plus,
                    onAction = actions.onAdd,
                )
            }
            state.query.isNotBlank() -> item {
                EmptyState(
                    icon = SheshIcons.Search,
                    title = stringResource(R.string.codes_search_empty),
                    description = stringResource(R.string.codes_search_empty_desc),
                )
            }
            else -> item {
                NoteBlock(text = stringResource(R.string.codes_folder_empty), icon = SheshIcons.Folder)
            }
        }
        if (quota != null && !state.atCodeLimit && state.rows.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.codes_quota_usage, quota.used, quota.max),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    style = SheshTheme.type.rowAccount,
                    color = colors.ink2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun cardActionLabel(action: CardAction, shared: Boolean): String = stringResource(
    when (action) {
        CardAction.COPY -> R.string.menu_copy_code
        CardAction.SELECT -> R.string.menu_select
        CardAction.EDIT -> if (shared) R.string.menu_arrange_in_folders else R.string.menu_edit
        CardAction.ASSIGN_PHONES -> R.string.menu_assign_phones
        CardAction.DELETE -> R.string.menu_delete
    },
)

@Composable
private fun CodeListItem(
    row: CodeRow,
    state: CodesUiState,
    actions: CodesActions,
    stacked: Boolean,
    modifier: Modifier = Modifier,
) {
    val code = row.code
    val menuActions = if (state.selecting) emptyList() else row.actions.filter { it != CardAction.COPY }
    val accessibilityActions = menuActions.map { action ->
        CustomAccessibilityAction(cardActionLabel(action, code.isShared)) {
            actions.onCardAction(row, action)
            true
        }
    }
    val organizationTag = if (code.isShared) code.sharedBy ?: stringResource(R.string.codes_org_badge) else null
    val warningTag = if (code.syncErrorCode != null) stringResource(R.string.sync_error) else null
    val onLongClick: (() -> Unit)? = if (state.selecting) null else ({ actions.onLongPress(row) })
    CodeListRow(
        label = code.label,
        account = code.account,
        logo = code.logo,
        code = row.value?.current,
        nextCode = row.value?.next,
        secondsLeft = row.value?.secondsLeft ?: code.period,
        period = row.value?.period ?: code.period,
        onClick = { if (state.selecting) actions.onToggleSelected(row) else actions.onCopy(row) },
        modifier = modifier,
        onLongClick = onLongClick,
        clickLabel = stringResource(if (state.selecting) R.string.menu_select else R.string.menu_copy_code),
        longClickLabel = stringResource(R.string.menu_select),
        stacked = stacked,
        selecting = state.selecting,
        selected = code.id in state.selected,
        copiedLabel = if (state.copiedCodeId == code.id) stringResource(R.string.codes_copied) else null,
        organizationTag = organizationTag,
        collectionNames = row.collectionNames,
        warningTag = warningTag,
        accessibilityActions = accessibilityActions,
    )
}

@Composable
private fun LockedWall(
    lock: CodesLock,
    busy: Boolean,
    onRetry: () -> Unit,
    bottomPadding: Dp,
) {
    val denied = lock == CodesLock.ACCOUNT_NOT_ACTIVE
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPadding),
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyState(
            icon = if (denied) SheshIcons.AlertTriangle else SheshIcons.Wifi,
            title = stringResource(if (denied) R.string.codes_locked_denied_title else R.string.codes_locked_title),
            description = stringResource(if (denied) R.string.codes_locked_denied_body else R.string.codes_locked_body),
            actionLabel = stringResource(if (busy) R.string.codes_locked_trying else R.string.codes_locked_retry),
            actionIcon = SheshIcons.Retry,
            actionLoading = busy,
            onAction = onRetry,
            extra = {
                if (!denied) {
                    Text(
                        text = stringResource(R.string.codes_locked_nothing_deleted),
                        style = SheshTheme.type.emptyText,
                        color = SheshTheme.colors.ink2,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )
    }
}

@Composable
private fun selectionBarActions(
    state: CodesUiState,
    actions: CodesActions,
    onOpenMenu: (BulkMenu) -> Unit,
): List<BarAction> {
    val count = state.selected.size
    val usable = count > 0 && !state.busy
    val phonesUsable = state.linked && state.phones.any { !it.isDisabled }
    val onlySelected = state.selectedCode
    return buildList {
        if (count == 1) {
            add(
                BarAction(
                    icon = SheshIcons.Copy,
                    label = stringResource(R.string.menu_copy_code),
                    onClick = actions.onCopySelected,
                    enabled = onlySelected?.value != null,
                ),
            )
            add(
                BarAction(
                    icon = SheshIcons.Edit,
                    label = stringResource(R.string.menu_edit),
                    onClick = actions.onEditSelected,
                ),
            )
        }
        add(
            BarAction(
                icon = SheshIcons.Folder,
                label = stringResource(R.string.codes_bulk_folders),
                onClick = { onOpenMenu(BulkMenu.FOLDERS) },
                enabled = usable,
            ),
        )
        if (phonesUsable) {
            add(
                BarAction(
                    icon = SheshIcons.Phone,
                    label = stringResource(R.string.codes_bulk_phones),
                    onClick = { onOpenMenu(BulkMenu.PHONES) },
                    enabled = usable,
                ),
            )
        }
        add(
            BarAction(
                icon = SheshIcons.Trash,
                label = stringResource(R.string.codes_bulk_delete),
                onClick = { actions.onBulk(BulkAction.DELETE, null) },
                enabled = usable,
                danger = true,
            ),
        )
    }
}

@Composable
private fun SelectionNotes(
    row: CodeRow?,
    modifier: Modifier = Modifier,
) {
    val code = row?.code ?: return
    val syncError = code.syncErrorCode
    if (syncError == null && !code.isShared) return
    val sharedBy = code.sharedBy
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SheshTheme.spacing.groupMargin, vertical = ListItemGap),
        verticalArrangement = Arrangement.spacedBy(ListItemGap),
    ) {
        if (syncError != null) {
            Banner(
                text = stringResource(ErrorText.of(syncError)),
                tone = BannerTone.WARNING,
                title = stringResource(R.string.sync_error),
            )
        }
        if (code.isShared) {
            NoteBlock(
                text = if (sharedBy != null) {
                    stringResource(R.string.codes_org_badge_explained_named, sharedBy)
                } else {
                    stringResource(R.string.codes_org_badge_explained)
                },
                icon = SheshIcons.Building,
            )
        }
    }
}

@Composable
private fun MenuGroup(content: @Composable () -> Unit) {
    GroupedSurface(hairlineInset = MenuHairlineInset, content = content)
}

@Composable
private fun BulkFoldersSheet(
    state: CodesUiState,
    onDismiss: () -> Unit,
    onBulk: (BulkAction, String?) -> Unit,
) {
    SheshBottomSheet(onDismissRequest = onDismiss) {
        SheetHeadRow(
            title = stringResource(R.string.codes_bulk_folders),
            cancelLabel = stringResource(R.string.common_cancel),
            onCancel = onDismiss,
        )
        if (state.folders.isEmpty()) {
            MenuHeader(text = stringResource(R.string.codes_bulk_folders_none))
        } else {
            MenuHeader(text = stringResource(R.string.codes_bulk_folders_assign))
            MenuGroup {
                state.folders.forEach { folder ->
                    MenuItem(
                        label = folder.name,
                        icon = SheshIcons.Folder,
                        onClick = { onBulk(BulkAction.ADD_TO_FOLDER, folder.id) },
                    )
                }
            }
        }
        MenuGroup {
            MenuItem(
                label = stringResource(R.string.codes_bulk_folders_remove),
                icon = SheshIcons.Trash,
                onClick = { onBulk(BulkAction.CLEAR_FOLDERS, null) },
                danger = true,
            )
        }
    }
}

@Composable
private fun BulkPhonesSheet(
    state: CodesUiState,
    onDismiss: () -> Unit,
    onBulk: (BulkAction, String?) -> Unit,
) {
    val phones = state.phones.filter { !it.isDisabled }
    SheshBottomSheet(onDismissRequest = onDismiss) {
        SheetHeadRow(
            title = stringResource(R.string.codes_bulk_phones),
            cancelLabel = stringResource(R.string.common_cancel),
            onCancel = onDismiss,
        )
        MenuHeader(text = stringResource(R.string.codes_bulk_phones_attach))
        MenuGroup {
            phones.forEach { phone ->
                MenuItem(
                    label = phone.number.ltrIsolated(),
                    icon = SheshIcons.Phone,
                    onClick = { onBulk(BulkAction.ASSIGN_PHONE, phone.id) },
                    hint = if (phone.codeIds == null) stringResource(R.string.codes_bulk_phone_all_hint) else null,
                )
            }
        }
        MenuHeader(text = stringResource(R.string.codes_bulk_phones_detach))
        MenuGroup {
            phones.forEach { phone ->
                MenuItem(
                    label = phone.number.ltrIsolated(),
                    icon = SheshIcons.Trash,
                    onClick = { onBulk(BulkAction.UNASSIGN_PHONE, phone.id) },
                    danger = true,
                )
            }
        }
    }
}

@Composable
private fun BulkConfirmDialog(
    pending: PendingBulk,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val preview = pending.preview
    if (preview.action == BulkAction.DELETE) {
        if (preview.changed == 0) {
            InfoDialog(
                text = pluralStringResource(R.plurals.codes_bulk_delete_org_only, preview.sharedSkipped, preview.sharedSkipped),
                onDismiss = onCancel,
            )
        } else {
            ConfirmDialog(
                text = pluralStringResource(
                    when {
                        preview.syncedToTrash == 0 -> R.plurals.codes_bulk_delete_confirm
                        preview.localDeletedForGood == 0 -> R.plurals.codes_bulk_delete_confirm_synced
                        else -> R.plurals.codes_bulk_delete_confirm_mixed
                    },
                    preview.changed,
                    preview.changed,
                ),
                confirmLabel = stringResource(R.string.codes_bulk_delete),
                onConfirm = onConfirm,
                onDismiss = onCancel,
                secondaryText = if (preview.sharedSkipped > 0) {
                    pluralStringResource(R.plurals.codes_bulk_delete_org_kept, preview.sharedSkipped, preview.sharedSkipped)
                } else {
                    null
                },
                danger = true,
            )
        }
    } else if (preview.changed == 0) {
        InfoDialog(text = stringResource(R.string.codes_bulk_none_synced), onDismiss = onCancel)
    } else {
        ConfirmDialog(
            text = pluralStringResource(
                R.plurals.codes_bulk_skipped_confirm,
                preview.notOnAccountSkipped,
                preview.notOnAccountSkipped,
            ),
            confirmLabel = stringResource(R.string.common_continue),
            onConfirm = onConfirm,
            onDismiss = onCancel,
        )
    }
}

@Composable
private fun bulkResultText(result: BulkResult): String = when (result.action) {
    BulkAction.DELETE -> pluralStringResource(R.plurals.codes_bulk_delete_done, result.done, result.done)
    BulkAction.ADD_TO_FOLDER -> pluralStringResource(R.plurals.codes_bulk_folder_done, result.done, result.done)
    BulkAction.CLEAR_FOLDERS -> pluralStringResource(R.plurals.codes_bulk_folders_cleared, result.done, result.done)
    BulkAction.ASSIGN_PHONE, BulkAction.UNASSIGN_PHONE ->
        if (result.skipped > 0) {
            pluralStringResource(R.plurals.codes_bulk_phone_done_skipped, result.skipped, result.skipped)
        } else {
            stringResource(R.string.codes_bulk_phone_done)
        }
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
    SheshBottomSheet(onDismissRequest = actions.onDismiss, modifier = modifier) {
        SheetHeadRow(
            title = stringResource(R.string.add_title),
            cancelLabel = stringResource(R.string.common_cancel),
            onCancel = actions.onDismiss,
        )
        Text(
            text = stringResource(R.string.add_desc),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            style = SheshTheme.type.sheetDescription,
            color = SheshTheme.colors.ink2,
            textAlign = TextAlign.Center,
        )
        GroupedSurface(hairlineInset = SheshTheme.spacing.hairlineInsetOption) {
            OptionRow(
                icon = SheshIcons.Scan,
                title = stringResource(R.string.add_scan),
                description = stringResource(R.string.add_scan_desc),
                onClick = actions.onScan,
                pill = stringResource(R.string.add_recommended),
            )
            OptionRow(
                icon = SheshIcons.Image,
                title = stringResource(R.string.add_image),
                description = stringResource(R.string.add_image_desc),
                onClick = actions.onPickImage,
            )
            OptionRow(
                icon = SheshIcons.Clipboard,
                title = stringResource(R.string.add_paste_link),
                description = stringResource(R.string.add_paste_link_desc),
                onClick = actions.onPasteLink,
            )
            OptionRow(
                icon = SheshIcons.Edit,
                title = stringResource(R.string.add_manual),
                description = stringResource(R.string.add_manual_desc),
                onClick = actions.onTypeIn,
            )
            OptionRow(
                icon = SheshIcons.Download,
                title = stringResource(R.string.add_import),
                description = stringResource(R.string.add_import_desc),
                onClick = actions.onImport,
            )
        }
    }
}
