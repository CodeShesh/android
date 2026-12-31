package net.shesh.android.core

import javax.crypto.Cipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SheshCore {
    val vaultState: StateFlow<VaultState>
    val snapshot: StateFlow<VaultSnapshot?>
    val link: StateFlow<LinkInfo?>
    val syncStatus: StateFlow<SyncStatus>
    val policy: StateFlow<PolicyStatus?>
    val wall: StateFlow<AppWall>
    val shortcut: StateFlow<ShortcutState>
    val analyticsEnabled: StateFlow<Boolean>
    val accountUnlinked: StateFlow<AccountUnlinked?>
    val localChanges: Flow<Unit>

    suspend fun createVault(masterPassword: String)
    suspend fun unlock(masterPassword: String)
    suspend fun shortcutCipher(): Cipher
    suspend fun unlockWithShortcut(cipher: Cipher)
    suspend fun lock()
    suspend fun changeMasterPassword(current: String, new: String)
    suspend fun setShortcutEnabled(enabled: Boolean)
    suspend fun isCurrent(generation: Long): Boolean

    suspend fun codeValues(): Map<String, CodeValue>
    suspend fun addCode(draft: CodeDraft): Code
    suspend fun updateCode(id: String, draft: CodeDraft)
    suspend fun deleteCode(id: String)
    suspend fun revealSecret(id: String, reauth: Reauth): String
    suspend fun parseOtpLink(link: String): OtpLink
    suspend fun scanQr(image: ByteArray, fileName: String): QrScan

    suspend fun bulkPreview(action: BulkAction, ids: List<String>, targetId: String?): BulkPreview
    suspend fun bulkApply(action: BulkAction, ids: List<String>, targetId: String?): BulkResult

    suspend fun addFolder(name: String): Folder
    suspend fun renameFolder(id: String, name: String)
    suspend fun deleteFolder(id: String)

    suspend fun importPreview(content: ByteArray, fileName: String, password: String?): ImportPreview
    suspend fun importApply(batch: ImportBatch, selected: List<Int>, skipDuplicates: Boolean): ImportResult
    suspend fun export(format: ExportFormat, filePassword: String?, reauth: Reauth): ExportFile

    suspend fun securitySettings(): SecuritySettings
    suspend fun setAutoLock(minutes: Int?)
    suspend fun activityPing()
    suspend fun autoLockTick()

    suspend fun linkStart(serverUrl: String?): String
    suspend fun linkPoll(): LinkProgress
    suspend fun linkCancel()
    suspend fun pendingLink(): PendingLink?
    suspend fun sync(forced: Boolean): SyncResult
    suspend fun heartbeat(): Boolean
    suspend fun accountInfo(): AccountInfo
    suspend fun devices(): List<Device>
    suspend fun revokeDevice(id: String)
    suspend fun disconnectPreview(): DisconnectPreview
    suspend fun disconnect(preview: DisconnectPreview): DisconnectResult
    suspend fun dismissWall()

    suspend fun phones(): List<Phone>
    suspend fun setPhoneCodes(phoneId: String, selection: PhoneSelection)
    suspend fun changePhoneCodes(phoneId: String, add: List<String>, remove: List<String>)
    suspend fun setPhonePin(phoneId: String, pin: String, accountPassword: String)
    suspend fun revealPhonePin(phoneId: String, accountPassword: String): String

    suspend fun setAnalyticsEnabled(enabled: Boolean)
    fun showScreen(screen: AnalyticsScreen)
    fun track(event: AnalyticsEvent, data: Map<String, Long> = emptyMap())
    suspend fun sendUsage(appOpened: Boolean)

    fun installId(): String
}
