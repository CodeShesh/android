package net.shesh.android.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CoreException
import net.shesh.android.core.Folder
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.OtpLink
import net.shesh.android.core.Reauth
import net.shesh.android.core.OtpAuth
import net.shesh.android.core.Phone
import net.shesh.android.core.accessRevocations
import net.shesh.android.account.AccountSync
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.ui.app.Authenticate
import net.shesh.android.ui.app.launchCore

enum class FieldError { LABEL_REQUIRED, SECRET_REQUIRED, DIGITS_INVALID, PERIOD_INVALID }

data class ReauthUiState(
    val open: Boolean = false,
    val shortcutAvailable: Boolean = false,
    val password: String = "",
    val busy: Boolean = false,
    val errorCode: String? = null,
)

data class CodeFormUiState(
    val codeId: String? = null,
    val label: String = "",
    val account: String = "",
    val secret: String = "",
    val algorithm: OtpAlgorithm = OtpAlgorithm.SHA1,
    val digits: Int = 6,
    val period: Int = 30,
    val logo: String? = null,
    val logoPickerOpen: Boolean = false,
    val folderIds: List<String> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val showAdvanced: Boolean = false,
    val isShared: Boolean = false,
    val sharedBy: String? = null,
    val onAccount: Boolean = false,
    val linked: Boolean = false,
    val phones: List<Phone> = emptyList(),
    val phoneIds: Set<String> = emptySet(),
    val fieldErrors: Set<FieldError> = emptySet(),
    val revealedSecret: String? = null,
    val reauth: ReauthUiState = ReauthUiState(),
    val confirmDelete: Boolean = false,
    val newFolderName: String? = null,
    val busy: Boolean = false,
    val errorCode: String? = null,
    val saved: Boolean = false,
) {
    val isNew: Boolean get() = codeId == null
    val readOnly: Boolean get() = isShared
}

class CodeEditViewModel(private val core: SheshCore, private val accountSync: AccountSync) : ViewModel() {
    private val _state = MutableStateFlow(CodeFormUiState())
    val state: StateFlow<CodeFormUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            core.accessRevocations().collect { _state.update { it.copy(revealedSecret = null, reauth = ReauthUiState(), phones = emptyList(), phoneIds = emptySet()) } }
        }
    }

    fun load(codeId: String?, otpLink: String? = null) {
        val snapshot = core.snapshot.value
        val linked = core.link.value != null
        val code = codeId?.let { id -> snapshot?.codes?.firstOrNull { it.id == id } }
        _state.value = if (code == null) {
            CodeFormUiState(folders = snapshot?.folders.orEmpty(), linked = linked)
        } else {
            CodeFormUiState(
                codeId = code.id,
                label = code.label,
                account = code.account,
                algorithm = code.algorithm,
                digits = code.digits,
                period = code.period,
                logo = code.logo,
                folderIds = code.folderIds,
                folders = snapshot?.folders.orEmpty(),
                isShared = code.isShared,
                sharedBy = code.sharedBy,
                onAccount = code.onAccount,
                linked = linked,
            )
        }
        if (linked && code?.onAccount == true) loadPhones()
        otpLink?.let(::fillFromLink)
    }

    fun onLabelChange(value: String) = _state.update { it.copy(label = value, fieldErrors = it.fieldErrors - FieldError.LABEL_REQUIRED) }
    fun onAccountChange(value: String) = _state.update { it.copy(account = value) }
    fun onSecretChange(value: String) {
        if (OtpAuth.looksLikeLink(value)) {
            fillFromLink(value)
            return
        }
        _state.update { it.copy(secret = value, fieldErrors = it.fieldErrors - FieldError.SECRET_REQUIRED) }
    }
    fun onAlgorithmChange(value: OtpAlgorithm) = _state.update { it.copy(algorithm = value) }
    fun onDigitsChange(value: Int) = _state.update { it.copy(digits = value, fieldErrors = it.fieldErrors - FieldError.DIGITS_INVALID) }
    fun onPeriodChange(value: Int) = _state.update { it.copy(period = value, fieldErrors = it.fieldErrors - FieldError.PERIOD_INVALID) }
    fun toggleAdvanced() = _state.update { it.copy(showAdvanced = !it.showAdvanced) }
    fun openLogoPicker() = _state.update { it.copy(logoPickerOpen = true) }
    fun closeLogoPicker() = _state.update { it.copy(logoPickerOpen = false) }
    fun onLogoChange(value: String?) = _state.update { it.copy(logo = value, logoPickerOpen = false) }
    fun toggleFolder(id: String) = _state.update {
        it.copy(folderIds = if (id in it.folderIds) it.folderIds - id else it.folderIds + id)
    }
    fun togglePhone(id: String) = _state.update {
        it.copy(phoneIds = if (id in it.phoneIds) it.phoneIds - id else it.phoneIds + id)
    }

    fun startNewFolder() = _state.update { it.copy(newFolderName = "") }
    fun onNewFolderNameChange(value: String) = _state.update { it.copy(newFolderName = value) }
    fun cancelNewFolder() = _state.update { it.copy(newFolderName = null) }
    fun createFolder() {
        val name = _state.value.newFolderName ?: return
        launchCore(::setBusy, ::setError) {
            val folder = core.addFolder(name)
            _state.update { it.copy(folders = it.folders + folder, folderIds = it.folderIds + folder.id, newFolderName = null) }
        }
    }

    fun fillFromLink(link: String) = launchCore(::setBusy, ::setError) { fill(core.parseOtpLink(link)) }

    fun fillFromScan(link: OtpLink) = fill(link)

    private fun fill(parsed: OtpLink) {
        _state.update {
            it.copy(
                label = parsed.label,
                account = parsed.account,
                secret = parsed.secret,
                algorithm = parsed.algorithm,
                digits = parsed.digits,
                period = parsed.period,
                fieldErrors = emptySet(),
                errorCode = null,
            )
        }
    }

    fun save() {
        val form = _state.value
        val errors = validate(form)
        if (errors.isNotEmpty()) return _state.update { it.copy(fieldErrors = errors) }
        launchCore(::setBusy, ::setError) {
            val draft = CodeDraft(form.label, form.account, form.secret, form.algorithm, form.digits, form.period, form.logo, form.folderIds)
            val id = if (form.codeId == null) core.addCode(draft).id.also { core.track(AnalyticsEvent.CODE_ADDED) } else form.codeId.also { core.updateCode(it, draft) }
            if (form.linked && form.onAccount) savePhoneLinks(id, form)
            _state.update { it.copy(saved = true) }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmDelete = true) }
    fun cancelDelete() = _state.update { it.copy(confirmDelete = false) }
    fun confirmDelete() {
        val id = _state.value.codeId ?: return
        _state.update { it.copy(confirmDelete = false) }
        launchCore(::setBusy, ::setError) {
            core.deleteCode(id)
            _state.update { it.copy(saved = true) }
        }
    }

    fun requestReveal() = _state.update {
        it.copy(reauth = ReauthUiState(open = true, shortcutAvailable = core.shortcut.value == ShortcutState.ON))
    }
    fun onReauthPasswordChange(value: String) = _state.update { it.copy(reauth = it.reauth.copy(password = value, errorCode = null)) }
    fun cancelReauth() = _state.update { it.copy(reauth = ReauthUiState()) }
    fun reauthWithPassword() = reveal { Reauth.Password(_state.value.reauth.password) }
    fun reauthWithShortcut(authenticate: Authenticate) = reveal { Reauth.Shortcut(authenticate(core.shortcutCipher()) ?: return@reveal null) }
    fun hideSecret() = _state.update { it.copy(revealedSecret = null) }

    fun syncThenLoadPhones() = launchCore(::setBusy, ::setError) {
        accountSync.syncNow()
        val id = _state.value.codeId
        val onAccount = core.snapshot.value?.codes?.firstOrNull { it.id == id }?.onAccount == true
        _state.update { it.copy(onAccount = onAccount) }
        if (onAccount) loadPhones()
    }

    fun clearError() = _state.update { it.copy(errorCode = null) }

    private fun reveal(reauth: suspend () -> Reauth?) {
        val id = _state.value.codeId ?: return
        viewModelScope.launch {
            _state.update { it.copy(reauth = it.reauth.copy(busy = true)) }
            try {
                val proof = reauth()
                if (proof == null) {
                    _state.update { it.copy(reauth = it.reauth.copy(busy = false)) }
                    return@launch
                }
                val secret = core.revealSecret(id, proof)
                _state.update { it.copy(reauth = ReauthUiState(), revealedSecret = secret) }
            } catch (e: CoreException) {
                _state.update {
                    it.copy(reauth = it.reauth.copy(busy = false, errorCode = e.code, shortcutAvailable = core.shortcut.value == ShortcutState.ON))
                }
            }
        }
    }

    private fun loadPhones() = launchCore(::setBusy, ::setError) {
        val phones = core.phones()
        val id = _state.value.codeId
        _state.update { form ->
            form.copy(
                phones = phones,
                phoneIds = phones.filter { phone -> id != null && (phone.codeIds == null || id in phone.codeIds) }.map { it.id }.toSet(),
            )
        }
    }

    private suspend fun savePhoneLinks(codeId: String, form: CodeFormUiState) {
        val accountCodes = core.snapshot.value?.codes.orEmpty().filter { it.serverId != null }.map { it.id }
        if (codeId !in accountCodes) return
        form.phones.forEach { phone ->
            val current = phone.codeIds ?: accountCodes
            val wanted = phone.id in form.phoneIds
            if (wanted == (codeId in current)) return@forEach
            val code = listOf(codeId)
            if (wanted) {
                core.changePhoneCodes(phone.id, add = code, remove = emptyList())
            } else {
                core.changePhoneCodes(phone.id, add = emptyList(), remove = code)
            }
        }
    }

    private fun setBusy(busy: Boolean) = _state.update { it.copy(busy = busy) }
    private fun setError(code: String) = _state.update { it.copy(errorCode = code) }

    companion object {
        fun validate(form: CodeFormUiState): Set<FieldError> = buildSet {
            if (form.readOnly) return@buildSet
            if (form.label.isBlank()) add(FieldError.LABEL_REQUIRED)
            if (form.isNew && form.secret.isBlank()) add(FieldError.SECRET_REQUIRED)
            if (form.digits !in 6..8) add(FieldError.DIGITS_INVALID)
            if (form.period !in 1..120) add(FieldError.PERIOD_INVALID)
        }
    }
}
