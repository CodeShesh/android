package net.shesh.android.ui.phones

import net.shesh.android.core.CoreException
import net.shesh.android.core.Phone
import net.shesh.android.core.SheshCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.randomPassword
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PhonesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun phonesOver(core: SheshCore): PhonesViewModel = main.track(PhonesViewModel(core)).also {
        it.load()
        main.settle()
    }

    @Test
    fun aRemoteUnlinkClearsThePhonesAndARevealedPin() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        val phone = phones.state.value.phones.first { !it.isDisabled }
        phones.startRevealPin(phone)
        phones.onPasswordChange(randomPassword())
        phones.confirm()
        main.settle()
        assertNotNull(phones.state.value.revealedPin)

        core.applyScenario(FakeScenario.UNLINKED_BY_SERVER)
        main.settle()
        assertTrue(phones.state.value.phones.isEmpty())
        assertNull(phones.state.value.revealedPin)
    }

    @Test
    fun aDisconnectOnThisPhoneClearsThePhonesOfThatAccount() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        assertTrue(phones.state.value.phones.isNotEmpty())

        blocking { core.disconnect(core.disconnectPreview()) }
        main.settle()
        assertTrue(phones.state.value.phones.isEmpty())
    }

    @Test
    fun allNoneAndChosenReachTheCoreAsThreeDifferentChoices() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        val phone = phones.state.value.phones.first { !it.isDisabled }
        val code = phones.state.value.accountCodes.first()

        fun choose(mode: PhoneCodesMode, chosen: String? = null): List<String>? {
            phones.editCodes(phone)
            phones.onCodesModeChange(mode)
            if (chosen != null) phones.toggleCode(chosen)
            phones.confirm()
            main.settle()
            return blocking { core.phones() }.first { it.id == phone.id }.codeIds
        }

        assertNull(choose(PhoneCodesMode.ALL))
        assertEquals(emptyList<String>(), choose(PhoneCodesMode.NONE))
        assertEquals(listOf(code.id), choose(PhoneCodesMode.CHOSEN, code.id))
    }

    @Test
    fun aSavedChoiceClosesTheDialogEvenWhenTheRefreshAfterItFails() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        var refreshFails = false
        val flaky = object : SheshCore by core {
            override suspend fun phones(): List<Phone> = if (refreshFails) throw CoreException(NETWORK_ERROR) else core.phones()
        }
        val phones = phonesOver(flaky)
        val phone = phones.state.value.phones.first { !it.isDisabled }
        phones.editCodes(phone)
        phones.onCodesModeChange(PhoneCodesMode.NONE)
        refreshFails = true
        phones.confirm()
        main.settle()
        assertEquals(PhoneDialog.None, phones.state.value.dialog)
        assertEquals(emptyList<String>(), blocking { core.phones() }.first { it.id == phone.id }.codeIds)
    }

    @Test
    fun aPhoneWithOnlyCodesThisPhoneLacksOpensAsChosenNotNone() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        val phone = phones.state.value.phones.first { !it.isDisabled }.copy(codeIds = emptyList(), codesNotOnThisPhone = listOf(SERVER_ONLY_ID))
        phones.editCodes(phone)
        assertEquals(PhoneCodesMode.CHOSEN, (phones.state.value.dialog as PhoneDialog.Codes).mode)

        phones.editCodes(phone.copy(codesNotOnThisPhone = emptyList()))
        assertEquals(PhoneCodesMode.NONE, (phones.state.value.dialog as PhoneDialog.Codes).mode)
    }

    private companion object {
        const val SERVER_ONLY_ID = "server-only-code"
        const val NETWORK_ERROR = "network_error"
    }
}
