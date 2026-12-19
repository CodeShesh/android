package net.shesh.android.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.account.AccountSync
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.Device
import net.shesh.android.core.DisconnectPreview
import net.shesh.android.core.DisconnectResult
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.PolicyStatus
import net.shesh.android.core.SheshCore
import net.shesh.android.core.SyncStatus
import net.shesh.android.core.VaultState
import net.shesh.android.ui.app.launchCore

data class AccountUiState(
    val link: LinkInfo? = null,
    val info: AccountInfo? = null,
    val devices: List<Device> = emptyList(),
    val policy: PolicyStatus? = null,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val confirmRevoke: Device? = null,
    val disconnectPreview: DisconnectPreview? = null,
    val disconnectChanged: Boolean = false,
    val disconnected: DisconnectResult.Disconnected? = null,
    val connectAfterDisconnect: Boolean = false,
    val busy: Boolean = false,
    val loadErrorCode: String? = null,
    val errorCode: String? = null,
)

class AccountViewModel(private val core: SheshCore, private val accountSync: AccountSync) : ViewModel() {
    private val local = MutableStateFlow(AccountUiState())

    init {
        viewModelScope.launch { core.accountUnlinked.filterNotNull().collect { local.value = AccountUiState() } }
        viewModelScope.launch { core.vaultState.filter { it != VaultState.UNLOCKED }.collect { local.value = AccountUiState() } }
    }

    val state: StateFlow<AccountUiState> = combine(local, core.link, core.policy, core.syncStatus) { ui, link, policy, sync ->
        ui.copy(link = link, policy = policy, syncStatus = sync)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AccountUiState())

    fun load(): Job {
        local.update { it.copy(loadErrorCode = null) }
        return launchCore({}, { code -> local.update { it.copy(loadErrorCode = code) } }) {
            val info = core.accountInfo()
            val devices = core.devices()
            local.update { it.copy(info = info, devices = devices) }
        }
    }

    fun syncNow() = launchCore(::setBusy, ::setError) {
        accountSync.syncNow()
        val info = core.accountInfo()
        local.update { it.copy(info = info) }
    }

    fun requestRevoke(device: Device) = local.update { it.copy(confirmRevoke = device, errorCode = null) }
    fun cancelRevoke() = local.update { it.copy(confirmRevoke = null) }
    fun confirmRevoke() {
        val device = local.value.confirmRevoke ?: return
        local.update { it.copy(confirmRevoke = null) }
        launchCore(::setBusy, ::setError) {
            core.revokeDevice(device.id)
            local.update { it.copy(devices = core.devices()) }
        }
    }

    fun requestDisconnect(thenConnect: Boolean = false) = launchCore(::setBusy, ::setError) {
        val preview = core.disconnectPreview()
        local.update { it.copy(disconnectPreview = preview, disconnectChanged = false, connectAfterDisconnect = thenConnect, errorCode = null) }
    }

    fun cancelDisconnect() = local.update { it.copy(disconnectPreview = null, disconnectChanged = false, connectAfterDisconnect = false) }

    fun confirmDisconnect() {
        val accepted = local.value.disconnectPreview ?: return
        local.update { it.copy(disconnectPreview = null, disconnectChanged = false) }
        launchCore(::setBusy, ::setError) {
            when (val result = core.disconnect(accepted)) {
                is DisconnectResult.Changed -> local.update { it.copy(disconnectPreview = result.preview, disconnectChanged = true) }
                is DisconnectResult.Disconnected -> local.update { it.copy(disconnected = result, info = null, devices = emptyList()) }
            }
        }
    }

    fun clearDisconnectResult() = local.update { it.copy(disconnected = null, connectAfterDisconnect = false) }
    fun clearError() = local.update { it.copy(errorCode = null) }

    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }
    private fun setError(code: String) = local.update { it.copy(errorCode = code) }
}
