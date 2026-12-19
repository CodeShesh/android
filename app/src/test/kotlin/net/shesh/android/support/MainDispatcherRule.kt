package net.shesh.android.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import net.shesh.android.account.AccountSync
import net.shesh.android.core.SheshCore
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class MainDispatcherRule(private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    private val viewModels = mutableListOf<ViewModel>()
    private val scopes = mutableListOf<CoroutineScope>()

    fun accountSync(core: SheshCore): AccountSync {
        val scope = CoroutineScope(SupervisorJob() + dispatcher).also { scopes += it }
        return AccountSync(core, scope, MutableStateFlow(true))
    }

    fun <T : ViewModel> track(viewModel: T): T = viewModel.also { viewModels += it }

    fun settle() = dispatcher.scheduler.runCurrent()

    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) {
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
        scopes.forEach { it.cancel() }
        scopes.clear()
        Dispatchers.resetMain()
    }
}
