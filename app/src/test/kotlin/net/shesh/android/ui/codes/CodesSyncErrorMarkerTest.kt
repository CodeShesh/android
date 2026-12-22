package net.shesh.android.ui.codes

import android.content.Context
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodesSyncErrorMarkerTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun textOfTheRow(text: String): SemanticsNodeInteraction =
        compose.onNodeWithText(text, substring = true, useUnmergedTree = true)

    private fun boundsOf(text: String): Rect = textOfTheRow(text).fetchSemanticsNode().boundsInRoot

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = textOfTheRow(text).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    private fun isCut(text: String): Boolean {
        val layout = layoutOf(text)
        return (0 until layout.lineCount).any(layout::isLineEllipsized) ||
            layout.getLineEnd(layout.lineCount - 1) < layout.layoutInput.text.length
    }

    private fun assertTheHebrewMarkerIsWholeOnItsOwnLineUnderTheAccount() {
        val marker = context.getString(R.string.sync_error)
        assertEquals(HEBREW_MARKER, marker)
        val state = codesStateFrom(unlockedFakeCore(FakeScenario.SYNC_ERROR_ON_CODE), labels = setOf(CODE_WITH_THE_ERROR))
        compose.setContent {
            SheshTheme(dark = false) { CodesScreen(state = state, actions = recordingCodesActions()) }
        }
        assertFalse(isCut(marker))
        assertEquals(1, layoutOf(marker).lineCount)
        assertTrue(boundsOf(marker).top >= boundsOf(ACCOUNT_OF_THE_CODE).bottom)
    }

    @Test
    @Config(qualifiers = "iw-w411dp-h891dp")
    fun theHebrewMarkerIsWholeOnAWidePhoneWhereTheDigitsSitBesideTheName() {
        assertTheHebrewMarkerIsWholeOnItsOwnLineUnderTheAccount()
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h640dp")
    fun theHebrewMarkerIsWholeOnANarrowerPhoneWhereTheDigitsHaveTheirOwnLine() {
        assertTheHebrewMarkerIsWholeOnItsOwnLineUnderTheAccount()
    }

    private companion object {
        const val HEBREW_MARKER = "שגיאת סנכרון"
        const val CODE_WITH_THE_ERROR = "GitHub"
        const val ACCOUNT_OF_THE_CODE = "demo-user"
    }
}
