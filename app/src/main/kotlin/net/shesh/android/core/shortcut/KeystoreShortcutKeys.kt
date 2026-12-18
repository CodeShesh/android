package net.shesh.android.core.shortcut

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.PrivateKey
import java.security.ProviderException
import java.security.PublicKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

class KeystoreShortcutKeys(file: File) : ShortcutKeys {
    private val store = AtomicFile(file)
    private val keyStore: KeyStore by lazy { KeyStore.getInstance(KEYSTORE).apply { load(null) } }

    override fun isEnabled(): Boolean = store.baseFile.exists()

    override fun enable(vaultKey: ByteArray) = guarded {
        if (keyStore.containsAlias(ALIAS)) keyStore.deleteEntry(ALIAS)
        generateKeyPair()
        write(wrap(vaultKey))
    }

    override fun rewrap(vaultKey: ByteArray) = guarded {
        write(wrap(vaultKey))
    }

    override fun cipherForUnwrap(): Cipher = guarded {
        val key = keyStore.getKey(ALIAS, null) as? PrivateKey ?: throw ShortcutUnusableException()
        Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key, OAEP) }
    }

    override fun unwrap(cipher: Cipher): ByteArray = guarded { cipher.doFinal(read()) }

    override fun clear() {
        store.delete()
        try {
            if (keyStore.containsAlias(ALIAS)) keyStore.deleteEntry(ALIAS)
        } catch (_: KeyStoreException) {
        }
    }

    private fun generateKeyPair() {
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(KEY_SIZE)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL)
            .setInvalidatedByBiometricEnrollment(true)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, KEYSTORE).apply { initialize(spec) }.generateKeyPair()
    }

    private fun wrap(vaultKey: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, publicKey(), OAEP) }
        return cipher.doFinal(vaultKey)
    }

    private fun publicKey(): PublicKey {
        val stored = keyStore.getCertificate(ALIAS)?.publicKey ?: throw ShortcutUnusableException()
        return KeyFactory.getInstance(stored.algorithm).generatePublic(X509EncodedKeySpec(stored.encoded))
    }

    private fun write(wrapped: ByteArray) {
        val bytes = ByteArrayOutputStream().also { out ->
            DataOutputStream(out).use {
                it.writeByte(FORMAT)
                it.writeUTF(ALIAS)
                it.writeInt(wrapped.size)
                it.write(wrapped)
            }
        }.toByteArray()
        var stream: FileOutputStream? = null
        try {
            stream = store.startWrite()
            stream.write(bytes)
            store.finishWrite(stream)
        } catch (e: IOException) {
            stream?.let(store::failWrite)
            throw ShortcutUnusableException(e)
        }
        if (!read().contentEquals(wrapped)) throw ShortcutUnusableException()
    }

    private fun read(): ByteArray {
        val bytes = store.readFully()
        DataInputStream(ByteArrayInputStream(bytes)).use {
            if (it.readByte().toInt() != FORMAT || it.readUTF() != ALIAS) throw ShortcutUnusableException()
            val size = it.readInt()
            if (size <= 0 || size > bytes.size) throw ShortcutUnusableException()
            return ByteArray(size).also(it::readFully)
        }
    }

    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (e: ShortcutUnusableException) {
        throw e
    } catch (e: GeneralSecurityException) {
        throw ShortcutUnusableException(e)
    } catch (e: IOException) {
        throw ShortcutUnusableException(e)
    } catch (e: IllegalStateException) {
        throw ShortcutUnusableException(e)
    } catch (e: ProviderException) {
        throw ShortcutUnusableException(e)
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "vault_shortcut"
        const val FORMAT = 1
        const val KEY_SIZE = 3072
        const val TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"
        val OAEP = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)
    }
}
