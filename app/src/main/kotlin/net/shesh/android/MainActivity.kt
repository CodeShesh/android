package net.shesh.android

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.shesh.android.security.AutoLock
import net.shesh.android.ui.app.AppRoot

class MainActivity : AppCompatActivity() {
    private val container: AppContainer get() = (application as SheshApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        applyScreenCapture(container.preferences.allowScreenCapture.value)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { AppRoot(container) }
        lifecycleScope.launch { container.preferences.allowScreenCapture.collect(::applyScreenCapture) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(AutoLock.TICK_INTERVAL_MILLIS)
                    container.autoLock.tick()
                }
            }
        }
    }

    private fun applyScreenCapture(allowed: Boolean) {
        if (allowed) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onStart() {
        super.onStart()
        container.autoLock.lockIfExpired()
        container.language.onStart()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) container.clipboard.clearIfExpired()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        container.autoLock.onInteraction()
    }
}
