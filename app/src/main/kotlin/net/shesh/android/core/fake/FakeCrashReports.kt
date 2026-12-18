package net.shesh.android.core.fake

import kotlinx.coroutines.flow.StateFlow
import net.shesh.android.crash.CrashReports

class FakeCrashReports(private val core: FakeCore) : CrashReports {
    override val reportWaiting: StateFlow<Boolean> = core.crashReportWaiting
    override suspend fun send() = core.resolveCrashReport()
    override suspend fun discard() = core.resolveCrashReport()
}
