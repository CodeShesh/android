package net.shesh.android.ui.settings

import net.shesh.android.core.VaultState
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.LanguageController
import net.shesh.android.support.InMemorySharedPreferences
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.randomPassword
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.RecordingLocales
import net.shesh.android.support.blocking
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val preferences = AppPreferences(InMemorySharedPreferences())
    private val locales = RecordingLocales()

    private fun settingsOver(core: FakeCore): SettingsViewModel =
        main.track(SettingsViewModel(core, preferences, LanguageController(preferences, locales), APP_VERSION)).also {
            it.load()
            main.settle()
        }

    private fun SettingsViewModel.autoLockChoices(): List<Int?> = requireNotNull(state.value.security).autoLockChoices

    @Test
    fun personalVaultOffersEveryAutoLockChoiceIncludingNever() {
        val settings = settingsOver(unlockedFakeCore())
        assertEquals(listOf(1, 5, 15, 30, null), settings.autoLockChoices())
    }

    @Test
    fun organizationCeilingCapsTheAutoLockChoices() {
        val settings = settingsOver(unlockedFakeCore(FakeScenario.ORGANIZATION_AUTOLOCK_7))
        val choices = settings.autoLockChoices()
        assertFalse(null in choices)
        assertTrue(choices.filterNotNull().all { it <= 7 })
        assertTrue(choices.isNotEmpty())
    }

    @Test
    fun choosingNeverUnderACeilingLocksAtTheCeiling() {
        val settings = settingsOver(unlockedFakeCore(FakeScenario.ORGANIZATION_AUTOLOCK_7))
        settings.setAutoLock(null)
        main.settle()
        val security = requireNotNull(settings.state.value.security)
        assertEquals(7, security.autoLockMinutes)
        assertTrue(7 in security.autoLockChoices)
        assertFalse(null in security.autoLockChoices)
    }

    @Test
    fun choosingLongerThanTheCeilingLocksAtTheCeiling() {
        val settings = settingsOver(unlockedFakeCore(FakeScenario.ORGANIZATION_AUTOLOCK_7))
        settings.setAutoLock(30)
        main.settle()
        assertEquals(7, settings.state.value.security?.autoLockMinutes)
    }

    @Test
    fun failClosedPolicyAllowsOnlyOneMinute() {
        val settings = settingsOver(unlockedFakeCore(FakeScenario.FAIL_CLOSED))
        assertEquals(listOf(1), settings.autoLockChoices())
        assertEquals(1, settings.state.value.security?.autoLockMinutes)
    }

    @Test
    fun changingThePasswordNeedsAMatchingConfirmation() {
        val settings = settingsOver(unlockedFakeCore())
        settings.onCurrentPasswordChange(MASTER_PASSWORD)
        settings.onNewPasswordChange(NEW_PASSWORD)
        settings.onConfirmPasswordChange(NEW_PASSWORD + MISMATCH)
        settings.changePassword()
        main.settle()
        assertTrue(settings.state.value.changePassword.mismatch)
        assertFalse(settings.state.value.changePassword.done)
    }

    @Test
    fun changingThePasswordNeedsTheCurrentPassword() {
        val settings = settingsOver(unlockedFakeCore())
        settings.onCurrentPasswordChange(NEW_PASSWORD)
        settings.onNewPasswordChange(NEW_PASSWORD)
        settings.onConfirmPasswordChange(NEW_PASSWORD)
        settings.changePassword()
        main.settle()
        assertEquals(WRONG_PASSWORD, settings.state.value.errorCode)
        assertFalse(settings.state.value.changePassword.done)
    }

    @Test
    fun changedPasswordUnlocksTheVault() {
        val core = unlockedFakeCore()
        val settings = settingsOver(core)
        settings.onCurrentPasswordChange(MASTER_PASSWORD)
        settings.onNewPasswordChange(NEW_PASSWORD)
        settings.onConfirmPasswordChange(NEW_PASSWORD)
        settings.changePassword()
        main.settle()
        assertTrue(settings.state.value.changePassword.done)
        assertNull(settings.state.value.errorCode)
        blocking {
            core.lock()
            core.unlock(NEW_PASSWORD)
        }
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
    }

    @Test
    fun choosingALanguageIsShownAndApplied() {
        val settings = settingsOver(unlockedFakeCore())
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, settings.state.value.language)
        settings.setLanguage(LanguageChoice.HEBREW)
        main.settle()
        assertEquals(LanguageChoice.HEBREW, settings.state.value.language)
        assertEquals(HEBREW, locales.currentTag)
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        val NEW_PASSWORD = randomPassword()
        const val MISMATCH = "x"
        const val WRONG_PASSWORD = "wrong_password"
        const val HEBREW = "he"
    }
}
