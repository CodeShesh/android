package net.shesh.android.ui.codes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class CodesKeyboardSelectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val copied = mutableListOf<String>()
    private var state by mutableStateOf(codesStateFrom(unlockedFakeCore()))

    private val keyboardMode = object : InputModeManager {
        override val inputMode: InputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode): Boolean = inputMode == InputMode.Keyboard
    }

    private fun show() = compose.setContent {
        CompositionLocalProvider(LocalInputModeManager provides keyboardMode) {
            SheshTheme(dark = false) {
                CodesScreen(
                    state = state,
                    actions = recordingCodesActions().copy(
                        onCopy = { copied += it.code.label },
                        onLongPress = { row -> state = state.copy(selecting = true, selected = setOf(row.code.id)) },
                        onToggleSelected = { row ->
                            val id = row.code.id
                            state = state.copy(selected = if (id in state.selected) state.selected - id else state.selected + id)
                        },
                    ),
                )
            }
        }
    }

    private fun row(label: String): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())

    private fun isFocused(label: String): Boolean =
        row(label).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true

    private fun idOf(label: String): String = state.rows.single { it.code.label == label }.code.id

    @Test
    fun tabReachesACodeRow() {
        show()
        var presses = 0
        while (!isFocused(GOOGLE) && presses < MAX_TABS) {
            compose.onRoot().performKeyInput { pressKey(Key.Tab) }
            compose.waitForIdle()
            presses++
        }
        assertTrue("Tab did not reach the row in $presses presses", isFocused(GOOGLE))
    }

    @Test
    fun aHeldEnterSelectsTheFocusedRowAndAShortEnterDeselectsIt() {
        show()
        row(GOOGLE).requestFocus()
        row(GOOGLE).assertIsFocused()

        row(GOOGLE).performKeyInput { pressKey(Key.Enter, HOLD_MILLIS) }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), copied)
        assertEquals(true, state.selecting)
        assertEquals(setOf(idOf(GOOGLE)), state.selected)
        row(GOOGLE).assertIsFocused()

        row(GOOGLE).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), copied)
        assertEquals(emptySet<String>(), state.selected)
    }

    @Test
    fun aShortEnterCopiesTheFocusedRow() {
        show()
        row(GOOGLE).requestFocus()
        row(GOOGLE).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf(GOOGLE), copied)
        assertEquals(false, state.selecting)
    }

    private companion object {
        const val GOOGLE = "Google"
        const val HOLD_MILLIS = 2000L
        const val MAX_TABS = 40
    }
}
