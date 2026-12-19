package net.shesh.android.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun disconnectingFromAReconnectStartedOnTheAccountTabLandsOnTheAccountScreen() {
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            NavHost(navController = nav, startDestination = Routes.CODES) {
                composable(Routes.CODES) { Text(Routes.CODES) }
                composable(Routes.ACCOUNT) { Text(Routes.ACCOUNT) }
                composable(Routes.CONNECT) { Text(Routes.CONNECT) }
            }
        }
        compose.runOnIdle {
            nav.navigate(Routes.ACCOUNT) {
                popUpTo(Routes.CODES) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        compose.runOnIdle { nav.navigate(Routes.CONNECT) }
        compose.runOnIdle { nav.openAccountToDisconnect() }
        compose.runOnIdle {
            assertEquals(Routes.ACCOUNT, nav.currentDestination?.route)
            assertTrue(nav.popBackStack())
        }
        compose.runOnIdle {
            assertEquals(Routes.CODES, nav.currentDestination?.route)
            assertNull(nav.previousBackStackEntry)
        }
    }
}
