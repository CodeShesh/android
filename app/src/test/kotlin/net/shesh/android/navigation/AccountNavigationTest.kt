package net.shesh.android.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var nav: NavHostController

    private fun showGraph() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(navController = nav, startDestination = Routes.CODES) {
                listOf(Routes.CODES, Routes.ACCOUNT, Routes.CONNECT, Routes.SETTINGS, Routes.SETTINGS_TOPIC_PATTERN).forEach { route ->
                    composable(route) { Text(route) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun go(move: NavHostController.() -> Unit) = compose.runOnIdle { nav.move() }

    private fun route(): String? = compose.runOnIdle { nav.currentDestination?.route }

    private fun entryId(): String = compose.runOnIdle { requireNotNull(nav.currentBackStackEntry).id }

    private fun routesOnTheStack(): List<String?> = compose.runOnIdle { nav.currentBackStack.value.mapNotNull { it.destination.route } }

    @Test
    fun disconnectingFromAReconnectStartedOnTheAccountTabLandsOnTheAccountScreen() {
        showGraph()
        go { navigateTab(Routes.ACCOUNT) }
        go { openConnect() }
        go { navigateTab(Routes.ACCOUNT) }
        compose.runOnIdle {
            assertEquals(Routes.ACCOUNT, nav.currentDestination?.route)
            assertTrue(nav.popBackStack())
        }
        compose.runOnIdle {
            assertEquals(Routes.CODES, nav.currentDestination?.route)
            assertNull(nav.previousBackStackEntry)
        }
    }

    @Test
    fun theAccountPageComesBackAsItWasAfterAVisitToSettings() {
        showGraph()
        go { navigateTab(Routes.ACCOUNT) }
        val account = entryId()
        go { navigateTab(Routes.SETTINGS) }
        assertEquals(Routes.SETTINGS, route())

        go { navigateTab(Routes.ACCOUNT) }
        assertEquals(account, entryId())
        assertEquals(listOf(Routes.CODES, Routes.ACCOUNT), routesOnTheStack())
    }

    @Test
    fun theSettingsTabOpensANewRootAndKeepsNothingOfATopicPage() {
        showGraph()
        go { navigateTab(Routes.SETTINGS) }
        val firstRoot = entryId()
        go { navigate(Routes.settingsTopic(TOPIC)) }
        go { navigateTab(Routes.CODES) }
        assertEquals(listOf(Routes.CODES), routesOnTheStack())

        go { navigateTab(Routes.SETTINGS) }
        assertEquals(listOf(Routes.CODES, Routes.SETTINGS), routesOnTheStack())
        assertNotEquals(firstRoot, entryId())

        go { navigate(Routes.settingsTopic(TOPIC)) }
        go { navigateTab(Routes.SETTINGS) }
        assertEquals(listOf(Routes.CODES, Routes.SETTINGS), routesOnTheStack())
    }

    @Test
    fun theCodesTabShowsTheCodesAfterSettingsLedToTheAccount() {
        showGraph()
        go { navigateTab(Routes.SETTINGS) }
        go { navigateTab(Routes.ACCOUNT) }
        go { navigateTab(Routes.CODES) }
        assertEquals(listOf(Routes.CODES), routesOnTheStack())

        go { navigateTab(Routes.SETTINGS) }
        assertEquals(listOf(Routes.CODES, Routes.SETTINGS), routesOnTheStack())
    }

    @Test
    fun theRelinkPathUsesTheAccountPageThatWasLeftAndLeavesNoCopyBehind() {
        showGraph()
        go { navigateTab(Routes.ACCOUNT) }
        val saved = entryId()
        go { navigateTab(Routes.SETTINGS) }
        go { navigateTab(Routes.CODES) }
        go { openConnect() }

        go { navigateTab(Routes.ACCOUNT) }
        assertEquals(saved, entryId())
        assertEquals(listOf(Routes.CODES, Routes.ACCOUNT), routesOnTheStack())

        go { navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } } }
        assertEquals(listOf(Routes.CODES), routesOnTheStack())
        go { navigateTab(Routes.ACCOUNT) }
        assertNotEquals(saved, entryId())
    }

    @Test
    fun twoCallsOpenOneConnectScreen() {
        showGraph()
        compose.runOnIdle {
            nav.openConnect()
            nav.openConnect()
        }
        assertEquals(listOf(Routes.CODES, Routes.CONNECT), routesOnTheStack())
    }

    private companion object {
        const val TOPIC = "DATA"
    }
}
