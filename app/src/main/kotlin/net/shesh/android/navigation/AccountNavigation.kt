package net.shesh.android.navigation

import androidx.navigation.NavHostController
import net.shesh.android.crash.FileCrashReports

internal fun NavHostController.navigateTab(route: String) {
    val leavingAccount = currentDestination?.route == Routes.ACCOUNT
    navigate(route) {
        popUpTo(Routes.CODES) { saveState = leavingAccount }
        launchSingleTop = true
        restoreState = route == Routes.ACCOUNT
    }
}

internal fun NavHostController.openConnect() = navigate(Routes.CONNECT) { launchSingleTop = true }

internal fun deleteAccountUrl(serverUrl: String?): String =
    (serverUrl ?: FileCrashReports.BUILT_IN_SERVER).trimEnd('/') + PlatformKeys.DELETE_ACCOUNT_PATH
