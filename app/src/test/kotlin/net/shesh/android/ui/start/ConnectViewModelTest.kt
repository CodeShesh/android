package net.shesh.android.ui.start

import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConnectViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun connectOver(core: FakeCore): ConnectViewModel =
        main.track(ConnectViewModel(main.accountSync(core), core.link.value?.serverUrl, core.policy)).also { main.settle() }

    private fun ConnectViewModel.startAndSettle() {
        start()
        main.settle()
    }

    @Test
    fun anUnknownAccountOnAReconnectOffersToDisconnectFirst() {
        val connect = connectOver(unlockedFakeCore(FakeScenario.RELINK_ACCOUNT_UNKNOWN))
        connect.startAndSettle()
        assertEquals(ConnectStep.ACCOUNT_UNKNOWN, connect.state.value.step)
        assertFalse(connect.state.value.linkRequired)
        assertNull(connect.state.value.errorCode)
    }

    @Test
    fun anUnknownAccountInAnOrganizationThatRequiresTheLinkSendsTheUserToTheAdmin() {
        val connect = connectOver(unlockedFakeCore(FakeScenario.RELINK_ACCOUNT_UNKNOWN_ORGANIZATION))
        connect.startAndSettle()
        assertEquals(ConnectStep.ACCOUNT_UNKNOWN, connect.state.value.step)
        assertTrue(connect.state.value.linkRequired)
    }

    @Test
    fun goingBackFromAnUnknownAccountReturnsToTheForm() {
        val connect = connectOver(unlockedFakeCore(FakeScenario.RELINK_ACCOUNT_UNKNOWN))
        connect.startAndSettle()
        connect.reset()
        main.settle()
        assertEquals(ConnectStep.FORM, connect.state.value.step)
    }
}
