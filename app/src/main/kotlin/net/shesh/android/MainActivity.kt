package net.shesh.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import net.shesh.android.ui.app.AppRoot

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as SheshApplication).container
        setContent { AppRoot(container) }
    }

    override fun onStart() {
        super.onStart()
        (application as SheshApplication).container.language.onStart()
    }
}
