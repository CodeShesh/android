package net.shesh.android.crash

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NoCrashReports : CrashReports {
    override val reportWaiting: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override suspend fun send() = Unit
    override suspend fun discard() = Unit
}
