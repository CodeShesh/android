package net.shesh.android.ui.codes

import android.content.Context
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.blocking
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodesSelectionBarTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val pressed = mutableListOf<Int>()

    private fun show(state: CodesUiState) = compose.setContent {
        SheshTheme(dark = false) {
            CodesScreen(
                state = state,
                actions = recordingCodesActions().copy(
                    onCopySelected = { pressed += R.string.menu_copy_code },
                    onEditSelected = { pressed += R.string.menu_edit },
                ),
            )
        }
    }

    private fun action(id: Int): SemanticsNodeInteraction = compose.onNode(hasText(context.getString(id)) and hasClickAction())

    @Test
    fun thePhonesActionIsAbsentUntilTheNumbersArrive() {
        show(codesStateFrom(unlockedFakeCore(FakeScenario.LINKED)).selectingOnly(GITHUB))
        action(R.string.codes_bulk_phones).assertDoesNotExist()
        action(R.string.codes_bulk_folders).assertIsEnabled()
    }

    @Test
    fun aUsableNumberBringsThePhonesAction() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        show(codesStateFrom(core).selectingOnly(GITHUB, phones = blocking { core.phones() }))
        action(R.string.codes_bulk_phones).assertIsEnabled()
    }

    @Test
    fun aCodeWithoutDigitsCanBeEditedButNotCopied() {
        val selecting = codesStateFrom(unlockedFakeCore()).selectingOnly(GITHUB)
        show(selecting.copy(selectedCode = selecting.selectedCode?.copy(value = null)))

        action(R.string.menu_copy_code).assertIsNotEnabled().performClick()
        action(R.string.menu_edit).assertIsEnabled().performClick()

        assertEquals(listOf(R.string.menu_edit), pressed)
    }

    @Test
    fun aSelectedCodeWithoutItsRecordCanBeNeitherCopiedNorEdited() {
        show(codesStateFrom(unlockedFakeCore()).selectingOnly(GITHUB).copy(selectedCode = null))

        action(R.string.menu_copy_code).assertIsNotEnabled().performClick()
        action(R.string.menu_edit).assertIsNotEnabled().performClick()

        assertEquals(emptyList<Int>(), pressed)
        action(R.string.codes_bulk_delete).assertIsEnabled()
    }

    @Test
    fun copyAndEditReachTheirActionsForTheSelectedCode() {
        show(codesStateFrom(unlockedFakeCore()).selectingOnly(GITHUB))

        action(R.string.menu_copy_code).assertIsEnabled().performClick()
        action(R.string.menu_edit).assertIsEnabled().performClick()

        assertEquals(listOf(R.string.menu_copy_code, R.string.menu_edit), pressed)
    }

    private companion object {
        const val GITHUB = "GitHub"
    }
}
