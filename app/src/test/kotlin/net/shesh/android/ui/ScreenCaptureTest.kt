package net.shesh.android.ui

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Looper
import android.view.Window
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.MainActivity
import net.shesh.android.SheshApplication
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [30, 35])
class ScreenCaptureTest {
    private val app: SheshApplication = ApplicationProvider.getApplicationContext()
    private val preferences get() = app.container.preferences
    private val secureAtCreation = mutableListOf<Boolean>()
    private val recorder = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            secureAtCreation += activity.window.isSecure()
        }
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    init {
        app.registerActivityLifecycleCallbacks(recorder)
    }

    @After
    fun stopRecording() = app.unregisterActivityLifecycleCallbacks(recorder)

    @Test
    fun theAppStartsWithScreenCaptureBlocked() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(listOf(true), secureAtCreation)
            scenario.onActivity { assertTrue(it.window.isSecure()) }
        }
    }

    @Test
    fun anAllowedSettingStartsTheAppWithoutTheBlock() {
        preferences.setAllowScreenCapture(true)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(listOf(false), secureAtCreation)
            scenario.onActivity { assertFalse(it.window.isSecure()) }
        }
    }

    @Test
    fun changingTheSettingAppliesToTheOpenWindowRightAway() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { preferences.setAllowScreenCapture(true) }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { assertFalse(it.window.isSecure()) }
            scenario.onActivity { preferences.setAllowScreenCapture(false) }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { assertTrue(it.window.isSecure()) }
        }
    }

    @Test
    fun theSettingHoldsWhenTheActivityIsRecreated() {
        preferences.setAllowScreenCapture(true)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
            assertEquals(listOf(false, false), secureAtCreation)
            scenario.onActivity { assertFalse(it.window.isSecure()) }
        }
    }
}

fun Window.isSecure(): Boolean = attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
