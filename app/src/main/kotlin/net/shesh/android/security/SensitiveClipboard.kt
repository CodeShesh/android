package net.shesh.android.security

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
        clip.description.extras = PersistableBundle().apply { putBoolean(EXTRA_IS_SENSITIVE, true) }
        manager?.setPrimaryClip(clip)
    }

    override fun readText(): String? =
        manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()

    override fun clear() {
        manager?.clearPrimaryClip()
    }

    private companion object {
        const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"
    }
}

class SensitiveClipboard(
    private val clipboard: ClipboardAccess,
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val clearAfterSeconds: () -> Int?,
) {
    private var pendingClear: Job? = null
    private var copied: String? = null
    private var expiresAt = 0L

    fun copy(text: String) {
        pendingClear?.cancel()
        clipboard.copy(text)
        val seconds = clearAfterSeconds()
        copied = text.takeIf { seconds != null }
        val clearInMillis = (seconds ?: return) * MILLIS_PER_SECOND
        expiresAt = now() + clearInMillis
        pendingClear = scope.launch {
            delay(clearInMillis)
            clearIfExpired()
        }
    }

    fun clearIfExpired() {
        val text = copied ?: return
        if (now() < expiresAt) return
        when (clipboard.readText()) {
            null -> Unit
            text -> {
                clipboard.clear()
                copied = null
            }
            else -> copied = null
        }
    }

    fun readText(): String? = clipboard.readText()

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
    }
}
