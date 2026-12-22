package net.shesh.android.ui.phones

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.Code
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Phone
import net.shesh.android.support.randomPassword
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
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
        onBack = {},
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

    private fun show(state: PhonesUiState, actions: PhonesActions = this.actions) {
        compose.setContent { SheshTheme(dark = false) { PhonesScreen(state = state, actions = actions) } }
    }

    @Test
    fun theBackControlNamesTheSettingsAndLeavesThePage() {
        var backs = 0
        show(PhonesUiState(phones = listOf(phone)), actions.copy(onBack = { backs += 1 }))
        compose.onNode(hasText(context.getString(R.string.settings_title)) and hasClickAction()).assertIsDisplayed().performClick()
        assertEquals(1, backs)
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

    @Test
    fun aRevealedPinIsShownInItsPhoneGroupWithAWayToHideIt() {
        val pin = randomPin()
        var hides = 0
        show(
            PhonesUiState(phones = listOf(phone.copy(hasPin = true)), revealedPin = PHONE_ID to pin),
            actions.copy(onHidePin = { hides += 1 }),
        )
        compose.onNode(hasText(pin, substring = true)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.phones_hide_pin)).performScrollTo().performClick()
        assertEquals(1, hides)
    }

    @Test
    fun theCodesSheetCancelsFromItsHeadRowAndSavesFromItsButton() {
        var dismissals = 0
        var saves = 0
        show(
            PhonesUiState(phones = listOf(phone), dialog = PhoneDialog.Codes(phone, PhoneCodesMode.ALL, emptySet())),
            actions.copy(onDismiss = { dismissals += 1 }, onConfirm = { saves += 1 }),
        )
        compose.onNode(hasText(context.getString(R.string.phones_save_changes)) and hasClickAction()).performClick()
        assertEquals(1, saves)
        compose.onNode(hasText(context.getString(R.string.common_cancel)) and hasClickAction()).performClick()
        assertEquals(1, dismissals)
    }

    @Test
    fun saveStaysReachableInTheCodesSheetWhenTheAccountHoldsManyCodes() {
        var saves = 0
        val codes = (1..MANY_CODES).map { number ->
            Code(
                id = "code-$number",
                label = "Service $number",
                account = "person$number@example.com",
                logo = null,
                algorithm = OtpAlgorithm.SHA1,
                digits = DIGITS,
                period = PERIOD,
                folderIds = emptyList(),
                collectionIds = emptyList(),
                isShared = false,
                sharedBy = null,
                onAccount = true,
                syncErrorCode = null,
            )
        }
        show(
            PhonesUiState(
                phones = listOf(phone),
                accountCodes = codes,
                dialog = PhoneDialog.Codes(phone, PhoneCodesMode.CHOSEN, setOf(codes.first().id)),
            ),
            actions.copy(onConfirm = { saves += 1 }),
        )
        compose.onNode(hasText(context.getString(R.string.phones_save_changes)) and hasClickAction())
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, saves)
    }

    @Test
    fun aNewPinIsSavedOnlyOnceThePinAndThePasswordAreFilled() {
        var dialog by mutableStateOf(PhoneDialog.SetPin(phone, pin = "", password = ""))
        compose.setContent {
            SheshTheme(dark = false) { PhonesScreen(state = PhonesUiState(phones = listOf(phone), dialog = dialog), actions = actions) }
        }
        val save = compose.onNode(hasText(context.getString(R.string.phones_save)) and hasClickAction())
        compose.onNodeWithText(context.getString(R.string.phones_set_pin_title)).assertIsDisplayed()
        save.assertIsNotEnabled()
        dialog = PhoneDialog.SetPin(phone, pin = randomPin(), password = randomPassword())
        save.assertIsEnabled()
    }

    @Test
    fun aNewPinCanBeSetWhileAnotherPinIsStillShown() {
        show(
            PhonesUiState(
                phones = listOf(phone.copy(hasPin = true)),
                revealedPin = PHONE_ID to randomPin(),
                dialog = PhoneDialog.SetPin(phone, pin = randomPin(), password = randomPassword()),
            ),
        )
        compose.onNode(hasText(context.getString(R.string.phones_save)) and hasClickAction()).assertIsEnabled()
    }

    @Test
    fun showingAPinAsksForTheAccountPasswordAndSaysThePinHidesItself() {
        show(PhonesUiState(phones = listOf(phone.copy(hasPin = true)), dialog = PhoneDialog.RevealPin(phone, password = "")))
        val seconds = (PhonesViewModel.PIN_VISIBLE_MILLIS / MILLIS_PER_SECOND).toInt()
        compose.onNodeWithText(context.getString(R.string.phones_reveal_hides_itself, seconds)).assertIsDisplayed()
        compose.onNode(hasText(context.getString(R.string.phones_reveal_show)) and hasClickAction()).assertIsNotEnabled()
    }

    private fun randomPin(): String = (FIRST_PIN..LAST_PIN).random().toString()

    private companion object {
        const val MANY_CODES = 30
        const val DIGITS = 6
        const val PERIOD = 30
        const val MILLIS_PER_SECOND = 1_000L
        const val FIRST_PIN = 100000
        const val LAST_PIN = 999999
        const val PHONE_ID = "phone-1"
        const val PHONE_NUMBER = "+15555550100"
        const val NETWORK_ERROR = "network_error"
    }
}
