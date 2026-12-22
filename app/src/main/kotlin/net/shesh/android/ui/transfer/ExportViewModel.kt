package net.shesh.android.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.core.CodesLock
import net.shesh.android.core.ExportFile
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.Reauth
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.core.VaultState
import net.shesh.android.core.accessRevocations
import net.shesh.android.ui.app.Authenticate
import net.shesh.android.ui.app.launchCore

data class ExportUiState(
    val format: ExportFormat = ExportFormat.AEGIS_ENCRYPTED,
    val acknowledged: Boolean = false,
    val filePassword: String = "",
    val masterPassword: String = "",
    val shortcutAvailable: Boolean = false,
    val forbidden: Boolean = false,
    val codesLock: CodesLock = CodesLock.NONE,
    val file: ExportFile? = null,
    val saved: Boolean = false,
    val busy: Boolean = false,
    val errorCode: String? = null,
) {
    val locked: Boolean get() = codesLock != CodesLock.NONE
    val needsFilePassword: Boolean get() = format == ExportFormat.AEGIS_ENCRYPTED
    val canExport: Boolean get() = acknowledged && !busy && !forbidden && !locked &&
        (!needsFilePassword || filePassword.length >= MIN_FILE_PASSWORD)

    companion object {
        const val MIN_FILE_PASSWORD = 8
    }
}

class ExportViewModel(private val core: SheshCore) : ViewModel() {
    private val local = MutableStateFlow(ExportUiState())
    private var pending: ExportFile? = null

    val state: StateFlow<ExportUiState> = combine(local, core.policy, core.snapshot, core.shortcut) { ui, policy, snapshot, shortcut ->
        ui.copy(
            forbidden = policy?.forbidExport == true,
            codesLock = snapshot?.codesLock ?: CodesLock.NONE,
            shortcutAvailable = shortcut == ShortcutState.ON,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ExportUiState())

    fun onFormatChange(value: ExportFormat) = local.update { it.copy(format = value, errorCode = null) }
    fun onAcknowledgedChange(value: Boolean) = local.update { it.copy(acknowledged = value) }
    fun onFilePasswordChange(value: String) = local.update { it.copy(filePassword = value, errorCode = null) }
    fun onMasterPasswordChange(value: String) = local.update { it.copy(masterPassword = value, errorCode = null) }

    fun exportWithPassword() = run { Reauth.Password(local.value.masterPassword) }
    fun exportWithShortcut(authenticate: Authenticate) = run { authenticate(core.shortcutCipher())?.let(Reauth::Shortcut) }
    init {
        viewModelScope.launch {
            core.vaultState.collect { if (it != VaultState.UNLOCKED) forget() }
        }
        viewModelScope.launch { core.accessRevocations().collect { forget() } }
    }

    fun startSaving(): ExportFile? {
        val file = local.value.file ?: return null
        pending = file
        local.update { it.copy(file = null) }
        return file
    }

    fun takePending(): ExportFile? = pending.also { pending = null }

    fun onWriting() = local.update { it.copy(busy = true) }

    fun onWritten(outcome: ExportOutcome) = local.update {
        when (outcome) {
            ExportOutcome.SAVED -> ExportUiState(saved = true)
            ExportOutcome.NOT_SAVED -> it.copy(file = null, busy = false, saved = false)
            ExportOutcome.FAILED -> it.copy(file = null, busy = false, saved = false, errorCode = PARTIAL_FILE_LEFT_ERROR)
        }
    }

    private fun forget() {
        pending = null
        local.update { ExportUiState() }
    }

    fun clearSaved() = local.update { it.copy(saved = false) }

    private fun run(reauth: suspend () -> Reauth?) = launchCore(::setBusy, ::setError) {
        val proof = reauth() ?: return@launchCore
        val ui = state.value
        val file = core.export(ui.format, ui.filePassword.takeIf { ui.needsFilePassword }, proof)
        local.update { it.copy(file = file, masterPassword = "") }
    }

    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }
    private fun setError(code: String) = local.update { it.copy(errorCode = code) }

    companion object {
        const val PARTIAL_FILE_LEFT_ERROR = "export_partial_file_left"
    }
}
