package net.shesh.android.settings

import net.shesh.android.support.InMemorySharedPreferences
import net.shesh.android.support.RecordingLocales
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageControllerTest {
    private val prefs = AppPreferences(InMemorySharedPreferences())
    private val locales = RecordingLocales()

    private fun controller() = LanguageController(prefs, locales)

    @Test
    fun followingTheAccountIsTheDefault() {
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, controller().choice.value)
        assertTrue(prefs.followAccountLanguage)
    }

    @Test
    fun accountLanguageIsAppliedWhenItArrivesWhileFollowing() {
        controller().onAccountLanguage(HEBREW)
        assertEquals(listOf(HEBREW), locales.applied)
        assertEquals(HEBREW, prefs.lastAppliedLocale)
    }

    @Test
    fun legacyHebrewAccountTagIsAppliedAsHebrew() {
        controller().onAccountLanguage(LEGACY_HEBREW)
        assertEquals(listOf(HEBREW), locales.applied)
    }

    @Test
    fun followingWithoutAnAccountLanguageUsesTheSystemLanguage() {
        locales.currentTag = ENGLISH
        controller().onAccountLanguage(null)
        assertEquals(listOf(LanguageController.SYSTEM), locales.applied)
    }

    @Test
    fun accountLanguageAlreadyInEffectIsNotAppliedAgain() {
        locales.currentTag = LEGACY_HEBREW
        controller().onAccountLanguage(HEBREW)
        assertEquals(emptyList<String>(), locales.applied)
    }

    @Test
    fun choosingHebrewStopsFollowingTheAccount() {
        val controller = controller()
        controller.select(LanguageChoice.HEBREW)
        controller.onAccountLanguage(ENGLISH)
        assertEquals(LanguageChoice.HEBREW, controller.choice.value)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(HEBREW, locales.currentTag)
    }

    @Test
    fun choosingEnglishStopsFollowingTheAccount() {
        val controller = controller()
        controller.onAccountLanguage(HEBREW)
        controller.select(LanguageChoice.ENGLISH)
        controller.onAccountLanguage(HEBREW)
        assertEquals(LanguageChoice.ENGLISH, controller.choice.value)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(ENGLISH, locales.currentTag)
    }

    @Test
    fun choosingFollowAgainAppliesTheKnownAccountLanguage() {
        val controller = controller()
        controller.select(LanguageChoice.HEBREW)
        controller.onAccountLanguage(ENGLISH)
        controller.select(LanguageChoice.FOLLOW_ACCOUNT)
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, controller.choice.value)
        assertTrue(prefs.followAccountLanguage)
        assertEquals(ENGLISH, locales.currentTag)
    }

    @Test
    fun choosingFollowWithoutAnAccountReturnsToTheSystemLanguage() {
        val controller = controller()
        controller.select(LanguageChoice.ENGLISH)
        controller.select(LanguageChoice.FOLLOW_ACCOUNT)
        assertEquals(LanguageController.SYSTEM, locales.currentTag)
    }

    @Test
    fun choiceSurvivesARestart() {
        controller().select(LanguageChoice.ENGLISH)
        val restarted = controller()
        restarted.onStart()
        assertEquals(LanguageChoice.ENGLISH, restarted.choice.value)
    }

    @Test
    fun changingTheLanguageInSystemSettingsStopsFollowing() {
        controller().onAccountLanguage(HEBREW)
        locales.currentTag = ENGLISH
        val restarted = controller()
        restarted.onStart()
        restarted.onAccountLanguage(HEBREW)
        assertEquals(LanguageChoice.ENGLISH, restarted.choice.value)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(ENGLISH, locales.currentTag)
        assertEquals(listOf(HEBREW), locales.applied)
    }

    @Test
    fun choosingHebrewInSystemSettingsSelectsHebrew() {
        controller().select(LanguageChoice.ENGLISH)
        locales.currentTag = LEGACY_HEBREW
        val restarted = controller()
        restarted.onStart()
        assertEquals(LanguageChoice.HEBREW, restarted.choice.value)
        assertFalse(prefs.followAccountLanguage)
    }

    @Test
    fun hebrewAndLegacyHebrewTagsAreNotASystemSettingsChange() {
        controller().onAccountLanguage(HEBREW)
        locales.currentTag = LEGACY_HEBREW
        val restarted = controller()
        restarted.onStart()
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, restarted.choice.value)
        assertTrue(prefs.followAccountLanguage)
    }

    @Test
    fun regionalTagIsNotASystemSettingsChange() {
        controller().select(LanguageChoice.ENGLISH)
        locales.currentTag = ENGLISH_US
        val restarted = controller()
        restarted.onStart()
        assertEquals(LanguageChoice.ENGLISH, restarted.choice.value)
    }

    @Test
    fun resettingToSystemDefaultInSystemSettingsStopsFollowing() {
        controller().onAccountLanguage(HEBREW)
        locales.currentTag = LanguageController.SYSTEM
        val restarted = controller()
        restarted.onStart()
        restarted.onAccountLanguage(HEBREW)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(LanguageController.SYSTEM, locales.currentTag)
        assertEquals(LanguageChoice.ENGLISH, restarted.choice.value)
    }

    @Test
    fun resettingToSystemDefaultShowsTheSystemLanguageAsTheChoice() {
        locales.systemTag = HEBREW
        controller().onAccountLanguage(ENGLISH)
        locales.currentTag = LanguageController.SYSTEM
        val restarted = controller()
        restarted.onStart()
        assertEquals(LanguageChoice.HEBREW, restarted.choice.value)
    }

    @Test
    fun firstStartWithoutAnAppLanguageChangesNothing() {
        val controller = controller()
        controller.onStart()
        assertEquals(LanguageChoice.FOLLOW_ACCOUNT, controller.choice.value)
        assertTrue(prefs.followAccountLanguage)
        assertEquals(emptyList<String>(), locales.applied)
    }

    @Test
    fun languageChosenInSystemSettingsBeforeTheFirstStartStopsFollowing() {
        locales.currentTag = ENGLISH
        val controller = controller()
        controller.onStart()
        controller.onAccountLanguage(HEBREW)
        assertEquals(LanguageChoice.ENGLISH, controller.choice.value)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(emptyList<String>(), locales.applied)
    }

    @Test
    fun languageChangedInSystemSettingsWhileTheAppRunsStopsFollowingAtTheNextStart() {
        val controller = controller()
        controller.onStart()
        controller.onAccountLanguage(HEBREW)
        locales.currentTag = ENGLISH
        controller.onStart()
        controller.onAccountLanguage(HEBREW)
        assertEquals(LanguageChoice.ENGLISH, controller.choice.value)
        assertFalse(prefs.followAccountLanguage)
        assertEquals(ENGLISH, locales.currentTag)
    }

    private companion object {
        const val HEBREW = "he"
        const val LEGACY_HEBREW = "iw"
        const val ENGLISH = "en"
        const val ENGLISH_US = "en-US"
    }
}
