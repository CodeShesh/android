package net.shesh.android

import kotlinx.coroutines.flow.MutableStateFlow
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeCrashReports

class TestSheshApplication : SheshApplication() {
    val fakeCore = FakeCore(latencyMillis = 0)

    override fun createContainer(): AppContainer = AppContainer(this, fakeCore, FakeCrashReports(fakeCore), foreground = MutableStateFlow(true))
}
