package net.shesh.android.ui.start

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.ui.app.Authenticate
import net.shesh.android.ui.app.launchCore

enum class PasswordStrength { EMPTY, WEAK, FAIR, GOOD, STRONG }

data class CreateVaultUiState(
    val password: String = "",
    val confirmation: String = "",
    val strength: PasswordStrength = PasswordStrength.EMPTY,
    val tooShort: Boolean = false,
    val mismatch: Boolean = false,
    val busy: Boolean = false,
    val errorCode: String? = null,
) {
    val canSubmit: Boolean get() = password.length >= StartViewModel.MIN_PASSWORD && password == confirmation && !busy
}

data class UnlockUiState(
    val password: String = "",
    val busy: Boolean = false,
    val errorCode: String? = null,
    val shortcut: ShortcutState = ShortcutState.OFF,
    val shortcutPromptOpen: Boolean = false,
)

class StartViewModel(private val core: SheshCore) : ViewModel() {

    private val _create = MutableStateFlow(CreateVaultUiState())
    val create: StateFlow<CreateVaultUiState> = _create.asStateFlow()

    private val _unlock = MutableStateFlow(UnlockUiState(shortcut = core.shortcut.value))
    val unlock: StateFlow<UnlockUiState> = _unlock.asStateFlow()

    private val _showWelcome = MutableStateFlow(false)
    val showWelcome: StateFlow<Boolean> = _showWelcome.asStateFlow()

    fun onPasswordChange(value: String) = _create.update {
        it.copy(password = value, strength = strengthOf(value), tooShort = false, mismatch = false, errorCode = null)
    }

    fun onConfirmationChange(value: String) = _create.update { it.copy(confirmation = value, mismatch = false, errorCode = null) }

    fun createVault() {
        val state = _create.value
        if (state.password.length < MIN_PASSWORD) return _create.update { it.copy(tooShort = true) }
        if (state.password != state.confirmation) return _create.update { it.copy(mismatch = true) }
        launchCore({ busy -> _create.update { it.copy(busy = busy) } }, { code -> _create.update { it.copy(errorCode = code) } }) {
            core.createVault(state.password)
            _create.value = CreateVaultUiState()
            _showWelcome.value = true
        }
    }

    fun finishWelcome() {
        _showWelcome.value = false
    }

    fun onUnlockScreenShown(authenticate: Authenticate) {
        val shortcut = core.shortcut.value
        _unlock.update { it.copy(shortcut = shortcut) }
        if (shortcut == ShortcutState.ON) unlockWithShortcut(authenticate)
    }

    fun onUnlockPasswordChange(value: String) = _unlock.update { it.copy(password = value, errorCode = null) }

    fun unlockWithPassword() {
        val password = _unlock.value.password
        launchCore({ busy -> _unlock.update { it.copy(busy = busy) } }, { code -> _unlock.update { it.copy(errorCode = code) } }) {
            core.unlock(password)
            resetUnlockForm()
        }
    }

    private fun resetUnlockForm() {
        _unlock.value = UnlockUiState(shortcut = core.shortcut.value)
    }

    fun unlockWithShortcut(authenticate: Authenticate) {
        if (_unlock.value.shortcutPromptOpen) return
        _unlock.update { it.copy(shortcutPromptOpen = true) }
        launchCore(
            { busy -> _unlock.update { it.copy(busy = busy, shortcutPromptOpen = busy) } },
            { code ->
                val shortcut = core.shortcut.value
                _unlock.update { it.copy(errorCode = code.takeUnless { shortcut == ShortcutState.INVALIDATED }, shortcut = shortcut) }
            },
        ) {
            val cipher = authenticate(core.shortcutCipher()) ?: return@launchCore
            core.unlockWithShortcut(cipher)
            resetUnlockForm()
        }
    }

    companion object {
        const val MIN_PASSWORD = 8

        fun strengthOf(password: String): PasswordStrength {
            if (password.isEmpty()) return PasswordStrength.EMPTY
            val classes = listOf(
                password.any { it.isLowerCase() },
                password.any { it.isUpperCase() },
                password.any { it.isDigit() },
                password.any { !it.isLetterOrDigit() },
            ).count { it }
            return when {
                password.length < MIN_PASSWORD -> PasswordStrength.WEAK
                password.length >= 14 && classes >= 3 -> PasswordStrength.STRONG
                password.length >= 12 || classes >= 3 -> PasswordStrength.GOOD
                else -> PasswordStrength.FAIR
            }
        }
    }
}
