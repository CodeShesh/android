package net.shesh.android.security

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import net.shesh.android.core.VaultState
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.unlockedFakeCore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLockTest {
    private var now = START
    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = CoroutineScope(dispatcher)
    private val core = unlockedFakeCore()
    private val autoLock = AutoLock(core, scope) { now }

    @After
    fun stop() = scope.cancel()

    @Test
    fun theVaultLocksOnceTheIdleTimeHasPassed() {
        started()
        now += DEFAULT_MINUTES * AutoLock.MILLIS_PER_MINUTE - 1
        assertFalse(autoLock.lockIfExpired())
        now += 1
        assertTrue(autoLock.lockIfExpired())
        assertEquals(VaultState.LOCKED, core.vaultState.value)
    }

    @Test
    fun touchingTheScreenMovesTheDeadline() {
        started()
        now += (DEFAULT_MINUTES - 1) * AutoLock.MILLIS_PER_MINUTE
        autoLock.onInteraction()
        now += (DEFAULT_MINUTES - 1) * AutoLock.MILLIS_PER_MINUTE
        assertFalse(autoLock.expired())
        now += AutoLock.MILLIS_PER_MINUTE
        assertTrue(autoLock.expired())
    }

    @Test
    fun aTouchAfterTheDeadlineLocksInsteadOfExtending() {
        started()
        now += DEFAULT_MINUTES * AutoLock.MILLIS_PER_MINUTE
        autoLock.onInteraction()
        assertEquals(VaultState.LOCKED, core.vaultState.value)
    }

    @Test
    fun neverMeansThereIsNoDeadline() {
        runBlocking { core.setAutoLock(null) }
        started()
        now += A_DAY
        assertFalse(autoLock.lockIfExpired())
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
    }

    @Test
    fun aLockedVaultHasNoDeadlineAndAnUnlockStartsAFreshOne() {
        started()
        runBlocking { core.lock() }
        settle()
        now += A_DAY
        assertFalse(autoLock.expired())

        runBlocking { core.unlock(MASTER_PASSWORD) }
        settle()
        assertFalse(autoLock.expired())
        now += DEFAULT_MINUTES * AutoLock.MILLIS_PER_MINUTE
        assertTrue(autoLock.expired())
    }

    @Test
    fun ticksLockAnExpiredVault() {
        started()
        now += DEFAULT_MINUTES * AutoLock.MILLIS_PER_MINUTE
        runBlocking { autoLock.tick() }
        assertEquals(VaultState.LOCKED, core.vaultState.value)
    }

    private fun started() {
        autoLock.start()
        settle()
    }

    private fun settle() = dispatcher.scheduler.runCurrent()

    private companion object {
        const val START = 1_000_000L
        const val DEFAULT_MINUTES = 5
        const val A_DAY = 86_400_000L
    }
}
