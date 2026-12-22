package net.shesh.android.ui.codes

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.shesh.android.R
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.code
import net.shesh.android.support.codes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodesSelectionStatesTest : CodesAppTest() {
    private fun labels(vararg ids: Int): List<String> = ids.map { text(it) }

    private val actionsWithoutPhones: List<String>
        get() = labels(R.string.menu_copy_code, R.string.menu_edit, R.string.codes_bulk_folders, R.string.codes_bulk_delete)

    private fun assertStillSelectingOnTheCodesScreen() {
        barAction(R.string.codes_bulk_done).assertExists()
        assertEquals(AnalyticsScreen.MAIN, core.shownScreen)
    }

    @Test
    fun aVaultWithoutAnAccountOffersNoPhonesAction() {
        open(FakeScenario.LOCAL)
        longPress(GITHUB)
        assertEquals(actionsWithoutPhones, barActions())
    }

    @Test
    fun aFailedLoadOfTheNumbersShowsTheErrorAndOffersNoPhonesAction() {
        open(FakeScenario.OFFLINE)
        longPress(GITHUB)
        compose.onNodeWithText(text(R.string.error_network_error)).assertExists()
        assertEquals(actionsWithoutPhones, barActions())
    }

    @Test
    fun whenEveryNumberIsDisabledThereIsNoPhonesAction() {
        open(FakeScenario.LINKED)
        core.disableEveryPhone()
        longPress(GITHUB)
        assertEquals(actionsWithoutPhones, barActions())
    }

    @Test
    fun withNothingSelectedTheBulkActionsAreShownDisabled() {
        open(FakeScenario.LINKED)

        compose.onNodeWithContentDescription(text(R.string.codes_select_mode)).press()

        selectionTitle(0).assertExists()
        assertEquals(labels(R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete), barActions())
        listOf(R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete)
            .forEach { barAction(it).assertIsNotEnabled() }
    }

    @Test
    fun aSelectedCodeHiddenBySearchCanStillBeCopied() {
        open(FakeScenario.LINKED)
        val github = core.code(GITHUB)
        longPress(GITHUB)
        search(GOOGLE)
        row(GITHUB).assertDoesNotExist()

        barAction(R.string.menu_copy_code).press()

        assertTrue(clipboardText() in recentDigitsOf(github))
    }

    @Test
    fun aSelectedCodeHiddenBySearchCanStillBeEdited() {
        open(FakeScenario.LINKED)
        longPress(GITHUB)
        search(GOOGLE)
        row(GITHUB).assertDoesNotExist()

        barAction(R.string.menu_edit).press()

        assertEquals(AnalyticsScreen.EDIT, core.shownScreen)
        compose.onNode(hasSetTextAction() and hasText(GITHUB)).assertExists()
    }

    @Test
    fun aSelectedCodeThatDisappearsLeavesTheSelection() {
        open(FakeScenario.LINKED)
        val github = core.code(GITHUB)
        longPress(GITHUB)

        runBlocking { core.deleteCode(github.id) }
        compose.waitForIdle()

        selectionTitle(0).assertExists()
        assertEquals(labels(R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete), barActions())
        listOf(R.string.codes_bulk_folders, R.string.codes_bulk_phones, R.string.codes_bulk_delete)
            .forEach { barAction(it).assertIsNotEnabled() }
        assertStillSelectingOnTheCodesScreen()
    }

    @Test
    fun anOpenFoldersSheetClosesWhenItsOnlyCodeDisappears() {
        open(FakeScenario.LINKED)
        val github = core.code(GITHUB)
        longPress(GITHUB)
        barAction(R.string.codes_bulk_folders).press()
        compose.onNodeWithText(text(R.string.common_cancel)).assertExists()

        runBlocking { core.deleteCode(github.id) }
        compose.waitForIdle()

        compose.onNodeWithText(text(R.string.common_cancel)).assertDoesNotExist()
    }

    @Test
    fun codesLockedByTheOrganizationLeaveTheSelection() {
        open(FakeScenario.ORGANIZATION)
        longPress(GOOGLE)

        core.applyScenario(FakeScenario.GRACE_EXPIRED)
        compose.waitForIdle()

        compose.onNodeWithText(text(R.string.codes_locked_title)).assertExists()
        selectionTitle(0).assertExists()
        barAction(R.string.menu_copy_code).assertDoesNotExist()
        barAction(R.string.menu_edit).assertDoesNotExist()
        listOf(R.string.codes_bulk_folders, R.string.codes_bulk_delete).forEach { barAction(it).assertIsNotEnabled() }
        assertStillSelectingOnTheCodesScreen()
    }

    @Test
    fun copyWaitsForTheFirstDigitsAndNeverReportsACopyWithoutThem() {
        core.codeValuesWithheld = true
        open(FakeScenario.LINKED)
        val github = core.code(GITHUB)
        longPress(GITHUB)

        barAction(R.string.menu_copy_code).assertIsNotEnabled().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertNull(clipboardText())
        assertEquals(0, copiesCounted())
        compose.onNodeWithText(text(R.string.codes_copied)).assertDoesNotExist()
        assertStillSelectingOnTheCodesScreen()

        core.codeValuesWithheld = false
        passOneTick()
        barAction(R.string.menu_copy_code).assertIsEnabled().press()
        assertTrue(clipboardText() in recentDigitsOf(github))
        assertEquals(1, copiesCounted())
    }

    @Test
    fun aSelectedCodeWithASyncErrorExplainsTheError() {
        open(FakeScenario.SYNC_ERROR_ON_CODE)
        compose.onNodeWithText(text(R.string.error_credential_in_trash)).assertDoesNotExist()

        longPress(GITHUB)

        compose.onNodeWithText(text(R.string.error_credential_in_trash)).assertExists()
    }

    @Test
    fun aSelectedOrganizationCodeNamesItsOwner() {
        open(FakeScenario.ORGANIZATION)
        val note = text(R.string.codes_org_badge_explained_named, ORGANIZATION)
        compose.onNodeWithText(note).assertDoesNotExist()

        longPress(SLACK)

        compose.onNodeWithText(note).assertExists()
    }

    @Test
    fun aSelectedOrganizationCodeWithASyncErrorShowsBothNotesAboveTheActions() {
        open(FakeScenario.ORGANIZATION)
        core.failSyncOf(core.code(SLACK).id)
        compose.waitForIdle()

        longPress(SLACK)

        compose.onNodeWithText(text(R.string.error_credential_in_trash)).assertExists()
        compose.onNodeWithText(text(R.string.codes_org_badge_explained_named, ORGANIZATION)).assertExists()
        barAction(R.string.codes_bulk_delete).assertIsDisplayed()
    }

    @Test
    fun deleteOnAnOrganizationCodeExplainsWhyItStays() {
        open(FakeScenario.ORGANIZATION)
        val before = core.codes().map { it.label }
        longPress(SLACK)

        barAction(R.string.codes_bulk_delete).press()

        compose.onNodeWithText(plural(R.plurals.codes_bulk_delete_org_only, 1)).assertExists()
        assertEquals(before, core.codes().map { it.label })
    }
}
