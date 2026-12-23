package net.shesh.android.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h891dp")
class SelectionTopBarTitleTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private data class BarCase(val phoneWidth: Dp, val fontScale: Float, val selected: Int) {
        override fun toString() = "$phoneWidth at font scale $fontScale with $selected selected"
    }

    private var shown by mutableStateOf(BarCase(USUAL_PHONE, 1f, 1))

    private fun titleOf(case: BarCase): String =
        context.resources.getQuantityString(R.plurals.codes_bulk_selected, case.selected, case.selected)

    private fun show() = compose.setContent {
        WithFontScale(shown.fontScale) {
            SheshTheme(dark = false) {
                Box(modifier = Modifier.testTag(BAR).width(shown.phoneWidth)) {
                    SelectionTopBar(
                        title = titleOf(shown),
                        doneLabel = context.getString(R.string.codes_bulk_done),
                        onDone = {},
                        selectAllLabel = context.getString(R.string.codes_bulk_select_all),
                        onSelectAll = {},
                    )
                }
            }
        }
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    private fun titleLayout(): TextLayoutResult = layoutOf(compose.onNode(isHeading(), useUnmergedTree = true).fetchSemanticsNode())

    private fun everyTextLayout(): List<TextLayoutResult> = compose
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map(::layoutOf)

    private fun lineEndsInsideAWord(layout: TextLayoutResult): List<Int> {
        val text = layout.layoutInput.text.text
        return (0 until layout.lineCount - 1)
            .map { layout.getLineEnd(it) }
            .filter { end -> end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace() }
    }

    private fun brokenWordsOf(case: BarCase): List<String> {
        shown = case
        compose.waitForIdle()
        val title = titleOf(case)
        val shownTitle = titleLayout().layoutInput.text.text
        val barWidth = compose.onNodeWithTag(BAR).fetchSemanticsNode().size.width
        val askedWidth = with(compose.density) { case.phoneWidth.roundToPx() }
        val texts = everyTextLayout()
        return listOfNotNull(
            "$case: the bar is $barWidth pixels wide, not $askedWidth".takeIf { barWidth != askedWidth },
            "$case: the bar shows \"$shownTitle\"".takeIf { shownTitle != title },
            "$case: the bar holds ${texts.size} texts".takeIf { texts.size != TITLE_AND_TWO_BUTTONS },
        ) + texts.mapNotNull { layout ->
            val ends = lineEndsInsideAWord(layout)
            "$case: a line ends inside a word at $ends of \"${layout.layoutInput.text.text}\"".takeIf { ends.isNotEmpty() }
        }
    }

    private fun cutOf(case: BarCase): List<String> {
        val title = titleOf(case)
        val layout = titleLayout()
        val lastShown = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
        return listOfNotNull(
            "$case: the title is cut after $lastShown of ${title.length} characters".takeIf { lastShown < title.length || layout.isLineEllipsized(layout.lineCount - 1) },
        )
    }

    private fun assertNoProblems(cases: List<BarCase>, problemsOf: (BarCase) -> List<String>) {
        show()
        assertEquals(emptyList<String>(), cases.flatMap(problemsOf))
    }

    private val everySize = WIDTHS.flatMap { width -> FONT_SCALES.flatMap { scale -> COUNTS.map { BarCase(width, scale, it) } } }

    private val usualPhoneAtTheLargestFont = COUNTS.map { BarCase(USUAL_PHONE, LARGEST_FONT, it) }

    @Test
    fun atTheLargestFontOnAUsualPhoneTheWholeTitleShowsWithItsWordsWhole() =
        assertNoProblems(usualPhoneAtTheLargestFont) { brokenWordsOf(it) + cutOf(it) }

    @Test
    @Config(qualifiers = "+iw")
    fun atTheLargestFontOnAUsualPhoneTheWholeTitleShowsWithItsWordsWholeInHebrew() =
        assertNoProblems(usualPhoneAtTheLargestFont) { brokenWordsOf(it) + cutOf(it) }

    @Test
    fun atEveryWidthAndFontTheTitleAndTheButtonsBreakOnlyBetweenWords() = assertNoProblems(everySize, ::brokenWordsOf)

    @Test
    @Config(qualifiers = "+iw")
    fun atEveryWidthAndFontTheTitleAndTheButtonsBreakOnlyBetweenWordsInHebrew() = assertNoProblems(everySize, ::brokenWordsOf)

    private companion object {
        const val BAR = "bar"
        const val TITLE_AND_TWO_BUTTONS = 3
        const val LARGEST_FONT = 2f
        val USUAL_PHONE = 360.dp
        val WIDTHS = listOf(280.dp, 300.dp, 320.dp, 340.dp, USUAL_PHONE, 393.dp, 411.dp)
        val FONT_SCALES = listOf(0.85f, 1f, 1.3f, 1.5f, LARGEST_FONT)
        val COUNTS = listOf(1, 2, 9, 10, 12, 120)
    }
}
