package net.shesh.android.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.shesh.android.core.CoreException

fun ViewModel.launchCore(
    onBusy: (Boolean) -> Unit,
    onError: (String) -> Unit,
    block: suspend () -> Unit,
): Job = viewModelScope.launch {
    onBusy(true)
    try {
        block()
    } catch (e: CoreException) {
        onError(e.code)
    } finally {
        onBusy(false)
    }
}
