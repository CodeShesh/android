package net.shesh.android.ui.settings

import net.shesh.android.core.VaultState
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.randomPassword
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChangePasswordViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val core = unlockedFakeCore()
    private val form = main.track(ChangePasswordViewModel(core))

    private fun submit(current: String, new: String, confirmation: String = new) {
        form.onCurrentChange(current)
        form.onNewChange(new)
        form.onConfirmationChange(confirmation)
        form.submit()
        main.settle()
    }

    @Test
    fun changingThePasswordNeedsAMatchingConfirmation() {
        submit(MASTER_PASSWORD, NEW_PASSWORD, NEW_PASSWORD + MISMATCH)
        assertTrue(form.state.value.mismatch)
        assertFalse(form.state.value.done)
    }

    @Test
    fun changingThePasswordNeedsTheCurrentPassword() {
        submit(NEW_PASSWORD, NEW_PASSWORD)
        assertEquals(WRONG_PASSWORD, form.state.value.errorCode)
        assertFalse(form.state.value.done)
    }

    @Test
    fun changedPasswordUnlocksTheVault() {
        submit(MASTER_PASSWORD, NEW_PASSWORD)
        assertTrue(form.state.value.done)
        assertNull(form.state.value.errorCode)
        blocking {
            core.lock()
            core.unlock(NEW_PASSWORD)
        }
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
    }

    private companion object {
        val NEW_PASSWORD = randomPassword()
        const val MISMATCH = "x"
        const val WRONG_PASSWORD = "wrong_password"
    }
}
