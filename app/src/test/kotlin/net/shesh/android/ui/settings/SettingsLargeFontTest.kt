package net.shesh.android.ui.settings

import android.content.Context
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsLargeFontTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aSwitchRowWithADescriptionGrowsAndStaysUsableAtDoubleFontSize() {
        val requests = mutableListOf<Boolean>()
        compose.setContent {
            WithFontScale(DOUBLE) {
                SheshTheme(dark = false) {
                    SettingsTopicScreen(
                        topic = SettingsTopic.SECURITY,
                        state = SettingsUiState(),
                        actions = recordingSettingsActions(onScreenCaptureChange = requests::add),
                    )
                }
            }
        }
        val row = compose.onNode(hasText(context.getString(R.string.settings_screen_capture)) and isToggleable())
        row.performScrollTo()
            .assertIsDisplayed()
            .assert(hasText(context.getString(R.string.settings_screen_capture_desc)))
            .assertHeightIsAtLeast(GROWN_ROW)
            .assertIsOff()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val bounds = row.getUnclippedBoundsInRoot()
        assertTrue(bounds.left >= screen.left)
        assertTrue(bounds.right <= screen.right)
        row.performClick()
        assertEquals(listOf(true), requests)
    }

    private companion object {
        const val DOUBLE = 2f
        val GROWN_ROW = 90.dp
    }
}
