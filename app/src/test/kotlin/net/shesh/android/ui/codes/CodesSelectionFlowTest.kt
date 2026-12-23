package net.shesh.android.ui.codes

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.code
import net.shesh.android.support.codes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodesSelectionFlowTest : CodesAppTest() {
    private fun labels(vararg ids: Int): List<String> = ids.map { text(it) }

    private fun assertSelectionLeft() {
        barAction(R.string.codes_bulk_done).assertDoesNotExist()
        tabBar().assertExists()
    }

    @Test
    fun aCodeRowHasNoMenuButton() {
        open(FakeScenario.LINKED)
        compose.onAllNodes(hasContentDescription(GITHUB, substring = true) and hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun aLongPressSelectsThatCodeAndTheActionBarReplacesTheTabs() {
        open(FakeScenario.LINKED)
        tabBar().assertExists()

        longPress(GITHUB)

        selectionTitle(1).assertExists()
        row(GITHUB).assertIsSelected()
        row(GOOGLE).assertIsNotSelected()
        tabBar().assertDoesNotExist()
        assertEquals(
            labels(R.string.menu_copy_code, R.string.menu_edit, R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete),
            barActions(),
        )
        listOf(R.string.menu_copy_code, R.string.menu_edit, R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete)
            .forEach { barAction(it).assertIsEnabled() }
    }

    @Test
    fun copyPutsTheSelectedCodesDigitsOnTheClipboardAndLeavesSelection() {
        open(FakeScenario.LINKED)
        val github = core.code(GITHUB)
        longPress(GITHUB)

        barAction(R.string.menu_copy_code).press()

        assertTrue(clipboardText() in recentDigitsOf(github))
        assertEquals(1, copiesCounted())
        assertSelectionLeft()
    }

    @Test
    fun editOpensTheSelectedCodesFormAndLeavesSelection() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)

        barAction(R.string.menu_edit).press()

        assertEquals(AnalyticsScreen.EDIT, core.shownScreen)
        compose.onNode(hasSetTextAction() and hasText(GITHUB)).assertExists()
        goBack()
        assertSelectionLeft()
    }

    @Test
    fun deleteAsksAboutTheSelectedCodeAndRemovesOnlyThatCode() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)

        barAction(R.string.codes_bulk_delete).press()

        compose.onNodeWithText(plural(R.plurals.codes_bulk_delete_confirm_synced, 1)).assertExists()
        assertEquals(listOf(GOOGLE, GITHUB, BANK, ROUTER), core.codes().map { it.label })
        dialogButton(R.string.codes_bulk_delete).press()
        assertEquals(listOf(GOOGLE, BANK, ROUTER), core.codes().map { it.label })
    }

    @Test
    fun deletingSeveralSyncedCodesAsksWithTheTrashText() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)
        row(GOOGLE).press()

        barAction(R.string.codes_bulk_delete).press()

        compose.onNodeWithText(plural(R.plurals.codes_bulk_delete_confirm_synced, 2)).assertExists()
    }

    @Test
    fun deletingASyncedCodeWithACodeOnlyOnThisPhoneSaysTheOtherCodesCannotBeRestored() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)
        row(ROUTER).press()

        barAction(R.string.codes_bulk_delete).press()

        compose.onNodeWithText(plural(R.plurals.codes_bulk_delete_confirm_mixed, 2)).assertExists()
    }

    @Test
    fun deletingACodeOnlyOnThisPhoneAsksWithTheTextThatCannotBeUndone() {
        open(FakeScenario.LINKED)
        longPress(ROUTER)

        barAction(R.string.codes_bulk_delete).press()

        compose.onNodeWithText(plural(R.plurals.codes_bulk_delete_confirm, 1)).assertExists()
    }

    @Test
    fun aSecondSelectedCodeLeavesFoldersPhonesAndDelete() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)

        row(GOOGLE).press()

        selectionTitle(2).assertExists()
        assertEquals(labels(R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete), barActions())
    }

    @Test
    fun doneLeavesSelectionAndTheTabsReturn() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)

        barAction(R.string.codes_bulk_done).press()

        assertSelectionLeft()
        row(GITHUB).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun withoutAnAccountALongPressHidesTheTabsAndLeavingSelectionBringsThemBack() {
        open(FakeScenario.LOCAL)
        tabBar().assertExists()

        longPress(GITHUB)

        selectionTitle(1).assertExists()
        tabBar().assertDoesNotExist()

        barAction(R.string.codes_bulk_done).press()

        assertSelectionLeft()
    }
}
