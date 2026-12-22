package net.shesh.android.ui.settings

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.TestSheshApplication
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.navigation.Routes
import net.shesh.android.ui.app.analyticsScreenOf
import net.shesh.android.ui.app.settingsPages
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private val app: TestSheshApplication = ApplicationProvider.getApplicationContext()
    private lateinit var nav: NavHostController

    private fun text(@StringRes id: Int): String = app.getString(id)

    private fun showSettings() {
        val container = app.container
        compose.setContent {
            val settingsVm = viewModel {
                SettingsViewModel(container.core, container.preferences, container.language, container.appVersion) {}
            }
            nav = rememberNavController()
            SheshTheme(dark = false) {
                NavHost(navController = nav, startDestination = Routes.SETTINGS) { settingsPages(nav, settingsVm, container, onLock = {}) }
            }
        }
    }

    private fun openTopic(@StringRes title: Int) {
        compose.onNode(hasText(text(title)) and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun aTopicOpensOnItsOwnPageAndBackReturnsToTheRoot() {
        showSettings()
        compose.onNode(hasText(text(R.string.settings_title)) and isHeading()).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.settings_change_password)).assertDoesNotExist()

        openTopic(R.string.settings_section_security)
        assertEquals(Routes.SETTINGS_TOPIC_PATTERN, nav.currentDestination?.route)
        compose.onNode(hasText(text(R.string.settings_section_security)) and isHeading()).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.settings_change_password)).assertIsDisplayed()

        compose.onNode(hasText(text(R.string.settings_title)) and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(Routes.SETTINGS, nav.currentDestination?.route)
        compose.onNode(hasText(text(R.string.settings_title)) and isHeading()).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.settings_change_password)).assertDoesNotExist()
    }

    @Test
    fun everyTopicPageCountsAsSettingsInTheUsageStatistics() {
        showSettings()
        assertEquals(AnalyticsScreen.SETTINGS, analyticsScreenOf(nav.currentDestination?.route))
        TOPICS.forEach { title ->
            openTopic(title)
            assertEquals(Routes.SETTINGS_TOPIC_PATTERN, nav.currentDestination?.route)
            assertEquals(AnalyticsScreen.SETTINGS, analyticsScreenOf(nav.currentDestination?.route))
            compose.onNode(hasText(text(title)) and isHeading()).assertIsDisplayed()
            compose.runOnUiThread { nav.popBackStack() }
            compose.waitForIdle()
        }
    }

    @Test
    fun theRootLoadsTheAutoLockChoiceThatTheSecurityTopicShows() {
        showSettings()
        openTopic(R.string.settings_section_security)
        compose.onNodeWithText(text(R.string.settings_auto_lock)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.settings_loading)).assertDoesNotExist()
    }

    private companion object {
        val TOPICS = listOf(
            R.string.settings_section_data,
            R.string.settings_section_security,
            R.string.settings_section_display,
            R.string.settings_section_about,
        )
    }
}
