package net.shesh.android.core.shortcut

import javax.crypto.Cipher

interface ShortcutKeys {
    fun isEnabled(): Boolean
    fun enable(vaultKey: ByteArray)
    fun rewrap(vaultKey: ByteArray)
    fun cipherForUnwrap(): Cipher
    fun unwrap(cipher: Cipher): ByteArray
    fun clear()
}

class ShortcutUnusableException(cause: Throwable? = null) : Exception(cause)
