package net.shesh.android.ui.settings

import kotlinx.coroutines.runBlocking
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.DEFAULT_CLIPBOARD_CLEAR_SECONDS
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.LanguageController
import net.shesh.android.support.InMemorySharedPreferences
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.RecordingLocales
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

    private val sharedPreferences = InMemorySharedPreferences()
    private val preferences = AppPreferences(sharedPreferences)
    private val locales = RecordingLocales()
    private var autoLockReloads = 0

    private fun settingsOver(core: FakeCore): SettingsViewModel =
        main.track(SettingsViewModel(core, preferences, LanguageController(preferences, locales), APP_VERSION) { autoLockReloads++ }).also {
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
    fun choosingALanguageIsShownAndApplied() {
        val settings = settingsOver(unlockedFakeCore())
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, settings.state.value.language)
        settings.setLanguage(LanguageChoice.HEBREW)
        main.settle()
        assertEquals(LanguageChoice.HEBREW, settings.state.value.language)
        assertEquals(HEBREW, locales.currentTag)
    }

    @Test
    fun changingTheAutoLockReloadsTheAppTimer() {
        val settings = settingsOver(unlockedFakeCore())
        settings.setAutoLock(15)
        main.settle()
        assertEquals(1, autoLockReloads)
    }

    @Test
    fun clipboardClearingIsOnByDefaultAndCanBeTurnedOff() {
        val settings = settingsOver(unlockedFakeCore())
        assertEquals(DEFAULT_CLIPBOARD_CLEAR_SECONDS, settings.state.value.clipboardClearSeconds)
        settings.setClipboardClear(null)
        main.settle()
        assertNull(settings.state.value.clipboardClearSeconds)
        assertNull(AppPreferences(sharedPreferences).clipboardClearSeconds.value)
    }

    @Test
    fun turningScreenCaptureOnAsksFirstAndSavesNothingUntilAllowed() {
        val settings = settingsOver(unlockedFakeCore())
        assertFalse(settings.state.value.allowScreenCapture)
        settings.requestScreenCapture(true)
        main.settle()
        assertTrue(settings.state.value.screenCaptureConfirmOpen)
        assertFalse(settings.state.value.allowScreenCapture)
        assertFalse(AppPreferences(sharedPreferences.reopen()).allowScreenCapture.value)
        settings.confirmScreenCapture()
        main.settle()
        assertFalse(settings.state.value.screenCaptureConfirmOpen)
        assertTrue(settings.state.value.allowScreenCapture)
        assertNull(settings.state.value.errorCode)
        assertTrue(AppPreferences(sharedPreferences.reopen()).allowScreenCapture.value)
    }

    @Test
    fun cancellingTheScreenCaptureConfirmationKeepsItOff() {
        val settings = settingsOver(unlockedFakeCore())
        settings.requestScreenCapture(true)
        settings.cancelScreenCapture()
        main.settle()
        assertFalse(settings.state.value.screenCaptureConfirmOpen)
        assertFalse(settings.state.value.allowScreenCapture)
        assertFalse(AppPreferences(sharedPreferences.reopen()).allowScreenCapture.value)
    }

    @Test
    fun lockingTheVaultClosesPendingConfirmations() {
        val core = unlockedFakeCore()
        val settings = settingsOver(core)
        settings.requestScreenCapture(true)
        settings.requestShortcut(true)
        main.settle()
        assertTrue(settings.state.value.screenCaptureConfirmOpen)
        assertTrue(settings.state.value.shortcutExplainOpen)
        runBlocking { core.lock() }
        main.settle()
        assertFalse(settings.state.value.screenCaptureConfirmOpen)
        assertFalse(settings.state.value.shortcutExplainOpen)
        assertFalse(settings.state.value.allowScreenCapture)
    }

    @Test
    fun turningScreenCaptureOffSavesWithoutAsking() {
        val settings = settingsOver(unlockedFakeCore())
        settings.requestScreenCapture(true)
        settings.confirmScreenCapture()
        main.settle()
        settings.requestScreenCapture(false)
        main.settle()
        assertFalse(settings.state.value.screenCaptureConfirmOpen)
        assertFalse(settings.state.value.allowScreenCapture)
        assertFalse(AppPreferences(sharedPreferences.reopen()).allowScreenCapture.value)
    }

    @Test
    fun aScreenCaptureSettingThatWasNotSavedStaysOffAndWarnsUntilASaveWorks() {
        val settings = settingsOver(unlockedFakeCore())
        sharedPreferences.diskWritesFail = true
        settings.requestScreenCapture(true)
        settings.confirmScreenCapture()
        main.settle()
        assertFalse(settings.state.value.allowScreenCapture)
        assertTrue(settings.state.value.screenCaptureNotSaved)
        settings.clearError()
        main.settle()
        assertTrue(settings.state.value.screenCaptureNotSaved)
        sharedPreferences.diskWritesFail = false
        settings.requestScreenCapture(true)
        settings.confirmScreenCapture()
        main.settle()
        assertTrue(settings.state.value.allowScreenCapture)
        assertFalse(settings.state.value.screenCaptureNotSaved)
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HEBREW = "he"
    }
}
