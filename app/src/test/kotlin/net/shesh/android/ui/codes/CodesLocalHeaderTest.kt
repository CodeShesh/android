package net.shesh.android.ui.codes

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.codesStateFrom
import net.shesh.android.support.recordingCodesActions
import net.shesh.android.support.unlockedFakeCore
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
    private var fontScale by mutableFloatStateOf(1f)

    private fun text(@StringRes id: Int): String = context.getString(id)

    private fun show(scenario: FakeScenario = FakeScenario.LOCAL, width: Dp? = null) {
        val state = codesStateFrom(unlockedFakeCore(scenario))
        compose.setContent {
            WithFontScale(fontScale) {
                SheshTheme(dark = false) {
                    Box(modifier = if (width == null) Modifier else Modifier.width(width)) {
                        CodesScreen(state = state, actions = recordingCodesActions())
                    }
                }
            }
        }
    }

    private fun pressable(@StringRes id: Int): Rect =
        compose.onNode(hasText(text(id)) and hasClickAction()).fetchSemanticsNode().boundsInRoot

    private fun isCut(@StringRes id: Int): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text(id), useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        return results.single().isLineEllipsized(0)
    }

    private fun headerButtonsAreBelow(@StringRes lastBrandLine: Int): Boolean {
        val lock = compose.onNodeWithContentDescription(text(R.string.codes_lock_vault)).fetchSemanticsNode().boundsInRoot
        return lock.top >= pressable(lastBrandLine).bottom
    }

    private fun assertTheButtonSitsUnderTheStatusWithBothLabelsWhole() {
        fontScale = LARGEST_SIDE_BY_SIDE_SCALE
        show()
        assertTrue(pressable(R.string.sync_connect).top >= pressable(R.string.sync_local).bottom)
        assertFalse(isCut(R.string.sync_local))
        assertFalse(isCut(R.string.sync_connect))
        assertFalse(headerButtonsAreBelow(R.string.sync_connect))
    }

    private fun assertTheConnectLabelIsWholeAtEveryFontSize() {
        show()
        FONT_SCALES.forEach { scale ->
            fontScale = scale
            assertFalse("connect label at font scale $scale", isCut(R.string.sync_connect))
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun onAWidePhoneTheConnectButtonSharesTheStatusLineOnOneCentre() {
        show()
        val local = pressable(R.string.sync_local)
        val connect = pressable(R.string.sync_connect)
        assertTrue(connect.left >= local.right)
        assertEquals(local.center.y, connect.center.y, PIXEL_TOLERANCE)
        assertFalse(headerButtonsAreBelow(R.string.sync_connect))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun whenThePairDoesNotFitTheConnectButtonMovesUnderTheStatus() {
        assertTheButtonSitsUnderTheStatusWithBothLabelsWhole()
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h640dp")
    fun whenThePairDoesNotFitTheConnectButtonMovesUnderTheStatusInHebrew() {
        assertEquals(HEBREW_CONNECT, text(R.string.sync_connect))
        assertTheButtonSitsUnderTheStatusWithBothLabelsWhole()
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp")
    fun theConnectLabelIsNeverCutOnASmallPhone() {
        assertTheConnectLabelIsWholeAtEveryFontSize()
    }

    @Test
    @Config(qualifiers = "iw-w320dp-h568dp")
    fun theConnectLabelIsNeverCutOnASmallPhoneInHebrew() {
        assertEquals(HEBREW_CONNECT, text(R.string.sync_connect))
        assertTheConnectLabelIsWholeAtEveryFontSize()
    }

    @Test
    @Config(qualifiers = "w280dp-h653dp")
    fun theConnectLabelIsNeverCutOnAFoldedPhone() {
        assertTheConnectLabelIsWholeAtEveryFontSize()
    }

    @Test
    @Config(qualifiers = "iw-w280dp-h653dp")
    fun theConnectLabelIsNeverCutOnAFoldedPhoneInHebrew() {
        assertEquals(HEBREW_CONNECT, text(R.string.sync_connect))
        assertTheConnectLabelIsWholeAtEveryFontSize()
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp")
    fun withoutAnAccountASmallPhonePutsTheHeaderButtonsUnderTheBrand() {
        show()
        listOf(1f, LARGEST_SIDE_BY_SIDE_SCALE).forEach { scale ->
            fontScale = scale
            assertTrue("header at font scale $scale", headerButtonsAreBelow(R.string.sync_connect))
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun theHeaderFollowsTheRoomTheScreenGetsNotTheWindow() {
        show(width = SMALL_PHONE)
        assertTrue(headerButtonsAreBelow(R.string.sync_connect))
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp")
    fun withAnAccountASmallPhoneKeepsTheHeaderButtonsBesideTheBrand() {
        show(FakeScenario.LINKED)
        assertFalse(headerButtonsAreBelow(R.string.sync_synced))
    }

    private companion object {
        const val HEBREW_CONNECT = "התחברות"
        const val LARGEST_SIDE_BY_SIDE_SCALE = 1.3f
        const val PIXEL_TOLERANCE = 1f
        val FONT_SCALES = listOf(1f, 1.15f, 1.3f, 2f)
        val SMALL_PHONE = 320.dp
    }
}
