package net.shesh.android.ui.app

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.ui.codes.CodesAppTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainTabsFlowTest : CodesAppTest() {
    private val topics = listOf(
        R.string.settings_section_data,
        R.string.settings_section_security,
        R.string.settings_section_display,
        R.string.settings_section_about,
    )

    private fun tab(@StringRes id: Int): SemanticsNodeInteraction = compose.onNode(hasText(text(id)) and isSelectable())

    private fun heading(@StringRes id: Int): SemanticsNodeInteraction = compose.onNode(hasText(text(id)) and isHeading())

    private fun settingRow(@StringRes id: Int): SemanticsNodeInteraction =
        compose.onNode(hasText(text(id)) and hasClickAction() and !isSelectable() and !isHeading() and !hasAnyAncestor(isDialog()))

    private fun backToSettings(): SemanticsNodeInteraction = compose.onNode(hasText(text(R.string.settings_title)) and isButton)

    private fun accountRow(): SemanticsNodeInteraction {
        val label = text(R.string.settings_open_account)
        return compose.onNode(SemanticsMatcher("opens the account") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label })
    }

    private fun tabsInOrder(): List<String> {
        val barTop = tab(R.string.nav_codes).fetchSemanticsNode().boundsInRoot.top
        return compose.onAllNodes(isSelectable()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.top == barTop }
            .sortedBy { it.boundsInRoot.left }
            .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text } }
    }

    private fun pressTwiceAtOnce(node: SemanticsNodeInteraction) {
        val click = requireNotNull(node.fetchSemanticsNode().config[SemanticsActions.OnClick].action)
        compose.runOnUiThread {
            click()
            click()
        }
        compose.waitForIdle()
    }

    private fun assertOnCodes() {
        row(GOOGLE).assertExists()
        tab(R.string.nav_codes).assertIsSelected()
    }

    private fun assertOnTheSettingsRoot() {
        heading(R.string.settings_title).assertExists()
        backToSettings().assertDoesNotExist()
        tab(R.string.nav_settings).assertIsSelected()
    }

    private fun assertOnTheConnectScreen() {
        compose.onNodeWithText(text(R.string.connect_start)).assertExists()
        tabBar().assertDoesNotExist()
    }

    private fun openTopic(@StringRes topic: Int) {
        settingRow(topic).press()
        heading(topic).assertExists()
        backToSettings().assertExists()
        tab(R.string.nav_settings).assertIsSelected()
    }

    private fun assertTheBarHasThreeTabs(scenario: FakeScenario) {
        open(scenario)
        assertEquals(listOf(R.string.nav_codes, R.string.nav_account, R.string.nav_settings).map { text(it) }, tabsInOrder())
        assertOnCodes()
    }

    private fun assertTheLockRowLocksAndUnlockingOpensCodes(scenario: FakeScenario) {
        open(scenario)
        tab(R.string.nav_settings).press()
        settingRow(R.string.codes_lock_vault).press()
        compose.onNodeWithText(text(R.string.unlock_title)).assertExists()
        tabBar().assertDoesNotExist()

        runBlocking { core.unlock(MASTER_PASSWORD) }
        compose.waitForIdle()
        assertOnCodes()
    }

    private fun assertTheAddButtonIsAboveTheBar(scenario: FakeScenario) {
        open(scenario)
        val add = compose.onNode(hasContentDescription(text(R.string.codes_add))).fetchSemanticsNode().boundsInRoot
        val bar = tab(R.string.nav_codes).fetchSemanticsNode().boundsInRoot
        assertTrue(add.bottom <= bar.top)
    }

    @Test
    fun withoutAnAccountTheBarShowsCodesAccountAndSettings() {
        assertTheBarHasThreeTabs(FakeScenario.LOCAL)
    }

    @Test
    fun withAnAccountTheBarShowsTheSameThreeTabs() {
        assertTheBarHasThreeTabs(FakeScenario.LINKED)
    }

    @Test
    fun withoutAnAccountTheAccountTabOpensTheConnectScreenAndBackReturnsToCodes() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_account).press()
        assertOnTheConnectScreen()

        goBack()
        assertOnCodes()
    }

    @Test
    fun withoutAnAccountTheAccountTabPressedInSettingsReturnsToSettingsOnBack() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_settings).press()
        tab(R.string.nav_account).press()
        assertOnTheConnectScreen()

        goBack()
        assertOnTheSettingsRoot()
    }

    @Test
    fun twoPressesOnTheAccountTabOpenOneConnectScreen() {
        open(FakeScenario.LOCAL)
        pressTwiceAtOnce(tab(R.string.nav_account))
        assertOnTheConnectScreen()

        goBack()
        assertOnCodes()
    }

    @Test
    fun withAnAccountTheAccountTabOpensTheAccountPageAndTheCodesTabReturns() {
        open(FakeScenario.LINKED)
        tab(R.string.nav_account).press()
        heading(R.string.account_title).assertExists()
        tab(R.string.nav_account).assertIsSelected()

        tab(R.string.nav_account).press()
        heading(R.string.account_title).assertExists()

        tab(R.string.nav_codes).press()
        assertOnCodes()
        tab(R.string.nav_codes).press()
        assertOnCodes()

        tab(R.string.nav_settings).press()
        tab(R.string.nav_codes).press()
        assertOnCodes()
    }

    @Test
    fun theSettingsTabOpensTheRootWithoutABackControlAndBackReturnsToCodes() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()

        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()

        goBack()
        assertOnCodes()
    }

    @Test
    fun everyTopicPageKeepsTheBarAndReturnsToTheRootInThreeWays() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_settings).press()
        topics.forEach { topic ->
            openTopic(topic)
            tab(R.string.nav_settings).press()
            assertOnTheSettingsRoot()

            openTopic(topic)
            backToSettings().press()
            assertOnTheSettingsRoot()

            openTopic(topic)
            goBack()
            assertOnTheSettingsRoot()
        }
    }

    @Test
    fun theSettingsTabOpensTheRootAfterATopicWasLeftThroughAnotherTab() {
        open(FakeScenario.LINKED)
        tab(R.string.nav_settings).press()
        openTopic(R.string.settings_section_display)
        tab(R.string.nav_codes).press()
        assertOnCodes()

        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()
        heading(R.string.settings_section_display).assertDoesNotExist()

        settingRow(R.string.phones_title).press()
        heading(R.string.phones_title).assertExists()
        tab(R.string.nav_account).press()
        heading(R.string.account_title).assertExists()

        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()
        heading(R.string.phones_title).assertDoesNotExist()
    }

    @Test
    fun thePhonesRowOpensThePhonesPageUnderTheBarAndBackReturnsToTheRoot() {
        open(FakeScenario.LINKED)
        tab(R.string.nav_settings).press()
        settingRow(R.string.phones_title).press()
        heading(R.string.phones_title).assertExists()
        tab(R.string.nav_settings).assertIsSelected()

        backToSettings().press()
        assertOnTheSettingsRoot()

        settingRow(R.string.phones_title).press()
        goBack()
        assertOnTheSettingsRoot()

        settingRow(R.string.phones_title).press()
        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()
    }

    @Test
    fun twoPressesOnThePhonesRowOpenOnePhonesPage() {
        open(FakeScenario.LINKED)
        tab(R.string.nav_settings).press()
        pressTwiceAtOnce(settingRow(R.string.phones_title))
        heading(R.string.phones_title).assertExists()

        goBack()
        assertOnTheSettingsRoot()
    }

    @Test
    fun withoutAnAccountTheSettingsRootHasNoPhonesRow() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()
        settingRow(R.string.phones_title).assertDoesNotExist()
    }

    @Test
    fun aPageDeeperThanATopicHidesTheBarAndBackBringsItBack() {
        open(FakeScenario.LOCAL)
        tab(R.string.nav_settings).press()
        openTopic(R.string.settings_section_data)
        settingRow(R.string.settings_export).press()
        tabBar().assertDoesNotExist()
        goBack()
        heading(R.string.settings_section_data).assertExists()
        tab(R.string.nav_settings).assertIsSelected()

        goBack()
        openTopic(R.string.settings_section_security)
        settingRow(R.string.settings_change_password).press()
        tabBar().assertDoesNotExist()
        goBack()
        heading(R.string.settings_section_security).assertExists()
        tab(R.string.nav_settings).assertIsSelected()
    }

    @Test
    fun theAccountRowSelectsTheAccountTabAndTheCodesTabThenShowsTheCodes() {
        open(FakeScenario.LINKED)
        tab(R.string.nav_settings).press()
        accountRow().press()
        heading(R.string.account_title).assertExists()
        tab(R.string.nav_account).assertIsSelected()

        tab(R.string.nav_codes).press()
        assertOnCodes()
        heading(R.string.settings_title).assertDoesNotExist()
    }

    @Test
    fun withoutAnAccountTheLockRowLocksAndUnlockingOpensCodes() {
        assertTheLockRowLocksAndUnlockingOpensCodes(FakeScenario.LOCAL)
    }

    @Test
    fun withAnAccountTheLockRowLocksAndUnlockingOpensCodes() {
        assertTheLockRowLocksAndUnlockingOpensCodes(FakeScenario.LINKED)
    }

    @Test
    fun withoutAnAccountTheAddButtonIsAboveTheBar() {
        assertTheAddButtonIsAboveTheBar(FakeScenario.LOCAL)
    }

    @Test
    fun withAnAccountTheAddButtonIsAboveTheBar() {
        assertTheAddButtonIsAboveTheBar(FakeScenario.LINKED)
    }

    @Test
    fun aSearchOnTheCodesListSurvivesAVisitToSettings() {
        open(FakeScenario.LOCAL)
        search(GITHUB)
        row(GOOGLE).assertDoesNotExist()

        tab(R.string.nav_settings).press()
        assertOnTheSettingsRoot()
        tab(R.string.nav_codes).press()

        compose.onNode(hasSetTextAction() and hasText(GITHUB)).assertExists()
        row(GITHUB).assertExists()
        row(GOOGLE).assertDoesNotExist()
    }

    @Test
    fun theSelectActionOfACodeRowStartsTheSelection() {
        open(FakeScenario.LOCAL)
        val select = text(R.string.menu_select)
        val action = row(GITHUB).fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == select }
        compose.runOnUiThread { action.action() }
        compose.waitForIdle()

        selectionTitle(1).assertExists()
        row(GITHUB).assertIsSelected()
        tabBar().assertDoesNotExist()
    }

    @Test
    fun disconnectAndConnectAsksOnTheAccountPageThatWasLeftEarlier() {
        open(FakeScenario.RELINK_ACCOUNT_UNKNOWN)
        tab(R.string.nav_account).press()
        tab(R.string.nav_settings).press()
        tab(R.string.nav_codes).press()

        compose.onNode(hasText(text(R.string.sync_reauth)) and hasClickAction()).press()
        compose.onNodeWithText(text(R.string.connect_start)).press()
        compose.onNodeWithText(text(R.string.connect_unknown_action)).press()

        heading(R.string.account_title).assertExists()
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertExists()
    }
}
