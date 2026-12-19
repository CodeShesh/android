package net.shesh.android.core

import javax.crypto.Cipher

enum class OtpAlgorithm { SHA1, SHA256, SHA512 }

data class Code(
    val id: String,
    val label: String,
    val account: String,
    val logo: String?,
    val algorithm: OtpAlgorithm,
    val digits: Int,
    val period: Int,
    val folderIds: List<String>,
    val collectionIds: List<String>,
    val isShared: Boolean,
    val sharedBy: String?,
    val onAccount: Boolean,
    val syncErrorCode: String?,
    val serverId: String? = null,
)

data class CodeValue(val current: String, val next: String, val secondsLeft: Int, val period: Int)

data class Folder(val id: String, val name: String)

data class OrgCollection(val id: String, val name: String)

data class CodeDraft(
    val label: String,
    val account: String,
    val secret: String,
    val algorithm: OtpAlgorithm,
    val digits: Int,
    val period: Int,
    val logo: String?,
    val folderIds: List<String>,
)

data class OtpLink(
    val label: String,
    val account: String,
    val secret: String,
    val algorithm: OtpAlgorithm,
    val digits: Int,
    val period: Int,
)

enum class CodesLock { NONE, NEEDS_CONNECTION, ACCOUNT_NOT_ACTIVE }

data class Quota(val used: Int, val max: Int, val left: Int = (max - used).coerceAtLeast(0))

data class VaultSnapshot(
    val codes: List<Code>,
    val folders: List<Folder>,
    val collections: List<OrgCollection>,
    val codesLock: CodesLock,
    val quota: Quota?,
)

enum class VaultState { NO_VAULT, LOCKED, UNLOCKED }

enum class ShortcutState { OFF, ON, INVALIDATED }

data class LinkInfo(
    val email: String,
    val organization: String?,
    val language: String?,
    val needsReauth: Boolean,
    val lastSyncAt: Long?,
    val serverUrl: String? = null,
)

data class PendingLink(val connectUrl: String, val serverUrl: String, val startedAt: Long)

data class SyncResult(val pulled: Int, val pushed: Int, val deleted: Int, val errors: List<String>, val skipped: Boolean, val offline: Boolean)

data class AccountUnlinked(val codesRemoved: Int, val foldersRemoved: Int, val codesKept: Int)

enum class SyncStatus { IDLE, SYNCING, SYNCED, OFFLINE, ERROR }

sealed interface LinkProgress {
    data object Waiting : LinkProgress
    data object Approved : LinkProgress
}

sealed interface PhoneSelection {
    data object All : PhoneSelection
    data object None : PhoneSelection
    data class Chosen(val codeIds: List<String>) : PhoneSelection
}

data class PolicyStatus(
    val organization: String,
    val requireServerCheck: Boolean,
    val offlineGraceHours: Int,
    val graceLeftHours: Int?,
    val lastServerCheck: Long?,
    val forbidExport: Boolean,
    val autoLockCeilingMinutes: Int?,
    val requireAccountLink: Boolean,
    val failClosed: Boolean,
)

data class Phone(
    val id: String,
    val number: String,
    val isPrimary: Boolean,
    val hasPin: Boolean,
    val isVerified: Boolean,
    val isDisabled: Boolean,
    val codeIds: List<String>?,
    val codesNotOnThisPhone: List<String> = emptyList(),
)

data class AccountInfo(
    val email: String,
    val organization: String?,
    val codesUsed: Int,
    val codesMax: Int?,
    val phonesUsed: Int,
    val phonesMax: Int?,
)

data class Device(
    val id: String,
    val name: String?,
    val appVersion: String?,
    val lastSeenAt: Long?,
    val isThisDevice: Boolean,
)

data class DisconnectCode(val label: String, val account: String?)

data class DisconnectPreview(
    val id: Long,
    val pendingChanges: Int,
    val deletedCount: Int,
    val keptCount: Int,
    val deleted: List<DisconnectCode>,
    val kept: List<DisconnectCode>,
)

sealed interface DisconnectResult {
    data class Disconnected(val serverReached: Boolean) : DisconnectResult
    data class Changed(val preview: DisconnectPreview) : DisconnectResult
}

enum class BulkAction { DELETE, ADD_TO_FOLDER, CLEAR_FOLDERS, ASSIGN_PHONE, UNASSIGN_PHONE }

data class BulkPreview(
    val action: BulkAction,
    val changed: Int,
    val sharedSkipped: Int,
    val syncedToTrash: Int,
    val localDeletedForGood: Int,
    val notOnAccountSkipped: Int,
)

data class BulkResult(val action: BulkAction, val done: Int, val skipped: Int)

enum class ImportSource { GOOGLE, AEGIS, ENTE, TWOFAS, ANDOTP, BITWARDEN, RAIVO, LASTPASS, SHESH, PLAIN }

data class ImportItem(
    val index: Int,
    val label: String,
    val account: String,
    val maskedSecret: String,
    val tags: List<String>,
)

abstract class ImportBatch

data class ImportPreview(
    val items: List<ImportItem>,
    val skippedUnsupported: Int,
    val needsPassword: Boolean,
    val batch: ImportBatch? = null,
)

data class ImportResult(val imported: Int, val skipped: Int, val skippedOverQuota: Int, val foldersCreated: Int)

sealed interface QrScan {
    data class OneCode(val link: OtpLink) : QrScan
    data class SeveralCodes(val preview: ImportPreview) : QrScan
}

enum class ExportFormat { AEGIS_ENCRYPTED, JSON, CSV, URI }

class ExportFile(val fileName: String, val mimeType: String, val bytes: ByteArray, val generation: Long)

data class SecuritySettings(
    val autoLockMinutes: Int?,
    val autoLockChoices: List<Int?>,
)

sealed interface Reauth {
    class Password(val password: String) : Reauth
    class Shortcut(val cipher: Cipher) : Reauth
}

enum class AppWall { NONE, UPDATE_REQUIRED, UNLINKED_BY_SERVER }

class CoreException(val code: String) : Exception(code)
