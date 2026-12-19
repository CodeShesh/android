package net.shesh.android.settings

import net.shesh.android.support.InMemorySharedPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {
    private val stored = InMemorySharedPreferences()

    @Test
    fun screenCaptureIsBlockedOnAFreshInstall() {
        assertFalse(AppPreferences(stored).allowScreenCapture.value)
    }

    @Test
    fun allowingScreenCaptureSurvivesARestart() {
        assertTrue(AppPreferences(stored).setAllowScreenCapture(true))
        assertTrue(AppPreferences(stored.reopen()).allowScreenCapture.value)
    }

    @Test
    fun blockingScreenCaptureAgainSurvivesARestart() {
        val preferences = AppPreferences(stored)
        preferences.setAllowScreenCapture(true)
        assertTrue(preferences.setAllowScreenCapture(false))
        assertFalse(preferences.allowScreenCapture.value)
        assertFalse(AppPreferences(stored.reopen()).allowScreenCapture.value)
    }

    @Test
    fun anUnsavedAllowKeepsCaptureBlockedNowAndAfterALaterSave() {
        val preferences = AppPreferences(stored)
        stored.diskWritesFail = true
        assertFalse(preferences.setAllowScreenCapture(true))
        assertFalse(preferences.allowScreenCapture.value)
        stored.diskWritesFail = false
        preferences.setTheme(ThemeChoice.DARK)
        assertFalse(AppPreferences(stored.reopen()).allowScreenCapture.value)
    }

    @Test
    fun anUnsavedBlockStillBlocksCaptureNow() {
        val preferences = AppPreferences(stored)
        preferences.setAllowScreenCapture(true)
        stored.diskWritesFail = true
        assertFalse(preferences.setAllowScreenCapture(false))
        assertFalse(preferences.allowScreenCapture.value)
    }
}
