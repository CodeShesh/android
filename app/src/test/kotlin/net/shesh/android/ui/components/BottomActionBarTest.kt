package net.shesh.android.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BottomActionBarTest {
    @get:Rule
    val compose = createComposeRule()

    private val clicked = mutableListOf<String>()

    private fun action(label: String, enabled: Boolean = true, danger: Boolean = false) = BarAction(
        icon = SheshIcons.Copy,
        label = label,
        onClick = { clicked += label },
        enabled = enabled,
        danger = danger,
    )

    private fun show(actions: List<BarAction>, direction: LayoutDirection, fontScale: Float = 1f) = compose.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) { BottomActionBar(actions = actions) }
            }
        }
    }

    private fun item(label: String): SemanticsNodeInteraction = compose.onNode(hasText(label) and hasClickAction())

    private fun assertEveryItemIsAReachableButton(labels: List<String>) = labels.forEach { label ->
        item(label)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(TOUCH_TARGET)
            .assertWidthIsAtLeast(TOUCH_TARGET)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    private fun startEdges(labels: List<String>) = labels.map { item(it).getUnclippedBoundsInRoot().left }

    @Test
    fun twoActionsAreReachableButtonsInLeftToRightOrder() {
        show(TWO.map { action(it) }, LayoutDirection.Ltr)
        assertEveryItemIsAReachableButton(TWO)
        val edges = startEdges(TWO)
        assertEquals(edges.sorted(), edges)
    }

    @Test
    fun fiveActionsAreReachableButtonsInLeftToRightOrder() {
        show(FIVE.map { action(it) }, LayoutDirection.Ltr)
        assertEveryItemIsAReachableButton(FIVE)
        val edges = startEdges(FIVE)
        assertEquals(edges.sorted(), edges)
    }

    @Test
    fun twoActionsMirrorInRightToLeftLayout() {
        show(TWO.map { action(it) }, LayoutDirection.Rtl)
        assertEveryItemIsAReachableButton(TWO)
        val edges = startEdges(TWO)
        assertEquals(edges.sortedDescending(), edges)
    }

    @Test
    fun fiveActionsMirrorInRightToLeftLayout() {
        show(FIVE.map { action(it) }, LayoutDirection.Rtl)
        assertEveryItemIsAReachableButton(FIVE)
        val edges = startEdges(FIVE)
        assertEquals(edges.sortedDescending(), edges)
    }

    @Test
    fun fiveActionsShareTheWidthEqually() {
        show(FIVE.map { action(it) }, LayoutDirection.Ltr)
        val widths = FIVE.map { item(it).getUnclippedBoundsInRoot().run { right - left } }
        assertTrue(widths.all { (it - widths.first()).value in -1f..1f })
    }

    @Test
    fun fiveActionsStayReachableAtDoubleFontSize() {
        show(FIVE.map { action(it) }, LayoutDirection.Rtl, fontScale = 2f)
        assertEveryItemIsAReachableButton(FIVE)
    }

    @Test
    fun enabledActionRunsAndDisabledActionDoesNot() {
        show(listOf(action(COPY), action(MOVE, enabled = false), action(DELETE, danger = true)), LayoutDirection.Ltr)
        item(COPY).assertIsEnabled().performClick()
        item(MOVE).assertIsNotEnabled().performClick()
        item(DELETE).assertIsEnabled().performClick()
        assertEquals(listOf(COPY, DELETE), clicked)
    }

    private companion object {
        const val COPY = "Copy"
        const val EDIT = "Edit"
        const val MOVE = "Move to folder"
        const val PHONES = "Phones"
        const val DELETE = "Delete"
        val TOUCH_TARGET = 48.dp
        val TWO = listOf(COPY, DELETE)
        val FIVE = listOf(COPY, EDIT, MOVE, PHONES, DELETE)
    }
}
