package net.shesh.android.core.ffi

import java.io.File
import java.nio.file.Files
import javax.crypto.Cipher
import kotlinx.coroutines.runBlocking
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CoreException
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.QrScan
import net.shesh.android.core.Reauth
import net.shesh.android.core.ShortcutState
import net.shesh.android.core.VaultState
import net.shesh.android.core.shortcut.ShortcutKeys
import net.shesh.android.core.shortcut.ShortcutUnusableException
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.support.randomPassword
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig

class FfiCoreTest {
    private val dir: File = Files.createTempDirectory("vault").toFile()
    private val keys = MemoryShortcutKeys()
    private val password = randomPassword()
    private val core = FfiCore(
        HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH)),
        keys,
        { OkHttpHost(OkHttpHost.client()) },
    )

    @After
    fun removeVault() {
        dir.deleteRecursively()
    }

    @Test
    fun aNewVaultUnlocksOnlyWithItsPassword() = runBlocking {
        assertEquals(VaultState.NO_VAULT, core.vaultState.value)
        core.createVault(password)
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
        assertNotNull(core.snapshot.value)

        core.lock()
        assertEquals(VaultState.LOCKED, core.vaultState.value)
        assertNull(core.snapshot.value)
        assertEquals(WRONG_PASSWORD, failureOf { core.unlock(randomPassword()) })
        assertEquals(VaultState.LOCKED, core.vaultState.value)

        core.unlock(password)
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
    }

    @Test
    fun codesAreAddedEditedShownAndDeleted() = runBlocking {
        core.createVault(password)
        val secret = randomOtpSecret()
        val code = core.addCode(draft(LABEL, secret))
        assertEquals(LABEL, code.label)

        val value = requireNotNull(core.codeValues()[code.id])
        assertEquals(DIGITS, value.current.length)
        assertTrue(value.current.all(Char::isDigit))

        core.updateCode(code.id, draft(RENAMED, ""))
        assertEquals(RENAMED, core.snapshot.value?.codes?.single()?.label)
        assertEquals(secret, core.revealSecret(code.id, Reauth.Password(password)))
        assertEquals(WRONG_PASSWORD, failureOf { core.revealSecret(code.id, Reauth.Password(randomPassword())) })

        core.deleteCode(code.id)
        assertTrue(core.snapshot.value?.codes.orEmpty().isEmpty())
    }

    @Test
    fun foldersAreAddedRenamedAndDeleted() = runBlocking {
        core.createVault(password)
        val folder = core.addFolder(FOLDER)
        assertEquals(listOf(FOLDER), core.snapshot.value?.folders?.map { it.name })
        core.renameFolder(folder.id, RENAMED)
        assertEquals(listOf(RENAMED), core.snapshot.value?.folders?.map { it.name })
        core.deleteFolder(folder.id)
        assertTrue(core.snapshot.value?.folders.orEmpty().isEmpty())
    }

    @Test
    fun aSetupLinkIsReadIntoItsFields() = runBlocking {
        core.createVault(password)
        val secret = randomOtpSecret()
        val link = core.parseOtpLink(linkFor(LABEL, secret))
        assertEquals(LABEL, link.label)
        assertEquals(ACCOUNT, link.account)
        assertEquals(secret, link.secret)
        assertEquals(OtpAlgorithm.SHA1, link.algorithm)
        assertEquals(INVALID_LINK, failureOf { core.parseOtpLink(NOT_A_LINK) })
    }

    @Test
    fun oneScannedCodeOpensTheFormAndSeveralOpenTheImport() = runBlocking {
        core.createVault(password)
        val one = core.scanQr(linkFor(LABEL, randomOtpSecret()).toByteArray(), TEXT_NAME)
        assertEquals(LABEL, (one as QrScan.OneCode).link.label)

        val several = core.scanQr(listOf(linkFor(LABEL, randomOtpSecret()), linkFor(RENAMED, randomOtpSecret())).joinToString("\n").toByteArray(), TEXT_NAME)
        val preview = (several as QrScan.SeveralCodes).preview
        assertEquals(listOf(LABEL, RENAMED), preview.items.map { it.label })
        assertTrue(preview.items.none { it.maskedSecret.contains(Regex("[A-Z2-7]{16}")) })

        val result = core.importApply(checkNotNull(preview.batch), preview.items.map { it.index }, skipDuplicates = true)
        assertEquals(2, result.imported)
        assertEquals(2, core.snapshot.value?.codes?.size)
    }

    @Test
    fun hotpAndSteamEntriesInAFileAreSkippedAndCounted() = runBlocking {
        core.createVault(password)
        val file = listOf(linkFor(LABEL, randomOtpSecret()), hotpLink(randomOtpSecret()), steamLink(randomOtpSecret())).joinToString("\n")
        val preview = core.importPreview(file.toByteArray(), TEXT_NAME, null)
        assertEquals(listOf(LABEL), preview.items.map { it.label })
        assertEquals(2, preview.skippedUnsupported)
    }

    @Test
    fun aFileOfOnlyUnsupportedEntriesShowsOnlyTheSkippedCount() = runBlocking {
        core.createVault(password)
        val preview = core.importPreview(hotpLink(randomOtpSecret()).toByteArray(), TEXT_NAME, null)
        assertTrue(preview.items.isEmpty())
        assertEquals(1, preview.skippedUnsupported)
    }

    @Test
    fun aScannedHotpOrSteamCodeIsRefusedAsUnsupported() = runBlocking {
        core.createVault(password)
        assertEquals(UNSUPPORTED_OTP_TYPE, failureOf { core.scanQr(hotpLink(randomOtpSecret()).toByteArray(), TEXT_NAME) })
        assertEquals(UNSUPPORTED_OTP_TYPE, failureOf { core.scanQr(steamLink(randomOtpSecret()).toByteArray(), TEXT_NAME) })
        val mixed = core.scanQr(listOf(linkFor(LABEL, randomOtpSecret()), hotpLink(randomOtpSecret())).joinToString("\n").toByteArray(), TEXT_NAME)
        val preview = (mixed as QrScan.SeveralCodes).preview
        assertEquals(listOf(LABEL), preview.items.map { it.label })
        assertEquals(1, preview.skippedUnsupported)
    }

    @Test
    fun aPastedHotpOrSteamLinkIsRefusedAsUnsupported() = runBlocking {
        core.createVault(password)
        assertEquals(UNSUPPORTED_OTP_TYPE, failureOf { core.parseOtpLink(hotpLink(randomOtpSecret())) })
        assertEquals(UNSUPPORTED_OTP_TYPE, failureOf { core.parseOtpLink(steamLink(randomOtpSecret())) })
    }

    @Test
    fun aPreviewFromAnEarlierUnlockCannotBeImported() = runBlocking {
        core.createVault(password)
        val preview = core.importPreview(linkFor(LABEL, randomOtpSecret()).toByteArray(), TEXT_NAME, null)
        core.lock()
        core.unlock(password)
        assertEquals(LOCKED, failureOf { core.importApply(checkNotNull(preview.batch), preview.items.map { it.index }, skipDuplicates = true) })
        assertEquals(0, core.snapshot.value?.codes?.size)
    }

    @Test
    fun aPlainExportComesBackThroughTheImport() = runBlocking {
        core.createVault(password)
        val secret = randomOtpSecret()
        core.addCode(draft(LABEL, secret))

        val file = core.export(ExportFormat.JSON, null, Reauth.Password(password))
        assertTrue(file.fileName.startsWith(EXPORT_PREFIX) && file.fileName.endsWith(JSON_EXTENSION))
        assertTrue(core.isCurrent(file.generation))
        assertEquals(WRONG_PASSWORD, failureOf { core.export(ExportFormat.JSON, null, Reauth.Password(randomPassword())) })

        val preview = core.importPreview(file.bytes, file.fileName, null)
        assertEquals(listOf(LABEL), preview.items.map { it.label })
        val result = core.importApply(checkNotNull(preview.batch), preview.items.map { it.index }, skipDuplicates = true)
        assertEquals(0, result.imported)
        assertEquals(1, result.skipped)
    }

    @Test
    fun anEncryptedExportAsksForItsPassword() = runBlocking {
        core.createVault(password)
        core.addCode(draft(LABEL, randomOtpSecret()))
        val filePassword = randomPassword()
        val file = core.export(ExportFormat.AEGIS_ENCRYPTED, filePassword, Reauth.Password(password))

        assertTrue(core.importPreview(file.bytes, file.fileName, null).needsPassword)
        assertEquals(listOf(LABEL), core.importPreview(file.bytes, file.fileName, filePassword).items.map { it.label })
    }

    @Test
    fun anExportFromAnEarlierUnlockIsNoLongerCurrent() = runBlocking {
        core.createVault(password)
        val file = core.export(ExportFormat.CSV, null, Reauth.Password(password))
        core.lock()
        assertFalse(core.isCurrent(file.generation))
        core.unlock(password)
        assertFalse(core.isCurrent(file.generation))
    }

    @Test
    fun theShortcutUnlocksAndSurvivesAPasswordChange() = runBlocking {
        core.createVault(password)
        core.setShortcutEnabled(true)
        assertEquals(ShortcutState.ON, core.shortcut.value)

        core.lock()
        core.unlockWithShortcut(core.shortcutCipher())
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)

        val newPassword = randomPassword()
        core.changeMasterPassword(password, newPassword)
        core.lock()
        core.unlockWithShortcut(core.shortcutCipher())
        assertEquals(VaultState.UNLOCKED, core.vaultState.value)
        assertEquals(ShortcutState.ON, core.shortcut.value)
    }

    @Test
    fun aStaleShortcutKeyTurnsTheShortcutOffInsteadOfUnlocking() = runBlocking {
        core.createVault(password)
        core.setShortcutEnabled(true)
        core.lock()
        keys.corrupt()

        assertEquals(SHORTCUT_UNUSABLE, failureOf { core.unlockWithShortcut(core.shortcutCipher()) })
        assertEquals(VaultState.LOCKED, core.vaultState.value)
        assertEquals(ShortcutState.INVALIDATED, core.shortcut.value)
        assertFalse(keys.isEnabled())
        assertEquals(SHORTCUT_UNUSABLE, failureOf { core.shortcutCipher() })
    }

    @Test
    fun aStaleShortcutKeyIsRefusedForReauthentication() = runBlocking {
        core.createVault(password)
        val code = core.addCode(draft(LABEL, randomOtpSecret()))
        core.setShortcutEnabled(true)
        keys.corrupt()

        assertEquals(SHORTCUT_UNUSABLE, failureOf { core.revealSecret(code.id, Reauth.Shortcut(core.shortcutCipher())) })
        assertEquals(ShortcutState.INVALIDATED, core.shortcut.value)
    }

    @Test
    fun autoLockChoicesIncludeNeverForAPersonalVault() = runBlocking {
        core.createVault(password)
        assertEquals(DEFAULT_AUTO_LOCK, core.securitySettings().autoLockMinutes)
        core.setAutoLock(null)
        assertNull(core.securitySettings().autoLockMinutes)
        assertTrue(null in core.securitySettings().autoLockChoices)
    }

    private suspend fun failureOf(block: suspend () -> Unit): String? = try {
        block()
        null
    } catch (e: CoreException) {
        e.code
    }

    private fun draft(label: String, secret: String) =
        CodeDraft(label, ACCOUNT, secret, OtpAlgorithm.SHA1, DIGITS, PERIOD, null, emptyList())

    private fun linkFor(label: String, secret: String) = "otpauth://totp/$label:$ACCOUNT?secret=$secret&issuer=$label"

    private fun hotpLink(secret: String) = "otpauth://hotp/$RENAMED:$ACCOUNT?secret=$secret&issuer=$RENAMED&counter=0"

    private fun steamLink(secret: String) = "steam://$secret"

    private class MemoryShortcutKeys : ShortcutKeys {
        private var key: ByteArray? = null

        override fun isEnabled(): Boolean = key != null

        override fun enable(vaultKey: ByteArray) {
            key = vaultKey.copyOf()
        }

        override fun rewrap(vaultKey: ByteArray) {
            key = vaultKey.copyOf()
        }

        override fun cipherForUnwrap(): Cipher {
            if (key == null) throw ShortcutUnusableException()
            return Cipher.getInstance(TRANSFORMATION)
        }

        override fun unwrap(cipher: Cipher): ByteArray = key?.copyOf() ?: throw ShortcutUnusableException()

        override fun clear() {
            key = null
        }

        fun corrupt() {
            key = key?.map { (it.toInt() xor 1).toByte() }?.toByteArray()
        }
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HOST = "test-host"
        const val OS = "15"
        const val ARCH = "x86_64"
        const val LABEL = "Example"
        const val RENAMED = "Renamed"
        const val FOLDER = "Work"
        const val ACCOUNT = "alice@example.test"
        const val DIGITS = 6
        const val PERIOD = 30
        const val DEFAULT_AUTO_LOCK = 5
        const val TEXT_NAME = "codes.txt"
        const val NOT_A_LINK = "https://example.test"
        const val EXPORT_PREFIX = "shesh-backup-"
        const val JSON_EXTENSION = ".json"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val WRONG_PASSWORD = "wrong_password"
        const val SHORTCUT_UNUSABLE = "shortcut_unusable"
        const val INVALID_LINK = "invalid_otpauth_link"
        const val UNSUPPORTED_OTP_TYPE = "unsupported_otp_type"
        const val LOCKED = "locked"
    }
}
