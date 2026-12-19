package net.shesh.android.ui.settings

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theSecuritySectionOffersScreenCaptureSwitchedOff() {
        val requests = mutableListOf<Boolean>()
        compose.setContent {
            SheshTheme(dark = false) { SettingsScreen(state = SettingsUiState(), actions = actions(requests::add)) }
        }
        compose.onNodeWithText(context.getString(R.string.settings_section_security)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture))
            .performScrollTo()
            .assertIsOff()
            .performClick()
        assertEquals(listOf(true), requests)
    }

    @Test
    fun anUnsavedScreenCaptureSettingWarnsUnderTheSwitch() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsScreen(state = SettingsUiState(screenCaptureNotSaved = true), actions = actions {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_section_security)).performScrollTo().performClick()
        val warning = context.getString(R.string.settings_screen_capture_not_saved)
        compose.onNodeWithText(warning).performScrollTo().assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(hasText(warning) or hasAnyDescendant(hasText(warning)))
    }

    private fun actions(onScreenCaptureChange: (Boolean) -> Unit) = SettingsActions(
        onConnect = {},
        onAccount = {},
        onImport = {},
        onExport = {},
        onFolders = {},
        onChangePassword = {},
        onShortcutChange = {},
        onConfirmShortcut = {},
        onCancelShortcut = {},
        onAutoLockChange = {},
        onClipboardClearChange = {},
        onScreenCaptureChange = onScreenCaptureChange,
        onThemeChange = {},
        onLanguageChange = {},
        onAnalyticsChange = {},
        onCrashReportsChange = {},
        onPolicy = {},
        onAbout = {},
        onBack = {},
    )
}
