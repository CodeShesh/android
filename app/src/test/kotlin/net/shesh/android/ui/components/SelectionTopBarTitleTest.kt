package net.shesh.android.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
                Box(modifier = Modifier.width(shown.phoneWidth)) {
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

    private fun titleLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNode(isHeading(), useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single()
    }

    private fun problemsOf(case: BarCase): List<String> {
        shown = case
        compose.waitForIdle()
        val title = titleOf(case)
        val layout = titleLayout()
        val shownTitle = layout.layoutInput.text.text
        val linesEndingInsideAWord = (0 until layout.lineCount - 1)
            .map { layout.getLineEnd(it) }
            .filter { end -> end in 1 until title.length && !title[end - 1].isWhitespace() && !title[end].isWhitespace() }
        val lastShown = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
        return listOfNotNull(
            "$case: the bar shows \"$shownTitle\"".takeIf { shownTitle != title },
            "$case: a line ends inside a word at $linesEndingInsideAWord of \"$title\"".takeIf { linesEndingInsideAWord.isNotEmpty() },
            "$case: the title is cut after $lastShown of ${title.length} characters".takeIf { lastShown < title.length || layout.isLineEllipsized(layout.lineCount - 1) },
        )
    }

    private fun assertTheTitleKeepsItsWordsWhole(cases: List<BarCase>) {
        show()
        assertEquals(emptyList<String>(), cases.flatMap(::problemsOf))
    }

    private val everySize = WIDTHS.flatMap { width -> FONT_SCALES.flatMap { scale -> COUNTS.map { BarCase(width, scale, it) } } }

    private val usualPhoneAtTheLargestFont = COUNTS.map { BarCase(USUAL_PHONE, LARGEST_FONT, it) }

    @Test
    fun atTheLargestFontOnAUsualPhoneTheTitleBreaksOnlyBetweenWords() = assertTheTitleKeepsItsWordsWhole(usualPhoneAtTheLargestFont)

    @Test
    @Config(qualifiers = "+iw")
    fun atTheLargestFontOnAUsualPhoneTheTitleBreaksOnlyBetweenWordsInHebrew() =
        assertTheTitleKeepsItsWordsWhole(usualPhoneAtTheLargestFont)

    @Test
    fun atEveryWidthAndFontTheTitleBreaksOnlyBetweenWords() = assertTheTitleKeepsItsWordsWhole(everySize)

    @Test
    @Config(qualifiers = "+iw")
    fun atEveryWidthAndFontTheTitleBreaksOnlyBetweenWordsInHebrew() = assertTheTitleKeepsItsWordsWhole(everySize)

    private companion object {
        const val LARGEST_FONT = 2f
        val USUAL_PHONE = 360.dp
        val WIDTHS = listOf(280.dp, 320.dp, USUAL_PHONE, 411.dp)
        val FONT_SCALES = listOf(0.85f, 1f, 1.3f, LARGEST_FONT)
        val COUNTS = listOf(1, 2, 12, 120)
    }
}
