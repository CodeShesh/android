package net.shesh.android.ui.codes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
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
import net.shesh.android.ui.components.BrandHeader
import net.shesh.android.ui.components.BrandTile
import net.shesh.android.ui.components.ChoiceCard
import net.shesh.android.ui.components.CodeCard
import net.shesh.android.ui.components.ConfirmDialog
import net.shesh.android.ui.components.CountBadge
import net.shesh.android.ui.components.DashedNote
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.FilterPill
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InfoDialog
import net.shesh.android.ui.components.MenuHeader
import net.shesh.android.ui.components.MenuItem
import net.shesh.android.ui.components.MenuSeparator
import net.shesh.android.ui.components.MiniButton
import net.shesh.android.ui.components.PillButton
import net.shesh.android.ui.components.SearchField
import net.shesh.android.ui.components.SheetHeader
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshIconButton
import net.shesh.android.ui.components.SheshToastHost
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.ToolbarButton
import net.shesh.android.ui.components.TouchTarget
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.bottomDivider
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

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

private const val INLINE_CARD_MIN_WIDTH = 400f
private const val LARGE_TEXT_SCALE = 1.3f
private const val FOLDER_KEY = "folder:"
private const val COLLECTION_KEY = "collection:"
private const val EMPTY_QUERY = ""
private val ListEdge = 10.dp
private val FabClearance = 96.dp
private val BulkBarClearance = 190.dp
private val ToastClearance = 88.dp
private val BarElevation = 16.dp
private val ChipDot = 7.dp
private val ChipSpinner = 10.dp
private val SearchRowButton = 48.dp

private enum class BulkMenu { FOLDERS, PHONES }

private enum class SyncChipState { LOCAL, SYNCED, SYNCING, OFFLINE, ERROR, REAUTH }

@Composable
fun CodesScreen(
    state: CodesUiState,
    actions: CodesActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val focusManager = LocalFocusManager.current
    var menuCodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var bulkMenu by rememberSaveable { mutableStateOf<BulkMenu?>(null) }

    BackHandler(enabled = state.searchOpen && !state.selecting) {
        focusManager.clearFocus()
        actions.onToggleSearch()
    }
    BackHandler(enabled = state.selecting) { actions.onStopSelecting() }
    LaunchedEffect(state.selecting, state.linked) {
        if (state.selecting && state.linked) actions.onLoadPhones()
        if (!state.selecting) bulkMenu = null
    }

    val navigationInset = if (state.linked) {
        0.dp
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
    val locked = state.codesLock != CodesLock.NONE
    val bulkResult = state.bulkResult
    val toastMessage = when {
        state.copiedCodeId != null -> stringResource(R.string.codes_copied)
        bulkResult != null -> bulkResultText(bulkResult)
        else -> null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val stacked = maxWidth.value / fontScale < INLINE_CARD_MIN_WIDTH
        val largeText = fontScale > LARGE_TEXT_SCALE
        Column(modifier = Modifier.fillMaxSize()) {
            CodesHeader(state = state, actions = actions, largeText = largeText)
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
                        bottomPadding = navigationInset + if (state.selecting) BulkBarClearance else FabClearance,
                        onOpenMenu = { menuCodeId = it },
                    )
                }
            }
        }
        if (!state.selecting && !locked) {
            AddFab(
                contentDescription = stringResource(R.string.codes_add),
                onClick = actions.onAdd,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 18.dp + navigationInset),
            )
        }
        if (state.selecting) {
            BulkBar(
                state = state,
                actions = actions,
                onOpenMenu = { bulkMenu = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp + navigationInset),
            )
        }
        SheshToastHost(
            message = toastMessage,
            onDismiss = {
                if (state.copiedCodeId != null) actions.onDismissCopied() else actions.onDismissBulkResult()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = ToastClearance + navigationInset),
        )
    }

    val menuRow = menuCodeId?.let { id -> state.rows.firstOrNull { it.code.id == id } }
    if (menuRow != null && !state.selecting) {
        CardMenuSheet(
            row = menuRow,
            onDismiss = { menuCodeId = null },
            onAction = { action ->
                menuCodeId = null
                actions.onCardAction(menuRow, action)
            },
        )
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
    largeText: Boolean,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgPrimary)
            .bottomDivider(colors.border)
            .padding(start = 14.dp, end = 14.dp, top = 8.dp),
    ) {
        if (largeText) {
            BrandHeader(modifier = Modifier.padding(top = 4.dp))
            SyncControls(state = state, actions = actions)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandHeader(modifier = Modifier.weight(1f))
                SyncControls(state = state, actions = actions)
            }
        }
        SearchRow(state = state, actions = actions)
        FilterRow(state = state, actions = actions)
    }
}

@Composable
private fun SyncControls(
    state: CodesUiState,
    actions: CodesActions,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SyncChip(state = state, actions = actions)
        if (!state.linked) {
            PillButton(text = stringResource(R.string.sync_connect), onClick = actions.onConnect)
        }
    }
}

@Composable
private fun SyncChip(
    state: CodesUiState,
    actions: CodesActions,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val chip = when {
        !state.linked -> SyncChipState.LOCAL
        state.needsReauth -> SyncChipState.REAUTH
        else -> when (state.syncStatus) {
            SyncStatus.SYNCING -> SyncChipState.SYNCING
            SyncStatus.OFFLINE -> SyncChipState.OFFLINE
            SyncStatus.ERROR -> SyncChipState.ERROR
            SyncStatus.SYNCED, SyncStatus.IDLE -> SyncChipState.SYNCED
        }
    }
    val label = stringResource(
        when (chip) {
            SyncChipState.LOCAL -> R.string.sync_local
            SyncChipState.SYNCED -> R.string.sync_synced
            SyncChipState.SYNCING -> R.string.sync_syncing
            SyncChipState.OFFLINE -> R.string.sync_offline
            SyncChipState.ERROR -> R.string.sync_error
            SyncChipState.REAUTH -> R.string.sync_reauth
        },
    )
    val contentColor = when (chip) {
        SyncChipState.SYNCED -> colors.success
        SyncChipState.ERROR, SyncChipState.REAUTH -> colors.warning
        SyncChipState.OFFLINE -> colors.textMuted
        SyncChipState.LOCAL, SyncChipState.SYNCING -> colors.textSecondary
    }
    val borderColor = when (chip) {
        SyncChipState.SYNCED -> colors.successBg
        SyncChipState.ERROR, SyncChipState.REAUTH -> colors.warningBorder
        else -> colors.border
    }
    val onClick = when (chip) {
        SyncChipState.LOCAL -> actions.onConnect
        SyncChipState.REAUTH -> actions.onReconnect
        else -> actions.onRefresh
    }
    TouchTarget(onClick = onClick) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(colors.bgCard)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (chip) {
                SyncChipState.SYNCING -> Spinner(color = colors.accentLight, trackColor = colors.border, size = ChipSpinner)
                SyncChipState.OFFLINE -> Box(
                    modifier = Modifier
                        .size(ChipDot)
                        .border(1.5.dp, colors.textMuted, SheshTheme.shapes.circle),
                )
                else -> Box(
                    modifier = Modifier
                        .size(ChipDot)
                        .clip(SheshTheme.shapes.circle)
                        .background(if (chip == SyncChipState.LOCAL) colors.textMuted else contentColor),
                )
            }
            Text(text = label, style = SheshTheme.type.chip, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.codes_search),
            modifier = Modifier.weight(1f),
            showClear = state.searchOpen || state.query.isNotEmpty(),
            onClear = {
                focusManager.clearFocus()
                if (state.searchOpen) actions.onToggleSearch() else actions.onQueryChange(EMPTY_QUERY)
            },
            onSearch = { focusManager.clearFocus() },
            interactionSource = source,
        )
        SheshIconButton(
            icon = SheshIcons.Lock,
            contentDescription = stringResource(R.string.codes_lock_vault),
            onClick = actions.onLock,
            visualSize = SearchRowButton,
        )
        SheshIconButton(
            icon = SheshIcons.SelectMultiple,
            contentDescription = stringResource(R.string.codes_select_mode),
            onClick = if (state.selecting) actions.onStopSelecting else actions.onStartSelecting,
            active = state.selecting,
            visualSize = SearchRowButton,
        )
        SheshIconButton(
            icon = SheshIcons.Settings,
            contentDescription = stringResource(R.string.codes_settings),
            onClick = actions.onSettings,
            visualSize = SearchRowButton,
        )
    }
}

@Composable
private fun FilterRow(
    state: CodesUiState,
    actions: CodesActions,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
    onOpenMenu: (String) -> Unit,
) {
    val colors = SheshTheme.colors
    val quota = state.quota
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ListEdge, end = ListEdge, top = ListEdge, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.needsReauth) {
            item {
                Banner(
                    text = stringResource(R.string.codes_reauth_text),
                    tone = BannerTone.WARNING,
                    title = stringResource(R.string.sync_reauth),
                    actionLabel = stringResource(R.string.codes_reauth_action),
                    onAction = actions.onReconnect,
                )
            }
        }
        if (state.atCodeLimit && quota != null) {
            item {
                Banner(text = stringResource(R.string.codes_limit_reached, quota.max), tone = BannerTone.WARNING)
            }
        }
        state.errorCode?.let { code ->
            item {
                Banner(text = stringResource(ErrorText.of(code)), tone = BannerTone.ERROR, onDismiss = actions.onDismissError)
            }
        }
        if (state.filter is CodesFilter.InCollection) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = SheshIcons.Building,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = colors.accentLight,
                    )
                    Text(
                        text = stringResource(R.string.codes_org_collection_hint),
                        style = SheshTheme.type.chip,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        when {
            state.rows.isNotEmpty() -> items(state.rows, key = { it.code.id }) { row ->
                CodeRowCard(
                    row = row,
                    state = state,
                    actions = actions,
                    stacked = stacked,
                    onOpenMenu = { onOpenMenu(row.code.id) },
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
                DashedNote(
                    text = stringResource(R.string.codes_folder_empty),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
            }
        }
        if (quota != null && !state.atCodeLimit && state.rows.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.codes_quota_usage, quota.used, quota.max),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    style = SheshTheme.type.cardAccount,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun cardActionIcon(action: CardAction): ImageVector = when (action) {
    CardAction.COPY -> SheshIcons.Copy
    CardAction.SELECT -> SheshIcons.SelectMultiple
    CardAction.EDIT -> SheshIcons.Edit
    CardAction.ASSIGN_PHONES -> SheshIcons.Phone
    CardAction.DELETE -> SheshIcons.Trash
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
private fun CodeRowCard(
    row: CodeRow,
    state: CodesUiState,
    actions: CodesActions,
    stacked: Boolean,
    onOpenMenu: () -> Unit,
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
    CodeCard(
        label = code.label,
        account = code.account,
        logo = code.logo,
        code = row.value?.current,
        nextCode = row.value?.next,
        secondsLeft = row.value?.secondsLeft ?: code.period,
        period = row.value?.period ?: code.period,
        onClick = { if (state.selecting) actions.onToggleSelected(row) else actions.onCopy(row) },
        onLongClick = onLongClick,
        onMenuClick = onOpenMenu,
        menuContentDescription = stringResource(R.string.a11y_code_menu, code.label),
        clickLabel = stringResource(if (state.selecting) R.string.menu_select else R.string.menu_copy_code),
        longClickLabel = stringResource(R.string.menu_select),
        stacked = stacked,
        selecting = state.selecting,
        selected = code.id in state.selected,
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
            icon = SheshIcons.Wifi,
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
                        color = SheshTheme.colors.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )
    }
}

@Composable
private fun BulkBar(
    state: CodesUiState,
    actions: CodesActions,
    onOpenMenu: (BulkMenu) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.card
    val count = state.selected.size
    val usable = count > 0 && !state.busy
    val phonesUsable = state.linked && state.phones.any { !it.isDisabled }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(BarElevation, shape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(colors.bgSecondary)
            .border(1.dp, colors.borderHover, shape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CountBadge(count = count)
            Text(
                text = pluralStringResource(R.plurals.codes_bulk_selected, count, count),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.bulkButton,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MiniButton(text = stringResource(R.string.codes_bulk_select_all), onClick = actions.onSelectAll)
            MiniButton(text = stringResource(R.string.codes_bulk_done), onClick = actions.onStopSelecting)
        }
        Row(
            modifier = Modifier.padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarButton(
                text = stringResource(R.string.codes_bulk_folders),
                icon = SheshIcons.Folder,
                onClick = { onOpenMenu(BulkMenu.FOLDERS) },
                modifier = Modifier.weight(1f),
                enabled = usable,
                opensMenu = true,
            )
            if (phonesUsable) {
                ToolbarButton(
                    text = stringResource(R.string.codes_bulk_phones),
                    icon = SheshIcons.Phone,
                    onClick = { onOpenMenu(BulkMenu.PHONES) },
                    modifier = Modifier.weight(1f),
                    enabled = usable,
                    opensMenu = true,
                )
            }
            ToolbarButton(
                text = stringResource(R.string.codes_bulk_delete),
                icon = SheshIcons.Trash,
                onClick = { actions.onBulk(BulkAction.DELETE, null) },
                modifier = Modifier.weight(1f),
                enabled = usable,
                danger = true,
            )
        }
    }
}

@Composable
private fun CardMenuSheet(
    row: CodeRow,
    onDismiss: () -> Unit,
    onAction: (CardAction) -> Unit,
) {
    val colors = SheshTheme.colors
    val code = row.code
    val sharedBy = code.sharedBy
    SheshBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandTile(logo = code.logo, label = code.label)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = code.label, style = SheshTheme.type.dialogTitle, color = colors.textPrimary)
                if (code.account.isNotBlank()) {
                    Text(text = code.account.bidiIsolated(), style = SheshTheme.type.caption, color = colors.textSecondary)
                }
            }
        }
        code.syncErrorCode?.let { error ->
            Banner(
                text = stringResource(ErrorText.of(error)),
                tone = BannerTone.WARNING,
                title = stringResource(R.string.sync_error),
            )
        }
        if (code.isShared) {
            Banner(
                text = if (sharedBy != null) {
                    stringResource(R.string.codes_org_badge_explained_named, sharedBy)
                } else {
                    stringResource(R.string.codes_org_badge_explained)
                },
                icon = SheshIcons.Building,
            )
        }
        row.actions.forEach { action ->
            if (action == CardAction.DELETE) MenuSeparator()
            MenuItem(
                label = cardActionLabel(action, code.isShared),
                icon = cardActionIcon(action),
                onClick = { onAction(action) },
                danger = action == CardAction.DELETE,
            )
        }
    }
}

@Composable
private fun BulkFoldersSheet(
    state: CodesUiState,
    onDismiss: () -> Unit,
    onBulk: (BulkAction, String?) -> Unit,
) {
    SheshBottomSheet(onDismissRequest = onDismiss) {
        if (state.folders.isEmpty()) {
            MenuHeader(text = stringResource(R.string.codes_bulk_folders_none))
        } else {
            MenuHeader(text = stringResource(R.string.codes_bulk_folders_assign))
            state.folders.forEach { folder ->
                MenuItem(
                    label = folder.name,
                    icon = SheshIcons.Folder,
                    onClick = { onBulk(BulkAction.ADD_TO_FOLDER, folder.id) },
                )
            }
            MenuSeparator()
        }
        MenuItem(
            label = stringResource(R.string.codes_bulk_folders_remove),
            icon = SheshIcons.Trash,
            onClick = { onBulk(BulkAction.CLEAR_FOLDERS, null) },
            danger = true,
        )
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
        MenuHeader(text = stringResource(R.string.codes_bulk_phones_attach))
        phones.forEach { phone ->
            MenuItem(
                label = phone.number.ltrIsolated(),
                icon = SheshIcons.Phone,
                onClick = { onBulk(BulkAction.ASSIGN_PHONE, phone.id) },
                hint = if (phone.codeIds == null) stringResource(R.string.codes_bulk_phone_all_hint) else null,
            )
        }
        MenuSeparator()
        MenuHeader(text = stringResource(R.string.codes_bulk_phones_detach))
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
                    if (preview.syncedToTrash > 0) R.plurals.codes_bulk_delete_confirm_synced else R.plurals.codes_bulk_delete_confirm,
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
        SheetHeader(
            title = stringResource(R.string.add_title),
            icon = SheshIcons.Plus,
            description = stringResource(R.string.add_desc),
        )
        ChoiceCard(
            icon = SheshIcons.Scan,
            title = stringResource(R.string.add_scan),
            description = stringResource(R.string.add_scan_desc),
            onClick = actions.onScan,
            badge = stringResource(R.string.add_recommended),
        )
        ChoiceCard(
            icon = SheshIcons.Image,
            title = stringResource(R.string.add_image),
            description = stringResource(R.string.add_image_desc),
            onClick = actions.onPickImage,
        )
        ChoiceCard(
            icon = SheshIcons.Clipboard,
            title = stringResource(R.string.add_paste_link),
            description = stringResource(R.string.add_paste_link_desc),
            onClick = actions.onPasteLink,
        )
        ChoiceCard(
            icon = SheshIcons.Edit,
            title = stringResource(R.string.add_manual),
            description = stringResource(R.string.add_manual_desc),
            onClick = actions.onTypeIn,
        )
        ChoiceCard(
            icon = SheshIcons.Download,
            title = stringResource(R.string.add_import),
            description = stringResource(R.string.add_import_desc),
            onClick = actions.onImport,
        )
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}
