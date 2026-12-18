package net.shesh.android.ui.app

import net.shesh.android.core.AppWall
import net.shesh.android.core.VaultState
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeCrashReports
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.LanguageController
import net.shesh.android.support.InMemorySharedPreferences
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.RecordingLocales
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val preferences = AppPreferences(InMemorySharedPreferences())
    private val locales = RecordingLocales()

    private fun appOver(core: FakeCore): AppViewModel = main.track(
        AppViewModel(core, FakeCrashReports(core), preferences, LanguageController(preferences, locales), core),
    ).also { main.settle() }

    private fun AppViewModel.switchTo(scenario: FakeScenario) {
        applyScenario(scenario)
        main.settle()
    }

    @Test
    fun updateRequiredScenarioShowsTheUpdateWall() {
        val app = appOver(unlockedFakeCore())
        app.switchTo(FakeScenario.UPDATE_REQUIRED)
        assertEquals(AppWall.UPDATE_REQUIRED, app.state.value.wall)
    }

    @Test
    fun unlinkedByServerScenarioShowsTheWallUntilDismissed() {
        val core = unlockedFakeCore()
        val app = appOver(core)
        app.switchTo(FakeScenario.UNLINKED_BY_SERVER)
        assertEquals(AppWall.UNLINKED_BY_SERVER, app.state.value.wall)
        assertTrue(app.state.value.linked)
        app.dismissWall()
        main.settle()
        assertEquals(AppWall.NONE, app.state.value.wall)
        assertFalse(app.state.value.linked)
        assertTrue(core.codes().none { it.onAccount })
        assertTrue(core.codes().isNotEmpty())
    }

    @Test
    fun ordinaryScenarioShowsNoWall() {
        val app = appOver(unlockedFakeCore())
        app.switchTo(FakeScenario.UPDATE_REQUIRED)
        app.switchTo(FakeScenario.LINKED)
        assertEquals(AppWall.NONE, app.state.value.wall)
        assertTrue(app.state.value.linked)
    }

    @Test
    fun lockingClosesTheVault() {
        val core = unlockedFakeCore()
        val app = appOver(core)
        assertEquals(VaultState.UNLOCKED, app.state.value.vaultState)
        app.lock()
        main.settle()
        assertEquals(VaultState.LOCKED, app.state.value.vaultState)
        assertNull(core.snapshot.value)
    }

    @Test
    fun linkedAccountLanguageIsAppliedWhileFollowing() {
        val app = appOver(unlockedFakeCore())
        app.switchTo(FakeScenario.LINKED)
        assertEquals(ACCOUNT_LANGUAGE, locales.currentTag)
    }

    @Test
    fun waitingCrashReportAsksForConsentOnce() {
        val app = appOver(unlockedFakeCore())
        app.switchTo(FakeScenario.CRASH_REPORT_WAITING)
        assertTrue(app.state.value.askCrashConsent)
        app.answerCrashConsent(send = false)
        main.settle()
        assertFalse(app.state.value.askCrashConsent)
        app.switchTo(FakeScenario.CRASH_REPORT_WAITING)
        assertFalse(app.state.value.askCrashConsent)
    }

    @Test
    fun previewScenariosAreOfferedWithTheFakeCore() {
        assertEquals(FakeScenario.entries, appOver(unlockedFakeCore()).scenarios)
    }

    private companion object {
        const val ACCOUNT_LANGUAGE = "he"
    }
}
