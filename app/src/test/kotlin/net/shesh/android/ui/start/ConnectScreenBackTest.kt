package net.shesh.android.ui.start

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConnectScreenBackTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val pressed = mutableListOf<String>()

    private val actions = ConnectActions(
        onServerUrlChange = {},
        onToggleAdvanced = {},
        onStart = {},
        onOpenBrowser = {},
        onCancel = { pressed += CANCEL },
        onRetry = {},
        onDone = { pressed += DONE },
        onBack = { pressed += BACK },
        onDisconnectAndConnect = { pressed += DISCONNECT },
    )

    private fun pressBackOn(step: ConnectStep): List<String> {
        compose.setContent {
            SheshTheme(dark = false) {
                ConnectScreen(
                    state = ConnectUiState(step = step),
                    actions = actions,
                    appearance = AppearancePickers(ThemeChoice.SYSTEM, LanguageChoice.FOLLOW_ACCOUNT, {}, {}),
                )
            }
        }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        return pressed
    }

    @Test
    fun backOnTheFormLeavesTheSameWayAsTheScreenBackButton() {
        assertEquals(listOf(BACK), pressBackOn(ConnectStep.FORM))
    }

    @Test
    fun backWhileWaitingCancelsTheRequest() {
        assertEquals(listOf(CANCEL), pressBackOn(ConnectStep.WAITING))
    }

    @Test
    fun backOnAnExpiredRequestClosesItTheSameWayAsTheScreenButton() {
        assertEquals(listOf(DONE), pressBackOn(ConnectStep.EXPIRED))
    }

    @Test
    fun backAfterApprovalClosesTheScreenTheSameWayAsContinue() {
        assertEquals(listOf(DONE), pressBackOn(ConnectStep.APPROVED))
    }

    @Test
    fun backOnAnUnknownAccountLeavesWithoutDisconnecting() {
        assertEquals(listOf(DONE), pressBackOn(ConnectStep.ACCOUNT_UNKNOWN))
    }

    private companion object {
        const val CANCEL = "cancel"
        const val DONE = "done"
        const val BACK = "back"
        const val DISCONNECT = "disconnect"
    }
}
