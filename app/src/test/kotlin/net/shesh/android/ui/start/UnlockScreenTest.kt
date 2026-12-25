package net.shesh.android.ui.start

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.randomPassword
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class UnlockScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private var submits = 0
    private var shortcutOpens = 0

    private fun show(state: UnlockUiState, fontScale: Float = 1f) {
        compose.setContent {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) {
                    UnlockScreen(
                        state = state,
                        actions = UnlockActions(onPasswordChange = {}, onSubmit = { submits += 1 }, onOpenShortcut = { shortcutOpens += 1 }),
                        appearance = AppearancePickers(ThemeChoice.SYSTEM, LanguageChoice.FOLLOW_ACCOUNT, {}, {}),
                    )
                }
            }
        }
    }

    private fun shortcutLink() = compose.onNode(hasText(context.getString(R.string.unlock_shortcut_button)) and hasClickAction())

    @Test
    fun theUnlockButtonReadsUnlockInEnglishAndSubmitsThePassword() {
        show(UnlockUiState(password = randomPassword()))
        compose.onNode(hasText(context.getString(R.string.unlock_title)) and isHeading()).assertIsDisplayed()
        compose.onNode(hasText(ENGLISH_UNLOCK) and hasClickAction()).performScrollTo().assertIsEnabled().performClick()
        assertEquals(1, submits)
    }

    @Test
    @Config(qualifiers = "iw")
    fun theUnlockButtonReadsKnisaInHebrew() {
        show(UnlockUiState(password = randomPassword()))
        compose.onNode(hasText(HEBREW_UNLOCK) and hasClickAction()).performScrollTo().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun theUnlockButtonWaitsForAPassword() {
        show(UnlockUiState())
        compose.onNode(hasText(ENGLISH_UNLOCK) and hasClickAction()).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun theFingerprintLinkOpensTheSameShortcutPromptAsBefore() {
        show(UnlockUiState(shortcut = ShortcutState.ON))
        shortcutLink().performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
        assertEquals(1, shortcutOpens)
        assertEquals(0, submits)
    }

    @Test
    fun theFingerprintLinkWaitsWhileTheVaultIsUnlocking() {
        show(UnlockUiState(password = randomPassword(), busy = true, shortcut = ShortcutState.ON))
        shortcutLink().performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun theFingerprintLinkIsAbsentWhenTheShortcutIsOff() {
        show(UnlockUiState(shortcut = ShortcutState.OFF))
        compose.onAllNodesWithText(context.getString(R.string.unlock_shortcut_button)).assertCountEquals(0)
    }

    @Test
    fun aShortcutThatWasTurnedOffShowsItsNoteAndNoFingerprintLink() {
        show(UnlockUiState(shortcut = ShortcutState.INVALIDATED))
        compose.onNodeWithText(context.getString(R.string.unlock_shortcut_invalidated)).performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText(context.getString(R.string.unlock_shortcut_button)).assertCountEquals(0)
    }

    @Test
    fun theLockScreenKeepsItsButtonAndFingerprintLinkReachableAtDoubleFontSize() {
        show(UnlockUiState(password = randomPassword(), shortcut = ShortcutState.ON), fontScale = DOUBLE)
        compose.onNode(hasText(ENGLISH_UNLOCK) and hasClickAction()).performScrollTo().assertIsDisplayed().assertIsEnabled()
        shortcutLink().performScrollTo().assertIsDisplayed().assertIsEnabled()
    }

    private companion object {
        const val ENGLISH_UNLOCK = "Unlock"
        const val HEBREW_UNLOCK = "כניסה"
        const val DOUBLE = 2f
    }
}
