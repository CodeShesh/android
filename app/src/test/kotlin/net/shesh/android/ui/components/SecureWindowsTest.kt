package net.shesh.android.ui.components

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.ui.isSecure
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecureWindowsTest {
    @get:Rule
    val compose = createComposeRule()

    private var allowed by mutableStateOf(false)
    private var window: Window? = null

    @Test
    fun anOpenDialogFollowsTheScreenCaptureSetting() {
        show { SheshDialog(onDismissRequest = {}, content = { WindowProbe() }, actions = {}) }
        assertFollowsTheSetting()
    }

    @Test
    fun anOpenSheetFollowsTheScreenCaptureSetting() {
        show { SheshBottomSheet(onDismissRequest = {}) { WindowProbe() } }
        assertFollowsTheSetting()
    }

    private fun show(window: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalScreenCaptureAllowed provides allowed) {
                SheshTheme(dark = false) { window() }
            }
        }
        compose.waitForIdle()
    }

    private fun assertFollowsTheSetting() {
        val shown = requireNotNull(window) { "the probe found no separate window" }
        assertTrue(shown.isSecure())
        allowed = true
        compose.waitForIdle()
        assertFalse(shown.isSecure())
        allowed = false
        compose.waitForIdle()
        assertTrue(shown.isSecure())
    }

    @Composable
    private fun WindowProbe() {
        val found = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window = found }
    }
}
