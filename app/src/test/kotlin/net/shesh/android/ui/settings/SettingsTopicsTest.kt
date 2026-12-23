package net.shesh.android.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class SettingsTopicsTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val isRadioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private fun text(@StringRes id: Int): String = context.getString(id)

    private fun showRoot(state: SettingsUiState = SettingsUiState(), actions: SettingsActions = recordingSettingsActions()) =
        compose.setContent { SheshTheme(dark = false) { SettingsScreen(state = state, actions = actions) } }

    private fun showTopic(
        topic: SettingsTopic,
        state: SettingsUiState = SettingsUiState(),
        actions: SettingsActions = recordingSettingsActions(),
    ) = compose.setContent { SheshTheme(dark = false) { SettingsTopicScreen(topic = topic, state = state, actions = actions) } }

    private fun topicTitlesInOrder(): List<String> = SettingsTopic.entries.map { text(TOPIC_TITLES.getValue(it)) }

    private fun footerOf(state: SettingsUiState): String =
        context.getString(R.string.settings_footer, state.appVersion.ltrIsolated(), state.installId.ltrIsolated())

    @Test
    fun theRootListsTheFourTopicsAndNoSetting() {
        val opened = mutableListOf<SettingsTopic>()
        showRoot(actions = recordingSettingsActions(onTopic = opened::add))
        compose.onNode(hasText(text(R.string.settings_title)) and isHeading()).assertIsDisplayed()
        TOPIC_TITLES.forEach { (_, title) ->
            compose.onNode(hasText(text(title)) and hasClickAction()).performScrollTo().assertIsDisplayed().performClick()
        }
        assertEquals(SettingsTopic.entries.toList(), opened)
        SETTINGS_OF.values.flatten().forEach { compose.onNodeWithText(text(it)).assertDoesNotExist() }
    }

    @Test
    fun everyTopicShowsItsOwnSettingsUnderItsName() {
        var topic by mutableStateOf(SettingsTopic.DATA)
        compose.setContent {
            SheshTheme(dark = false) { SettingsTopicScreen(topic = topic, state = SettingsUiState(), actions = recordingSettingsActions()) }
        }
        SettingsTopic.entries.forEach { shown ->
            topic = shown
            compose.onNode(hasText(text(TOPIC_TITLES.getValue(shown))) and isHeading()).assertIsDisplayed()
            SETTINGS_OF.getValue(shown).forEach { compose.onNodeWithText(text(it)).performScrollTo().assertIsDisplayed() }
            (SETTINGS_OF - shown).values.flatten().forEach { compose.onNodeWithText(text(it)).assertDoesNotExist() }
        }
    }

    @Test
    fun theRootHasNoBackControl() {
        showRoot()
        compose.onNode(hasText(text(R.string.settings_title)) and isHeading()).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.common_back)).assertDoesNotExist()
        compose.onAllNodes(hasClickAction() and !hasAnyAncestor(hasScrollAction())).assertCountEquals(0)
    }

    @Test
    fun withAnAccountTheRootGroupsTheAccountWithThePhonesThenTheLockThenTheTopics() {
        val state = SettingsUiState(link = unlockedFakeCore(FakeScenario.LINKED).link.value)
        showRoot(state)
        assertEquals(
            listOf(
                listOf(requireNotNull(state.link).email.ltrIsolated(), text(R.string.phones_title)),
                listOf(text(R.string.codes_lock_vault)),
                topicTitlesInOrder(),
            ),
            compose.settingRowsByGroup(),
        )
        assertEquals(footerOf(state), compose.lowestTextOnThePage())
    }

    @Test
    fun withoutAnAccountTheRootShowsTheSyncRowThenTheLockThenTheTopics() {
        val state = SettingsUiState()
        showRoot(state)
        assertEquals(
            listOf(listOf(text(R.string.settings_connect_account)), listOf(text(R.string.codes_lock_vault)), topicTitlesInOrder()),
            compose.settingRowsByGroup(),
        )
        assertEquals(footerOf(state), compose.lowestTextOnThePage())
    }

    @Test
    fun thePhonesRowOpensThePhones() {
        var opened = 0
        showRoot(
            state = SettingsUiState(link = unlockedFakeCore(FakeScenario.LINKED).link.value),
            actions = recordingSettingsActions(onPhones = { opened++ }),
        )
        compose.onNode(hasText(text(R.string.phones_title)) and hasClickAction()).performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun theLockRowLocksTheVaultWithAndWithoutAnAccount() {
        var locks = 0
        var state by mutableStateOf(SettingsUiState())
        compose.setContent {
            SheshTheme(dark = false) { SettingsScreen(state = state, actions = recordingSettingsActions(onLock = { locks++ })) }
        }
        val lock = compose.onNode(hasText(text(R.string.codes_lock_vault)) and hasClickAction())
        lock.performScrollTo().performClick()
        assertEquals(1, locks)
        state = SettingsUiState(link = unlockedFakeCore(FakeScenario.LINKED).link.value)
        lock.performScrollTo().performClick()
        assertEquals(2, locks)
    }

    @Test
    fun aTopicNamesTheRootOnItsBackControl() {
        var backs = 0
        showTopic(SettingsTopic.DISPLAY, actions = recordingSettingsActions(onBack = { backs++ }))
        compose.onNode(hasText(text(R.string.settings_title)) and hasClickAction()).performClick()
        assertEquals(1, backs)
    }

    @Test
    fun theDataTopicKeepsTheDescriptionsOfItsSettings() {
        showTopic(SettingsTopic.DATA)
        compose.onNodeWithText(text(R.string.settings_export_import_desc)).assertIsDisplayed()
        compose.onNode(hasText(text(R.string.codes_manage_folders)) and hasClickAction())
            .assert(hasText(text(R.string.settings_folders_desc)))
    }

    @Test
    fun exportIsBlockedWithItsReasonWhenTheOrganizationForbidsIt() {
        var exports = 0
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION_EXPORT_FORBIDDEN)
        showTopic(
            SettingsTopic.DATA,
            state = SettingsUiState(link = core.link.value, policy = core.policy.value),
            actions = recordingSettingsActions(onExport = { exports++ }),
        )
        compose.onNode(hasText(text(R.string.settings_export)) and hasClickAction()).assertIsNotEnabled().performClick()
        assertEquals(0, exports)
        compose.onNodeWithText(text(R.string.error_export_forbidden_by_org)).assertIsDisplayed()
    }

    @Test
    fun theSecurityTopicShowsTheOrganizationLimitAndItsPolicy() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION_AUTOLOCK_7)
        val policy = requireNotNull(core.policy.value)
        val ceiling = requireNotNull(policy.autoLockCeilingMinutes)
        showTopic(SettingsTopic.SECURITY, state = SettingsUiState(link = core.link.value, policy = policy))
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.settings_auto_lock_ceiling, ceiling, ceiling))
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNode(hasText(text(R.string.settings_policy)) and hasClickAction()).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theSecurityTopicKeepsTheFullDescriptionsOfScreenCaptureAndQuickUnlock() {
        showTopic(SettingsTopic.SECURITY)
        compose.onNodeWithText(text(R.string.settings_screen_capture))
            .performScrollTo()
            .assert(hasText(text(R.string.settings_screen_capture_desc)))
        compose.onNodeWithText(text(R.string.settings_shortcut))
            .performScrollTo()
            .assert(hasText(text(R.string.settings_shortcut_desc)))
    }

    @Test
    fun anErrorRaisedOnTheSecurityTopicIsShownThere() {
        var dismissed = 0
        var state by mutableStateOf(SettingsUiState())
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(
                    topic = SettingsTopic.SECURITY,
                    state = state,
                    actions = recordingSettingsActions(onDismissError = { dismissed++ }),
                )
            }
        }
        val error = text(ErrorText.of(LOAD_ERROR))
        compose.onNodeWithText(error).assertDoesNotExist()
        state = state.copy(errorCode = LOAD_ERROR)
        compose.onNodeWithText(error).assertIsDisplayed()
        compose.onNode(hasText(text(R.string.settings_section_security)) and isHeading()).assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(hasText(error) or hasAnyDescendant(hasText(error)))
        compose.onNodeWithContentDescription(text(R.string.common_close)).performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun theQuickUnlockConfirmationOpensOnTheSecurityTopicOnly() {
        var topic by mutableStateOf(SettingsTopic.SECURITY)
        compose.setContent {
            SheshTheme(dark = false) {
                SettingsTopicScreen(topic = topic, state = SettingsUiState(shortcutExplainOpen = true), actions = recordingSettingsActions())
            }
        }
        compose.onNodeWithText(text(R.string.settings_shortcut_explain_title)).assertIsDisplayed()
        topic = SettingsTopic.DISPLAY
        compose.onNodeWithText(text(R.string.settings_shortcut_explain_title)).assertDoesNotExist()
    }

    @Test
    fun theAccountRowShowsReconnectNeededThenTheOrganizationThenConnected() {
        var opened = 0
        val organizationLink = requireNotNull(unlockedFakeCore(FakeScenario.ORGANIZATION).link.value)
        val organization = requireNotNull(organizationLink.organization)
        var state by mutableStateOf(SettingsUiState(link = organizationLink.copy(needsReauth = true)))
        compose.setContent {
            SheshTheme(dark = false) { SettingsScreen(state = state, actions = recordingSettingsActions(onAccount = { opened++ })) }
        }
        val reconnect = text(R.string.sync_reauth)
        val connected = text(R.string.settings_account_connected)
        compose.onNodeWithText(reconnect).assertIsDisplayed()
        compose.onNodeWithText(organization).assertDoesNotExist()
        compose.onNodeWithText(connected).assertDoesNotExist()

        state = SettingsUiState(link = organizationLink)
        compose.onNodeWithText(organization).assertIsDisplayed()
        compose.onNodeWithText(reconnect).assertDoesNotExist()
        compose.onNodeWithText(connected).assertDoesNotExist()

        state = SettingsUiState(link = organizationLink.copy(organization = null))
        compose.onNodeWithText(connected).assertIsDisplayed().performClick()
        compose.onNodeWithText(organization).assertDoesNotExist()
        assertEquals(1, opened)
    }

    @Test
    fun aPhoneWithoutAnAccountOffersSyncingFromItsOwnRowUnderTheWarning() {
        var connects = 0
        showRoot(actions = recordingSettingsActions(onConnect = { connects++ }))
        compose.onNodeWithText(text(R.string.settings_local_only)).assertIsDisplayed()
        compose.onNode(hasText(text(R.string.settings_connect_account)) and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performScrollTo()
            .performClick()
        assertEquals(1, connects)
    }

    @Test
    fun theLocalWarningCannotBePressed() {
        showRoot()
        listOf(R.string.settings_local_only, R.string.settings_local_only_desc).forEach { id ->
            compose.onAllNodes(hasText(text(id)), useUnmergedTree = true).assertCountEquals(1)
            compose.onAllNodes(hasText(text(id)) and hasClickAction()).assertCountEquals(0)
            compose.onAllNodes(hasText(text(id)) and hasAnyAncestor(hasClickAction()), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    private fun node(@StringRes id: Int): SemanticsNode = compose.onNodeWithText(text(id), useUnmergedTree = true).fetchSemanticsNode()

    private fun placeOf(node: SemanticsNode): Rect = Rect(node.positionInRoot, node.size.toSize())

    private fun rowOf(text: SemanticsNode): LayoutInfo? = text.layoutInfo.parentInfo?.parentInfo

    private fun assertTheWarningStandsAboveItsActionInOneGroupAndTheTextsStartTogether(startEdge: (Rect) -> Float) {
        showRoot()
        val title = node(R.string.settings_local_only)
        val description = node(R.string.settings_local_only_desc)
        val action = node(R.string.settings_connect_account)
        val row = placeOf(compose.onNode(hasText(text(R.string.settings_connect_account)) and hasClickAction()).fetchSemanticsNode())
        val afterTheTile = startEdge(row) + with(compose.density) { (ROW_INSET + TOPIC_TILE).toPx() }

        assertTrue(placeOf(title).bottom <= placeOf(description).top)
        assertTrue(placeOf(description).bottom <= placeOf(action).top)
        listOf(title, description).forEach { assertTrue("text after the tile", startEdge(placeOf(it)) > afterTheTile) }
        assertEquals(startEdge(placeOf(title)), startEdge(placeOf(action)), PIXEL)
        assertSame(requireNotNull(rowOf(title)?.parentInfo), rowOf(action)?.parentInfo)
        assertNotSame(rowOf(node(R.string.codes_lock_vault))?.parentInfo, rowOf(action)?.parentInfo)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theLocalWarningStandsAboveItsActionInOneGroupAndTheTextsStartTogether() {
        assertTheWarningStandsAboveItsActionInOneGroupAndTheTextsStartTogether(startEdge = { it.left })
    }

    @Test
    @Config(qualifiers = "iw")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theLocalWarningStandsAboveItsActionInOneGroupAndTheTextsStartTogetherInHebrew() {
        assertTheWarningStandsAboveItsActionInOneGroupAndTheTextsStartTogether(startEdge = { -it.right })
    }

    @Test
    fun withAnAccountNothingSaysTheCodesAreOnlyOnThisPhone() {
        showRoot(SettingsUiState(link = unlockedFakeCore(FakeScenario.LINKED).link.value))
        listOf(R.string.settings_local_only, R.string.settings_local_only_desc, R.string.settings_connect_account).forEach { id ->
            compose.onAllNodes(hasText(text(id)), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    @Test
    fun theThemeRowOpensItsChoicesAndAppliesTheChosenOne() {
        val chosen = mutableListOf<ThemeChoice>()
        showTopic(SettingsTopic.DISPLAY, actions = recordingSettingsActions(onThemeChange = chosen::add))
        compose.onNode(hasText(text(R.string.settings_theme)) and hasClickAction())
            .assert(hasText(text(R.string.settings_theme_system)))
            .performClick()
        compose.onNode(hasText(text(R.string.settings_theme_system)) and isRadioButton).assertIsSelected()
        compose.onNode(hasText(text(R.string.settings_theme_dark)) and isRadioButton).assertIsNotSelected().performClick()
        assertEquals(listOf(ThemeChoice.DARK), chosen)
        compose.onNode(hasText(text(R.string.settings_theme_dark)) and isRadioButton).assertDoesNotExist()
    }

    private companion object {
        const val LOAD_ERROR = "server_unreachable"
        const val PIXEL = 1f
        val ROW_INSET = 16.dp
        val TOPIC_TILE = 32.dp

        val TOPIC_TITLES = mapOf(
            SettingsTopic.DATA to R.string.settings_section_data,
            SettingsTopic.SECURITY to R.string.settings_section_security,
            SettingsTopic.DISPLAY to R.string.settings_section_display,
            SettingsTopic.ABOUT to R.string.settings_section_about,
        )

        val SETTINGS_OF = mapOf(
            SettingsTopic.DATA to listOf(
                R.string.settings_export,
                R.string.settings_import,
                R.string.codes_manage_folders,
                R.string.settings_delete_app_data,
            ),
            SettingsTopic.SECURITY to listOf(
                R.string.settings_change_password,
                R.string.settings_auto_lock,
                R.string.settings_clipboard_clear,
                R.string.settings_screen_capture,
                R.string.settings_shortcut,
            ),
            SettingsTopic.DISPLAY to listOf(R.string.settings_theme, R.string.settings_language),
            SettingsTopic.ABOUT to listOf(
                R.string.settings_version,
                R.string.settings_about,
                R.string.settings_analytics,
                R.string.settings_crash,
            ),
        )
    }
}
