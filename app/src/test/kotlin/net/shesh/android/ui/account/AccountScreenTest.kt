package net.shesh.android.ui.account

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.PolicyStatus
import net.shesh.android.ui.components.bidiIsolated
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
            SheshTheme(dark = false) { AccountScreen(state = state, actions = actions(onReconnect = { reconnects++ })) }
        }
        compose.onNodeWithText(context.getString(R.string.codes_reauth_action)).assertIsDisplayed().performClick()
        assertEquals(1, reconnects)
    }

    @Test
    fun anOrganizationAccountCanStartADisconnect() {
        var disconnects = 0
        val state = AccountUiState(
            link = LinkInfo(EMAIL, ORGANIZATION, null, needsReauth = false, lastSyncAt = null),
            info = AccountInfo(EMAIL, ORGANIZATION, codesUsed = 1, codesMax = null, phonesUsed = 0, phonesMax = null),
            policy = PolicyStatus(
                organization = ORGANIZATION,
                requireServerCheck = true,
                offlineGraceHours = 0,
                graceLeftHours = 0,
                lastServerCheck = null,
                forbidExport = true,
                autoLockCeilingMinutes = 1,
                failClosed = true,
            ),
        )
        compose.setContent {
            SheshTheme(dark = false) {
                AccountScreen(state = state, actions = actions(onReconnect = {}, onDisconnect = { disconnects++ }))
            }
        }
        compose.onNodeWithText(context.getString(R.string.account_disconnect))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertEquals(1, disconnects)
    }

    @Test
    fun deletingAPersonalAccountIsOfferedWhetherOrNotThePhoneIsConnected() {
        var deletes = 0
        var link: LinkInfo? by mutableStateOf(null)
        compose.setContent {
            SheshTheme(dark = false) {
                AccountScreen(
                    state = AccountUiState(link = link, info = link?.let { AccountInfo(EMAIL, null, 0, null, 0, null) }),
                    actions = actions(onReconnect = {}, onDeleteAccount = { deletes++ }),
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.account_delete)).performScrollTo().performClick()
        link = LinkInfo(EMAIL, null, null, needsReauth = false, lastSyncAt = null)
        compose.onNodeWithText(context.getString(R.string.account_delete)).performScrollTo().performClick()
        assertEquals(2, deletes)
    }

    @Test
    fun anOrganizationAccountCannotBeDeletedFromThePhone() {
        var deletes = 0
        val member = LinkInfo(EMAIL, null, null, needsReauth = false, lastSyncAt = null)
        var state by mutableStateOf(AccountUiState(link = member, info = AccountInfo(EMAIL, ORGANIZATION, 0, null, 0, null)))
        compose.setContent {
            SheshTheme(dark = false) {
                AccountScreen(state = state, actions = actions(onReconnect = {}, onDeleteAccount = { deletes++ }))
            }
        }
        val row = compose.onNodeWithText(context.getString(R.string.account_delete))
        row.performScrollTo().assertIsNotEnabled().performClick()
        compose.onNodeWithText(context.getString(R.string.account_delete_org_desc, ORGANIZATION.bidiIsolated()), useUnmergedTree = true).assertIsDisplayed()
        state = AccountUiState(link = member.copy(organization = ORGANIZATION))
        row.performScrollTo().assertIsNotEnabled().performClick()
        assertEquals(0, deletes)
    }

    private fun actions(onReconnect: () -> Unit, onDisconnect: () -> Unit = {}, onDeleteAccount: () -> Unit = {}) = AccountActions(
        onSyncNow = {},
        onRevoke = {},
        onConfirmRevoke = {},
        onCancelRevoke = {},
        onDisconnect = onDisconnect,
        onConfirmDisconnect = {},
        onCancelDisconnect = {},
        onDismissDisconnectResult = {},
        onPolicy = {},
        onReconnect = onReconnect,
        onRetry = {},
        onDismissError = {},
        onDeleteAccount = onDeleteAccount,
    )

    private companion object {
        const val EMAIL = "someone@example.com"
        const val ORGANIZATION = "Example Org"
        const val LOAD_ERROR = "server_unreachable"
    }
}
