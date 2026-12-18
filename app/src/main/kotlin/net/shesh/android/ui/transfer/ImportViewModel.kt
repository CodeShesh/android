package net.shesh.android.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.core.ImportPreview
import net.shesh.android.core.ImportResult
import net.shesh.android.core.ImportSource
import net.shesh.android.core.Quota
import net.shesh.android.core.SheshCore
import net.shesh.android.core.VaultState
import net.shesh.android.ui.app.launchCore

enum class ImportStep { SOURCE, INPUT, PASSWORD, PREVIEW, DONE }

enum class ImportInput { FILE, IMAGE, PASTE }

data class ImportUiState(
    val step: ImportStep = ImportStep.SOURCE,
    val source: ImportSource? = null,
    val pasted: String = "",
    val password: String = "",
    val preview: ImportPreview? = null,
    val selected: Set<Int> = emptySet(),
    val skipDuplicates: Boolean = true,
    val quota: Quota? = null,
    val result: ImportResult? = null,
    val busy: Boolean = false,
    val errorCode: String? = null,
    private val content: ByteArray = ByteArray(0),
    private val fileName: String = "",
) {
    val selectedCount: Int get() = preview?.items.orEmpty().count { it.index in selected }
    val overQuota: Int get() = quota?.let { (selectedCount - it.left).coerceAtLeast(0) } ?: 0
    internal val bytes: ByteArray get() = content
    internal val name: String get() = fileName
    internal fun withContent(bytes: ByteArray, name: String) = copy(content = bytes, fileName = name)
}

class ImportViewModel(private val core: SheshCore) : ViewModel() {
    private val _state = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            core.vaultState.collect { if (it != VaultState.UNLOCKED) reset() }
        }
    }

    fun chooseSource(source: ImportSource) = _state.update { it.copy(source = source, step = ImportStep.INPUT, errorCode = null) }
    fun onPastedChange(value: String) = _state.update { it.copy(pasted = value, errorCode = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, errorCode = null) }
    fun usePasted() = load(_state.value.pasted.toByteArray(), PASTED_NAME)
    fun useFile(bytes: ByteArray, fileName: String) = load(bytes, fileName)
    fun submitPassword() = load(_state.value.bytes, _state.value.name, _state.value.password)
    fun useScan(preview: ImportPreview) = _state.update {
        ImportUiState(step = ImportStep.PREVIEW, preview = preview, selected = preview.items.map { item -> item.index }.toSet(), quota = core.snapshot.value?.quota)
    }
    fun failWith(code: String) = setError(code)

    fun toggleItem(index: Int) = _state.update {
        it.copy(selected = if (index in it.selected) it.selected - index else it.selected + index)
    }
    fun selectAll(all: Boolean) = _state.update { ui ->
        ui.copy(selected = if (all) ui.preview?.items.orEmpty().map { it.index }.toSet() else emptySet())
    }
    fun onSkipDuplicatesChange(value: Boolean) = _state.update { it.copy(skipDuplicates = value) }

    fun import() = launchCore(::setBusy, ::setError) {
        val ui = _state.value
        val batch = ui.preview?.batch ?: return@launchCore
        val result = core.importApply(batch, ui.selected.toList(), ui.skipDuplicates)
        _state.update { it.copy(result = result, step = ImportStep.DONE) }
    }

    fun back() = _state.update {
        when (it.step) {
            ImportStep.INPUT -> it.copy(step = ImportStep.SOURCE)
            ImportStep.PASSWORD, ImportStep.PREVIEW ->
                if (it.source == null) ImportUiState() else it.copy(step = ImportStep.INPUT, preview = null)
            else -> it
        }
    }

    fun reset() = _state.update { ImportUiState() }

    private fun load(bytes: ByteArray, fileName: String, password: String? = null) = launchCore(::setBusy, ::setError) {
        val preview = core.importPreview(bytes, fileName, password)
        _state.update {
            if (preview.needsPassword) {
                it.withContent(bytes, fileName).copy(step = ImportStep.PASSWORD)
            } else {
                it.withContent(ByteArray(0), "").copy(
                    step = ImportStep.PREVIEW,
                    preview = preview,
                    selected = preview.items.map { item -> item.index }.toSet(),
                    quota = core.snapshot.value?.quota,
                )
            }
        }
    }

    private fun setBusy(busy: Boolean) = _state.update { it.copy(busy = busy) }
    private fun setError(code: String) = _state.update { it.copy(errorCode = code) }

    private companion object {
        const val PASTED_NAME = "pasted.txt"
    }
}
