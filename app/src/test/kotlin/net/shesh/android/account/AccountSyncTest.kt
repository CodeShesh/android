package net.shesh.android.account

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.randomOtpSecret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSyncTest {
    private val foreground = MutableStateFlow(true)

    private suspend fun coreIn(scenario: FakeScenario) = FakeCore(clock = { 0L }, latencyMillis = LATENCY_MILLIS).apply {
        applyScenario(scenario)
        createVault(MASTER_PASSWORD)
    }

    private fun TestScope.syncFor(core: FakeCore) = AccountSync(core, backgroundScope, foreground)

    @Test
    fun aForcedRequestMergedIntoAnAutomaticOneStaysForced() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        val sync = syncFor(core)
        sync.requestSync()
        runCurrent()
        sync.requestSync()
        sync.requestSync(forced = true)
        sync.requestSync()
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(2, core.syncCalls)
        assertEquals(1, core.forcedSyncs)
    }

    @Test
    fun aRequestQueuedBehindARunDoesNotStartAfterTheAppLeavesTheFront() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        val sync = syncFor(core)
        sync.requestSync()
        runCurrent()
        sync.requestSync()
        foreground.value = false
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(1, core.syncCalls)
    }

    @Test
    fun requestsDuringARunBecomeOneFollowUpRun() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        val sync = syncFor(core)
        sync.requestSync()
        runCurrent()
        repeat(3) { sync.requestSync() }
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(2, core.syncCalls)
        assertEquals(0, core.forcedSyncs)
    }

    @Test
    fun aWaitingCallerGetsTheResultOfTheRunThatServedIt() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        val sync = syncFor(core)
        sync.requestSync()
        runCurrent()
        val caller = async { sync.syncNow() }
        runCurrent()
        assertEquals(1, core.syncCalls)
        val result = caller.await()
        assertEquals(2, core.syncCalls)
        assertEquals(false, result.skipped)
    }

    @Test
    fun theHeartbeatRunsOnItsOwnAndNeverRequestsASync() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        syncFor(core).start()
        runCurrent()
        advanceTimeBy(SETTLE_MILLIS)
        val before = core.syncCalls
        advanceTimeBy(AccountSync.HEARTBEAT_INTERVAL_MILLIS * 3 + SETTLE_MILLIS)
        assertTrue(core.heartbeats >= 3)
        assertEquals(before, core.syncCalls)
    }

    @Test
    fun noHeartbeatOrTimerRunsInTheBackground() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        foreground.value = false
        syncFor(core).start()
        advanceTimeBy(AccountSync.SYNC_INTERVAL_MILLIS * 2)
        assertEquals(0, core.heartbeats)
        assertEquals(0, core.syncCalls)
    }

    @Test
    fun aLocalChangeSyncsShortlyAfter() = runTest {
        val core = coreIn(FakeScenario.LINKED)
        syncFor(core).start()
        advanceTimeBy(SETTLE_MILLIS)
        val before = core.syncCalls
        core.addCode(CodeDraft("Example", "someone@example.com", randomOtpSecret(), OtpAlgorithm.SHA1, 6, 30, null, emptyList()))
        advanceTimeBy(AccountSync.LOCAL_CHANGE_DELAY_MILLIS - 1)
        assertEquals(before, core.syncCalls)
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(before + 1, core.syncCalls)
    }

    @Test
    fun aLinkStartedBeforeALockResumesAfterTheUnlock() = runTest {
        val core = coreIn(FakeScenario.LOCAL)
        val sync = syncFor(core).apply { start() }
        runCurrent()
        sync.startLink(null)
        core.lock()
        advanceTimeBy(AccountSync.POLL_INTERVAL_MILLIS * 5)
        assertTrue(sync.linkState.value is LinkState.Waiting)

        core.unlock(MASTER_PASSWORD)
        advanceTimeBy(AccountSync.POLL_INTERVAL_MILLIS * 5)
        assertEquals(LinkState.Approved, sync.linkState.value)
        assertNotNull(core.link.value)
    }

    @Test
    fun aLinkThatExpiredWhileTheAppWasAwayShowsTheExpiry() = runTest {
        val core = coreIn(FakeScenario.LOCAL)
        val sync = syncFor(core).apply { start() }
        runCurrent()
        sync.startLink(null)
        core.lock()
        core.expirePendingLink()
        core.unlock(MASTER_PASSWORD)
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(LinkState.Ended(AccountSync.LINK_EXPIRED), sync.linkState.value)
    }

    @Test
    fun anOrdinaryUnlockShowsNoLinkState() = runTest {
        val core = coreIn(FakeScenario.LOCAL)
        val sync = syncFor(core).apply { start() }
        core.lock()
        core.unlock(MASTER_PASSWORD)
        advanceTimeBy(SETTLE_MILLIS)
        assertEquals(LinkState.Idle, sync.linkState.value)
    }

    @Test
    fun noConnectionKeepsTheLinkWaiting() = runTest {
        val core = coreIn(FakeScenario.LINK_OFFLINE)
        val sync = syncFor(core).apply { start() }
        runCurrent()
        sync.startLink(null)
        advanceTimeBy(AccountSync.POLL_INTERVAL_MILLIS * 6)
        assertEquals(LinkState.Waiting(sync.linkStateUrl(), offline = true), sync.linkState.value)
    }

    @Test
    fun aDeclinedOrExpiredLinkEndsWaiting() = runTest {
        val core = coreIn(FakeScenario.LINK_EXPIRED)
        val sync = syncFor(core).apply { start() }
        runCurrent()
        sync.startLink(null)
        advanceTimeBy(AccountSync.POLL_INTERVAL_MILLIS * 6)
        assertEquals(LinkState.Ended(AccountSync.LINK_EXPIRED), sync.linkState.value)
    }

    private fun AccountSync.linkStateUrl(): String = (linkState.value as LinkState.Waiting).connectUrl

    private companion object {
        const val LATENCY_MILLIS = 100L
        const val SETTLE_MILLIS = 1_000L
    }
}
