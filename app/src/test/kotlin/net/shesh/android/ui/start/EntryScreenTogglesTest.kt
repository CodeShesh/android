package net.shesh.android.ui.start

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntryScreenTogglesTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val chosen = mutableListOf<Any>()

    private val kept = AppearancePickers(
        theme = ThemeChoice.DARK,
        language = LanguageChoice.HEBREW,
        onThemeChange = { chosen += it },
        onLanguageChange = { chosen += it },
    )

    private fun show(screen: @Composable (AppearancePickers) -> Unit) =
        compose.setContent { SheshTheme(dark = true) { screen(kept) } }

    private fun text(id: Int): String = context.getString(id)

    private fun assertShowsTheKeptChoiceAndReportsANewOne() {
        compose.onNodeWithText(text(R.string.appearance_language_hebrew)).assertIsSelected()
        compose.onNodeWithText(text(R.string.appearance_language_english)).assertIsNotSelected()
        compose.onNodeWithContentDescription(text(R.string.appearance_theme_dark)).assertIsSelected()
        compose.onNodeWithContentDescription(text(R.string.appearance_theme_light)).assertIsNotSelected()
        compose.onNodeWithText(text(R.string.appearance_language_english)).performClick()
        compose.onNodeWithContentDescription(text(R.string.appearance_theme_light)).performClick()
        assertEquals(listOf<Any>(LanguageChoice.ENGLISH, ThemeChoice.LIGHT), chosen)
    }

    @Test
    fun welcomeShowsTheChosenLanguageAndThemeAndLetsThemChange() {
        show { appearance -> WelcomeScreen(onConnect = {}, onUseLocally = {}, appearance = appearance) }
        assertShowsTheKeptChoiceAndReportsANewOne()
    }

    @Test
    fun connectShowsTheChosenLanguageAndThemeAndLetsThemChange() {
        show { appearance ->
            ConnectScreen(
                state = ConnectUiState(),
                actions = ConnectActions(
                    onServerUrlChange = {},
                    onToggleAdvanced = {},
                    onStart = {},
                    onOpenBrowser = {},
                    onCancel = {},
                    onRetry = {},
                    onDone = {},
                    onBack = {},
                    onDisconnectAndConnect = {},
                ),
                appearance = appearance,
            )
        }
        assertShowsTheKeptChoiceAndReportsANewOne()
    }
}
