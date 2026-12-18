package net.shesh.android.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import net.shesh.android.core.CodesLock
import net.shesh.android.core.ExportFile
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.ui.app.launchCore

data class ExportUiState(
    val format: ExportFormat = ExportFormat.AEGIS_ENCRYPTED,
    val acknowledged: Boolean = false,
    val filePassword: String = "",
    val masterPassword: String = "",
    val shortcutAvailable: Boolean = false,
    val forbidden: Boolean = false,
    val locked: Boolean = false,
    val file: ExportFile? = null,
    val busy: Boolean = false,
    val errorCode: String? = null,
) {
    val needsFilePassword: Boolean get() = format == ExportFormat.AEGIS_ENCRYPTED
    val canExport: Boolean get() = acknowledged && !busy && !forbidden && !locked &&
        (!needsFilePassword || filePassword.length >= MIN_FILE_PASSWORD)

    companion object {
        const val MIN_FILE_PASSWORD = 8
    }
}

class ExportViewModel(private val core: SheshCore) : ViewModel() {
    private val local = MutableStateFlow(ExportUiState())

    val state: StateFlow<ExportUiState> = combine(local, core.policy, core.snapshot, core.shortcut) { ui, policy, snapshot, shortcut ->
        ui.copy(
            forbidden = policy?.forbidExport == true,
            locked = (snapshot?.codesLock ?: CodesLock.NONE) != CodesLock.NONE,
            shortcutAvailable = shortcut == ShortcutState.ON,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ExportUiState())

    fun onFormatChange(value: ExportFormat) = local.update { it.copy(format = value, errorCode = null) }
    fun onAcknowledgedChange(value: Boolean) = local.update { it.copy(acknowledged = value) }
    fun onFilePasswordChange(value: String) = local.update { it.copy(filePassword = value, errorCode = null) }
    fun onMasterPasswordChange(value: String) = local.update { it.copy(masterPassword = value, errorCode = null) }

    fun exportWithPassword() = run { core.verifyMasterPassword(local.value.masterPassword) }
    fun exportWithShortcut() = run { }
    fun onSaved() = local.update { ExportUiState() }
    fun onFileError(code: String) = setError(code)

    private fun run(check: suspend () -> Unit) = launchCore(::setBusy, ::setError) {
        check()
        val ui = state.value
        val file = core.export(ui.format, ui.filePassword.takeIf { ui.needsFilePassword })
        local.update { it.copy(file = file, masterPassword = "") }
    }

    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }
    private fun setError(code: String) = local.update { it.copy(errorCode = code) }
}
