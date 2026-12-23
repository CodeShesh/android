package net.shesh.android.ui

import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.MainActivity
import net.shesh.android.R
import net.shesh.android.SheshApplication
import net.shesh.android.settings.LanguageChoice
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [30])
class LocaleLaunchTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @After
    fun resetAppLocales() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }

    @Test
    fun hebrewChosenInTheAppShowsTheHebrewCreateVaultScreenRightToLeft() {
        ApplicationProvider.getApplicationContext<SheshApplication>().container.language.select(LanguageChoice.HEBREW)
        launchAndExpect(HEBREW_TITLE, View.LAYOUT_DIRECTION_RTL)
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewDeviceLanguageShowsTheHebrewCreateVaultScreenRightToLeft() {
        launchAndExpect(HEBREW_TITLE, View.LAYOUT_DIRECTION_RTL)
    }

    @Test
    fun englishShowsTheEnglishCreateVaultScreenLeftToRight() {
        launchAndExpect(ENGLISH_TITLE, View.LAYOUT_DIRECTION_LTR)
    }

    private fun launchAndExpect(title: String, direction: Int) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var showPassword = ""
            scenario.onActivity { activity ->
                assertEquals(direction, activity.resources.configuration.layoutDirection)
                showPassword = activity.getString(R.string.common_show_password)
            }
            compose.onNode(hasText(title) and isHeading()).assertIsDisplayed()
            val icon = compose.onAllNodesWithContentDescription(showPassword)[0].getBoundsInRoot()
            val root = compose.onRoot().getBoundsInRoot()
            val iconCenter = (icon.left + icon.right) / 2
            val rootCenter = (root.left + root.right) / 2
            if (direction == View.LAYOUT_DIRECTION_RTL) {
                assertTrue("password toggle should sit on the left in RTL", iconCenter < rootCenter)
            } else {
                assertTrue("password toggle should sit on the right in LTR", iconCenter > rootCenter)
            }
        }
    }

    private companion object {
        const val HEBREW_TITLE = "יצירת הכספת"
        const val ENGLISH_TITLE = "Create a new vault"
    }
}
