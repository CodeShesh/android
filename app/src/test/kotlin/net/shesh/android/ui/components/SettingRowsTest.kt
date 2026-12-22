package net.shesh.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.support.WithFontScale
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = compose.setContent {
        WithFontScale(fontScale) {
            SheshTheme(dark = false) { Column { content() } }
        }
    }

    @Test
    fun chevronRowIsOneButtonThatRunsItsAction() {
        var opened = 0
        show { SettingRow(title = TITLE, onClick = { opened++ }, description = DESCRIPTION) }
        compose.onNode(hasText(TITLE) and hasClickAction())
            .assertIsDisplayed()
            .assert(isButton)
            .assert(hasText(DESCRIPTION))
            .assertHeightIsAtLeast(TOUCH_TARGET)
            .performClick()
        assertEquals(1, opened)
    }

    @Test
    fun valueRowReadsItsValueTogetherWithItsTitle() {
        show { SettingRow(title = TITLE, onClick = {}, value = VALUE) }
        compose.onNode(hasText(TITLE) and hasClickAction())
            .assert(isButton)
            .assert(hasText(VALUE))
            .assertHeightIsAtLeast(TOUCH_TARGET)
    }

    @Test
    fun topicRowWithATileKeepsItsTouchHeight() {
        show { SettingRow(title = TITLE, onClick = {}, leadingIcon = SheshIcons.Shield) }
        compose.onNode(hasText(TITLE) and hasClickAction()).assert(isButton).assertHeightIsAtLeast(TOUCH_TARGET)
    }

    @Test
    fun rowWithoutAnActionIsNotClickable() {
        show { SettingRow(title = TITLE, onClick = null, value = VALUE) }
        compose.onNodeWithText(TITLE).assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun disabledRowDoesNotRunItsAction() {
        var opened = 0
        show { SettingRow(title = TITLE, onClick = { opened++ }, enabled = false) }
        compose.onNode(hasText(TITLE) and hasClickAction()).assertIsNotEnabled().performClick()
        assertEquals(0, opened)
    }

    @Test
    fun switchRowIsOneSwitchThatTogglesFromAnywhereOnTheRow() {
        show {
            var checked by remember { mutableStateOf(false) }
            SettingSwitchRow(title = TITLE, checked = checked, onCheckedChange = { checked = it }, description = DESCRIPTION)
        }
        compose.onAllNodes(isToggleable()).assertCountEquals(1)
        val row = compose.onNode(hasText(TITLE) and isToggleable())
        row.assert(isSwitch).assert(hasText(DESCRIPTION)).assertHeightIsAtLeast(TOUCH_TARGET).assertIsOff()
        row.performClick()
        row.assertIsOn()
        row.performClick()
        row.assertIsOff()
    }

    @Test
    fun disabledSwitchRowKeepsItsValue() {
        val changes = mutableListOf<Boolean>()
        show { SettingSwitchRow(title = TITLE, checked = true, onCheckedChange = { changes += it }, enabled = false) }
        compose.onNode(hasText(TITLE) and isToggleable()).assertIsNotEnabled().assertIsOn().performClick()
        assertEquals(emptyList<Boolean>(), changes)
    }

    @Test
    fun switchRowGrowsWithItsTextAtDoubleFontSize() {
        show(fontScale = 2f) {
            SettingSwitchRow(title = TITLE, checked = false, onCheckedChange = {}, description = LONG_DESCRIPTION)
        }
        compose.onNode(hasText(TITLE) and isToggleable())
            .assert(hasText(LONG_DESCRIPTION))
            .assertHeightIsAtLeast(TALL_ROW)
    }

    @Test
    fun groupStacksItsRowsAndSkipsAnEmptyOne() {
        show {
            GroupedSurface {
                SettingRow(title = TITLE, onClick = {})
                Column { }
                SettingRow(title = SECOND_TITLE, onClick = {}, value = VALUE)
            }
        }
        val first = compose.onNode(hasText(TITLE) and hasClickAction()).getUnclippedBoundsInRoot()
        val second = compose.onNode(hasText(SECOND_TITLE) and hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals(first.bottom, second.top)
        assertEquals(first.left, second.left)
        assertEquals(first.right, second.right)
    }

    @Test
    fun standaloneSwitchHasAFullTouchTarget() {
        show {
            var checked by remember { mutableStateOf(false) }
            SheshSwitch(checked = checked, onCheckedChange = { checked = it })
        }
        val switch = compose.onNode(isToggleable())
        switch.assert(isSwitch).assertTouchWidthIsEqualTo(TOUCH_TARGET).assertTouchHeightIsEqualTo(TOUCH_TARGET).assertIsOff()
        switch.performClick()
        switch.assertIsOn()
    }

    @Test
    fun displayOnlySwitchAddsNoSecondControl() {
        show { SheshSwitch(checked = true) }
        compose.onAllNodes(isToggleable()).assertCountEquals(0)
    }

    private companion object {
        const val TITLE = "Lock when leaving"
        const val SECOND_TITLE = "Language"
        const val DESCRIPTION = "Asks for the password again"
        const val LONG_DESCRIPTION = "Asks for the master password again every time the app goes to the background"
        const val VALUE = "English"
        val TOUCH_TARGET = 48.dp
        val TALL_ROW = 90.dp
    }
}
