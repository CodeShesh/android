package net.shesh.android.ui.codes

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.CURRENT_DIGITS
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.components.groupCode
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodesRowFormTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(selecting: Boolean) {
        val state = codesStateFrom(unlockedFakeCore(FakeScenario.LINKED), labels = setOf(SIX_DIGIT_CODE, EIGHT_DIGIT_CODE))
            .copy(selecting = selecting)
        compose.setContent {
            SheshTheme(dark = false) { CodesScreen(state = state, actions = recordingCodesActions()) }
        }
    }

    private fun boundsOf(text: String): Rect =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun digitsHaveTheirOwnLine(label: String, digits: Int): Boolean =
        boundsOf(groupCode(CURRENT_DIGITS.take(digits))).top >= boundsOf(label).bottom

    private fun assertBothRowsAreOneLine() {
        show(selecting = false)
        assertFalse(digitsHaveTheirOwnLine(SIX_DIGIT_CODE, SIX))
        assertFalse(digitsHaveTheirOwnLine(EIGHT_DIGIT_CODE, EIGHT))
    }

    private fun assertOnlyTheLongerCodeHasItsOwnLine() {
        show(selecting = true)
        assertFalse(digitsHaveTheirOwnLine(SIX_DIGIT_CODE, SIX))
        assertTrue(digitsHaveTheirOwnLine(EIGHT_DIGIT_CODE, EIGHT))
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun shortAndLongCodesAreOneLineOnAUsualPhone() {
        assertBothRowsAreOneLine()
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h800dp")
    fun shortAndLongCodesAreOneLineOnAUsualPhoneInHebrew() {
        assertBothRowsAreOneLine()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun aLongCodeTakesItsOwnLineWhileSelectingAndAShortOneBesideItDoesNot() {
        assertOnlyTheLongerCodeHasItsOwnLine()
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h800dp")
    fun aLongCodeTakesItsOwnLineWhileSelectingAndAShortOneBesideItDoesNotInHebrew() {
        assertOnlyTheLongerCodeHasItsOwnLine()
    }

    private companion object {
        const val SIX_DIGIT_CODE = "Google"
        const val EIGHT_DIGIT_CODE = "Example Bank"
        const val SIX = 6
        const val EIGHT = 8
    }
}
