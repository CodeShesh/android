package net.shesh.android.navigation

import androidx.navigation.NavHostController

internal fun NavHostController.openAccountToDisconnect() = navigate(Routes.ACCOUNT) {
    popUpTo(Routes.CODES)
    launchSingleTop = true
}
