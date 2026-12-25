package net.shesh.android.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theSecuritySectionOffersScreenCaptureSwitchedOff() {
        val requests = mutableListOf<Boolean>()
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(topic = SettingsTopic.SECURITY, state = SettingsUiState(), actions = actions(requests::add))
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture))
            .performScrollTo()
            .assertIsOff()
            .performClick()
        assertEquals(listOf(true), requests)
    }

    @Test
    fun anUnsavedScreenCaptureSettingWarnsUnderTheSwitch() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.SECURITY,
                    state = SettingsUiState(screenCaptureNotSaved = true),
                    actions = actions(onScreenCaptureChange = {}),
                )
            }
        }
        val warning = context.getString(R.string.settings_screen_capture_not_saved)
        compose.onNodeWithText(warning).performScrollTo().assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(hasText(warning) or hasAnyDescendant(hasText(warning)))
    }

    @Test
    fun theScreenCaptureConfirmationOffersAllowAndCancel() {
        val calls = mutableListOf<String>()
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.SECURITY,
                    state = SettingsUiState(screenCaptureConfirmOpen = true),
                    actions = actions(
                        onScreenCaptureChange = {},
                        onConfirmScreenCapture = { calls += ALLOW },
                        onCancelScreenCapture = { calls += CANCEL },
                    ),
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture_confirm_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture_confirm_text)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.common_cancel)).performClick()
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture_allow)).performClick()
        assertEquals(listOf(CANCEL, ALLOW), calls)
    }

    @Test
    fun noConfirmationShowsUntilAsked() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(topic = SettingsTopic.SECURITY, state = SettingsUiState(), actions = actions(onScreenCaptureChange = {}))
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_screen_capture_confirm_title)).assertDoesNotExist()
    }

    @Test
    fun aPhoneWithoutAnAccountOffersDeletingAppDataInsteadOfTheAccount() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(topic = SettingsTopic.DATA, state = SettingsUiState(), actions = actions(onScreenCaptureChange = {}))
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.account_delete)).assertDoesNotExist()
    }

    @Test
    fun deletingAppDataAsksFirstAndDeletesOnlyOnConfirm() {
        var wipes = 0
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(),
                    actions = actions(onScreenCaptureChange = {}, onDeleteAppData = { wipes++; true }),
                )
            }
        }
        openDeleteAppData()
        assertEquals(0, wipes)
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_confirm)).performClick()
        assertEquals(1, wipes)
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_failed)).assertDoesNotExist()
    }

    @Test
    fun exportingFirstClosesTheDialogWithoutDeleting() {
        var wipes = 0
        var exports = 0
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(),
                    actions = actions(onScreenCaptureChange = {}, onExport = { exports++ }, onDeleteAppData = { wipes++; true }),
                )
            }
        }
        openDeleteAppData()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_export)).performClick()
        assertEquals(1, exports)
        assertEquals(0, wipes)
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertDoesNotExist()
    }

    @Test
    fun cancellingDeletesNothing() {
        var wipes = 0
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(),
                    actions = actions(onScreenCaptureChange = {}, onDeleteAppData = { wipes++; true }),
                )
            }
        }
        openDeleteAppData()
        compose.onNodeWithText(context.getString(R.string.common_cancel)).performClick()
        assertEquals(0, wipes)
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertDoesNotExist()
    }

    @Test
    fun aRefusedDeletionSaysSoInTheDialogAndCanBeTriedAgain() {
        var wipes = 0
        var dismissedErrors = 0
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(errorCode = LOAD_ERROR),
                    actions = actions(onScreenCaptureChange = {}, onDismissError = { dismissedErrors++ }, onDeleteAppData = { wipes++; false }),
                )
            }
        }
        val failed = context.getString(R.string.settings_delete_app_data_failed)
        val title = context.getString(R.string.settings_delete_app_data_title)
        openDeleteAppData()
        compose.onNodeWithText(failed).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_confirm)).performClick()
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText(failed).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_confirm)).performClick()
        assertEquals(2, wipes)
        compose.onNodeWithText(context.getString(R.string.common_cancel)).performClick()
        compose.onNodeWithText(title).assertDoesNotExist()
        compose.onNodeWithText(failed).assertDoesNotExist()
        compose.onNodeWithText(context.getString(ErrorText.of(LOAD_ERROR))).assertExists()
        assertEquals(0, dismissedErrors)
        openDeleteAppData()
        compose.onNodeWithText(failed).assertDoesNotExist()
    }

    @Test
    fun aConfigurationChangeKeepsTheDialogAndTheRefusal() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(),
                    actions = actions(onScreenCaptureChange = {}, onDeleteAppData = { false }),
                )
            }
        }
        openDeleteAppData()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_confirm)).performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_failed)).assertIsDisplayed()
    }

    @Test
    fun linkingThePhoneDropsTheDialogForGood() {
        var state by mutableStateOf(SettingsUiState())
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = state,
                    actions = actions(onScreenCaptureChange = {}, onDeleteAppData = { false }),
                )
            }
        }
        val failed = context.getString(R.string.settings_delete_app_data_failed)
        val title = context.getString(R.string.settings_delete_app_data_title)
        openDeleteAppData()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_confirm)).performClick()
        compose.onNodeWithText(failed).assertExists()
        state = SettingsUiState(link = LINKED)
        compose.onNodeWithText(title).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.account_delete)).assertDoesNotExist()
        state = SettingsUiState()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(title).assertDoesNotExist()
        compose.onNodeWithText(failed).assertDoesNotExist()
    }

    @Test
    fun exportingFirstStaysBlockedWhenTheOrganizationForbidsExport() {
        var exports = 0
        val policy = unlockedFakeCore(FakeScenario.ORGANIZATION_EXPORT_FORBIDDEN).policy.value
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(policy = policy),
                    actions = actions(onScreenCaptureChange = {}, onExport = { exports++ }),
                )
            }
        }
        openDeleteAppData()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_export)).assertIsNotEnabled().performClick()
        assertEquals(0, exports)
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertIsDisplayed()
    }

    @Test
    fun theRootWithoutAnAccountOffersNoDeletingOfAppData() {
        compose.setContent {
            SheshTheme(dark = false) { SettingsScreen(state = SettingsUiState(), actions = actions(onScreenCaptureChange = {})) }
        }
        compose.onNodeWithText(context.getString(R.string.settings_local_only)).assertExists()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).assertDoesNotExist()
    }

    @Test
    fun theDataTopicWithAnAccountEndsWithFolderManagement() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.DATA,
                    state = SettingsUiState(link = LINKED),
                    actions = actions(onScreenCaptureChange = {}),
                )
            }
        }
        assertEquals(DATA_GROUPS_WITH_AN_ACCOUNT.map(::texts), compose.settingRowsByGroup())
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).assertDoesNotExist()
    }

    @Test
    fun withoutAnAccountDeletingAppDataClosesTheDataTopicBelowFolderManagement() {
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(topic = SettingsTopic.DATA, state = SettingsUiState(), actions = actions(onScreenCaptureChange = {}))
            }
        }
        val delete = listOf(R.string.settings_delete_app_data)
        assertEquals((DATA_GROUPS_WITH_AN_ACCOUNT + listOf(delete)).map(::texts), compose.settingRowsByGroup())
        assertEquals(context.getString(R.string.settings_delete_app_data), compose.lowestTextOnThePage())
    }

    private fun texts(ids: List<Int>): List<String> = ids.map { context.getString(it) }

    private fun openDeleteAppData() {
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.settings_delete_app_data_title)).assertIsDisplayed()
    }

    private fun actions(
        onScreenCaptureChange: (Boolean) -> Unit,
        onConfirmScreenCapture: () -> Unit = {},
        onCancelScreenCapture: () -> Unit = {},
        onExport: () -> Unit = {},
        onDismissError: () -> Unit = {},
        onDeleteAppData: () -> Boolean = { true },
    ) = recordingSettingsActions(
        onExport = onExport,
        onScreenCaptureChange = onScreenCaptureChange,
        onConfirmScreenCapture = onConfirmScreenCapture,
        onCancelScreenCapture = onCancelScreenCapture,
        onDeleteAppData = onDeleteAppData,
        onDismissError = onDismissError,
    )

    private companion object {
        const val ALLOW = "allow"
        const val CANCEL = "cancel"
        const val LOAD_ERROR = "server_unreachable"
        val DATA_GROUPS_WITH_AN_ACCOUNT = listOf(
            listOf(R.string.settings_export, R.string.settings_import),
            listOf(R.string.codes_manage_folders),
        )
        val LINKED = LinkInfo("someone@example.com", null, null, needsReauth = false, lastSyncAt = null)
    }
}
