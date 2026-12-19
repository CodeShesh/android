package net.shesh.android.ui.account

import kotlinx.coroutines.runBlocking
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.codes
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun accountOver(core: FakeCore): AccountViewModel = main.track(AccountViewModel(core, main.accountSync(core))).also { main.settle() }

    private fun AccountViewModel.previewDisconnect() = run {
        requestDisconnect()
        main.settle()
        requireNotNull(state.value.disconnectPreview)
    }

    @Test
    fun syncNowRefreshesTheAccountLimits() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val account = accountOver(core)
        account.load()
        main.settle()
        val before = requireNotNull(account.state.value.info).codesUsed
        runBlocking { core.addCode(CodeDraft("Example", "", randomOtpSecret(), OtpAlgorithm.SHA1, 6, 30, null, emptyList())) }
        account.syncNow()
        main.settle()
        val fresh = runBlocking { core.accountInfo() }.codesUsed
        assertNotEquals(before, fresh)
        assertEquals(fresh, account.state.value.info?.codesUsed)
    }

    @Test
    fun cleanDisconnectPreviewCountsAndNamesAccountAndLocalCodes() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val preview = accountOver(core).previewDisconnect()
        val accountCodes = core.codes().filter { it.onAccount }
        assertEquals(0, preview.pendingChanges)
        assertEquals(accountCodes.size, preview.deletedCount)
        assertEquals(accountCodes.map { it.label }, preview.deleted.map { it.label })
        assertEquals(listOf(LOCAL_ONLY), preview.kept.map { it.label })
    }

    @Test
    fun lockingClosesAnOpenDisconnectPreview() {
        val core = unlockedFakeCore(FakeScenario.UPDATE_REQUIRED)
        val account = accountOver(core)
        account.previewDisconnect()
        runBlocking { core.lock() }
        main.settle()
        assertNull(account.state.value.disconnectPreview)
        runBlocking { core.unlock(MASTER_PASSWORD) }
        main.settle()
        assertNull(account.state.value.disconnectPreview)
    }

    @Test
    fun aDisconnectWhoseSaveFailsStillUnlinksAndShowsTheErrorWithoutASuccess() {
        val core = unlockedFakeCore(FakeScenario.UPDATE_REQUIRED_SAVE_FAILS)
        val account = accountOver(core)
        account.previewDisconnect()
        account.confirmDisconnect()
        main.settle()
        assertEquals(IO_ERROR, account.state.value.errorCode)
        assertNull(account.state.value.disconnected)
        assertNull(core.link.value)
    }

    @Test
    fun pendingChangesAreSentFirstAndTheNewPreviewIsAskedAgain() {
        val core = unlockedFakeCore(FakeScenario.DISCONNECT_PENDING_CHANGES)
        val account = accountOver(core)
        assertTrue(account.previewDisconnect().pendingChanges > 0)
        account.confirmDisconnect()
        main.settle()
        val again = requireNotNull(account.state.value.disconnectPreview)
        assertTrue(account.state.value.disconnectChanged)
        assertEquals(0, again.pendingChanges)
        assertNull(account.state.value.disconnected)
        assertNotNull(core.link.value)
        account.confirmDisconnect()
        main.settle()
        assertEquals(true, account.state.value.disconnected?.serverReached)
        assertNull(core.link.value)
    }

    @Test
    fun offlinePreviewKeepsCodesWithAnUnknownOutcome() {
        val preview = accountOver(unlockedFakeCore(FakeScenario.DISCONNECT_OFFLINE)).previewDisconnect()
        assertEquals(2, preview.keptCount)
    }

    @Test
    fun anOrganizationAccountCanDisconnect() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val account = accountOver(core)
        account.previewDisconnect()
        account.confirmDisconnect()
        main.settle()
        assertNull(account.state.value.errorCode)
        assertNotNull(account.state.value.disconnected)
        assertNull(core.link.value)
    }

    @Test
    fun disconnectRemovesAccountCodesAndKeepsLocalOnes() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val account = accountOver(core)
        account.previewDisconnect()
        account.confirmDisconnect()
        main.settle()
        assertEquals(true, account.state.value.disconnected?.serverReached)
        assertNull(account.state.value.disconnectPreview)
        assertNull(core.link.value)
        assertNull(account.state.value.link)
        assertEquals(listOf(LOCAL_ONLY), core.codes().map { it.label })
    }

    @Test
    fun unreachableServerIsReportedAfterDisconnect() {
        val account = accountOver(unlockedFakeCore(FakeScenario.DISCONNECT_SERVER_UNREACHABLE))
        account.previewDisconnect()
        account.confirmDisconnect()
        main.settle()
        assertEquals(false, account.state.value.disconnected?.serverReached)
    }

    @Test
    fun cancellingDisconnectClosesThePreview() {
        val account = accountOver(unlockedFakeCore(FakeScenario.LINKED))
        account.previewDisconnect()
        account.cancelDisconnect()
        assertNull(account.state.value.disconnectPreview)
    }

    @Test
    fun loadShowsAccountAndDevices() {
        val account = accountOver(unlockedFakeCore(FakeScenario.ORGANIZATION))
        account.load()
        main.settle()
        assertNotNull(account.state.value.info?.organization)
        assertEquals(2, account.state.value.devices.size)
        assertNotNull(account.state.value.policy)
    }

    @Test
    fun offlineLoadReportsANetworkError() {
        val account = accountOver(unlockedFakeCore(FakeScenario.OFFLINE))
        account.load()
        main.settle()
        assertEquals(NETWORK_ERROR, account.state.value.loadErrorCode)
    }

    @Test
    fun aDisconnectAskedForByAReconnectIsMarkedToConnectAfterwardsUntilCancelled() {
        val account = accountOver(unlockedFakeCore(FakeScenario.LINKED))
        account.requestDisconnect(thenConnect = true)
        main.settle()
        assertTrue(account.state.value.connectAfterDisconnect)
        account.cancelDisconnect()
        assertFalse(account.state.value.connectAfterDisconnect)
        account.previewDisconnect()
        assertFalse(account.state.value.connectAfterDisconnect)
    }

    @Test
    fun aCancelledDisconnectAfterAFailedLoadStillOffersRetryAndDisconnect() {
        val account = accountOver(unlockedFakeCore(FakeScenario.OFFLINE))
        account.load()
        main.settle()
        account.previewDisconnect()
        account.cancelDisconnect()
        assertNull(account.state.value.info)
        assertEquals(NETWORK_ERROR, account.state.value.loadErrorCode)
    }

    @Test
    fun thisDeviceCannotBeRevoked() {
        val account = accountOver(unlockedFakeCore(FakeScenario.LINKED))
        account.load()
        main.settle()
        account.requestRevoke(account.state.value.devices.single { it.isThisDevice })
        account.confirmRevoke()
        main.settle()
        assertEquals(DEVICE_IS_CURRENT, account.state.value.errorCode)
        assertEquals(2, account.state.value.devices.size)
    }

    @Test
    fun revokingAnotherDeviceRemovesIt() {
        val account = accountOver(unlockedFakeCore(FakeScenario.LINKED))
        account.load()
        main.settle()
        account.requestRevoke(account.state.value.devices.single { !it.isThisDevice })
        account.confirmRevoke()
        main.settle()
        assertNull(account.state.value.errorCode)
        assertEquals(listOf(true), account.state.value.devices.map { it.isThisDevice })
    }

    private companion object {
        const val NETWORK_ERROR = "network_error"
        const val DEVICE_IS_CURRENT = "device_is_this_device"
        const val LOCAL_ONLY = "Router"
        const val IO_ERROR = "io_error"
    }
}
