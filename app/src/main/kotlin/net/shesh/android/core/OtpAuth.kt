package net.shesh.android.core

object OtpAuth {
    private const val SCHEME = "otpauth://"

    fun looksLikeLink(text: String): Boolean = text.trim().lowercase().startsWith(SCHEME)
}
