package net.shesh.android.ui.codes

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.CURRENT_DIGITS
import net.shesh.android.support.blocking
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.components.groupCode
import net.shesh.android.ui.components.spokenDigits
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class CodesAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val chosenActions = mutableListOf<Pair<String, CardAction>>()

    private fun show(state: CodesUiState) = compose.setContent {
        SheshTheme(dark = false) {
            CodesScreen(state = state, actions = recordingCodesActions { row, action -> chosenActions += row.code.label to action })
        }
    }

    private fun card(label: String): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())

    private fun SemanticsNodeInteraction.customActionLabels(): List<String> =
        fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }

    private fun text(id: Int): String = context.getString(id)

    private fun unlabeledClickables(): List<Any> = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { node ->
        val config = node.config
        val description = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString("")
        val visibleText = config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text }
        description.isBlank() && visibleText.isBlank() && SemanticsActions.SetText !in config
    }.map { it.config }

    private fun assertFullTouchTarget(textId: Int) {
        val minimum = with(compose.density) { TOUCH_TARGET.toPx() } - PIXEL_TOLERANCE
        val touchBounds = compose.onNode(hasText(text(textId)) and hasClickAction()).fetchSemanticsNode().touchBoundsInRoot
        assertTrue("touch height ${touchBounds.height} of ${text(textId)}", touchBounds.height >= minimum)
        assertTrue("touch width ${touchBounds.width} of ${text(textId)}", touchBounds.width >= minimum)
    }

    private fun showOneSelectedCodeOfALinkedVault() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        show(codesStateFrom(core).selectingOnly(GOOGLE, phones = blocking { core.phones() }))
    }

    private fun assertEverySelectionActionIsALabelledButtonWithAFullTouchTarget() {
        SELECTION_ACTIONS_FOR_ONE_CODE.forEach { id ->
            compose.onNode(hasText(text(id)) and hasClickAction())
                .assertHeightIsAtLeast(TOUCH_TARGET)
                .assertWidthIsAtLeast(TOUCH_TARGET)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }
        assertEquals(emptyList<Any>(), unlabeledClickables())
    }

    @Test
    fun codeCardOffersItsMenuAsAccessibilityActions() {
        show(codesStateFrom(unlockedFakeCore()))
        assertEquals(
            listOf(text(R.string.menu_select), text(R.string.menu_edit), text(R.string.menu_delete)),
            card(GOOGLE).customActionLabels(),
        )
    }

    @Test
    fun accessibilityActionReachesTheCardAction() {
        show(codesStateFrom(unlockedFakeCore()))
        val edit = card(GOOGLE).fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .single { it.label == text(R.string.menu_edit) }
        compose.runOnIdle { edit.action() }
        assertEquals(listOf(GOOGLE to CardAction.EDIT), chosenActions)
    }

    @Test
    fun sharedCardOffersArrangingInsteadOfEditingAndNoDelete() {
        show(codesStateFrom(unlockedFakeCore(FakeScenario.ORGANIZATION), labels = setOf(SLACK)))
        assertEquals(
            listOf(text(R.string.menu_select), text(R.string.menu_arrange_in_folders), text(R.string.menu_assign_phones)),
            card(SLACK).customActionLabels(),
        )
    }

    @Test
    fun codeDigitsAreReadOneByOne() {
        show(codesStateFrom(unlockedFakeCore()))
        val sixDigits = CURRENT_DIGITS.take(6)
        val spoken = context.getString(R.string.a11y_code_value, spokenDigits(sixDigits))
        assertEquals("1 2 3 4 5 6", spokenDigits(sixDigits))
        card(GOOGLE).assert(hasContentDescription(spoken, substring = true))
        compose.onAllNodesWithText(groupCode(sixDigits), substring = true).assertCountEquals(0)
    }

    @Test
    fun headerIconButtonsHaveDescriptions() {
        show(codesStateFrom(unlockedFakeCore()))
        listOf(
            R.string.codes_lock_vault,
            R.string.codes_select_mode,
            R.string.codes_settings,
            R.string.codes_manage_folders,
            R.string.codes_add,
        ).forEach { compose.onNodeWithContentDescription(text(it)).assert(hasClickAction()) }
    }

    @Test
    fun everyClickableElementHasALabel() {
        show(codesStateFrom(unlockedFakeCore(FakeScenario.ORGANIZATION)))
        val clickable = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("expected the header buttons, filters and cards", clickable.size >= MIN_CLICKABLE)
        assertEquals(emptyList<Any>(), unlabeledClickables())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun everySelectionActionIsALabelledButtonWithAFullTouchTarget() {
        showOneSelectedCodeOfALinkedVault()
        assertEquals(ENGLISH_COPY, text(R.string.menu_copy_code))
        assertEverySelectionActionIsALabelledButtonWithAFullTouchTarget()
    }

    @Test
    @Config(qualifiers = "iw")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun everySelectionActionIsALabelledButtonWithAFullTouchTargetInHebrew() {
        showOneSelectedCodeOfALinkedVault()
        assertEquals(HEBREW_COPY, text(R.string.menu_copy_code))
        assertEverySelectionActionIsALabelledButtonWithAFullTouchTarget()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theSyncLineOfAConnectedVaultHasAFullTouchTarget() {
        show(codesStateFrom(unlockedFakeCore(FakeScenario.LINKED)))
        assertFullTouchTarget(R.string.sync_synced)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theLocalLineAndItsConnectButtonHaveFullTouchTargets() {
        show(codesStateFrom(unlockedFakeCore()))
        assertFullTouchTarget(R.string.sync_local)
        assertFullTouchTarget(R.string.sync_connect)
    }

    private companion object {
        const val GOOGLE = "Google"
        const val SLACK = "Slack"
        const val MIN_CLICKABLE = 8
        const val ENGLISH_COPY = "Copy code"
        const val HEBREW_COPY = "העתקת קוד"
        const val PIXEL_TOLERANCE = 0.5f
        val TOUCH_TARGET = 48.dp
    }
}
