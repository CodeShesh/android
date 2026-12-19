package net.shesh.android.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.account.AccountSync
import net.shesh.android.account.LinkState
import net.shesh.android.core.CoreException
import net.shesh.android.core.PolicyStatus

enum class ConnectStep { FORM, WAITING, APPROVED, EXPIRED, ACCOUNT_MISMATCH, ACCOUNT_UNKNOWN }

data class ConnectUiState(
    val serverUrl: String = "",
    val showAdvanced: Boolean = false,
    val step: ConnectStep = ConnectStep.FORM,
    val approvalUrl: String? = null,
    val offline: Boolean = false,
    val busy: Boolean = false,
    val linkRequired: Boolean = false,
    val errorCode: String? = null,
)

class ConnectViewModel(
    private val accountSync: AccountSync,
    relinkServerUrl: String?,
    policy: StateFlow<PolicyStatus?>,
) : ViewModel() {
    private val form = MutableStateFlow(ConnectUiState(serverUrl = relinkServerUrl.orEmpty(), showAdvanced = relinkServerUrl != null))

    val state: StateFlow<ConnectUiState> = combine(form, accountSync.linkState, policy) { local, link, rules ->
        when (link) {
            LinkState.Idle -> local
            is LinkState.Waiting -> local.copy(step = ConnectStep.WAITING, approvalUrl = link.connectUrl, offline = link.offline)
            LinkState.Approved -> local.copy(step = ConnectStep.APPROVED)
            is LinkState.Ended -> when (link.code) {
                AccountSync.LINK_EXPIRED -> local.copy(step = ConnectStep.EXPIRED)
                AccountSync.LINK_ACCOUNT_MISMATCH -> local.copy(step = ConnectStep.ACCOUNT_MISMATCH)
                else -> local.copy(errorCode = link.code)
            }
        }.let { shown ->
            val unknown = shown.errorCode == AccountSync.LINK_ACCOUNT_UNKNOWN
            shown.copy(
                step = if (unknown) ConnectStep.ACCOUNT_UNKNOWN else shown.step,
                errorCode = shown.errorCode.takeUnless { unknown },
                linkRequired = rules?.requireAccountLink == true,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, form.value)

    fun onServerUrlChange(value: String) = form.update { it.copy(serverUrl = value, errorCode = null) }

    fun toggleAdvanced() = form.update { it.copy(showAdvanced = !it.showAdvanced) }

    fun start(onApprovalUrl: (String) -> Unit = {}) {
        if (form.value.busy) return
        accountSync.acknowledgeLink()
        form.update { it.copy(busy = true, errorCode = null) }
        viewModelScope.launch {
            try {
                onApprovalUrl(accountSync.startLink(form.value.serverUrl.trim().ifEmpty { null }))
            } catch (e: CoreException) {
                form.update { it.copy(errorCode = e.code) }
            } finally {
                form.update { it.copy(busy = false) }
            }
        }
    }

    fun cancel() = accountSync.cancelLink()

    fun reset() {
        accountSync.acknowledgeLink()
        form.update { ConnectUiState(serverUrl = it.serverUrl, showAdvanced = it.showAdvanced) }
    }
}
