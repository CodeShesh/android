package net.shesh.android.ui.app

import androidx.activity.ComponentDialog
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.shesh.android.R
import net.shesh.android.core.Phone
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.code
import net.shesh.android.ui.codes.CodesAppTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowDialog

@RunWith(AndroidJUnit4::class)
class PhonesDraftFlowTest : CodesAppTest() {
    private fun tab(@StringRes id: Int): SemanticsNodeInteraction = compose.onNode(hasText(text(id)) and isSelectable())

    private fun heading(@StringRes id: Int): SemanticsNodeInteraction = compose.onNode(hasText(text(id)) and isHeading())

    private fun button(@StringRes id: Int): SemanticsMatcher = hasText(text(id)) and isButton

    private fun choice(label: String): SemanticsMatcher = hasText(label) and isToggleable()

    private fun storedPhones(): List<Phone> = runBlocking { core.phones() }

    private fun topOf(matcher: SemanticsMatcher): Float = compose.onNode(matcher).fetchSemanticsNode().positionInRoot.y

    private fun topOfTheSecondCard(): Float = topOf(hasText(storedPhones()[1].number, substring = true))

    private fun onTheFirstCard(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        val nodes = compose.onAllNodes(matcher)
        val tops = nodes.fetchSemanticsNodes().map { it.positionInRoot.y }
        val first = tops.indexOf(tops.min())
        assertTrue(tops[first] < topOfTheSecondCard())
        return nodes[first]
    }

    private fun removeControlName(label: String): String =
        text(R.string.phones_chip_remove, "$label, ${core.code(label).account}")

    private fun removeControlsOfTheFirstCard(): Set<String> {
        val end = topOfTheSecondCard()
        return compose.onAllNodes(hasContentDescription(text(R.string.phones_chip_remove, ""), substring = true)).fetchSemanticsNodes()
            .filter { it.positionInRoot.y < end }
            .map { it.config[SemanticsProperties.ContentDescription].single() }
            .toSet()
    }

    private fun assertTheFirstCardShows(vararg labels: String) =
        assertEquals(labels.map(::removeControlName).toSet(), removeControlsOfTheFirstCard())

    private fun assertOnlyTheFirstCardCanBeSaved() {
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(1)
        onTheFirstCard(button(R.string.phones_save_changes)).assertExists()
    }

    private fun assertTheStoredCodesShowAndNothingCanBeSaved() {
        assertTheFirstCardShows(GOOGLE)
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(0)
    }

    private fun openThePhonesPageFromTheSettingsRoot() {
        compose.onNode(hasText(text(R.string.phones_title)) and hasClickAction() and !isSelectable()).press()
        heading(R.string.phones_title).assertExists()
    }

    private fun openThePhonesPage() {
        tab(R.string.nav_settings).press()
        openThePhonesPageFromTheSettingsRoot()
    }

    private fun startOnThePhonesPage() {
        open(FakeScenario.PHONES_HOLD_CHOSEN_CODES)
        openThePhonesPage()
        assertTheStoredCodesShowAndNothingCanBeSaved()
    }

    private fun tickTheBankCodeInTheSheetOfTheFirstCard() {
        onTheFirstCard(button(R.string.phones_edit_codes)).press()
        compose.onNode(choice(BANK)).assertIsOff().press()
        compose.onNode(choice(BANK)).assertIsOn()
    }

    private fun pressBackInTheSheet() {
        val sheet = ShadowDialog.getLatestDialog() as ComponentDialog
        compose.runOnUiThread { sheet.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun assertTheDraftShows() {
        heading(R.string.phones_title).assertExists()
        assertTheFirstCardShows(GOOGLE, BANK)
        assertOnlyTheFirstCardCanBeSaved()
    }

    private fun startWithADraft() {
        startOnThePhonesPage()
        tickTheBankCodeInTheSheetOfTheFirstCard()
        compose.onNode(hasText(text(R.string.common_close)) and hasClickAction()).press()
        assertTheDraftShows()
    }

    @Test
    fun aCodeTickedInTheSheetStaysOnItsCardAfterBackAndIsNotSent() {
        startOnThePhonesPage()
        val stored = storedPhones()
        tickTheBankCodeInTheSheetOfTheFirstCard()

        pressBackInTheSheet()
        compose.onAllNodes(choice(BANK)).assertCountEquals(0)
        assertTheDraftShows()
        assertEquals(stored, storedPhones())
    }

    @Test
    fun goingBackToTheSettingsRootDropsTheDraft() {
        startWithADraft()
        goBack()
        heading(R.string.settings_title).assertExists()
        heading(R.string.phones_title).assertDoesNotExist()

        openThePhonesPageFromTheSettingsRoot()
        assertTheStoredCodesShowAndNothingCanBeSaved()
    }

    @Test
    fun leavingThroughTheCodesTabDropsTheDraft() = assertLeavingThroughATabDropsTheDraft(R.string.nav_codes)

    @Test
    fun leavingThroughTheAccountTabDropsTheDraft() = assertLeavingThroughATabDropsTheDraft(R.string.nav_account)

    private fun assertLeavingThroughATabDropsTheDraft(@StringRes other: Int) {
        startWithADraft()
        tab(other).press()
        tab(other).assertIsSelected()

        openThePhonesPage()
        assertTheStoredCodesShowAndNothingCanBeSaved()
    }

    @Test
    fun lockingTheVaultDropsTheDraftAndUnlockingOpensCodes() {
        startWithADraft()
        runBlocking { core.lock() }
        compose.waitForIdle()
        compose.onNode(hasText(text(R.string.unlock_title))).assertExists()

        runBlocking { core.unlock(MASTER_PASSWORD) }
        compose.waitForIdle()
        row(GOOGLE).assertExists()
        tab(R.string.nav_codes).assertIsSelected()

        openThePhonesPage()
        assertTheStoredCodesShowAndNothingCanBeSaved()
    }

    @Test
    fun recreatingTheActivityKeepsThePhonesPageAndTheDraft() {
        startWithADraft()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertTheDraftShows()
    }
}
