package net.shesh.android.ui.codes

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.blocking
import net.shesh.android.support.code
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
@Config(qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodesLargeFontTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun showSelecting(core: FakeCore, label: String) {
        val state = codesStateFrom(core).selectingOnly(label, phones = blocking { core.phones() })
        compose.setContent {
            WithFontScale(DOUBLE) {
                SheshTheme(dark = false) { CodesScreen(state = state, actions = recordingCodesActions()) }
            }
        }
    }

    private fun assertEveryActionIsWhollyOnScreenWithAFullTouchTarget() {
        val screenBottom = compose.onRoot().getUnclippedBoundsInRoot().bottom
        SELECTION_ACTIONS_FOR_ONE_CODE.forEach { id ->
            val action = compose.onNode(hasText(context.getString(id)) and hasClickAction())
            action.assertIsDisplayed().assertHeightIsAtLeast(TOUCH_TARGET).assertWidthIsAtLeast(TOUCH_TARGET)
            assertTrue(action.getUnclippedBoundsInRoot().bottom <= screenBottom)
        }
    }

    @Test
    fun aSelectedCodeRowAndEveryActionStayReachableAtDoubleFontSize() {
        showSelecting(unlockedFakeCore(FakeScenario.LINKED), GOOGLE)
        compose.onNode(hasContentDescription(GOOGLE, substring = true) and hasClickAction()).assertIsDisplayed().assertIsSelected()
        assertEveryActionIsWhollyOnScreenWithAFullTouchTarget()
    }

    @Test
    fun theNotesOfASelectedCodeLeaveEveryActionReachableAtDoubleFontSize() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        core.failSyncOf(core.code(SLACK).id)
        showSelecting(core, SLACK)
        compose.onNodeWithText(context.getString(R.string.error_credential_in_trash)).assertExists()
        compose.onNodeWithText(context.getString(R.string.codes_org_badge_explained_named, ORGANIZATION)).assertExists()
        assertEveryActionIsWhollyOnScreenWithAFullTouchTarget()
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    @Test
    @Config(qualifiers = "+iw")
    fun theSelectionTitleAndEveryActionLabelShowInFullAtDoubleFontSize() {
        showSelecting(unlockedFakeCore(FakeScenario.LINKED), GOOGLE)
        assertFalse(layoutOf(context.resources.getQuantityString(R.plurals.codes_bulk_selected, 1, 1)).hasVisualOverflow)
        SELECTION_ACTIONS_FOR_ONE_CODE.forEach { id ->
            val label = layoutOf(context.getString(id))
            assertEquals(1, label.lineCount)
            assertFalse(label.hasVisualOverflow)
        }
    }

    private companion object {
        const val DOUBLE = 2f
        const val GOOGLE = "Google"
        const val SLACK = "Slack"
        const val ORGANIZATION = "Acme"
        val TOUCH_TARGET = 48.dp
    }
}
