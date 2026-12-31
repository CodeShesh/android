package net.shesh.android.ui.edit

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.TestSheshApplication
import net.shesh.android.core.Code
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.navigation.Routes
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.blocking
import net.shesh.android.support.code
import net.shesh.android.support.codes
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodeEditRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val app: TestSheshApplication = ApplicationProvider.getApplicationContext()
    private val core: FakeCore = app.fakeCore
    private lateinit var nav: NavHostController

    private fun text(id: Int): String = app.getString(id)

    private fun unlockAndSyncOnce(scenario: FakeScenario) {
        core.applyScenario(scenario)
        blocking { core.createVault(MASTER_PASSWORD) }
        compose.waitUntil { core.syncCalls > 0 }
    }

    private fun addCodeAfterTheFirstSync(): Code = blocking {
        core.addCode(CodeDraft(ADDED_LABEL, ADDED_ACCOUNT, randomOtpSecret(), OtpAlgorithm.SHA1, DIGITS, PERIOD, null, emptyList()))
    }

    private fun openEditRoute(codeId: String) {
        compose.setContent {
            nav = rememberNavController()
            SheshTheme(dark = false) {
                NavHost(navController = nav, startDestination = Routes.CODES) {
                    composable(Routes.CODES) {}
                    codeEditDestination(app.container, authenticate = { null }) { nav.popBackStack() }
                }
            }
        }
        compose.runOnIdle { nav.navigate(Routes.edit(codeId)) }
        compose.onNodeWithText(text(R.string.edit_title)).assertExists()
    }

    private fun phoneRow(number: String) = compose.onNodeWithText(number, substring = true)

    private fun numbers(): List<String> = blocking { core.phones() }.map { it.number }

    @Test
    fun aCodeThatIsNotOnTheAccountYetIsSyncedFromTheFormBeforeItsPhonesAreOffered() {
        unlockAndSyncOnce(FakeScenario.PHONES_HOLD_CHOSEN_CODES)
        val added = addCodeAfterTheFirstSync()
        openEditRoute(added.id)

        assertFalse(core.code(ADDED_LABEL).onAccount)
        compose.onNodeWithText(text(R.string.edit_phones_need_sync), substring = true).assertExists()
        val (first, second) = numbers()
        phoneRow(first).assertDoesNotExist()
        phoneRow(second).assertDoesNotExist()

        compose.onNodeWithText(text(R.string.edit_phones_sync)).performScrollTo().performClick()
        compose.waitUntil { core.code(ADDED_LABEL).onAccount }

        compose.onNodeWithText(text(R.string.edit_phones_need_sync), substring = true).assertDoesNotExist()
        phoneRow(first).assertIsEnabled().assertIsOff()
        phoneRow(second).assertIsEnabled().assertIsOff()
    }

    @Test
    fun bothNumbersCanBeChosenAndTheirAssignmentsAreStored() {
        unlockAndSyncOnce(FakeScenario.PHONES_HOLD_CHOSEN_CODES)
        val heldBefore = blocking { core.phones() }.associate { it.number to it.codeIds.orEmpty() }
        val added = addCodeAfterTheFirstSync()
        openEditRoute(added.id)
        assertFalse(core.code(ADDED_LABEL).onAccount)
        compose.onNodeWithText(text(R.string.edit_phones_sync)).performScrollTo().performClick()
        compose.waitUntil { core.code(ADDED_LABEL).onAccount }

        val (first, second) = numbers()
        phoneRow(first).performScrollTo().performClick()
        phoneRow(second).performScrollTo().performClick()
        phoneRow(first).assertIsOn()
        phoneRow(second).assertIsOn()
        compose.onNodeWithText(text(R.string.edit_save)).performScrollTo().performClick()
        compose.waitUntil { nav.currentDestination?.route == Routes.CODES }

        val stored = blocking { core.phones() }
        assertEquals(listOf(first, second), stored.map { it.number })
        stored.forEach { phone ->
            assertEquals(heldBefore.getValue(phone.number) + core.code(ADDED_LABEL).serverId, phone.codeIds)
        }
        assertTrue(heldBefore.values.all { it.size == 1 })
    }

    @Test
    fun aNumberThatGetsEveryCodeIsShownChosenAndCannotBeChanged() {
        unlockAndSyncOnce(FakeScenario.LINKED)
        val onAccount = core.codes().first { it.onAccount }
        openEditRoute(onAccount.id)

        val receivesEveryCode = blocking { core.phones() }.single { it.codeIds == null }
        phoneRow(receivesEveryCode.number).assertIsOn().assertIsNotEnabled()
    }

    private companion object {
        const val ADDED_LABEL = "Example Mail"
        const val ADDED_ACCOUNT = "reader@example.com"
        const val DIGITS = 6
        const val PERIOD = 30
    }
}
