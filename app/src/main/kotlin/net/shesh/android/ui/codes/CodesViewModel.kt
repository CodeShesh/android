package net.shesh.android.ui.codes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.BulkAction
import net.shesh.android.core.BulkPreview
import net.shesh.android.core.BulkResult
import net.shesh.android.core.Code
import net.shesh.android.core.CodeValue
import net.shesh.android.core.CodesLock
import net.shesh.android.core.Folder
import net.shesh.android.core.OrgCollection
import net.shesh.android.core.Phone
import net.shesh.android.core.Quota
import net.shesh.android.account.AccountSync
import net.shesh.android.core.SheshCore
import net.shesh.android.core.SyncStatus
import net.shesh.android.settings.AppPreferences
import net.shesh.android.ui.app.launchCore

enum class CardAction { COPY, SELECT, EDIT, ASSIGN_PHONES, DELETE }

sealed interface CodesFilter {
    data object All : CodesFilter
    data class InFolder(val id: String) : CodesFilter
    data class InCollection(val id: String) : CodesFilter
}

data class CodeRow(
    val code: Code,
    val value: CodeValue?,
    val actions: List<CardAction>,
    val collectionNames: List<String>,
)

data class PendingBulk(val preview: BulkPreview, val ids: List<String>, val targetId: String?)

data class CodesUiState(
    val rows: List<CodeRow> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val collections: List<OrgCollection> = emptyList(),
    val collectionsHidden: Boolean = false,
    val filter: CodesFilter = CodesFilter.All,
    val query: String = "",
    val searchOpen: Boolean = false,
    val selecting: Boolean = false,
    val selected: Set<String> = emptySet(),
    val selectedCode: CodeRow? = null,
    val linked: Boolean = false,
    val needsReauth: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val codesLock: CodesLock = CodesLock.NONE,
    val quota: Quota? = null,
    val phones: List<Phone> = emptyList(),
    val pendingBulk: PendingBulk? = null,
    val bulkResult: BulkResult? = null,
    val copiedCodeId: String? = null,
    val busy: Boolean = false,
    val errorCode: String? = null,
    val totalCodes: Int = 0,
) {
    val atCodeLimit: Boolean get() = quota?.let { it.left <= 0 } == true
}

class CodesViewModel(
    private val core: SheshCore,
    private val accountSync: AccountSync,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val local = MutableStateFlow(CodesUiState())
    private val values = MutableStateFlow<Map<String, CodeValue>>(emptyMap())

    val state: StateFlow<CodesUiState> = combine(
        local,
        core.snapshot,
        core.link,
        core.syncStatus,
        combine(values, preferences.hiddenCollectionAccounts) { v, hidden -> v to hidden },
    ) { ui, snapshot, link, sync, (vals, hiddenAccounts) ->
        val linked = link != null
        val hidden = link?.email?.let { it in hiddenAccounts } == true
        val codes = snapshot?.codes.orEmpty()
        val collectionNames = snapshot?.collections.orEmpty().associate { it.id to it.name }
        val visible = codes
            .filter { matches(it, ui.filter) }
            .filter { ui.query.isBlank() || it.label.contains(ui.query, true) || it.account.contains(ui.query, true) }
        val rowOf = { code: Code ->
            CodeRow(
                code = code,
                value = vals[code.id],
                actions = actionsFor(code, linked),
                collectionNames = if (hidden) emptyList() else code.collectionIds.mapNotNull(collectionNames::get),
            )
        }
        val selected = ui.selected intersect codes.mapTo(mutableSetOf()) { it.id }
        val onlySelectedId = selected.singleOrNull()
        ui.copy(
            rows = visible.map(rowOf),
            selected = selected,
            selectedCode = codes.firstOrNull { it.id == onlySelectedId }?.let(rowOf),
            folders = snapshot?.folders.orEmpty(),
            collections = if (hidden) emptyList() else snapshot?.collections.orEmpty(),
            collectionsHidden = hidden,
            linked = linked,
            needsReauth = link?.needsReauth == true,
            syncStatus = sync,
            codesLock = snapshot?.codesLock ?: CodesLock.NONE,
            quota = snapshot?.quota,
            phones = if (linked) ui.phones else emptyList(),
            totalCodes = codes.size,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, local.value)

    init {
        viewModelScope.launch {
            core.link.map { it?.email to it?.serverUrl }.distinctUntilChanged().drop(1).collect { local.update { it.copy(phones = emptyList()) } }
        }
        viewModelScope.launch {
            while (isActive) {
                values.value = core.codeValues()
                delay(TICK_MILLIS)
            }
        }
    }

    fun onQueryChange(value: String) = local.update { it.copy(query = value) }

    fun toggleSearch() = local.update { it.copy(searchOpen = !it.searchOpen, query = if (it.searchOpen) "" else it.query) }

    fun selectFilter(filter: CodesFilter) = local.update { it.copy(filter = filter) }

    fun setCollectionsHidden(hidden: Boolean) {
        core.link.value?.email?.let { preferences.setCollectionsHidden(it, hidden) }
        if (hidden && state.value.filter is CodesFilter.InCollection) selectFilter(CodesFilter.All)
    }

    fun onCopied(codeId: String) {
        local.update { it.copy(copiedCodeId = codeId) }
        core.track(AnalyticsEvent.CODE_COPIED)
    }

    fun clearCopied() = local.update { it.copy(copiedCodeId = null) }

    fun startSelecting(codeId: String? = null) = local.update {
        it.copy(selecting = true, selected = codeId?.let(::setOf) ?: emptySet())
    }

    fun toggleSelected(codeId: String) = local.update {
        it.copy(selected = if (codeId in it.selected) it.selected - codeId else it.selected + codeId)
    }

    fun selectAll() = local.update { ui -> ui.copy(selected = state.value.rows.map { it.code.id }.toSet()) }

    fun stopSelecting() = local.update { it.copy(selecting = false, selected = emptySet()) }

    fun refresh() = launchCore(::setBusy, ::setError) { accountSync.syncNow() }

    fun loadPhones() = launchCore(::setBusy, ::setError) {
        val phones = core.phones()
        local.update { it.copy(phones = phones) }
    }

    fun requestBulk(action: BulkAction, targetId: String? = null, ids: List<String> = state.value.selected.toList()) =
        launchCore(::setBusy, ::setError) {
            val preview = core.bulkPreview(action, ids, targetId)
            val needsConfirm = action == BulkAction.DELETE || preview.notOnAccountSkipped > 0
            if (needsConfirm) {
                local.update { it.copy(pendingBulk = PendingBulk(preview, ids, targetId)) }
            } else {
                apply(action, ids, targetId)
            }
        }

    fun confirmBulk() {
        val pending = local.value.pendingBulk ?: return
        local.update { it.copy(pendingBulk = null) }
        launchCore(::setBusy, ::setError) { apply(pending.preview.action, pending.ids, pending.targetId) }
    }

    fun cancelBulk() = local.update { it.copy(pendingBulk = null) }

    fun clearBulkResult() = local.update { it.copy(bulkResult = null) }

    fun clearError() = local.update { it.copy(errorCode = null) }

    private suspend fun apply(action: BulkAction, ids: List<String>, targetId: String?) {
        val result = core.bulkApply(action, ids, targetId)
        local.update { it.copy(bulkResult = result, selecting = false, selected = emptySet()) }
    }

    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }

    private fun setError(code: String) = local.update { it.copy(errorCode = code) }

    companion object {
        const val TICK_MILLIS = 1_000L

        fun actionsFor(code: Code, linked: Boolean): List<CardAction> = buildList {
            add(CardAction.COPY)
            add(CardAction.SELECT)
            add(CardAction.EDIT)
            if (linked) add(CardAction.ASSIGN_PHONES)
            if (!code.isShared) add(CardAction.DELETE)
        }

        private fun matches(code: Code, filter: CodesFilter): Boolean = when (filter) {
            CodesFilter.All -> true
            is CodesFilter.InFolder -> filter.id in code.folderIds
            is CodesFilter.InCollection -> filter.id in code.collectionIds
        }
    }
}
