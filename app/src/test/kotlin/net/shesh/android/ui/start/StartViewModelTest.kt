package net.shesh.android.ui.start

import net.shesh.android.core.ShortcutState
import net.shesh.android.core.VaultState
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.randomPassword
import net.shesh.android.ui.app.Authenticate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StartViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val core = FakeCore(latencyMillis = 0)
    private val viewModel = main.track(StartViewModel(core))
    private var prompts = 0
    private val accept: Authenticate = { cipher ->
        prompts++
        cipher
    }

    private fun createVault(password: String, confirmation: String = password) {
        viewModel.onPasswordChange(password)
        viewModel.onConfirmationChange(confirmation)
        viewModel.createVault()
        main.settle()
    }

    @Test
    fun tooShortPasswordIsRefusedWithoutCreatingTheVault() {
        createVault(SHORT_PASSWORD)
        assertTrue(viewModel.create.value.tooShort)
        assertFalse(viewModel.create.value.canSubmit)
        assertEquals(VaultState.NO_VAULT, core.vaultState.value)
    }

    @Test
    fun mismatchedConfirmationIsRefusedWithoutCreatingTheVault() {
        createVault(MASTER_PASSWORD, MASTER_PASSWORD + EXTRA)
        assertTrue(viewModel.create.value.mismatch)
        assertFalse(viewModel.create.value.tooShort)
        assertEquals(VaultState.NO_VAULT, core.vaultState.value)
    }

    @Test
    fun editingThePasswordClearsTheShortAndMismatchFlags() {
        createVault(SHORT_PASSWORD)
        viewModel.onPasswordChange(MASTER_PASSWORD)
        assertFalse(viewModel.create.value.tooShort)
        assertFalse(viewModel.create.value.mismatch)
    }

    @Test
    fun matchingLongPasswordCreatesAnUnlockedVaultAndShowsWelcome() {
        createVault(MASTER_PASSWORD)
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
        assertTrue(viewModel.showWelcome.value)
        assertEquals(CreateVaultUiState(), viewModel.create.value)
        assertNotNull(core.snapshot.value)
        viewModel.finishWelcome()
        assertFalse(viewModel.showWelcome.value)
    }

    @Test
    fun wrongPasswordKeepsTheVaultLocked() {
        createVault(MASTER_PASSWORD)
        blocking { core.lock() }
        viewModel.onUnlockPasswordChange(MASTER_PASSWORD + EXTRA)
        viewModel.unlockWithPassword()
        main.settle()
        assertEquals(WRONG_PASSWORD, viewModel.unlock.value.errorCode)
        assertEquals(VaultState.LOCKED, core.vaultState.value)
        assertNull(core.snapshot.value)
    }

    @Test
    fun typingAgainClearsTheUnlockError() {
        createVault(MASTER_PASSWORD)
        blocking { core.lock() }
        viewModel.onUnlockPasswordChange(MASTER_PASSWORD + EXTRA)
        viewModel.unlockWithPassword()
        main.settle()
        viewModel.onUnlockPasswordChange(MASTER_PASSWORD)
        assertNull(viewModel.unlock.value.errorCode)
    }

    @Test
    fun rightPasswordUnlocksAndClearsTheForm() {
        createVault(MASTER_PASSWORD)
        blocking { core.lock() }
        viewModel.onUnlockPasswordChange(MASTER_PASSWORD)
        viewModel.unlockWithPassword()
        main.settle()
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
        assertEquals("", viewModel.unlock.value.password)
        assertNull(viewModel.unlock.value.errorCode)
        assertTrue(core.snapshot.value?.codes.orEmpty().isNotEmpty())
    }

    @Test
    fun shortcutUnlockIsRefusedWhileTheShortcutIsOff() {
        createVault(MASTER_PASSWORD)
        blocking { core.lock() }
        viewModel.onUnlockScreenShown(accept)
        main.settle()
        assertEquals(0, prompts)
        viewModel.unlockWithShortcut(accept)
        main.settle()
        assertEquals(0, prompts)
        assertEquals(SHORTCUT_UNUSABLE, viewModel.unlock.value.errorCode)
        assertEquals(VaultState.LOCKED, core.vaultState.value)
    }

    @Test
    fun aShortcutTheSystemInvalidatedIsExplainedOnceWithoutAPasswordError() {
        createVault(MASTER_PASSWORD)
        blocking { core.lock() }
        core.applyScenario(FakeScenario.SHORTCUT_INVALIDATED)
        viewModel.unlockWithShortcut(accept)
        main.settle()
        assertEquals(0, prompts)
        assertEquals(ShortcutState.INVALIDATED, viewModel.unlock.value.shortcut)
        assertNull(viewModel.unlock.value.errorCode)
        assertEquals(VaultState.LOCKED, core.vaultState.value)
    }

    @Test
    fun shortcutUnlocksWhenItIsOn() {
        createVault(MASTER_PASSWORD)
        blocking {
            core.setShortcutEnabled(true)
            core.lock()
        }
        viewModel.onUnlockScreenShown(accept)
        main.settle()
        assertEquals(1, prompts)
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
    }

    @Test
    fun cancellingThePromptLeavesTheVaultLockedWithoutAnError() {
        createVault(MASTER_PASSWORD)
        blocking {
            core.setShortcutEnabled(true)
            core.lock()
        }
        viewModel.unlockWithShortcut { null }
        main.settle()
        assertEquals(VaultState.LOCKED, core.vaultState.value)
        assertNull(viewModel.unlock.value.errorCode)
        assertFalse(viewModel.unlock.value.busy)
    }

    @Test
    fun shortcutUnlockClearsAWrongPasswordTypedBefore() {
        createVault(MASTER_PASSWORD)
        blocking {
            core.setShortcutEnabled(true)
            core.lock()
        }
        viewModel.onUnlockPasswordChange(MASTER_PASSWORD + EXTRA)
        viewModel.unlockWithPassword()
        main.settle()
        viewModel.unlockWithShortcut(accept)
        main.settle()
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
        assertEquals("", viewModel.unlock.value.password)
        assertNull(viewModel.unlock.value.errorCode)
    }

    @Test
    fun strengthGrowsWithLengthAndVariety() {
        assertEquals(PasswordStrength.EMPTY, StartViewModel.strengthOf(""))
        assertEquals(PasswordStrength.WEAK, StartViewModel.strengthOf("Ab1!"))
        assertEquals(PasswordStrength.FAIR, StartViewModel.strengthOf("abcdefgh"))
        assertEquals(PasswordStrength.GOOD, StartViewModel.strengthOf("abcdefghijkl"))
        assertEquals(PasswordStrength.STRONG, StartViewModel.strengthOf("Abcdefghijkl12"))
    }

    private companion object {
        val SHORT_PASSWORD = randomPassword(5)
        const val EXTRA = "x"
        const val WRONG_PASSWORD = "wrong_password"
        const val SHORTCUT_UNUSABLE = "shortcut_unusable"
    }
}
