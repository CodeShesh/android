package net.shesh.android.ui.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import net.shesh.android.core.SheshCore
import net.shesh.android.ui.app.launchCore

data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val confirmation: String = "",
    val mismatch: Boolean = false,
    val done: Boolean = false,
    val busy: Boolean = false,
    val errorCode: String? = null,
)

class ChangePasswordViewModel(private val core: SheshCore) : ViewModel() {
    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state: StateFlow<ChangePasswordUiState> = _state.asStateFlow()

    fun onCurrentChange(value: String) = _state.update { it.copy(current = value, errorCode = null) }
    fun onNewChange(value: String) = _state.update { it.copy(new = value, mismatch = false, errorCode = null) }
    fun onConfirmationChange(value: String) = _state.update { it.copy(confirmation = value, mismatch = false, errorCode = null) }

    fun submit() {
        val form = _state.value
        if (form.new != form.confirmation) return _state.update { it.copy(mismatch = true) }
        launchCore({ busy -> _state.update { it.copy(busy = busy) } }, { code -> _state.update { it.copy(errorCode = code) } }) {
            core.changeMasterPassword(form.current, form.new)
            _state.value = ChangePasswordUiState(done = true)
        }
    }
}
