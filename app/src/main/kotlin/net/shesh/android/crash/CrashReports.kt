package net.shesh.android.crash

import kotlinx.coroutines.flow.StateFlow

interface CrashReports {
    val reportWaiting: StateFlow<Boolean>
    suspend fun send()
    suspend fun discard()
}
