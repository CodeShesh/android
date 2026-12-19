package net.shesh.android.ui.account

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.LinkInfo
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun anExpiredConnectionOffersToConnectAgainEvenWhenTheAccountFailsToLoad() {
        var reconnects = 0
        val state = AccountUiState(
            link = LinkInfo(EMAIL, null, null, needsReauth = true, lastSyncAt = null),
            loadErrorCode = LOAD_ERROR,
        )
        compose.setContent {
            SheshTheme(dark = false) { AccountScreen(state = state, actions = actions { reconnects++ }) }
        }
        compose.onNodeWithText(context.getString(R.string.codes_reauth_action)).assertIsDisplayed().performClick()
        assertEquals(1, reconnects)
    }

    private fun actions(onReconnect: () -> Unit) = AccountActions(
        onSyncNow = {},
        onRevoke = {},
        onConfirmRevoke = {},
        onCancelRevoke = {},
        onDisconnect = {},
        onConfirmDisconnect = {},
        onCancelDisconnect = {},
        onDismissDisconnectResult = {},
        onPolicy = {},
        onReconnect = onReconnect,
        onRetry = {},
        onDismissError = {},
    )

    private companion object {
        const val EMAIL = "someone@example.com"
        const val LOAD_ERROR = "server_unreachable"
    }
}
