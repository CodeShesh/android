package net.shesh.android.ui.phones

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.Phone
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhonesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val phone = Phone(PHONE_ID, PHONE_NUMBER, isPrimary = true, hasPin = false, isVerified = true, isDisabled = false, codeIds = null)

    private val actions = PhonesActions(
        onEditCodes = {},
        onCodesModeChange = {},
        onToggleCode = {},
        onSetPin = {},
        onPinChange = {},
        onRevealPin = {},
        onHidePin = {},
        onPasswordChange = {},
        onConfirm = {},
        onDismiss = {},
        onRetry = {},
    )

    private fun show(state: PhonesUiState) {
        compose.setContent { SheshTheme(dark = false) { PhonesScreen(state = state, actions = actions) } }
    }

    @Test
    fun aPhoneCannotBeEditedAgainWhileTheListIsStillRefreshing() {
        show(PhonesUiState(phones = listOf(phone), busy = true))
        compose.onNodeWithText(context.getString(R.string.phones_edit_codes)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun aFailedRefreshIsShownAboveTheListItCouldNotUpdate() {
        show(PhonesUiState(phones = listOf(phone), errorCode = NETWORK_ERROR))
        compose.onNodeWithText(context.getString(R.string.error_network_error)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.phones_edit_codes)).performScrollTo().assertIsEnabled()
    }

    private companion object {
        const val PHONE_ID = "phone-1"
        const val PHONE_NUMBER = "+15555550100"
        const val NETWORK_ERROR = "network_error"
    }
}
