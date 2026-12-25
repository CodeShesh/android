package net.shesh.android.ui.codes

import android.content.Context
import android.view.View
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.SyncStatus
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.components.PillButton
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodesLocalHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val local = codesStateFrom(unlockedFakeCore(FakeScenario.LOCAL))
    private val synced = codesStateFrom(unlockedFakeCore(FakeScenario.LINKED))
    private val accountStates = mapOf(
        R.string.sync_synced to synced,
        R.string.sync_error to synced.copy(syncStatus = SyncStatus.ERROR),
        R.string.sync_reauth to synced.copy(needsReauth = true),
    )

    private var fontScale by mutableFloatStateOf(1f)
    private var width by mutableStateOf(WIDEST)
    private var state by mutableStateOf(local)

    private data class Brand(val name: Rect, val status: Rect, val searchTop: Float)

    private fun text(@StringRes id: Int): String = context.getString(id)

    private fun px(dp: Dp): Float = with(compose.density) { dp.toPx() }

    private fun show() = compose.setContent {
        WithFontScale(fontScale) {
            SheshTheme(dark = false) {
                Column {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .width(width)
                            .testTag(SCREEN),
                    ) {
                        CodesScreen(state = state, actions = recordingCodesActions())
                    }
                    Box(modifier = Modifier.testTag(REFERENCE)) {
                        PillButton(text = text(R.string.sync_connect), onClick = {}, filled = true, prominent = true)
                    }
                }
            }
        }
    }

    private fun arrange(shownWidth: Dp, scale: Float, shown: CodesUiState) {
        width = shownWidth
        fontScale = scale
        state = shown
        compose.waitForIdle()
    }

    private val onScreen = hasAnyAncestor(hasTestTag(SCREEN))

    private fun bounds(matcher: SemanticsMatcher, unmerged: Boolean = false): Rect =
        compose.onNode(matcher, useUnmergedTree = unmerged).fetchSemanticsNode().boundsInRoot

    private fun screen(): Rect = compose.onNodeWithTag(SCREEN).fetchSemanticsNode().boundsInRoot

    private fun label(@StringRes id: Int): SemanticsMatcher = hasText(text(id)) and onScreen and !hasClickAction()

    private fun pressable(@StringRes id: Int): SemanticsMatcher = hasText(text(id)) and onScreen and hasClickAction()

    private fun isCut(@StringRes id: Int): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        val node: SemanticsNode = compose.onNode(label(id), useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        val layout = results.single()
        val lastLine = layout.lineCount - 1
        return layout.isLineEllipsized(lastLine) || layout.getLineEnd(lastLine, visibleEnd = true) < layout.layoutInput.text.length
    }

    private fun brand(@StringRes status: Int): Brand = Brand(
        name = bounds(label(R.string.app_name), unmerged = true),
        status = bounds(pressable(status)),
        searchTop = bounds(hasSetTextAction() and onScreen).top,
    )

    private val rightToLeft: Boolean get() = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    private fun startEdge(rect: Rect): Float = if (rightToLeft) screen().right - rect.right else rect.left - screen().left

    private fun endGap(rect: Rect): Float = if (rightToLeft) rect.left - screen().left else screen().right - rect.right

    private fun gapToButton(rect: Rect, button: Rect): Float = if (rightToLeft) rect.left - button.right else button.left - rect.right

    private fun assertSamePlace(case: String, expected: Brand, actual: Brand) {
        assertEquals("$case: name start", startEdge(expected.name), startEdge(actual.name), PIXEL)
        assertEquals("$case: name top", expected.name.top, actual.name.top, PIXEL)
        assertEquals("$case: name bottom", expected.name.bottom, actual.name.bottom, PIXEL)
        assertEquals("$case: status start", startEdge(expected.status), startEdge(actual.status), PIXEL)
        assertEquals("$case: status top", expected.status.top, actual.status.top, PIXEL)
        assertEquals("$case: status bottom", expected.status.bottom, actual.status.bottom, PIXEL)
        assertEquals("$case: search field top", expected.searchTop, actual.searchTop, PIXEL)
    }

    private fun assertTheHeaderKeepsItsRuleEverywhere() {
        show()
        WIDTHS.forEach { shownWidth ->
            FONT_SCALES.forEach { scale ->
                val case = "$shownWidth at font scale $scale"
                arrange(shownWidth, scale, synced)
                val withAccount = brand(R.string.sync_synced)
                val wholeNameWidth = withAccount.name.width
                accountStates.forEach { (status, shown) ->
                    arrange(shownWidth, scale, shown)
                    assertSamePlace("$case, ${text(status)}", withAccount, brand(status))
                }

                arrange(shownWidth, scale, local)
                val withoutAccount = brand(R.string.sync_local)
                assertSamePlace("$case, no account", withAccount, withoutAccount)

                val button = bounds(pressable(R.string.sync_connect))
                val reference = bounds(hasClickAction() and hasAnyAncestor(hasTestTag(REFERENCE)))
                assertEquals("$case: button width", reference.width, button.width, PIXEL)
                assertEquals("$case: button height", reference.height, button.height, PIXEL)
                assertFalse("$case: button label cut", isCut(R.string.sync_connect))
                assertEquals("$case: button end edge", px(HEADER_EDGE), endGap(button), PIXEL)
                assertTrue(
                    "$case: button beside the brand, not under it",
                    button.center.y > withoutAccount.name.top && button.center.y < withoutAccount.status.bottom,
                )
                assertTrue("$case: gap to the name", gapToButton(withoutAccount.name, button) >= px(BUTTON_GAP) - PIXEL)
                assertTrue("$case: gap to the status", gapToButton(withoutAccount.status, button) >= px(BUTTON_GAP) - PIXEL)

                val nameCut = isCut(R.string.app_name)
                assertTrue("$case: the status gives way before the name", nameCut || !isCut(R.string.sync_local))
                if (shownWidth >= NARROWEST_ORDINARY && scale == 1f) {
                    assertFalse("$case: name cut at an ordinary size", nameCut)
                    assertFalse("$case: status cut at an ordinary size", isCut(R.string.sync_local))
                }
                if (shownWidth == NARROWEST && scale == LARGEST_SCALE) {
                    assertTrue("$case: the name gives way", nameCut)
                }
                if (shownWidth == WIDEST && scale == 1f) {
                    assertFalse("$case: name cut", nameCut)
                    assertEquals("$case: name width", wholeNameWidth, withoutAccount.name.width, PIXEL)
                }
            }
        }
    }

    private fun pressablesAboveTheSearchField(): Int {
        val searchTop = bounds(hasSetTextAction() and onScreen).top
        return compose.onAllNodes(hasClickAction() and onScreen).fetchSemanticsNodes().count { it.boundsInRoot.bottom <= searchTop }
    }

    @Test
    @Config(qualifiers = "w480dp-h891dp")
    fun theHeaderIsOneLineWithTheButtonWholeAndTheBrandInPlace() {
        assertTheHeaderKeepsItsRuleEverywhere()
    }

    @Test
    @Config(qualifiers = "iw-w480dp-h891dp")
    fun theHeaderIsOneLineWithTheButtonWholeAndTheBrandInPlaceInHebrew() {
        assertEquals(HEBREW_SYNC, text(R.string.sync_connect))
        assertTrue(rightToLeft)
        assertTheHeaderKeepsItsRuleEverywhere()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun theHeaderHoldsOnlyTheStatusAndWithoutAnAccountTheConnectButton() {
        show()
        arrange(PHONE, 1f, local)
        assertEquals(2, pressablesAboveTheSearchField())
        arrange(PHONE, 1f, synced)
        assertEquals(1, pressablesAboveTheSearchField())
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun theFilterRowKeepsItsEndEdge() {
        show()
        arrange(PHONE, 1f, local)
        val folders = compose.onNodeWithContentDescription(text(R.string.codes_manage_folders)).fetchSemanticsNode().boundsInRoot
        assertEquals(px(FILTER_END_EDGE), endGap(folders), PIXEL)
    }

    private companion object {
        const val SCREEN = "screen"
        const val REFERENCE = "reference"
        const val HEBREW_SYNC = "סנכרון"
        const val PIXEL = 1f
        const val LARGEST_SCALE = 2f
        val FONT_SCALES = listOf(0.85f, 1f, 1.3f, LARGEST_SCALE)
        val NARROWEST = 280.dp
        val NARROWEST_ORDINARY = 360.dp
        val PHONE = 411.dp
        val WIDEST = 480.dp
        val WIDTHS = listOf(NARROWEST, 320.dp, NARROWEST_ORDINARY, PHONE, WIDEST)
        val HEADER_EDGE = 16.dp
        val BUTTON_GAP = 12.dp
        val FILTER_END_EDGE = 4.dp
    }
}
