package net.shesh.android.core.fake

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.shesh.android.core.BulkAction
import net.shesh.android.core.CoreException
import net.shesh.android.core.SyncStatus
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.blocking
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeCoreTest {
    @Test
    fun linkCutInsideAPercentEscapeIsAnInvalidLink() {
        val core = unlockedFakeCore()
        val error = runCatching { blocking { core.parseOtpLink(CUT_LINK) } }.exceptionOrNull()
        assertEquals(INVALID_LINK, (error as CoreException).code)
    }

    @Test
    fun offlineDisconnectKeepsTheCodeThePreviewPromised() {
        val core = unlockedFakeCore(FakeScenario.DISCONNECT_OFFLINE)
        val preview = blocking { core.disconnectPreview() }
        val before = core.codes().size
        blocking { core.disconnect(preview) }
        assertEquals(before - preview.deletedCount, core.codes().size)
    }

    @Test
    fun assigningCodesToAPhoneThatGetsEveryCodeKeepsEveryCode() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val everyCode = blocking { core.phones() }.first { it.codeIds == null }
        val ids = core.codes().filter { it.onAccount }.map { it.id }.take(1)
        blocking { core.bulkApply(BulkAction.ASSIGN_PHONE, ids, everyCode.id) }
        assertNull(blocking { core.phones() }.first { it.id == everyCode.id }.codeIds)
    }

    @Test
    fun codesAssignedTogetherAreAddedInTheOrderTheyWereChosen() {
        val core = unlockedFakeCore(FakeScenario.PHONES_HOLD_CHOSEN_CODES)
        val phone = blocking { core.phones() }.first()
        val held = phone.codeIds.orEmpty()
        val chosen = core.codes().filter { it.onAccount && it.serverId !in held }.take(2).reversed()
        assertEquals(2, chosen.size)
        blocking { core.bulkApply(BulkAction.ASSIGN_PHONE, chosen.map { it.id }, phone.id) }
        assertEquals(held + chosen.map { it.serverId }, blocking { core.phones() }.first { it.id == phone.id }.codeIds)
    }

    @Test
    fun leavingTheScreenDuringASyncStillFinishesTheSync() = runTest {
        val core = FakeCore(latencyMillis = SYNC_LATENCY_MILLIS).apply {
            applyScenario(FakeScenario.LINKED)
            createVault(MASTER_PASSWORD)
        }
        val screen = launch { core.sync(forced = true) }
        runCurrent()
        assertEquals(SyncStatus.SYNCING, core.syncStatus.value)
        screen.cancel()
        advanceUntilIdle()
        assertEquals(SyncStatus.SYNCED, core.syncStatus.value)
    }

    private companion object {
        const val SYNC_LATENCY_MILLIS = 400L
        const val CUT_LINK = "otpauth://totp/Example:alice%4"
        const val INVALID_LINK = "invalid_otpauth_link"
    }
}
