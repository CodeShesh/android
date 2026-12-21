package net.shesh.android.navigation

import androidx.navigation.NavHostController
import net.shesh.android.crash.FileCrashReports

internal fun NavHostController.openAccountToDisconnect() = navigate(Routes.ACCOUNT) {
    popUpTo(Routes.CODES)
    launchSingleTop = true
}

internal fun deleteAccountUrl(serverUrl: String?): String =
    (serverUrl ?: FileCrashReports.BUILT_IN_SERVER).trimEnd('/') + PlatformKeys.DELETE_ACCOUNT_PATH
