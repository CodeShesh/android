package net.shesh.android.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.core.CoreException
import net.shesh.android.core.LinkProgress
import net.shesh.android.core.SheshCore

enum class ConnectStep { FORM, WAITING, APPROVED, EXPIRED, ACCOUNT_MISMATCH, OFFLINE }

data class ConnectUiState(
    val serverUrl: String = "",
    val showAdvanced: Boolean = false,
    val step: ConnectStep = ConnectStep.FORM,
    val approvalUrl: String? = null,
    val errorCode: String? = null,
)

class ConnectViewModel(private val core: SheshCore) : ViewModel() {
    private val _state = MutableStateFlow(ConnectUiState())
    val state: StateFlow<ConnectUiState> = _state.asStateFlow()
    private var polling: Job? = null

    fun onServerUrlChange(value: String) = _state.update { it.copy(serverUrl = value, errorCode = null) }

    fun toggleAdvanced() = _state.update { it.copy(showAdvanced = !it.showAdvanced) }

    fun start() {
        polling?.cancel()
        polling = viewModelScope.launch {
            try {
                val url = core.linkStart(_state.value.serverUrl.trim().ifEmpty { null })
                _state.update { it.copy(step = ConnectStep.WAITING, approvalUrl = url, errorCode = null) }
                while (true) {
                    val step = when (core.linkPoll()) {
                        LinkProgress.Waiting -> null
                        LinkProgress.Approved -> ConnectStep.APPROVED
                        LinkProgress.Expired -> ConnectStep.EXPIRED
                        LinkProgress.AccountMismatch -> ConnectStep.ACCOUNT_MISMATCH
                        LinkProgress.Offline -> ConnectStep.OFFLINE
                    }
                    if (step != null) {
                        _state.update { it.copy(step = step) }
                        if (step == ConnectStep.APPROVED) core.syncNow()
                        break
                    }
                }
            } catch (e: CoreException) {
                _state.update { it.copy(step = ConnectStep.FORM, errorCode = e.code) }
            }
        }
    }

    fun cancel() {
        polling?.cancel()
        viewModelScope.launch { core.linkCancel() }
        _state.update { it.copy(step = ConnectStep.FORM, approvalUrl = null) }
    }

    fun reset() = _state.update { ConnectUiState(serverUrl = it.serverUrl, showAdvanced = it.showAdvanced) }
}
