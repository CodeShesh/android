package net.shesh.android.ui.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import net.shesh.android.core.Folder
import net.shesh.android.core.SheshCore
import net.shesh.android.ui.app.launchCore

sealed interface FolderDialog {
    data object None : FolderDialog
    data class Create(val name: String) : FolderDialog
    data class Rename(val folder: Folder, val name: String) : FolderDialog
    data class ConfirmDelete(val folder: Folder) : FolderDialog
}

data class FolderRow(val folder: Folder, val codeCount: Int)

data class FoldersUiState(
    val folders: List<FolderRow> = emptyList(),
    val dialog: FolderDialog = FolderDialog.None,
    val busy: Boolean = false,
    val errorCode: String? = null,
)

class FoldersViewModel(private val core: SheshCore) : ViewModel() {
    private val local = MutableStateFlow(FoldersUiState())

    val state: StateFlow<FoldersUiState> = combine(local, core.snapshot) { ui, snapshot ->
        val codes = snapshot?.codes.orEmpty()
        ui.copy(folders = snapshot?.folders.orEmpty().sortedBy { it.name.lowercase() }.map { folder ->
            FolderRow(folder, codes.count { folder.id in it.folderIds })
        })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FoldersUiState())

    fun startCreate() = local.update { it.copy(dialog = FolderDialog.Create(""), errorCode = null) }
    fun startRename(folder: Folder) = local.update { it.copy(dialog = FolderDialog.Rename(folder, folder.name), errorCode = null) }
    fun startDelete(folder: Folder) = local.update { it.copy(dialog = FolderDialog.ConfirmDelete(folder), errorCode = null) }
    fun dismiss() = local.update { it.copy(dialog = FolderDialog.None, errorCode = null) }

    fun onNameChange(value: String) = local.update {
        it.copy(
            dialog = when (val d = it.dialog) {
                is FolderDialog.Create -> d.copy(name = value)
                is FolderDialog.Rename -> d.copy(name = value)
                else -> d
            },
            errorCode = null,
        )
    }

    fun confirm() = launchCore(::setBusy, ::setError) {
        when (val d = local.value.dialog) {
            is FolderDialog.Create -> core.addFolder(d.name)
            is FolderDialog.Rename -> core.renameFolder(d.folder.id, d.name)
            is FolderDialog.ConfirmDelete -> core.deleteFolder(d.folder.id)
            FolderDialog.None -> Unit
        }
        local.update { it.copy(dialog = FolderDialog.None) }
    }

    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }
    private fun setError(code: String) = local.update { it.copy(errorCode = code) }
}
