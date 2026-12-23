package net.shesh.android.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.codes.CodesScreen
import net.shesh.android.ui.start.AppearancePickers
import net.shesh.android.ui.start.CreateVaultActions
import net.shesh.android.ui.start.CreateVaultScreen
import net.shesh.android.ui.start.CreateVaultUiState
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LargeFontTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun createVaultScreenKeepsItsButtonReachableAtDoubleFontSize() {
        compose.setContent {
            WithFontScale(DOUBLE) {
                SheshTheme(dark = false) {
                    CreateVaultScreen(
                        state = CreateVaultUiState(password = MASTER_PASSWORD, confirmation = MASTER_PASSWORD),
                        actions = CreateVaultActions({}, {}, {}),
                        appearance = AppearancePickers(ThemeChoice.SYSTEM, LanguageChoice.FOLLOW_ACCOUNT, {}, {}),
                    )
                }
            }
        }
        compose.onNode(hasText(context.getString(R.string.create_title)) and isHeading()).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(context.getString(R.string.create_submit)) and hasClickAction()).performScrollTo().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun codesListKeepsCardsAndTheAddButtonReachableAtDoubleFontSize() {
        val state = codesStateFrom(unlockedFakeCore())
        compose.setContent {
            WithFontScale(DOUBLE) {
                SheshTheme(dark = false) { CodesScreen(state = state, actions = recordingCodesActions()) }
            }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.codes_add)).assertIsDisplayed()
        compose.onNode(hasContentDescription(GOOGLE, substring = true) and hasClickAction()).assertIsDisplayed()
    }

    private companion object {
        const val DOUBLE = 2f
        const val GOOGLE = "Google"
    }
}
