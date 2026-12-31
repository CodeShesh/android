package net.shesh.android.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodeRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) = compose.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) { Column { content() } }
            }
        }
    }

    @Composable
    private fun Row(
        label: String,
        selecting: Boolean = false,
        selected: Boolean = false,
        copiedLabel: String? = null,
        code: String = DIGITS,
        secondsLeft: Int = SECONDS_LEFT,
        onClick: () -> Unit = {},
        onLongClick: (() -> Unit)? = null,
        account: String = ACCOUNT,
        organizationTag: String? = null,
        warningTag: String? = null,
        number: Int? = null,
    ) {
        CodeRow(
            label = label,
            account = account,
            logo = null,
            number = number,
            code = code,
            nextCode = NEXT_DIGITS,
            secondsLeft = secondsLeft,
            period = PERIOD,
            onClick = onClick,
            onLongClick = onLongClick,
            selecting = selecting,
            selected = selected,
            copiedLabel = copiedLabel,
            organizationTag = organizationTag,
            warningTag = warningTag,
        )
    }

    @Composable
    private fun NarrowRow(
        account: String,
        organizationTag: String? = null,
        warningTag: String? = null,
    ) {
        Box(modifier = Modifier.width(NARROW_PHONE_LIST)) {
            Row(label = LONG, code = LONG_DIGITS, account = account, organizationTag = organizationTag, warningTag = warningTag)
        }
    }

    private fun row(label: String): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())

    private fun timeLeft(seconds: Int): String = context.resources.getQuantityString(R.plurals.a11y_code_seconds_left, seconds, seconds)

    private fun heightOf(label: String): Int = row(label).fetchSemanticsNode().size.height

    private fun widthOfText(text: String): Int =
        compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().size.width

    private fun boundsOfText(text: String): Rect =
        compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun layoutOfText(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    private fun isCut(text: String): Boolean {
        val layout = layoutOfText(text)
        return (0 until layout.lineCount).any(layout::isLineEllipsized) ||
            layout.getLineEnd(layout.lineCount - 1) < layout.layoutInput.text.length
    }

    private fun assertTheDigitsStandUnder(digits: String, vararg texts: String) = texts.forEach { text ->
        assertTrue("digits under $text", boundsOfText(groupCode(digits)).top >= boundsOfText(text).bottom)
    }

    private fun assertTheDigitsStandBeside(digits: String, label: String) =
        assertTrue("digits beside $label", boundsOfText(groupCode(digits)).top < boundsOfText(label).bottom)

    private fun digitsLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(groupCode(DIGITS)).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    @Test
    fun rowIsOneButtonThatReadsNameAccountAndSpokenDigits() {
        show { Row(label = SHORT) }
        val spoken = context.getString(R.string.a11y_code_value, spokenDigits(DIGITS))
        row(SHORT)
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasContentDescription(ACCOUNT, substring = true))
            .assert(hasContentDescription(spoken, substring = true))
            .assertHeightIsAtLeast(ROW_MIN_HEIGHT)
        compose.onAllNodesWithText(groupCode(DIGITS), substring = true).assertCountEquals(0)
    }

    @Test
    fun theNumberIsReadBeforeTheNameAndARowWithoutOneStartsWithTheName() {
        var number by mutableStateOf<Int?>(NUMBERS.last())
        show { Row(label = SHORT, number = number) }
        fun spoken() = row(SHORT).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        assertTrue(spoken().startsWith("${NUMBERS.last()}, $SHORT"))

        number = null
        compose.waitForIdle()
        assertTrue(spoken().startsWith(SHORT))
        compose.onAllNodesWithText(NUMBERS.last().toString(), useUnmergedTree = true).assertCountEquals(0)
    }

    private fun assertTheNumberStaysOnTheLogoBesideTheName(direction: LayoutDirection) {
        var number by mutableStateOf(NUMBERS.first())
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WithFontScale(fontScale) { SheshTheme(dark = false) { Column { Row(label = SHORT, number = number) } } }
            }
        }
        listOf(1f, 2f).forEach { scale ->
            NUMBERS.forEach { shown ->
                fontScale = scale
                number = shown
                compose.waitForIdle()
                val case = "$shown at font scale $scale"
                val numberText = compose.onNodeWithText(shown.toString(), useUnmergedTree = true).fetchSemanticsNode()
                val place = numberText.boundsInRoot
                val logo = requireNotNull(numberText.layoutInfo.parentInfo?.parentInfo).coordinates.boundsInRoot()
                val name = boundsOfText(SHORT)
                val rowPlace = row(SHORT).fetchSemanticsNode().boundsInRoot
                val toTheName = if (direction == LayoutDirection.Ltr) name.left - place.right else place.left - name.right
                val fromTheEdge = if (direction == LayoutDirection.Ltr) place.left - rowPlace.left else rowPlace.right - place.right
                assertTrue("$case: beside the name", toTheName > 0)
                assertTrue("$case: inside the row", fromTheEdge > 0 && place.top >= rowPlace.top)
                assertTrue("$case: over the logo", fromTheEdge < with(compose.density) { LOGO_END.toPx() } && place.overlaps(logo))
                assertFalse("$case: cut", isCut(shown.toString()))
            }
        }
    }

    @Test
    fun theNumberStaysOnTheLogoBesideTheName() = assertTheNumberStaysOnTheLogoBesideTheName(LayoutDirection.Ltr)

    @Test
    fun theNumberStaysOnTheLogoBesideTheNameRightToLeft() = assertTheNumberStaysOnTheLogoBesideTheName(LayoutDirection.Rtl)

    @Test
    fun timeLeftIsReadWithTheRowAndNeverAnnouncedOnItsOwn() {
        var seconds by mutableStateOf(SECONDS_LEFT)
        show { Row(label = SHORT, secondsLeft = seconds) }
        row(SHORT).assert(hasContentDescription(timeLeft(SECONDS_LEFT), substring = true))
        seconds = 1
        row(SHORT).assert(hasContentDescription(timeLeft(1), substring = true))
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun copiedRowReadsNoTimeLeft() {
        show { Row(label = SHORT, copiedLabel = COPIED) }
        row(SHORT).assert(hasContentDescription(timeLeft(SECONDS_LEFT), substring = true).not())
    }

    @Test
    fun clickAndLongClickReachTheirActions() {
        val events = mutableListOf<String>()
        show { Row(label = SHORT, onClick = { events += CLICK }, onLongClick = { events += LONG_CLICK }) }
        row(SHORT).performClick()
        row(SHORT).performTouchInput { longClick() }
        assertEquals(listOf(CLICK, LONG_CLICK), events)
    }

    @Test
    fun pickCircleStateIsReadAsSelected() {
        show {
            var picked by remember { mutableStateOf(false) }
            Row(label = SHORT, selecting = true, selected = picked, onClick = { picked = !picked })
        }
        row(SHORT).assertIsNotSelected()
        row(SHORT).performClick()
        row(SHORT).assertIsSelected()
        row(SHORT).performClick()
        row(SHORT).assertIsNotSelected()
    }

    @Test
    fun rowOutsideSelectionHasNoSelectedState() {
        show { Row(label = SHORT, selected = true) }
        assertNull(row(SHORT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
    }

    @Test
    fun copiedStateIsRead() {
        show { Row(label = SHORT, copiedLabel = COPIED) }
        row(SHORT).assert(hasContentDescription(COPIED, substring = true))
    }

    @Test
    fun longNameKeepsTheRowOnOneLineInLeftToRightLayout() {
        show(LayoutDirection.Ltr) {
            Row(label = SHORT)
            Row(label = LONG)
        }
        assertEquals(heightOf(SHORT), heightOf(LONG))
    }

    @Test
    fun longNameKeepsTheRowOnOneLineInRightToLeftLayout() {
        show(LayoutDirection.Rtl) {
            Row(label = SHORT)
            Row(label = LONG)
        }
        assertEquals(heightOf(SHORT), heightOf(LONG))
    }

    @Test
    fun aShortTagLeavesTheRestOfTheLineToALongAccount() {
        show { NarrowRow(account = LONG_ACCOUNT, organizationTag = SHORT_TAG) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, LONG_ACCOUNT, SHORT_TAG)
        assertFalse(isCut(SHORT_TAG))
        assertTrue(isCut(LONG_ACCOUNT))
        assertTrue(widthOfText(LONG_ACCOUNT) > widthOfText(LONG) / 2)
    }

    @Test
    fun aLongTagAndALongAccountEachGetAtMostHalfTheLine() {
        show { NarrowRow(account = LONG_ACCOUNT, organizationTag = LONG_TAG) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, LONG_ACCOUNT, LONG_TAG)
        val half = widthOfText(LONG) / 2
        assertTrue(isCut(LONG_TAG))
        assertTrue(isCut(LONG_ACCOUNT))
        assertTrue(widthOfText(LONG_TAG) <= half)
        assertTrue(widthOfText(LONG_ACCOUNT) in (half / 2)..half)
    }

    @Test
    fun aShortTagAndAShortAccountAreBothShownWhole() {
        show { NarrowRow(account = SHORT_ACCOUNT, organizationTag = SHORT_TAG) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, SHORT_ACCOUNT, SHORT_TAG)
        assertFalse(isCut(SHORT_TAG))
        assertFalse(isCut(SHORT_ACCOUNT))
    }

    private fun assertTheSyncErrorMarkerHasItsOwnLineUnderTheAccountAndStartsWithItsIcon() {
        val icon = with(compose.density) { TAG_ICON.toPx() }
        val iconAndItsGap = with(compose.density) { (TAG_ICON + TAG_ICON_GAP).toPx() } + PIXEL_TOLERANCE
        val textStart = boundsOfText(WARNING).left - boundsOfText(SHORT_ACCOUNT).left
        assertTrue(boundsOfText(WARNING).top >= boundsOfText(SHORT_ACCOUNT).bottom)
        assertEquals(1, layoutOfText(WARNING).lineCount)
        assertTrue("marker text starts $textStart px after the account", textStart in icon..iconAndItsGap)
    }

    @Test
    fun theSyncErrorMarkerHasItsOwnLineUnderTheAccount() {
        show { NarrowRow(account = SHORT_ACCOUNT, warningTag = WARNING) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, SHORT_ACCOUNT, WARNING)
        assertTheSyncErrorMarkerHasItsOwnLineUnderTheAccountAndStartsWithItsIcon()
    }

    @Test
    fun theSyncErrorMarkerHasItsOwnLineUnderTheAccountAndTheOrganizationTag() {
        show { NarrowRow(account = SHORT_ACCOUNT, organizationTag = SHORT_TAG, warningTag = WARNING) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, SHORT_TAG, WARNING)
        assertTheSyncErrorMarkerHasItsOwnLineUnderTheAccountAndStartsWithItsIcon()
        val tag = boundsOfText(SHORT_TAG)
        val account = boundsOfText(SHORT_ACCOUNT)
        assertTrue(tag.top < account.bottom && account.top < tag.bottom)
        assertTrue(boundsOfText(WARNING).top >= maxOf(tag.bottom, account.bottom))
    }

    @Test
    fun theSyncErrorMarkerTakesNoRoomFromALongAccount() {
        show { NarrowRow(account = LONG_ACCOUNT, warningTag = WARNING) }

        assertTheDigitsStandUnder(LONG_DIGITS, LONG, LONG_ACCOUNT, WARNING)
        assertFalse(isCut(WARNING))
        assertTrue(widthOfText(LONG_ACCOUNT) >= widthOfText(LONG) - PIXEL_TOLERANCE)
    }

    @Test
    fun theSyncErrorMarkerIsShownWholeAtDoubleFontSize() {
        show(fontScale = 2f) { Row(label = LONG, account = SHORT_ACCOUNT, warningTag = WARNING) }

        assertTheDigitsStandUnder(DIGITS, LONG, SHORT_ACCOUNT, WARNING)
        assertFalse(isCut(WARNING))
        assertFalse(isCut(SHORT_ACCOUNT))
    }

    @Test
    fun theSyncErrorMarkerContinuesOnASecondLineWhereItsColumnIsTooNarrowForIt() {
        show(direction = LayoutDirection.Rtl, fontScale = 2f) {
            Box(Modifier.width(NARROW_PHONE_LIST)) {
                Row(label = LONG, selecting = true, account = SHORT_ACCOUNT, warningTag = HEBREW_WARNING)
            }
        }

        assertTheDigitsStandUnder(DIGITS, LONG, SHORT_ACCOUNT, HEBREW_WARNING)
        assertEquals(2, layoutOfText(HEBREW_WARNING).lineCount)
        assertFalse(isCut(HEBREW_WARNING))
        assertTrue(boundsOfText(HEBREW_WARNING).top >= boundsOfText(SHORT_ACCOUNT).bottom)
    }

    @Test
    fun longNameKeepsTheRowHeightAtDoubleFontSize() {
        show(LayoutDirection.Rtl, fontScale = 2f) {
            Row(label = SHORT)
            Row(label = LONG, code = OTHER_DIGITS)
        }
        assertTheDigitsStandUnder(DIGITS, SHORT)
        assertTheDigitsStandUnder(OTHER_DIGITS, LONG)
        assertEquals(heightOf(SHORT), heightOf(LONG))
    }

    @Test
    fun stackedRowGivesTheDigitsTheirOwnLine() {
        show(LayoutDirection.Rtl) {
            Row(label = SHORT)
            NarrowRow(account = SHORT_ACCOUNT)
        }
        assertTheDigitsStandBeside(DIGITS, SHORT)
        assertTheDigitsStandUnder(LONG_DIGITS, LONG, SHORT_ACCOUNT)
        assertTrue(heightOf(LONG) > heightOf(SHORT))
    }

    @Test
    fun digitsStayLeftToRightInARightToLeftLayout() {
        show(LayoutDirection.Rtl) { CodeDigits(code = DIGITS, urgency = OtpUrgency.CALM) }
        val layout = digitsLayout()
        assertEquals(LayoutDirection.Ltr, layout.layoutInput.layoutDirection)
        assertEquals(ResolvedTextDirection.Ltr, layout.getParagraphDirection(0))
        assertEquals(1, layout.lineCount)
        val grouped = groupCode(DIGITS)
        assertTrue(layout.getHorizontalPosition(0, true) < layout.getHorizontalPosition(grouped.length - 1, true))
    }

    @Test
    fun digitsNeverWrapWhenTheSpaceIsTooNarrow() {
        show(LayoutDirection.Rtl, fontScale = 2f) {
            Box(modifier = Modifier.width(NARROW)) { CodeDigits(code = DIGITS, urgency = OtpUrgency.URGENT) }
        }
        assertEquals(1, digitsLayout().lineCount)
    }

    @Test
    fun nextCodeIsWrappedInLeftToRightIsolates() {
        val isolated = groupCode(NEXT_DIGITS).ltrIsolated()
        assertEquals(LEFT_TO_RIGHT_ISOLATE, isolated.first())
        assertEquals(POP_DIRECTIONAL_ISOLATE, isolated.last())
        assertEquals(groupCode(NEXT_DIGITS), isolated.substring(1, isolated.length - 1))
    }

    @Test
    fun ringShowsTheSecondsLeft() {
        show(LayoutDirection.Rtl) {
            CountdownRing(secondsLeft = SECONDS_LEFT, period = PERIOD, urgency = otpUrgency(SECONDS_LEFT))
        }
        compose.onNodeWithText(SECONDS_LEFT.toString()).assertIsDisplayed()
    }

    private companion object {
        val NUMBERS = listOf(7, 42, 128)
        const val SHORT = "Google"
        const val LONG = "A very long service name that can never fit beside the digits on a narrow phone screen"
        const val ACCOUNT = "dana@example.com"
        const val SHORT_ACCOUNT = "ops"
        const val LONG_ACCOUNT = "a.very.long.account.name.that.cannot.fit@example.com"
        const val SHORT_TAG = "Acme"
        const val LONG_TAG = "Northwind International Holdings and Partners"
        const val WARNING = "Sync error"
        const val HEBREW_WARNING = "שגיאת סנכרון"
        const val DIGITS = "123456"
        const val OTHER_DIGITS = "246810"
        const val LONG_DIGITS = "12345678"
        const val NEXT_DIGITS = "654321"
        const val SECONDS_LEFT = 20
        const val PERIOD = 30
        const val COPIED = "Copied"
        const val CLICK = "click"
        const val LONG_CLICK = "long click"
        const val LEFT_TO_RIGHT_ISOLATE = '\u2066'
        const val POP_DIRECTIONAL_ISOLATE = '\u2069'
        val ROW_MIN_HEIGHT = 68.dp
        val NARROW = 40.dp
        val LOGO_END = 56.dp
        val NARROW_PHONE_LIST = 296.dp
        val TAG_ICON = 12.dp
        val TAG_ICON_GAP = 3.dp
        const val PIXEL_TOLERANCE = 1f
    }
}
