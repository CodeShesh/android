package net.shesh.android.core

object OtpAuth {
    private val SCHEMES = listOf("otpauth://", "steam://")

    fun looksLikeLink(text: String): Boolean = text.trim().lowercase().let { lower -> SCHEMES.any(lower::startsWith) }
}
