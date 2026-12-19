package net.shesh.android.ui.app

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.shesh.android.MainActivity
import net.shesh.android.R
import net.shesh.android.TestSheshApplication
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateWallFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val core: FakeCore get() = (compose.activity.application as TestSheshApplication).fakeCore

    private fun text(@StringRes id: Int): String = compose.activity.getString(id)

    private fun showWall(scenario: FakeScenario = FakeScenario.UPDATE_REQUIRED) {
        runBlocking { core.createVault(MASTER_PASSWORD) }
        core.applyScenario(scenario)
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
    }

    private fun click(@StringRes id: Int) {
        compose.onNodeWithText(text(id)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun lockAndUnlock() {
        runBlocking { core.lock() }
        compose.waitForIdle()
        runBlocking { core.unlock(MASTER_PASSWORD) }
        compose.waitForIdle()
    }

    @Test
    fun theWallHidesTheCodesAndAConfirmedDisconnectLiftsItWithOneResult() {
        showWall()
        compose.onNodeWithText(GOOGLE, substring = true).assertDoesNotExist()

        click(R.string.account_disconnect)
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertExists()
        compose.onNodeWithText(GOOGLE, substring = true).assertExists()
        click(R.string.account_disconnect_confirm)

        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onAllNodesWithText(text(R.string.account_disconnected_title)).assertCountEquals(1)
        assertNull(core.link.value)
        assertTrue(runBlocking { core.codeValues() }.isNotEmpty())
        click(R.string.common_ok)
        compose.onAllNodesWithText(text(R.string.account_disconnected_title)).assertCountEquals(0)
    }

    @Test
    fun cancellingThePreviewKeepsTheWall() {
        showWall()
        click(R.string.account_disconnect)
        click(R.string.common_cancel)
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
    }

    @Test
    fun aLockedVaultShowsTheUnlockScreenBeforeTheWall() {
        showWall()
        runBlocking { core.lock() }
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.unlock_title)).assertExists()
        runBlocking { core.unlock(MASTER_PASSWORD) }
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
        compose.onNodeWithText(GOOGLE, substring = true).assertDoesNotExist()
    }

    @Test
    fun aLockWhileThePreviewIsOpenClosesIt() {
        showWall()
        click(R.string.account_disconnect)
        lockAndUnlock()
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
    }

    @Test
    fun aChangedPreviewAsksAgainBeforeDisconnecting() {
        showWall(FakeScenario.UPDATE_REQUIRED_PENDING_CHANGES)
        click(R.string.account_disconnect)
        click(R.string.account_disconnect_confirm)
        compose.onNodeWithText(text(R.string.account_disconnect_changed)).assertExists()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
        click(R.string.account_disconnect_confirm)
        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onAllNodesWithText(text(R.string.account_disconnected_title)).assertCountEquals(1)
    }

    @Test
    fun aDisconnectWhoseSaveFailsShowsTheErrorAfterTheWallLifts() {
        showWall(FakeScenario.UPDATE_REQUIRED_SAVE_FAILS)
        click(R.string.account_disconnect)
        click(R.string.account_disconnect_confirm)
        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.error_io_error)).assertExists()
        compose.onAllNodesWithText(text(R.string.account_disconnected_title)).assertCountEquals(0)
    }

    @Test
    fun aServerUnlinkWhileThePreviewIsOpenShowsOnlyTheUnlinkMessage() {
        showWall()
        click(R.string.account_disconnect)
        core.unlinkByServer()
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onAllNodesWithText(text(R.string.wall_unlinked_title)).assertCountEquals(1)
    }

    @Test
    fun aPreviewStaysOpenWhenTheWallLiftsAndCanStillBeConfirmed() {
        showWall()
        click(R.string.account_disconnect)
        core.applyScenario(FakeScenario.LINKED)
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertExists()
        click(R.string.account_disconnect_confirm)
        compose.onAllNodesWithText(text(R.string.account_disconnected_title)).assertCountEquals(1)
        assertNull(core.link.value)
    }

    @Test
    fun recreatingTheActivityKeepsTheWallAndTheOpenPreview() {
        showWall()
        click(R.string.account_disconnect)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.wall_update_title)).assertExists()
        compose.onNodeWithText(text(R.string.account_disconnect_title)).assertExists()
    }

    private companion object {
        const val GOOGLE = "Google"
    }
}
