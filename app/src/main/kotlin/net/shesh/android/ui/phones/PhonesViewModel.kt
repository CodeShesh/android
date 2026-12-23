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
import net.shesh.android.core.CoreException
import net.shesh.android.core.Phone
import net.shesh.android.core.PhoneSelection
import net.shesh.android.core.SheshCore
import net.shesh.android.ui.app.launchCore

data class PhoneCodesDraft(val all: Boolean, val codeIds: List<String>)

sealed interface PhoneDialog {
    data object None : PhoneDialog
    data class Codes(val phoneId: String) : PhoneDialog
    data class SetPin(val phone: Phone, val pin: String, val password: String) : PhoneDialog
    data class RevealPin(val phone: Phone, val password: String) : PhoneDialog
}

data class PhonesUiState(
    val phones: List<Phone> = emptyList(),
    val accountCodes: List<Code> = emptyList(),
    val maxPhones: Int? = null,
    val drafts: Map<String, PhoneCodesDraft> = emptyMap(),
    val saveErrors: Map<String, String> = emptyMap(),
    val dialog: PhoneDialog = PhoneDialog.None,
    val revealedPin: Pair<String, String>? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val loadError: String? = null,
    val errorCode: String? = null,
) {
    val working: Boolean get() = loading || busy

    fun codesOf(phone: Phone): PhoneCodesDraft =
        drafts[phone.id] ?: PhoneCodesDraft(all = phone.codeIds == null, codeIds = phone.codeIds.orEmpty())

    fun differs(phone: Phone): Boolean {
        val shown = codesOf(phone)
        if (shown.all != (phone.codeIds == null)) return true
        return !shown.all && shown.codeIds.toSet() != phone.codeIds.orEmpty().toSet()
    }
}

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

    fun load() {
        if (_state.value.working) return
        setLoading(true)
        launchCore(::setLoading, ::setLoadError) {
            readPhones()
            val info = core.accountInfo()
            _state.update { it.copy(maxPhones = info.phonesMax) }
        }
    }

    fun editCodes(phoneId: String) = openDialog(PhoneDialog.Codes(phoneId))

    fun setAllCodes(phoneId: String, all: Boolean) = changeDraft(phoneId) { it.copy(all = all) }

    fun removeCode(phoneId: String, codeId: String) = changeDraft(phoneId) { it.without(codeId) }

    fun toggleCode(codeId: String) {
        val sheet = _state.value.dialog as? PhoneDialog.Codes ?: return
        changeDraft(sheet.phoneId) {
            if (codeId in it.codeIds) it.without(codeId) else it.copy(codeIds = it.codeIds + codeId)
        }
    }

    fun saveCodes(phoneId: String) {
        val current = _state.value
        val phone = current.phones.find { it.id == phoneId } ?: return
        if (current.working || phone.isDisabled || !current.differs(phone)) return
        val selection = current.codesOf(phone).toSelection()
        _state.update { it.copy(saveErrors = it.saveErrors - phoneId) }
        launchBusy(::setLoadError) {
            try {
                core.setPhoneCodes(phone, selection)
                _state.update { it.withSaved(phoneId, selection) }
            } catch (e: CoreException) {
                _state.update { it.copy(saveErrors = it.saveErrors + (phoneId to e.code)) }
            }
            refreshAfterWrite()
        }
    }

    fun startSetPin(phone: Phone) = openDialog(PhoneDialog.SetPin(phone, "", ""))
    fun onPinChange(value: String) = _state.update {
        val d = it.dialog
        if (d is PhoneDialog.SetPin) it.copy(dialog = d.copy(pin = value.filter(Char::isDigit))) else it
    }
    fun startRevealPin(phone: Phone) = openDialog(PhoneDialog.RevealPin(phone, ""))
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

    fun dismiss() = _state.update { if (it.busy) it else it.withoutDialog() }

    fun confirm() {
        if (_state.value.working) return
        when (val d = _state.value.dialog) {
            is PhoneDialog.SetPin -> launchBusy(::setError) {
                core.setPhonePin(d.phone.id, d.pin, d.password)
                _state.update { it.withoutDialog() }
                refreshAfterWrite()
            }
            is PhoneDialog.RevealPin -> launchBusy(::setError) {
                val pin = core.revealPhonePin(d.phone.id, d.password)
                _state.update { it.withoutDialog() }
                _state.update { it.copy(revealedPin = d.phone.id to pin) }
                hidePin?.cancel()
                hidePin = viewModelScope.launch {
                    delay(PIN_VISIBLE_MILLIS)
                    _state.update { it.copy(revealedPin = null) }
                }
            }
            is PhoneDialog.Codes, PhoneDialog.None -> Unit
        }
    }

    fun hidePin() = _state.update { it.copy(revealedPin = null) }

    private suspend fun readPhones() {
        val phones = core.phones()
        val accountCodes = core.snapshot.value?.codes.orEmpty().filter { it.onAccount }
        _state.update { it.withRead(phones, accountCodes) }
    }

    private suspend fun refreshAfterWrite() {
        try {
            readPhones()
        } catch (e: CoreException) {
            setLoadError(e.code)
        }
    }

    private fun openDialog(dialog: PhoneDialog) = _state.update {
        if (it.working) it else it.copy(dialog = dialog, errorCode = null)
    }

    private fun changeDraft(phoneId: String, change: (PhoneCodesDraft) -> PhoneCodesDraft) = _state.update { current ->
        val phone = current.phones.find { it.id == phoneId }
        if (current.working || phone == null) {
            current
        } else {
            val draft = change(current.codesOf(phone)).inStoredOrderOf(phone)
            current.copy(drafts = current.drafts + (phoneId to draft), saveErrors = current.saveErrors - phoneId)
        }
    }

    private fun launchBusy(onError: (String) -> Unit, block: suspend () -> Unit) {
        setBusy(true)
        launchCore(::setBusy, onError, block)
    }

    private fun setLoading(loading: Boolean) = _state.update { it.copy(loading = loading) }
    private fun setBusy(busy: Boolean) = _state.update { it.copy(busy = busy) }
    private fun setLoadError(code: String) = _state.update { it.copy(loadError = code) }
    private fun setError(code: String) = _state.update { it.copy(errorCode = code) }

    companion object {
        const val PIN_VISIBLE_MILLIS = 30_000L
    }
}

private fun PhoneCodesDraft.without(codeId: String) = copy(codeIds = codeIds.filter { it != codeId })

private fun PhoneCodesDraft.inStoredOrderOf(phone: Phone): PhoneCodesDraft {
    val stored = phone.codeIds
    return if (stored != null && stored.toSet() == codeIds.toSet()) copy(codeIds = stored) else this
}

private fun PhoneCodesDraft.toSelection(): PhoneSelection = if (all) PhoneSelection.All else PhoneSelection.Chosen(codeIds)

private fun Phone.holding(selection: PhoneSelection): Phone = when (selection) {
    PhoneSelection.All -> copy(codeIds = null, codesNotOnThisPhone = emptyList())
    is PhoneSelection.Chosen -> copy(codeIds = selection.codeIds)
}

private fun Phone.hasAssignmentOf(other: Phone): Boolean =
    codeIds == other.codeIds && codesNotOnThisPhone == other.codesNotOnThisPhone

private fun PhonesUiState.withoutDialog() = copy(dialog = PhoneDialog.None, errorCode = null)

private fun PhonesUiState.withSaved(phoneId: String, selection: PhoneSelection) = copy(
    phones = phones.map { if (it.id == phoneId) it.holding(selection) else it },
    drafts = drafts - phoneId,
    saveErrors = saveErrors - phoneId,
)

private fun PhonesUiState.withRead(read: List<Phone>, codes: List<Code>): PhonesUiState {
    val shownBefore = phones.associateBy { it.id }
    val enabled = read.filterNot { it.isDisabled }.associateBy { it.id }
    val unchanged = enabled.filter { (id, phone) -> shownBefore[id]?.hasAssignmentOf(phone) == true }
    val accountCodeIds = codes.map { it.id }.toSet()
    val keepsDialog = when (dialog) {
        PhoneDialog.None -> true
        is PhoneDialog.Codes -> dialog.phoneId in unchanged
        is PhoneDialog.SetPin -> dialog.phone.id in enabled
        is PhoneDialog.RevealPin -> dialog.phone.id in enabled
    }
    val kept = drafts.filterKeys { it in unchanged }.mapValues { (id, draft) ->
        draft.copy(codeIds = draft.codeIds.filter { it in accountCodeIds }).inStoredOrderOf(unchanged.getValue(id))
    }
    return copy(
        phones = read,
        accountCodes = codes,
        drafts = kept,
        saveErrors = saveErrors.filterKeys { it in kept && kept[it] == drafts[it] },
        dialog = if (keepsDialog) dialog else PhoneDialog.None,
        errorCode = if (keepsDialog) errorCode else null,
        loadError = null,
    )
}
