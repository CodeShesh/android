package net.shesh.android.ui.phones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.core.Code
import net.shesh.android.core.Phone
import net.shesh.android.core.PhoneSelection
import net.shesh.android.core.SheshCore
import net.shesh.android.ui.app.launchCore

enum class PhoneCodesMode { ALL, NONE, CHOSEN }

sealed interface PhoneDialog {
    data object None : PhoneDialog
    data class Codes(val phone: Phone, val mode: PhoneCodesMode, val chosen: Set<String>) : PhoneDialog
    data class SetPin(val phone: Phone, val pin: String, val password: String) : PhoneDialog
    data class RevealPin(val phone: Phone, val password: String) : PhoneDialog
}

data class PhonesUiState(
    val phones: List<Phone> = emptyList(),
    val accountCodes: List<Code> = emptyList(),
    val maxPhones: Int? = null,
    val dialog: PhoneDialog = PhoneDialog.None,
    val revealedPin: Pair<String, String>? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val errorCode: String? = null,
)

class PhonesViewModel(private val core: SheshCore) : ViewModel() {
    private val _state = MutableStateFlow(PhonesUiState())
    val state: StateFlow<PhonesUiState> = _state.asStateFlow()
    private var hidePin: Job? = null

    init {
        viewModelScope.launch { core.accountUnlinked.filterNotNull().collect { _state.value = PhonesUiState() } }
        viewModelScope.launch {
            core.link.map { it?.email to it?.serverUrl }.distinctUntilChanged().drop(1).collect { _state.value = PhonesUiState() }
        }
    }

    fun load() = launchCore({ b -> _state.update { it.copy(loading = b) } }, ::setError) {
        val phones = core.phones()
        val info = core.accountInfo()
        _state.update {
            it.copy(
                phones = phones,
                maxPhones = info.phonesMax,
                accountCodes = core.snapshot.value?.codes.orEmpty().filter { c -> c.onAccount },
                errorCode = null,
            )
        }
    }

    fun editCodes(phone: Phone) = _state.update {
        val mode = when {
            phone.codeIds == null -> PhoneCodesMode.ALL
            phone.codeIds.isEmpty() && phone.codesNotOnThisPhone.isEmpty() -> PhoneCodesMode.NONE
            else -> PhoneCodesMode.CHOSEN
        }
        it.copy(dialog = PhoneDialog.Codes(phone, mode, phone.codeIds.orEmpty().toSet()), errorCode = null)
    }

    fun onCodesModeChange(mode: PhoneCodesMode) = updateDialog<PhoneDialog.Codes> { it.copy(mode = mode) }
    fun toggleCode(id: String) = updateDialog<PhoneDialog.Codes> {
        it.copy(chosen = if (id in it.chosen) it.chosen - id else it.chosen + id)
    }

    fun startSetPin(phone: Phone) = _state.update { it.copy(dialog = PhoneDialog.SetPin(phone, "", ""), errorCode = null) }
    fun onPinChange(value: String) = updateDialog<PhoneDialog.SetPin> { it.copy(pin = value.filter(Char::isDigit)) }
    fun startRevealPin(phone: Phone) = _state.update { it.copy(dialog = PhoneDialog.RevealPin(phone, ""), errorCode = null) }
    fun onPasswordChange(value: String) = _state.update {
        it.copy(
            dialog = when (val d = it.dialog) {
                is PhoneDialog.SetPin -> d.copy(password = value)
                is PhoneDialog.RevealPin -> d.copy(password = value)
                else -> d
            },
            errorCode = null,
        )
    }

    fun dismiss() = _state.update { it.copy(dialog = PhoneDialog.None, errorCode = null) }

    fun confirm() = launchCore(::setBusy, ::setError) {
        val d = _state.value.dialog
        when (d) {
            is PhoneDialog.Codes -> core.setPhoneCodes(
                d.phone,
                when (d.mode) {
                    PhoneCodesMode.ALL -> PhoneSelection.All
                    PhoneCodesMode.NONE -> PhoneSelection.None
                    PhoneCodesMode.CHOSEN -> PhoneSelection.Chosen(d.chosen.toList())
                },
            )
            is PhoneDialog.SetPin -> core.setPhonePin(d.phone.id, d.pin, d.password)
            is PhoneDialog.RevealPin -> {
                val pin = core.revealPhonePin(d.phone.id, d.password)
                _state.update { it.copy(revealedPin = d.phone.id to pin) }
                hidePin?.cancel()
                hidePin = viewModelScope.launch {
                    delay(PIN_VISIBLE_MILLIS)
                    _state.update { it.copy(revealedPin = null) }
                }
            }
            PhoneDialog.None -> Unit
        }
        _state.update { it.copy(dialog = PhoneDialog.None) }
        if (d is PhoneDialog.Codes || d is PhoneDialog.SetPin) _state.update { it.copy(phones = core.phones()) }
    }

    fun hidePin() = _state.update { it.copy(revealedPin = null) }

    private inline fun <reified T : PhoneDialog> updateDialog(crossinline change: (T) -> T) = _state.update {
        val d = it.dialog
        if (d is T) it.copy(dialog = change(d)) else it
    }

    private fun setBusy(busy: Boolean) = _state.update { it.copy(busy = busy) }
    private fun setError(code: String) = _state.update { it.copy(errorCode = code) }

    companion object {
        const val PIN_VISIBLE_MILLIS = 30_000L
    }
}
