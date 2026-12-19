package net.shesh.android

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.support.MASTER_PASSWORD
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UsageSendsTest {
    private val foreground = MutableStateFlow(true)

    @Test
    fun aLockedAppSendsNothingUntilItIsUnlocked() = runTest {
        val core = FakeCore(clock = { 0L }, latencyMillis = 0).apply {
            createVault(MASTER_PASSWORD)
            lock()
        }
        backgroundScope.launch { sendUsageWhileOpen(core, foreground) }
        runCurrent()
        assertEquals(0, core.usageSends)
        core.unlock(MASTER_PASSWORD)
        runCurrent()
        assertEquals(1, core.usageSends)
        assertEquals(1, core.tracked.count { it.first == AnalyticsEvent.APP_OPENED })
        foreground.value = false
        runCurrent()
        foreground.value = true
        runCurrent()
        assertEquals(2, core.usageSends)
        core.lock()
        foreground.value = false
        runCurrent()
        foreground.value = true
        runCurrent()
        assertEquals(2, core.usageSends)
    }

    @Test
    fun anAppWithoutAVaultSendsWhenItComesToTheFront() = runTest {
        val core = FakeCore(clock = { 0L }, latencyMillis = 0)
        backgroundScope.launch { sendUsageWhileOpen(core, foreground) }
        runCurrent()
        assertEquals(1, core.usageSends)
        core.createVault(MASTER_PASSWORD)
        runCurrent()
        assertEquals(1, core.usageSends)
    }
}
