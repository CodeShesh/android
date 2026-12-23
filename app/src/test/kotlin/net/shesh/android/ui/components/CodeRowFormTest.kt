package net.shesh.android.ui.components

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.abs
import kotlin.math.roundToInt
import net.shesh.android.R
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.theme.SheshSpacing
import net.shesh.android.ui.theme.SheshTheme
import net.shesh.android.ui.theme.SheshTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodeRowFormTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val type = SheshTypography()
    private val spacing = SheshSpacing()
    private val rightToLeft by lazy { context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL }
    private val label by lazy { if (rightToLeft) HEBREW_LABEL else LABEL }
    private val marker by lazy { context.getString(R.string.sync_error) }
    private val copiedText by lazy { context.getString(R.string.codes_copied) }

    private data class RowCase(
        val phoneWidth: Dp = USUAL_PHONE,
        val fontScale: Float = 1f,
        val code: String? = SIX_DIGITS,
        val nextCode: String? = NEXT_SIX_DIGITS,
        val copied: Boolean = false,
        val selecting: Boolean = false,
        val marked: Boolean = false,
    )

    private data class PlacedRow(
        val content: Rect,
        val tile: Rect,
        val name: Rect,
        val digits: Rect,
        val under: Rect?,
        val ring: Rect?,
    ) {
        val stacked: Boolean get() = digits.top >= maxOf(tile.bottom, name.bottom)
    }

    private var shown by mutableStateOf(RowCase())
    private lateinit var measurer: TextMeasurer

    private fun show() = compose.setContent {
        WithFontScale(shown.fontScale) {
            SheshTheme(dark = false) {
                val current = rememberTextMeasurer()
                SideEffect { measurer = current }
                Column {
                    Box(modifier = Modifier.width(shown.phoneWidth - spacing.groupMargin * 2)) {
                        CodeRow(
                            label = label,
                            account = ACCOUNT,
                            logo = null,
                            code = shown.code,
                            nextCode = shown.nextCode,
                            secondsLeft = SECONDS_LEFT,
                            period = PERIOD,
                            onClick = {},
                            selecting = shown.selecting,
                            copiedLabel = copiedText.takeIf { shown.copied },
                            warningTag = marker.takeIf { shown.marked },
                        )
                    }
                }
            }
        }
    }

    private fun arrange(case: RowCase) {
        shown = case
        compose.waitForIdle()
    }

    private fun node(text: String, substring: Boolean = false): SemanticsNode =
        compose.onNodeWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNode()

    private fun digitsNode(case: RowCase): SemanticsNode =
        node(case.code?.let(::groupCode) ?: context.getString(R.string.codes_digits_placeholder))

    private fun underNode(case: RowCase): SemanticsNode? = when {
        case.copied -> node(copiedText)
        case.nextCode != null -> node(groupCode(case.nextCode), substring = true)
        else -> null
    }

    private fun placeOf(info: LayoutInfo): Rect = Rect(info.coordinates.positionInRoot(), info.coordinates.size.toSize())

    private fun placeOfTheParent(node: SemanticsNode): Rect = placeOf(requireNotNull(node.layoutInfo.parentInfo))

    private fun placedRow(case: RowCase): PlacedRow {
        val digits = digitsNode(case)
        return PlacedRow(
            content = placeOfTheParent(digits),
            tile = placeOfTheParent(node(brandInitials(label).text)),
            name = placeOfTheParent(node(label)),
            digits = placeOf(digits.layoutInfo),
            under = underNode(case)?.let { placeOf(it.layoutInfo) },
            ring = if (case.copied) null else placeOfTheParent(node(SECONDS_LEFT.toString())),
        )
    }

    private fun startEdge(row: PlacedRow, slot: Rect): Float =
        if (rightToLeft) row.content.right - slot.right else slot.left - row.content.left

    private fun endEdge(row: PlacedRow, slot: Rect): Float =
        if (rightToLeft) slot.left - row.content.left else row.content.right - slot.right

    private fun centredSlot(row: PlacedRow, startEdge: Int, side: Int): Rect {
        val left = if (rightToLeft) row.content.right - startEdge - side else row.content.left + startEdge
        return Rect(Offset(left, row.tile.center.y - side / 2f), Size(side.toFloat(), side.toFloat()))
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

    private fun naturalWidth(text: String, style: TextStyle): Int = measurer.measure(text = text, style = style).size.width

    private fun shownText(node: SemanticsNode): String = node.config[SemanticsProperties.Text].single().text

    private fun near(expected: Number, actual: Number): Boolean = abs(expected.toFloat() - actual.toFloat()) <= PIXEL

    private fun problemsOf(case: RowCase): List<String> {
        arrange(case)
        val density = Density(compose.density.density, case.fontScale)
        val row = placedRow(case)
        val problems = mutableListOf<String>()
        fun expect(holds: Boolean, problem: String) {
            if (!holds) problems += "$case: $problem"
        }

        val gap = with(density) { SLOT_GAP.roundToPx() }
        val tileSide = with(density) { TILE.roundToPx() }
        val checkSide = with(density) { CHECK.roundToPx() }
        val ringSide = with(density) { (RING * case.fontScale.coerceIn(1f, RING_LARGEST_SCALE)).roundToPx() }
        val checkRoom = if (case.selecting) checkSide + gap else 0
        val ringSlot = centredSlot(row, startEdge = row.content.width.roundToInt() - ringSide, side = ringSide)
        row.ring?.let { ring ->
            expect(near(ringSlot.left, ring.left) && near(ringSlot.right, ring.right), "ring at $ring instead of $ringSlot")
        }
        expect(near(checkRoom, startEdge(row, row.tile)), "tile starts at ${startEdge(row, row.tile)}")
        expect(near(tileSide, row.tile.width), "tile is ${row.tile.width} wide")
        expect(near(checkRoom + tileSide + gap, startEdge(row, row.name)), "name starts at ${startEdge(row, row.name)}")

        val slots = listOf(
            CHECK_SLOT to centredSlot(row, startEdge = 0, side = checkSide).takeIf { case.selecting },
            TILE_SLOT to row.tile,
            NAME_SLOT to row.name,
            DIGITS_SLOT to row.digits,
            UNDER_SLOT to row.under,
            RING_SLOT to ringSlot,
        ).mapNotNull { (slot, place) -> place?.let { slot to it } }
        slots.forEachIndexed { index, (slot, place) ->
            slots.drop(index + 1).forEach { (other, otherPlace) ->
                expect(!place.overlaps(otherPlace), "$slot $place overlaps $other $otherPlace")
            }
        }

        val digitsText = digitsNode(case)
        val digitsWidth = naturalWidth(shownText(digitsText), type.codeDigits)
        expect(layoutOf(digitsText).lineCount == 1, "digits wrap")
        expect(near(digitsWidth, row.digits.width), "digits are ${row.digits.width} wide and need $digitsWidth")
        val underWidth = underNode(case)?.let { under ->
            val needed = naturalWidth(shownText(under), if (case.copied) type.codeNote else type.codeNext)
            val width = placeOf(under.layoutInfo).width
            expect(layoutOf(under).lineCount == 1, "the line under the digits wraps")
            expect(near(needed, width), "the line under the digits is $width wide and needs $needed")
            needed
        } ?: 0
        row.under?.let { expect(it.top >= row.digits.bottom - PIXEL, "the line under the digits starts above their end") }

        val nameFontSize = with(density) { type.rowName.fontSize.toPx() }
        val markerWidth = if (case.marked) with(density) { MARKER_ICON.roundToPx() + MARKER_ICON_GAP.roundToPx() } + naturalWidth(marker, type.rowTag) else 0
        val nameFloor = maxOf((nameFontSize * NAME_FLOOR_IN_FONT_SIZES).roundToInt(), markerWidth)
        val keptByTheName = row.content.width.roundToInt() - checkRoom - tileSide - gap - gap - ringSide - gap - maxOf(digitsWidth, underWidth)
        expect(
            row.stacked == (keptByTheName < nameFloor),
            "stacked is ${row.stacked} where one line leaves the name $keptByTheName of at least $nameFloor",
        )

        if (row.stacked) {
            expect(near(0, startEdge(row, row.digits)), "stacked digits start at ${startEdge(row, row.digits)}")
            row.under?.let { expect(near(0, startEdge(row, it)), "the line under stacked digits starts at ${startEdge(row, it)}") }
        } else {
            expect(near(ringSide + gap, endEdge(row, row.digits)), "digits end at ${endEdge(row, row.digits)}")
            row.under?.let {
                expect(near(endEdge(row, row.digits), endEdge(row, it)), "digits and the line under them end apart")
            }
            expect(row.name.width >= nameFontSize * NAME_FLOOR_IN_FONT_SIZES - PIXEL, "name column is ${row.name.width} wide")
            if (case.marked) {
                val layout = layoutOf(node(marker))
                expect(layout.lineCount == 1 && !isCut(layout), "marker is cut or wraps beside the digits")
            }
        }
        return problems
    }

    private fun matrix(): List<RowCase> = PHONE_WIDTHS.flatMap { width ->
        FONT_SCALES.flatMap { scale ->
            CODES.flatMap { (code, nextCode) ->
                EITHER.flatMap { selecting ->
                    EITHER.flatMap { marked ->
                        EITHER.map { copied -> RowCase(width, scale, code, nextCode, copied, selecting, marked) }
                    }
                }
            }
        }
    }

    private fun assertEveryRowKeepsTheRule() {
        show()
        assertEquals(emptyList<String>(), matrix().flatMap(::problemsOf))
    }

    private fun isStacked(case: RowCase): Boolean {
        arrange(case)
        return placedRow(case).stacked
    }

    private fun assertTheUsualRowsTakeTheirExpectedForm() {
        show()
        val eightDigits = RowCase(code = EIGHT_DIGITS, nextCode = NEXT_EIGHT_DIGITS)
        val oneLine = listOf(RowCase(), eightDigits, RowCase(phoneWidth = WIDE_PHONE, marked = true))
        val stacked = listOf(eightDigits.copy(selecting = true), eightDigits.copy(phoneWidth = SMALL_PHONE)) +
            matrix().filter { it.phoneWidth == USUAL_PHONE && it.fontScale == LARGEST_SCALE }
        assertEquals("rows on one line", oneLine, oneLine.filterNot(::isStacked))
        assertEquals("stacked rows", stacked, stacked.filter(::isStacked))
    }

    private fun assertTheRowStandsWithoutALineUnderTheDigitsAndTakesItWhenItArrives() {
        show()
        listOf(WIDE_PHONE, NARROWEST_PHONE).forEach { width ->
            EITHER.forEach { selecting ->
                listOf(SIX_DIGITS, null).forEach { code ->
                    val without = RowCase(phoneWidth = width, code = code, nextCode = null, selecting = selecting)
                    assertEquals(emptyList<String>(), problemsOf(without))
                    compose.onAllNodesWithText(groupCode(NEXT_SIX_DIGITS), substring = true, useUnmergedTree = true).assertCountEquals(0)
                    val bare = placedRow(without)
                    assertEquals("$without: ring end", 0f, endEdge(bare, requireNotNull(bare.ring)), PIXEL)

                    val completed = without.copy(code = SIX_DIGITS, nextCode = NEXT_SIX_DIGITS)
                    assertEquals(emptyList<String>(), problemsOf(completed))
                    val complete = placedRow(completed)
                    assertTrue("$completed: next code under the digits", requireNotNull(complete.under).top >= complete.digits.bottom - PIXEL)
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w480dp-h891dp")
    fun everyRowDecidesItsFormFromWhatItMeasures() {
        assertEveryRowKeepsTheRule()
    }

    @Test
    @Config(qualifiers = "iw-w480dp-h891dp")
    fun everyRowDecidesItsFormFromWhatItMeasuresInHebrew() {
        assertTrue(rightToLeft)
        assertEveryRowKeepsTheRule()
    }

    @Test
    @Config(qualifiers = "w480dp-h891dp")
    fun theUsualRowsTakeTheirExpectedForm() {
        assertTheUsualRowsTakeTheirExpectedForm()
    }

    @Test
    @Config(qualifiers = "iw-w480dp-h891dp")
    fun theUsualRowsTakeTheirExpectedFormInHebrew() {
        assertTheUsualRowsTakeTheirExpectedForm()
    }

    @Test
    @Config(qualifiers = "w480dp-h891dp")
    fun aRowWithoutALineUnderItsDigitsTakesItWhenTheNextCodeArrives() {
        assertTheRowStandsWithoutALineUnderTheDigitsAndTakesItWhenItArrives()
    }

    @Test
    @Config(qualifiers = "iw-w480dp-h891dp")
    fun aRowWithoutALineUnderItsDigitsTakesItWhenTheNextCodeArrivesInHebrew() {
        assertTheRowStandsWithoutALineUnderTheDigitsAndTakesItWhenItArrives()
    }

    private companion object {
        const val LABEL = "Nordvale Mail"
        const val HEBREW_LABEL = "בנק הכפר"
        const val ACCOUNT = "dana@example.com"
        const val SIX_DIGITS = "123456"
        const val NEXT_SIX_DIGITS = "654321"
        const val EIGHT_DIGITS = "12345678"
        const val NEXT_EIGHT_DIGITS = "87654321"
        const val SECONDS_LEFT = 20
        const val PERIOD = 30
        const val PIXEL = 1f
        const val LARGEST_SCALE = 2f
        const val RING_LARGEST_SCALE = 1.5f
        const val NAME_FLOOR_IN_FONT_SIZES = 4
        const val CHECK_SLOT = "check"
        const val TILE_SLOT = "tile"
        const val NAME_SLOT = "name"
        const val DIGITS_SLOT = "digits"
        const val UNDER_SLOT = "line under the digits"
        const val RING_SLOT = "ring"
        val NARROWEST_PHONE = 280.dp
        val SMALL_PHONE = 320.dp
        val USUAL_PHONE = 360.dp
        val WIDE_PHONE = 411.dp
        val PHONE_WIDTHS = listOf(NARROWEST_PHONE, SMALL_PHONE, USUAL_PHONE, WIDE_PHONE)
        val FONT_SCALES = listOf(0.85f, 1f, 1.3f, LARGEST_SCALE)
        val CODES = listOf(SIX_DIGITS to NEXT_SIX_DIGITS, EIGHT_DIGITS to NEXT_EIGHT_DIGITS)
        val EITHER = listOf(false, true)
        val SLOT_GAP = 12.dp
        val TILE = 40.dp
        val CHECK = 22.dp
        val RING = 28.dp
        val MARKER_ICON = 12.dp
        val MARKER_ICON_GAP = 3.dp
    }
}
