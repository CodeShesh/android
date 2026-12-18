package net.shesh.android.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

interface ClipboardAccess {
    fun copy(text: String)
    fun readText(): String?
    fun clear()
}

class SystemClipboard(private val context: Context) : ClipboardAccess {
    private val manager: ClipboardManager? get() = context.getSystemService(ClipboardManager::class.java)

    override fun copy(text: String) {
        val clip = ClipData.newPlainText(null, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        manager?.setPrimaryClip(clip)
    }

    override fun readText(): String? =
        manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()

    override fun clear() {
        manager?.clearPrimaryClip()
    }
}

class SensitiveClipboard(
    private val clipboard: ClipboardAccess,
    private val scope: CoroutineScope,
    private val clearAfterSeconds: () -> Int?,
) {
    private var pendingClear: Job? = null

    fun copy(text: String) {
        pendingClear?.cancel()
        clipboard.copy(text)
        val seconds = clearAfterSeconds() ?: return
        pendingClear = scope.launch {
            delay(seconds * MILLIS_PER_SECOND)
            if (clipboard.readText() == text) clipboard.clear()
        }
    }

    fun readText(): String? = clipboard.readText()

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
    }
}
