package net.shesh.android.ui.phones

import android.content.Context
import androidx.activity.ComponentDialog
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.Code
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Phone
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.randomPassword
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(AndroidJUnit4::class)
class PhonesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val phone = Phone(PHONE_ID, PHONE_NUMBER, isPrimary = true, hasPin = false, isVerified = true, isDisabled = false, codeIds = null)

    private val actions = PhonesActions(
        onBack = {},
        onEditCodes = {},
        onAllCodesChange = { _, _ -> },
        onRemoveCode = { _, _ -> },
        onToggleCode = {},
        onSaveCodes = {},
        onSetPin = {},
        onPinChange = {},
        onRevealPin = {},
        onHidePin = {},
        onPasswordChange = {},
        onConfirm = {},
        onDismiss = {},
        onRetry = {},
    )

    private val choosingPhone = phone.copy(codeIds = listOf(DANA, NOA))
    private val withoutNoa = PhoneCodesDraft(all = false, codeIds = listOf(DANA))
    private val mailCodes = listOf(code(DANA, MAIL, DANA_ACCOUNT), code(NOA, MAIL, NOA_ACCOUNT), code(NAMED_ONLY, HARBOR, account = ""))
    private val editedPhone = PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes, drafts = mapOf(PHONE_ID to withoutNoa))

    private var state by mutableStateOf(PhonesUiState())

    private fun show(state: PhonesUiState, actions: PhonesActions = this.actions) {
        this.state = state
        compose.setContent { SheshTheme(dark = false) { PhonesScreen(state = this.state, actions = actions) } }
    }

    private fun change(changed: PhonesUiState) {
        state = changed
        compose.waitForIdle()
    }

    private fun code(id: String, label: String, account: String) = Code(
        id = id,
        label = label,
        account = account,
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

    private fun text(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun button(@StringRes id: Int): SemanticsMatcher = hasText(text(id)) and hasClickAction()

    private fun removeButton(name: String): SemanticsMatcher =
        hasContentDescription(text(R.string.phones_chip_remove, name)) and hasClickAction()

    private val allCodesSwitch: SemanticsMatcher get() = hasText(text(R.string.phones_all_codes_default)) and isToggleable()

    private fun tick(account: String): SemanticsMatcher = hasText(account, substring = true) and isToggleable()

    private fun placeOf(node: SemanticsNode): Rect = Rect(node.positionInRoot, node.size.toSize())

    private fun placeOf(matcher: SemanticsMatcher): Rect = placeOf(compose.onNode(matcher).fetchSemanticsNode())

    @Test
    fun theBackControlNamesTheSettingsAndLeavesThePage() {
        var backs = 0
        show(PhonesUiState(phones = listOf(phone)), actions.copy(onBack = { backs += 1 }))
        compose.onNode(hasText(context.getString(R.string.settings_title)) and hasClickAction()).assertIsDisplayed().performClick()
        assertEquals(1, backs)
    }

    @Test
    fun aPhoneCannotBeEditedAgainWhileTheListIsStillRefreshing() {
        show(PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes, busy = true))
        compose.onNode(button(R.string.phones_edit_codes)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun aFailedRefreshIsShownAboveTheListItCouldNotUpdate() {
        show(PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes, loadError = NETWORK_ERROR))
        compose.onNodeWithText(text(R.string.error_network_error)).assertIsDisplayed()
        compose.onNode(button(R.string.phones_edit_codes)).performScrollTo().assertIsEnabled()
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
    fun theCodesSheetClosesFromItsHeadRowAndHasNoSaveButton() {
        var dismissals = 0
        show(
            PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes, dialog = PhoneDialog.Codes(PHONE_ID)),
            actions.copy(onDismiss = { dismissals += 1 }),
        )
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(0)
        compose.onNode(button(R.string.common_close)).performClick()
        assertEquals(1, dismissals)
        change(editedPhone.copy(dialog = PhoneDialog.Codes(PHONE_ID)))
        compose.onAllNodes(tick(DANA_ACCOUNT)).assertCountEquals(1)
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(1)
    }

    @Test
    fun saveStaysReachableOnACardThatHoldsManyCodes() {
        val saved = mutableListOf<String>()
        val codes = (1..MANY_CODES).map { number -> code("code-$number", "Service $number", "person$number@example.com") }
        show(
            PhonesUiState(
                phones = listOf(phone.copy(codeIds = codes.map { it.id })),
                accountCodes = codes,
                drafts = mapOf(PHONE_ID to PhoneCodesDraft(all = false, codeIds = codes.drop(1).map { it.id })),
            ),
            actions.copy(onSaveCodes = saved::add),
        )
        compose.onNode(button(R.string.phones_save_changes)).performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf(PHONE_ID), saved)
    }

    private fun chipAround(text: SemanticsNode): LayoutInfo? = text.layoutInfo.parentInfo?.parentInfo

    private fun textsInTheChipOf(text: String): List<String> {
        val chip = requireNotNull(chipAround(compose.onNodeWithText(text, substring = true).fetchSemanticsNode()))
        return compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
            .filter { chipAround(it) === chip }
            .map { it.config[SemanticsProperties.Text].single().text }
    }

    @Test
    fun aChipShowsTheNameAndTheAccountThatTellTwoCodesOfOneServiceApart() {
        show(PhonesUiState(phones = listOf(phone.copy(codeIds = listOf(DANA, NOA, NAMED_ONLY))), accountCodes = mailCodes))
        compose.onAllNodesWithText(MAIL).assertCountEquals(2)
        compose.onAllNodesWithText(DANA_ACCOUNT, substring = true).assertCountEquals(1)
        compose.onAllNodesWithText(NOA_ACCOUNT, substring = true).assertCountEquals(1)
        compose.onAllNodesWithText(HARBOR).assertCountEquals(1)
        assertEquals(listOf("3", HARBOR), textsInTheChipOf(HARBOR))
        assertEquals(listOf("1", MAIL, DANA_ACCOUNT.ltrIsolated()), textsInTheChipOf(DANA_ACCOUNT))
        assertEquals(listOf("2", MAIL, NOA_ACCOUNT.ltrIsolated()), textsInTheChipOf(NOA_ACCOUNT))
    }

    @Test
    fun aCodeThatIsNotOnThisPhoneKeepsItsPlaceInTheNumbersAndIsNotShown() {
        val mixed = phone.copy(codeIds = listOf(DANA, ELSEWHERE, NAMED_ONLY), codesNotOnThisPhone = listOf(ELSEWHERE))
        show(PhonesUiState(phones = listOf(mixed), accountCodes = mailCodes))
        assertEquals("1", textsInTheChipOf(DANA_ACCOUNT).first())
        assertEquals("3", textsInTheChipOf(HARBOR).first())
        compose.onAllNodes(hasContentDescription(text(R.string.phones_chip_remove, ""), substring = true)).assertCountEquals(2)

        change(state.copy(dialog = PhoneDialog.Codes(PHONE_ID)))
        compose.onAllNodesWithText(context.resources.getQuantityString(R.plurals.phones_codes_chosen_count, 2, 2)).assertCountEquals(1)
    }

    @Test
    fun theCodesOfferedToAPhoneShowNoNumber() {
        val numbered = mailCodes.mapIndexed { index, code -> code.copy(position = FIRST_NUMBER + index) }
        show(PhonesUiState(phones = listOf(phone.copy(codeIds = emptyList())), accountCodes = numbered, dialog = PhoneDialog.Codes(PHONE_ID)))
        compose.onNode(tick(DANA_ACCOUNT)).assertExists()
        numbered.forEach { compose.onAllNodesWithText(it.position.toString(), useUnmergedTree = true).assertCountEquals(0) }
    }

    @Test
    fun theRemoveControlNamesItsCodeAndRemovesOnlyThatOne() {
        val removed = mutableListOf<Pair<String, String>>()
        show(
            PhonesUiState(phones = listOf(phone.copy(codeIds = listOf(DANA, NOA, NAMED_ONLY))), accountCodes = mailCodes),
            actions.copy(onRemoveCode = { phoneId, codeId -> removed += phoneId to codeId }),
        )
        compose.onNodeWithContentDescription("Remove Nordvale Mail, dana@example.com").assertExists()
        compose.onNode(removeButton("$MAIL, $NOA_ACCOUNT")).performScrollTo().performClick()
        assertEquals(listOf(PHONE_ID to NOA), removed)
        compose.onNode(removeButton(HARBOR)).performScrollTo().performClick()
        assertEquals(listOf(PHONE_ID to NOA, PHONE_ID to NAMED_ONLY), removed)
    }

    @Test
    fun theAllCodesSwitchAsksForItsOtherValueAndHidesTheChosenCodes() {
        val changes = mutableListOf<Pair<String, Boolean>>()
        show(
            PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes),
            actions.copy(onAllCodesChange = { phoneId, all -> changes += phoneId to all }),
        )
        compose.onNode(allCodesSwitch)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
            .performScrollTo()
            .performClick()
        compose.onAllNodesWithText(MAIL).assertCountEquals(2)
        compose.onAllNodes(button(R.string.phones_edit_codes)).assertCountEquals(1)

        change(PhonesUiState(phones = listOf(phone), accountCodes = mailCodes))
        compose.onNode(allCodesSwitch).assertIsOn().performScrollTo().performClick()
        compose.onAllNodesWithText(MAIL).assertCountEquals(0)
        compose.onAllNodes(button(R.string.phones_edit_codes)).assertCountEquals(0)
        assertEquals(listOf(PHONE_ID to true, PHONE_ID to false), changes)
    }

    @Test
    fun assignCodeOpensTheCodesOfItsPhone() {
        val opened = mutableListOf<String>()
        show(PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes), actions.copy(onEditCodes = opened::add))
        assertEquals("Assign code", text(R.string.phones_edit_codes))
        compose.onNode(button(R.string.phones_edit_codes)).performScrollTo().performClick()
        assertEquals(listOf(PHONE_ID), opened)
    }

    @Test
    fun saveChangesShowsOnlyWhileTheDraftDiffers() {
        val saved = mutableListOf<String>()
        show(editedPhone.copy(drafts = emptyMap()), actions.copy(onSaveCodes = saved::add))
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(0)
        change(editedPhone.copy(drafts = mapOf(PHONE_ID to PhoneCodesDraft(all = false, codeIds = listOf(DANA, NOA)))))
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(0)
        change(editedPhone.copy(drafts = mapOf(PHONE_ID to PhoneCodesDraft(all = false, codeIds = listOf(NOA, DANA)))))
        compose.onAllNodes(button(R.string.phones_save_changes)).assertCountEquals(1)
        change(editedPhone)
        compose.onNode(button(R.string.phones_save_changes)).performScrollTo().assertIsEnabled().performClick()
        assertEquals(listOf(PHONE_ID), saved)
    }

    @Test
    fun aFailedSaveIsShownInsideItsOwnCard() {
        val second = choosingPhone.copy(id = SECOND_PHONE_ID, number = SECOND_PHONE_NUMBER)
        show(editedPhone.copy(phones = listOf(choosingPhone, second), saveErrors = mapOf(PHONE_ID to NETWORK_ERROR)))
        val error = placeOf(hasText(text(R.string.error_network_error)))
        val switches = compose.onAllNodes(allCodesSwitch).fetchSemanticsNodes().map(::placeOf).sortedBy { it.top }
        assertEquals(2, switches.size)
        assertTrue(error.top >= switches.first().bottom)
        assertTrue(error.bottom <= placeOf(button(R.string.phones_save_changes)).top)
        assertTrue(error.bottom <= placeOf(hasText(SECOND_PHONE_NUMBER, substring = true)).top)
        compose.onAllNodes(button(R.string.phones_retry)).assertCountEquals(0)
    }

    private fun controlsOf(number: String): List<SemanticsMatcher> = listOf(
        hasContentDescription(text(R.string.phones_reveal_pin_for, number.ltrIsolated())),
        hasContentDescription(text(R.string.phones_set_pin_for, number.ltrIsolated())),
    )

    @Test
    fun everyControlOnEveryCardWaitsWhileThePageIsWorking() {
        val first = choosingPhone.copy(hasPin = true)
        val second = first.copy(id = SECOND_PHONE_ID, number = SECOND_PHONE_NUMBER)
        val idle = editedPhone.copy(
            phones = listOf(first, second),
            drafts = mapOf(PHONE_ID to withoutNoa, SECOND_PHONE_ID to withoutNoa),
        )
        val onBothCards = listOf(
            allCodesSwitch,
            removeButton("$MAIL, $DANA_ACCOUNT"),
            button(R.string.phones_edit_codes),
            button(R.string.phones_save_changes),
        )
        val onOneCard = controlsOf(PHONE_NUMBER) + controlsOf(SECOND_PHONE_NUMBER)
        fun assertEveryControl(expected: SemanticsMatcher) {
            onBothCards.forEach { compose.onAllNodes(it).assertCountEquals(2).assertAll(expected) }
            onOneCard.forEach { compose.onNode(it).assert(expected) }
        }
        show(idle)
        assertEveryControl(isEnabled())
        change(idle.copy(busy = true))
        assertEveryControl(isNotEnabled())
        change(idle.copy(loading = true))
        assertEveryControl(isNotEnabled())
    }

    @Test
    fun anInactivePhoneCannotBeChanged() {
        show(PhonesUiState(phones = listOf(choosingPhone.copy(isDisabled = true)), accountCodes = mailCodes))
        listOf(
            allCodesSwitch,
            removeButton("$MAIL, $DANA_ACCOUNT"),
            removeButton("$MAIL, $NOA_ACCOUNT"),
            button(R.string.phones_edit_codes),
        ).forEach { compose.onNode(it).assertIsNotEnabled() }
    }

    @Test
    fun theCodesSheetTicksTheCodesOfItsPhoneAndTogglesThem() {
        val toggled = mutableListOf<String>()
        val opened = PhonesUiState(phones = listOf(choosingPhone.copy(codeIds = listOf(DANA))), accountCodes = mailCodes, dialog = PhoneDialog.Codes(PHONE_ID))
        show(opened, actions.copy(onToggleCode = toggled::add))
        compose.onNode(tick(DANA_ACCOUNT)).assertIsOn()
        compose.onNode(tick(NOA_ACCOUNT)).assertIsOff().performScrollTo().performClick()
        assertEquals(listOf(NOA), toggled)

        change(opened.copy(drafts = mapOf(PHONE_ID to PhoneCodesDraft(all = false, codeIds = listOf(NOA)))))
        compose.onNode(tick(DANA_ACCOUNT)).assertIsOff().assertIsEnabled()
        compose.onNode(tick(NOA_ACCOUNT)).assertIsOn().assertIsEnabled()

        listOf(opened.copy(busy = true), opened.copy(loading = true)).forEach { working ->
            change(working)
            listOf(DANA_ACCOUNT, NOA_ACCOUNT).forEach { compose.onNode(tick(it)).assertIsNotEnabled() }
        }
    }

    @Test
    fun aFailedRefreshStaysShownWhileASheetOrADialogIsOpen() {
        var retries = 0
        val failed = PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes, loadError = NETWORK_ERROR)
        show(failed, actions.copy(onRetry = { retries += 1 }))
        compose.onNode(button(R.string.phones_retry)).performClick()
        assertEquals(1, retries)
        listOf(
            PhoneDialog.Codes(PHONE_ID),
            PhoneDialog.SetPin(choosingPhone, pin = "", password = ""),
            PhoneDialog.RevealPin(choosingPhone, password = ""),
        ).forEach { dialog ->
            change(failed.copy(dialog = dialog))
            compose.onAllNodesWithText(text(R.string.error_network_error)).assertCountEquals(1)
            compose.onAllNodes(button(R.string.phones_retry)).assertCountEquals(1)
        }
    }

    @Test
    fun anUnlinkedPhoneIsToldSoInsteadOfSeeingAnError() {
        show(PhonesUiState(loadError = NOT_LINKED))
        compose.onNodeWithText(text(R.string.phones_not_linked_title)).assertIsDisplayed()
        compose.onAllNodes(button(R.string.phones_retry)).assertCountEquals(0)
    }

    @Test
    fun codesThatAreNotOnThisPhoneAreCountedInsteadOfSayingThereAreNone() {
        val elsewhere = listOf("code-elsewhere-1", "code-elsewhere-2")
        val note = context.resources.getQuantityString(R.plurals.phones_codes_not_here, elsewhere.size, elsewhere.size)
        show(PhonesUiState(phones = listOf(phone.copy(codeIds = elsewhere, codesNotOnThisPhone = elsewhere)), accountCodes = mailCodes))
        compose.onAllNodesWithText(note).assertCountEquals(1)
        compose.onAllNodesWithText(text(R.string.phones_no_codes_associated)).assertCountEquals(0)
        compose.onAllNodes(button(R.string.phones_edit_codes)).assertCountEquals(1)

        change(PhonesUiState(phones = listOf(phone.copy(codeIds = emptyList())), accountCodes = mailCodes))
        compose.onAllNodesWithText(note).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.phones_no_codes_associated)).assertCountEquals(1)
        compose.onAllNodes(button(R.string.phones_edit_codes)).assertCountEquals(1)
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    private fun isCut(layout: TextLayoutResult): Boolean {
        val lastLine = layout.lineCount - 1
        return layout.isLineEllipsized(lastLine) || layout.getLineEnd(lastLine, visibleEnd = true) < layout.layoutInput.text.length
    }

    private fun isWithinTheSidesOf(place: Rect, card: Rect): Boolean = place.left >= card.left - PIXEL && place.right <= card.right + PIXEL

    private fun assertChipsStayInsideTheirCard() {
        val codes = (1..CROWDED_CODES).map { number ->
            if (number == 1 || number == CROWDED_CODES) {
                code("code-$number", LONG_NAME, LONG_ACCOUNT)
            } else {
                code("code-$number", "Service $number", "person$number@example.com")
            }
        }
        val crowded = PhonesUiState(phones = listOf(phone.copy(codeIds = codes.map { it.id })), accountCodes = codes)
        var width by mutableStateOf(CHIP_WIDTHS.first())
        var fontScale by mutableFloatStateOf(1f)
        compose.setContent {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) {
                    Column {
                        Box(modifier = Modifier.width(width)) { PhonesScreen(state = crowded, actions = actions) }
                    }
                }
            }
        }
        val touchTarget = with(compose.density) { TOUCH_TARGET.toPx() } - PIXEL
        CHIP_WIDTHS.forEach { shownWidth ->
            listOf(1f, DOUBLE).forEach { scale ->
                width = shownWidth
                fontScale = scale
                compose.waitForIdle()
                val case = "$shownWidth at font scale $scale"
                val card = placeOf(allCodesSwitch)
                val removes = compose.onAllNodes(hasContentDescription(text(R.string.phones_chip_remove, ""), substring = true)).fetchSemanticsNodes()
                assertEquals("$case: chips", CROWDED_CODES, removes.size)
                removes.forEach { remove ->
                    val place = placeOf(remove)
                    val chip = requireNotNull(remove.layoutInfo.parentInfo)
                    assertTrue("$case: chip ${chip.width} in ${card.width}", chip.width <= card.width)
                    assertTrue("$case: remove control $place in $card", isWithinTheSidesOf(place, card))
                    assertTrue("$case: remove control ${place.size}", place.width >= touchTarget && place.height >= touchTarget)
                }
                val longTexts = listOf(LONG_NAME, LONG_ACCOUNT).flatMap { long ->
                    compose.onAllNodesWithText(long, substring = true).fetchSemanticsNodes().also { assertEquals("$case: $long", 2, it.size) }
                }
                longTexts.forEach { node ->
                    val layout = layoutOf(node)
                    assertEquals("$case: lines", 1, layout.lineCount)
                    assertTrue("$case: a long text is cut", isCut(layout))
                    assertTrue("$case: a long text stays in the card", isWithinTheSidesOf(placeOf(node), card))
                }
                val position = compose.onNodeWithText(CROWDED_CODES.toString()).fetchSemanticsNode()
                assertFalse("$case: position cut", isCut(layoutOf(position)))
                assertTrue("$case: position in the card", isWithinTheSidesOf(placeOf(position), card))
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun crowdedAndLongChipsStayInsideTheirCard() {
        assertChipsStayInsideTheirCard()
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun crowdedAndLongChipsStayInsideTheirCardInHebrew() {
        assertChipsStayInsideTheirCard()
    }

    private fun assertEveryNumberShowsWholeOnOneLine() {
        var width by mutableStateOf(NUMBER_WIDTHS.first())
        var number by mutableStateOf(NUMBERS.first())
        compose.setContent {
            WithFontScale(DOUBLE) {
                SheshTheme(dark = false) {
                    Column {
                        Box(modifier = Modifier.width(width)) {
                            PhonesScreen(state = PhonesUiState(phones = listOf(phone.copy(number = number))), actions = actions)
                        }
                    }
                }
            }
        }
        val problems = NUMBER_WIDTHS.flatMap { shownWidth ->
            NUMBERS.mapNotNull { shownNumber ->
                width = shownWidth
                number = shownNumber
                compose.waitForIdle()
                val text = compose.onNodeWithText(shownNumber.ltrIsolated(), useUnmergedTree = true).fetchSemanticsNode()
                val layout = layoutOf(text)
                val inTheCard = isWithinTheSidesOf(placeOf(text), placeOf(allCodesSwitch))
                "$shownNumber at $shownWidth: ${layout.lineCount} lines, cut ${isCut(layout)}, in the card $inTheCard"
                    .takeIf { layout.lineCount != 1 || isCut(layout) || !inTheCard }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun atTheLargestFontAPhoneNumberShowsWholeOnOneLine() {
        assertEveryNumberShowsWholeOnOneLine()
    }

    @Test
    @Config(qualifiers = "iw-w411dp-h891dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun atTheLargestFontAPhoneNumberShowsWholeOnOneLineInHebrew() {
        assertEveryNumberShowsWholeOnOneLine()
    }

    private fun assertAssignCodeStaysOnOneLineUnderTheChips() {
        var width by mutableStateOf(NUMBER_WIDTHS.first())
        var fontScale by mutableFloatStateOf(1f)
        compose.setContent {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) {
                    Column {
                        Box(modifier = Modifier.width(width)) {
                            PhonesScreen(state = PhonesUiState(phones = listOf(choosingPhone), accountCodes = mailCodes), actions = actions)
                        }
                    }
                }
            }
        }
        val label = text(R.string.phones_edit_codes)
        val touchTarget = with(compose.density) { TOUCH_TARGET.toPx() } - PIXEL
        val problems = NUMBER_WIDTHS.flatMap { shownWidth ->
            listOf(1f, DOUBLE).flatMap { scale ->
                width = shownWidth
                fontScale = scale
                compose.waitForIdle()
                val control = compose.onNode(button(R.string.phones_edit_codes)).fetchSemanticsNode()
                val place = placeOf(control)
                val layout = layoutOf(compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode())
                val chipsEnd = compose
                    .onAllNodes(hasContentDescription(text(R.string.phones_chip_remove, ""), substring = true))
                    .fetchSemanticsNodes()
                    .maxOf { placeOf(it).bottom }
                val spoken = control.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                    control.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                listOfNotNull(
                    "${layout.lineCount} lines".takeIf { layout.lineCount != 1 },
                    "the text is cut".takeIf { isCut(layout) },
                    "outside the card at $place".takeIf { !isWithinTheSidesOf(place, placeOf(allCodesSwitch)) },
                    "above the end of the chips at $chipsEnd, it is at $place".takeIf { place.top < chipsEnd - PIXEL },
                    "touch target ${place.size}".takeIf { place.width < touchTarget || place.height < touchTarget },
                    "spoken as $spoken".takeIf { spoken != listOf(label) },
                ).map { "$shownWidth at font scale $scale: $it" }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun assignCodeStaysOnOneLineUnderTheChipsAndIsSpokenAsItsTextAlone() {
        assertAssignCodeStaysOnOneLineUnderTheChips()
    }

    @Test
    @Config(qualifiers = "iw-w411dp-h891dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun assignCodeStaysOnOneLineUnderTheChipsAndIsSpokenAsItsTextAloneInHebrew() {
        assertAssignCodeStaysOnOneLineUnderTheChips()
    }

    @Test
    fun aPersonalCodeCannotBeConfirmedWhileThePageIsLoading() {
        val pinned = phone.copy(hasPin = true)
        val setting = PhonesUiState(phones = listOf(pinned), dialog = PhoneDialog.SetPin(pinned, pin = randomPin(), password = randomPassword()))
        val revealing = setting.copy(dialog = PhoneDialog.RevealPin(pinned, password = randomPassword()))
        show(setting)
        listOf(setting to R.string.phones_save, revealing to R.string.phones_reveal_show).forEach { (ready, confirm) ->
            change(ready)
            compose.onNode(button(confirm)).assertIsEnabled()
            change(ready.copy(loading = true))
            compose.onNode(button(confirm)).assertIsNotEnabled()
        }
    }

    private fun pressBackInTheOpenDialog() {
        val dialog = ShadowDialog.getLatestDialog() as ComponentDialog
        compose.runOnUiThread { dialog.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun aPersonalCodeDialogCannotBeClosedWhileItsRequestIsOnItsWay() {
        val pinned = phone.copy(hasPin = true)
        val setting = PhonesUiState(phones = listOf(pinned), dialog = PhoneDialog.SetPin(pinned, pin = randomPin(), password = randomPassword()))
        val revealing = setting.copy(dialog = PhoneDialog.RevealPin(pinned, password = randomPassword()))
        var dismissals = 0
        show(setting, actions.copy(onDismiss = { dismissals += 1 }))
        listOf(setting to R.string.common_cancel, revealing to R.string.common_close).forEach { (idle, close) ->
            dismissals = 0
            change(idle.copy(busy = true))
            compose.onNode(button(close)).assertIsNotEnabled()
            pressBackInTheOpenDialog()
            assertEquals(0, dismissals)

            change(idle)
            compose.onNode(button(close)).assertIsEnabled()
            pressBackInTheOpenDialog()
            assertEquals(1, dismissals)
        }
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
        const val SECOND_PHONE_ID = "phone-2"
        const val SECOND_PHONE_NUMBER = "+15555550101"
        const val NETWORK_ERROR = "network_error"
        const val NOT_LINKED = "not_linked"
        const val DANA = "code-dana"
        const val NOA = "code-noa"
        const val NAMED_ONLY = "code-harbor"
        const val ELSEWHERE = "code-elsewhere"
        const val FIRST_NUMBER = 41
        const val MAIL = "Nordvale Mail"
        const val HARBOR = "Blue Harbor"
        const val DANA_ACCOUNT = "dana@example.com"
        const val NOA_ACCOUNT = "noa@example.com"
        const val CROWDED_CODES = 101
        const val LONG_NAME = "A very long service name that can never fit on the single line of one chip on a phone"
        const val LONG_ACCOUNT = "a.very.long.account.name.that.can.never.fit.on.the.single.line.of.one.chip@example.com"
        const val DOUBLE = 2f
        const val PIXEL = 1f
        val CHIP_WIDTHS = listOf(280.dp, 320.dp, 360.dp)
        val NUMBER_WIDTHS = listOf(360.dp, 411.dp)
        val NUMBERS = listOf(PHONE_NUMBER, "+1 555-555-0100", "+155555501000000")
        val TOUCH_TARGET = 48.dp
    }
}
