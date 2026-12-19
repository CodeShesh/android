package net.shesh.android.core.ffi

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.AccountUnlinked
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.AnalyticsFields
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.core.AppWall
import net.shesh.android.core.BulkAction
import net.shesh.android.core.BulkPreview
import net.shesh.android.core.BulkResult
import net.shesh.android.core.Code
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CodeValue
import net.shesh.android.core.CodesLock
import net.shesh.android.core.CoreException
import net.shesh.android.core.Device
import net.shesh.android.core.DisconnectCode
import net.shesh.android.core.DisconnectPreview
import net.shesh.android.core.DisconnectResult
import net.shesh.android.core.ExportFile
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.Folder
import net.shesh.android.core.ImportBatch
import net.shesh.android.core.ImportItem
import net.shesh.android.core.ImportPreview
import net.shesh.android.core.ImportResult
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.LinkProgress
import net.shesh.android.core.PendingLink
import net.shesh.android.core.PhoneSelection
import net.shesh.android.core.SyncResult
import net.shesh.android.core.OrgCollection
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.OtpLink
import net.shesh.android.core.Phone
import net.shesh.android.core.PolicyStatus
import net.shesh.android.core.QrScan
import net.shesh.android.core.Quota
import net.shesh.android.core.Reauth
import net.shesh.android.core.SecuritySettings
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.core.SyncStatus
import net.shesh.android.core.VaultSnapshot
import net.shesh.android.core.VaultState
import net.shesh.android.navigation.PlatformKeys
import net.shesh.android.core.shortcut.ShortcutKeys
import net.shesh.android.core.shortcut.ShortcutUnusableException
import uniffi.shesh_core.CredentialInput
import uniffi.shesh_core.CredentialPatch
import uniffi.shesh_core.DataDto
import uniffi.shesh_core.DisconnectCodeDto
import uniffi.shesh_core.DisconnectOutcome
import uniffi.shesh_core.DisconnectPreviewDto
import uniffi.shesh_core.HostConfig
import uniffi.shesh_core.Http
import uniffi.shesh_core.ImportItemDto
import uniffi.shesh_core.ImportParseDto
import uniffi.shesh_core.LinkStatusDto
import uniffi.shesh_core.PolicyStatusDto
import uniffi.shesh_ffi.Core
import uniffi.shesh_core.CoreException as FfiCoreException
import uniffi.shesh_core.InternalException as CoreInternalException
import uniffi.shesh_core.Reauth as FfiReauth
import uniffi.shesh_ffi.InternalException as FfiInternalException

class FfiCore(
    config: HostConfig,
    private val shortcutKeys: ShortcutKeys,
    private val newHost: () -> HttpHost,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : SheshCore {
    private val vaultExecutor: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, VAULT_THREAD) }
    private val vault = vaultExecutor.asCoroutineDispatcher()
    private val network: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, NETWORK_THREAD) }
    private val analyticsExecutor: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, ANALYTICS_THREAD) }
    private val analytics = analyticsExecutor.asCoroutineDispatcher()
    private val core = Core(config)
    @Volatile private var screen = AnalyticsScreen.FIRSTRUN
    private val installId: String = runCatching { core.installState().installId }.getOrDefault("")

    private val _vaultState = MutableStateFlow(VaultState.NO_VAULT)
    private val _snapshot = MutableStateFlow<VaultSnapshot?>(null)
    private val _link = MutableStateFlow<LinkInfo?>(null)
    private val _policy = MutableStateFlow<PolicyStatus?>(null)
    private val _wall = MutableStateFlow(AppWall.NONE)
    private val _shortcut = MutableStateFlow(if (shortcutKeys.isEnabled()) ShortcutState.ON else ShortcutState.OFF)
    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    private val _accountUnlinked = MutableStateFlow<AccountUnlinked?>(null)
    private val _analyticsEnabled = MutableStateFlow(analyticsOn())
    private val _localChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val unseenByPhone = ConcurrentHashMap<String, List<String>>()
    private val previews = ConcurrentHashMap<Long, DisconnectPreviewDto>()
    private val previewIds = AtomicLong()
    @Volatile private var accessEpoch = 0L
    private var lastGeneration: Long? = null
    private var lastCodesLock = CodesLock.NONE

    override val vaultState: StateFlow<VaultState> = _vaultState.asStateFlow()
    override val snapshot: StateFlow<VaultSnapshot?> = _snapshot.asStateFlow()
    override val link: StateFlow<LinkInfo?> = _link.asStateFlow()
    override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()
    override val policy: StateFlow<PolicyStatus?> = _policy.asStateFlow()
    override val wall: StateFlow<AppWall> = _wall.asStateFlow()
    override val shortcut: StateFlow<ShortcutState> = _shortcut.asStateFlow()
    override val analyticsEnabled: StateFlow<Boolean> = _analyticsEnabled.asStateFlow()
    override val accountUnlinked: StateFlow<AccountUnlinked?> = _accountUnlinked.asStateFlow()
    override val localChanges: Flow<Unit> = _localChanges.asSharedFlow()

    init {
        refresh()
    }

    override suspend fun createVault(masterPassword: String) = write { vaultCreate(masterPassword) }.also { track(AnalyticsEvent.VAULT_CREATED) }

    override suspend fun unlock(masterPassword: String) = write { vaultUnlock(masterPassword) }

    override suspend fun shortcutCipher(): Cipher = withContext(vault) {
        try {
            shortcutKeys.cipherForUnwrap()
        } catch (_: ShortcutUnusableException) {
            throw shortcutUnusable()
        }
    }

    override suspend fun unlockWithShortcut(cipher: Cipher) = withContext(vault + NonCancellable) {
        try {
            withVaultKey(cipher) { key -> core.vaultUnlockWithKey(key) }
        } finally {
            refresh()
        }
    }

    override suspend fun lock() = write { vaultLock() }

    override suspend fun changeMasterPassword(current: String, new: String) = withContext(vault + NonCancellable) {
        try {
            mapped { core.changeMasterPassword(FfiReauth.Password(current), new) }
        } finally {
            refresh()
            if (_shortcut.value == ShortcutState.ON && _vaultState.value == VaultState.UNLOCKED) rewrapShortcut()
        }
    }

    override suspend fun setShortcutEnabled(enabled: Boolean) = withContext(vault + NonCancellable) {
        if (!enabled) {
            shortcutKeys.clear()
            _shortcut.value = ShortcutState.OFF
            return@withContext
        }
        val key = mapped { core.vaultKey() }
        try {
            shortcutKeys.enable(key)
            _shortcut.value = ShortcutState.ON
        } catch (_: ShortcutUnusableException) {
            shortcutKeys.clear()
            throw CoreException(SHORTCUT_UNAVAILABLE)
        } finally {
            key.fill(0)
        }
    }

    override suspend fun isCurrent(generation: Long): Boolean = withContext(vault) {
        _vaultState.value == VaultState.UNLOCKED && accessEpoch == generation && isCurrentGeneration(lastGeneration ?: -1)
    }

    override suspend fun codeValues(): Map<String, CodeValue> = withContext(vault) {
        val codes = try {
            core.codesNow()
        } catch (_: FfiCoreException) {
            return@withContext emptyMap()
        }
        codes.associate { it.id to CodeValue(it.code, it.nextCode, it.secondsRemaining.toInt(), it.period.toInt()) }
    }

    override suspend fun addCode(draft: CodeDraft): Code {
        val id = userWrite {
            credentialAdd(
                CredentialInput(
                    label = draft.label,
                    account = draft.account.ifBlank { null },
                    secretBase32 = draft.secret,
                    algorithm = draft.algorithm.name,
                    digits = draft.digits.toUInt(),
                    period = draft.period.toULong(),
                    folderIds = draft.folderIds,
                    logo = draft.logo,
                ),
            )
        }
        return _snapshot.value?.codes?.firstOrNull { it.id == id } ?: throw CoreException(NOT_FOUND)
    }

    override suspend fun updateCode(id: String, draft: CodeDraft) {
        val shared = _snapshot.value?.codes?.firstOrNull { it.id == id }?.isShared == true
        val patch = if (shared) {
            CredentialPatch(null, null, null, null, null, null, draft.folderIds, null)
        } else {
            CredentialPatch(
                label = draft.label,
                account = draft.account,
                secretBase32 = draft.secret.ifBlank { null },
                algorithm = draft.algorithm.name,
                digits = draft.digits.toUInt(),
                period = draft.period.toULong(),
                folderIds = draft.folderIds,
                logo = draft.logo.orEmpty(),
            )
        }
        userWrite { credentialUpdate(id, patch) }
    }

    override suspend fun deleteCode(id: String) = userWrite { credentialDelete(id) }

    override suspend fun revealSecret(id: String, reauth: Reauth): String = withContext(vault) {
        val generation = mapped { core.unlockGeneration() }
        val secret = withReauth(reauth) { core.credentialReveal(id, it) }
        if (mapped { core.unlockGeneration() } != generation) throw CoreException(LOCKED)
        secret
    }

    override suspend fun parseOtpLink(link: String): OtpLink = withContext(vault) {
        val fields = mapped { core.otpauthLinkFields(link) } ?: throw CoreException(INVALID_LINK)
        OtpLink(fields.label, fields.account, fields.secretBase32, algorithmOf(fields.algorithm), fields.digits.toInt(), fields.period.toInt())
    }

    override suspend fun scanQr(image: ByteArray, fileName: String): QrScan = withContext(vault) {
        val parsed = mapped { core.importParseBytes(image, fileName) }
        val items = parsed.items
        when {
            items.isEmpty() && parsed.skipped > 0u -> throw CoreException(UNSUPPORTED_OTP_TYPE)
            items.isEmpty() -> throw CoreException(PlatformKeys.QR_DECODE_FAILED)
            items.size == 1 && parsed.skipped == 0u -> items.single().let {
                QrScan.OneCode(OtpLink(it.label, it.account.orEmpty(), it.secretBase32, algorithmOf(it.algorithm), it.digits?.toInt() ?: DEFAULT_DIGITS, it.period?.toInt() ?: DEFAULT_PERIOD))
            }.also { track(AnalyticsEvent.QR_SCANNED) }
            else -> QrScan.SeveralCodes(hold(parsed))
        }
    }

    override suspend fun bulkPreview(action: BulkAction, ids: List<String>, targetId: String?): BulkPreview {
        val selected = _snapshot.value?.codes.orEmpty().filter { it.id in ids }
        return when (action) {
            BulkAction.DELETE -> {
                val own = selected.filterNot { it.isShared }
                BulkPreview(action, own.size, selected.size - own.size, own.count { it.onAccount }, own.count { !it.onAccount }, 0)
            }
            BulkAction.ADD_TO_FOLDER, BulkAction.CLEAR_FOLDERS -> BulkPreview(action, selected.size, 0, 0, 0, 0)
            BulkAction.ASSIGN_PHONE, BulkAction.UNASSIGN_PHONE -> {
                val assignable = selected.count { it.serverId != null }
                BulkPreview(action, assignable, 0, 0, 0, selected.size - assignable)
            }
        }
    }

    override suspend fun bulkApply(action: BulkAction, ids: List<String>, targetId: String?): BulkResult {
        if (action == BulkAction.ASSIGN_PHONE || action == BulkAction.UNASSIGN_PHONE) return bulkPhone(action, ids, targetId)
        val preview = bulkPreview(action, ids, targetId)
        val done = userWrite {
            when (action) {
                BulkAction.DELETE -> credentialsBulkDelete(ids)
                BulkAction.ADD_TO_FOLDER -> credentialsBulkFolder(ids, targetId ?: throw CoreException(NOT_FOUND))
                else -> credentialsBulkFolder(ids, null)
            }
        }.toInt()
        return BulkResult(action, done, preview.sharedSkipped)
    }

    private suspend fun bulkPhone(action: BulkAction, ids: List<String>, phoneId: String?): BulkResult {
        val phone = phones().firstOrNull { it.id == phoneId } ?: throw CoreException(NOT_FOUND)
        val accountCodes = _snapshot.value?.codes.orEmpty().filter { it.serverId != null }.map { it.id }
        val assignable = ids.filter { it in accountCodes }
        val current = phone.codeIds
        val selection = when {
            action == BulkAction.UNASSIGN_PHONE -> PhoneSelection.Chosen((current ?: accountCodes) - assignable.toSet())
            current == null -> null
            else -> PhoneSelection.Chosen((current + assignable).distinct())
        }
        if (selection != null) setPhoneCodes(phone.id, selection)
        return BulkResult(action, assignable.size, ids.size - assignable.size)
    }

    override suspend fun addFolder(name: String): Folder {
        val id = userWrite { folderAdd(name) }
        return _snapshot.value?.folders?.firstOrNull { it.id == id } ?: Folder(id, name.trim())
    }

    override suspend fun renameFolder(id: String, name: String) = userWrite { folderRename(id, name) }

    override suspend fun deleteFolder(id: String) = userWrite { folderDelete(id) }

    override suspend fun importPreview(content: ByteArray, fileName: String, password: String?): ImportPreview = withContext(vault) {
        val parsed = try {
            if (password != null) core.importParseEncrypted(content, password) else core.importParseBytes(content, fileName)
        } catch (e: FfiCoreException.Failed) {
            if (e.code == IMPORT_PASSWORD_REQUIRED) return@withContext ImportPreview(emptyList(), 0, needsPassword = true)
            throw CoreException(e.code)
        } catch (e: Exception) {
            throw coreErrorOf(e)
        }
        hold(parsed)
    }

    override suspend fun importApply(batch: ImportBatch, selected: List<Int>, skipDuplicates: Boolean): ImportResult = withContext(vault + NonCancellable) {
        val pending = batch as? PendingImport ?: throw CoreException(LOCKED)
        if (!isCurrentGeneration(pending.generation)) throw CoreException(LOCKED)
        val items = selected.distinct().sorted().mapNotNull { pending.items.getOrNull(it) }
        try {
            val result = mapped { core.vaultImport(items, skipDuplicates) }
            _localChanges.tryEmit(Unit)
            track(AnalyticsEvent.CODES_IMPORTED, mapOf(AnalyticsFields.COUNT to result.imported.toLong()))
            ImportResult(result.imported.toInt(), result.skipped.toInt(), result.limitSkipped.toInt(), result.foldersCreated.toInt())
        } finally {
            refresh()
        }
    }

    override suspend fun export(format: ExportFormat, filePassword: String?, reauth: Reauth): ExportFile = withContext(vault) {
        val generation = accessEpoch
        val (name, extension, mime) = when (format) {
            ExportFormat.AEGIS_ENCRYPTED -> Triple(FORMAT_AEGIS_ENCRYPTED, EXT_JSON, MIME_JSON)
            ExportFormat.JSON -> Triple(FORMAT_JSON, EXT_JSON, MIME_JSON)
            ExportFormat.CSV -> Triple(FORMAT_CSV, EXT_CSV, MIME_CSV)
            ExportFormat.URI -> Triple(FORMAT_URI, EXT_TXT, MIME_TEXT)
        }
        val dto = withReauth(reauth) { core.vaultExport(it, name, filePassword) }
        val date = Instant.ofEpochMilli(clock()).atZone(zone).toLocalDate()
        ExportFile("$EXPORT_PREFIX$date.$extension", mime, dto.content, generation)
    }

    override suspend fun securitySettings(): SecuritySettings = withContext(vault) {
        val autolock = mapped { core.autolockGet() }
        val ceiling = autolock.ceiling?.toInt()
        val effective = autolock.minutes.toInt().takeIf { it > 0 }
        val choices = buildList<Int?> {
            AUTO_LOCK_CHOICES.filter { ceiling == null || it <= ceiling }.forEach { add(it) }
            if (effective != null && effective !in this) add(effective)
            if (ceiling == null) add(null)
        }.sortedWith(compareBy(nullsLast()) { it })
        SecuritySettings(effective, choices)
    }

    override suspend fun setAutoLock(minutes: Int?) = write { autolockSet((minutes ?: 0).toLong()) }.let { }

    override suspend fun activityPing() = withContext(vault) { mapped { core.activityPing() } }

    override suspend fun autoLockTick() = withContext(vault) {
        if (mapped { core.autolockTick() }) refresh()
    }

    override suspend fun linkStart(serverUrl: String?): String = online { linkStart(it, serverUrl) }.connectUrl

    override suspend fun linkPoll(): LinkProgress {
        if (!online { linkPoll(it) }.connected) return LinkProgress.Waiting
        online { linkFinalize(it) }
        track(AnalyticsEvent.ACCOUNT_LINKED)
        return LinkProgress.Approved
    }

    override suspend fun linkCancel() = write { linkCancel() }

    override suspend fun pendingLink(): PendingLink? = withContext(vault) {
        mapped { core.pendingLink() }?.let { PendingLink(it.connectUrl, it.serverUrl, it.startedAt * MILLIS) }
    }

    override suspend fun sync(forced: Boolean): SyncResult {
        val before = _syncStatus.value.takeUnless { it == SyncStatus.SYNCING } ?: SyncStatus.IDLE
        _syncStatus.value = SyncStatus.SYNCING
        val report = try {
            online { syncNow(it, forced) }
        } catch (e: CoreException) {
            _syncStatus.value = if (e.code == NETWORK_ERROR) SyncStatus.OFFLINE else SyncStatus.ERROR
            throw e
        } catch (e: Throwable) {
            _syncStatus.value = before
            throw e
        }
        _syncStatus.value = when {
            report.skipped -> before
            report.offline -> SyncStatus.OFFLINE
            report.errors.isNotEmpty() -> SyncStatus.ERROR
            else -> SyncStatus.SYNCED
        }
        if (_syncStatus.value == SyncStatus.SYNCED && !report.skipped) {
            track(
                AnalyticsEvent.SYNC_COMPLETED,
                mapOf(
                    AnalyticsFields.PULLED to report.pulled.toLong(),
                    AnalyticsFields.PUSHED to report.pushed.toLong(),
                    AnalyticsFields.DELETED to report.deleted.toLong(),
                ),
            )
        }
        return SyncResult(report.pulled.toInt(), report.pushed.toInt(), report.deleted.toInt(), report.errors, report.skipped, report.offline)
    }

    override suspend fun heartbeat(): Boolean = online { heartbeatTick(it) }

    override suspend fun accountInfo(): AccountInfo {
        val account = AccountJsonFormat.account(online { accountInfo(it) })
        val phonesUsed = phones().size
        val status = withContext(vault) { mapped { core.linkStatus() } }
        return AccountInfo(
            email = account.email.ifBlank { _link.value?.email.orEmpty() },
            organization = account.organization ?: _policy.value?.organization,
            codesUsed = status.credentialsUsed.toInt(),
            codesMax = account.maxCodes ?: quotaOf(status)?.max,
            phonesUsed = phonesUsed,
            phonesMax = account.maxPhones,
        )
    }

    override suspend fun devices(): List<Device> = online { devicesList(it) }.map {
        Device(it.id, it.name?.ifBlank { null }, it.appVersion?.ifBlank { null }, it.lastSeenAt?.let(::epochMillisOf), it.isThisDevice)
    }

    override suspend fun revokeDevice(id: String) = online { deviceRevoke(it, id) }

    override suspend fun disconnectPreview(): DisconnectPreview = previewOf(withContext(vault) { mapped { core.disconnectPreview() } })

    override suspend fun disconnect(preview: DisconnectPreview): DisconnectResult {
        val accepted = previews.remove(preview.id) ?: return DisconnectResult.Changed(disconnectPreview())
        return when (val outcome = online { disconnect(it, accepted) }) {
            is DisconnectOutcome.Disconnected -> {
                unseenByPhone.clear()
                DisconnectResult.Disconnected(serverReached = !outcome.serverUnreachable)
            }
            is DisconnectOutcome.DisconnectChanged -> DisconnectResult.Changed(previewOf(outcome.preview))
        }
    }

    private fun previewOf(dto: DisconnectPreviewDto): DisconnectPreview {
        previews.clear()
        val id = previewIds.incrementAndGet()
        previews[id] = dto
        return DisconnectPreview(
            id = id,
            pendingChanges = dto.pendingChanges.toInt(),
            deletedCount = dto.deletedCount.toInt(),
            keptCount = dto.keptCount.toInt(),
            deleted = dto.deleted.mapNotNull(::disconnectCodeOf),
            kept = dto.kept.mapNotNull(::disconnectCodeOf),
        )
    }

    private fun disconnectCodeOf(code: DisconnectCodeDto): DisconnectCode? =
        code.label.takeIf { it.isNotBlank() }?.let { DisconnectCode(it, code.account?.ifBlank { null }) }

    override suspend fun dismissWall() = withContext(vault) {
        _accountUnlinked.value = null
        refresh()
    }

    override suspend fun phones(): List<Phone> {
        val listed = AccountJsonFormat.phones(online { phonesList(it) })
        val localByServerId = _snapshot.value?.codes.orEmpty().mapNotNull { code -> code.serverId?.let { it to code.id } }.toMap()
        val views = listed.map { PhoneCodeIds.view(it, localByServerId) }
        unseenByPhone.clear()
        views.forEach { unseenByPhone[it.phone.id] = it.unseenServerIds }
        return views.map { it.phone }
    }

    override suspend fun setPhoneCodes(phoneId: String, selection: PhoneSelection) {
        if (selection is PhoneSelection.Chosen && !unseenByPhone.containsKey(phoneId)) phones()
        val serverIdByLocal = _snapshot.value?.codes.orEmpty().mapNotNull { code -> code.serverId?.let { code.id to it } }.toMap()
        val csv = PhoneCodeIds.csv(selection, serverIdByLocal, unseenByPhone[phoneId].orEmpty())
        online { phoneSetCredentials(it, phoneId, csv) }
    }

    override suspend fun setPhonePin(phoneId: String, pin: String, accountPassword: String) {
        online { phoneUpdatePin(it, phoneId, pin, accountPassword) }
    }

    override suspend fun revealPhonePin(phoneId: String, accountPassword: String): String =
        AccountJsonFormat.pin(online { phoneRevealPin(it, phoneId, accountPassword) })

    override suspend fun setAnalyticsEnabled(enabled: Boolean) = withContext(Dispatchers.IO + NonCancellable) {
        try {
            mapped { core.analyticsSetEnabled(enabled) }
        } finally {
            _analyticsEnabled.value = analyticsOn()
        }
    }

    override fun showScreen(screen: AnalyticsScreen) {
        this.screen = screen
    }

    override fun track(event: AnalyticsEvent, data: Map<String, Long>) {
        val shown = screen
        analyticsExecutor.execute { quietly { core.analyticsTrack(event.key, data.mapValues { it.value.coerceAtLeast(0).toULong() }, shown.key) } }
    }

    override suspend fun sendUsage(appOpened: Boolean) = withContext(analytics) {
        quietly { core.fetchConfig(newHost()) }
        if (appOpened) quietly { core.analyticsTrack(AnalyticsEvent.APP_OPENED.key, emptyMap(), screen.key) }
        quietly { core.analyticsFlush(newHost()) }
    }

    private fun analyticsOn(): Boolean = runCatching { core.analyticsEnabled() }.getOrDefault(false)

    private inline fun quietly(block: () -> Unit) {
        try {
            block()
        } catch (_: Exception) {
        }
    }

    override fun installId(): String = installId

    private suspend fun <T> write(block: Core.() -> T): T = withContext(vault + NonCancellable) {
        try {
            mapped { core.block() }
        } finally {
            refresh()
        }
    }

    private suspend fun <T> userWrite(block: Core.() -> T): T = write(block).also { _localChanges.tryEmit(Unit) }

    private suspend fun <T> online(block: Core.(Http) -> T): T {
        val host = newHost()
        val cancelled = AtomicBoolean(false)
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation {
                cancelled.set(true)
                host.cancel()
            }
            network.execute {
                if (cancelled.get()) return@execute
                val result = runCatching { mapped { core.block(host) } }
                vaultExecutor.execute {
                    takeAccountUnlinked()
                    refresh()
                    continuation.resumeWith(result)
                }
            }
        }
    }

    private fun takeAccountUnlinked() {
        val taken = runCatching { core.takeAccountUnlinked() }.getOrNull() ?: return
        _accountUnlinked.value = AccountUnlinked(taken.credentialsRemoved.toInt(), taken.foldersRemoved.toInt(), taken.credentialsKept.toInt())
        unseenByPhone.clear()
        accessEpoch++
    }

    private fun <T> withReauth(reauth: Reauth, block: (FfiReauth) -> T): T = when (reauth) {
        is Reauth.Password -> mapped { block(FfiReauth.Password(reauth.password)) }
        is Reauth.Shortcut -> withVaultKey(reauth.cipher) { key -> block(FfiReauth.Key(key)) }
    }

    private fun <T> withVaultKey(cipher: Cipher, block: (ByteArray) -> T): T {
        val key = try {
            shortcutKeys.unwrap(cipher)
        } catch (_: ShortcutUnusableException) {
            throw shortcutUnusable()
        }
        try {
            return mapped { block(key) }
        } catch (e: CoreException) {
            if (e.code == WRONG_PASSWORD) throw shortcutUnusable()
            throw e
        } finally {
            key.fill(0)
        }
    }

    private fun rewrapShortcut() {
        val key = try {
            core.vaultKey()
        } catch (_: FfiCoreException) {
            return
        }
        try {
            shortcutKeys.rewrap(key)
        } catch (_: ShortcutUnusableException) {
            shortcutKeys.clear()
            _shortcut.value = ShortcutState.INVALIDATED
        } finally {
            key.fill(0)
        }
    }

    private fun shortcutUnusable(): CoreException {
        shortcutKeys.clear()
        _shortcut.value = ShortcutState.INVALIDATED
        return CoreException(SHORTCUT_UNUSABLE)
    }

    private fun hold(parsed: ImportParseDto): ImportPreview =
        ImportPreview(
            items = parsed.items.mapIndexed { index, item -> ImportItem(index, item.label, item.account.orEmpty(), MASKED_SECRET, item.tags) },
            skippedUnsupported = parsed.skipped.toInt(),
            needsPassword = false,
            batch = PendingImport(parsed.items, runCatching { core.unlockGeneration().toLong() }.getOrDefault(-1)),
        )

    private fun isCurrentGeneration(generation: Long): Boolean =
        runCatching { core.unlockGeneration().toLong() == generation }.getOrDefault(false)

    private fun refresh() {
        try {
            val status = core.vaultStatus()
            val state = when {
                !status.exists -> VaultState.NO_VAULT
                status.unlocked -> VaultState.UNLOCKED
                else -> VaultState.LOCKED
            }
            val policy = core.policyStatus()
            val link = runCatching { core.linkStatus() }.getOrNull()?.takeIf { it.linked }
            _policy.value = policyOf(policy)
            _wall.value = when {
                policy.updateRequired -> AppWall.UPDATE_REQUIRED
                _accountUnlinked.value != null -> AppWall.UNLINKED_BY_SERVER
                else -> AppWall.NONE
            }
            _link.value = link?.let { LinkInfo(it.email.orEmpty(), policy.orgName.ifBlank { null }, it.language, it.needsReauth, it.lastSyncAt?.times(MILLIS), it.serverUrl) }
            val snapshot = if (state == VaultState.UNLOCKED) snapshotOf(core.listData(), policy, link) else null
            trackAccess(if (state == VaultState.UNLOCKED) core.unlockGeneration().toLong() else null, snapshot?.codesLock ?: CodesLock.NONE)
            _snapshot.value = snapshot
            val was = _vaultState.value
            _vaultState.value = state
            if (was == VaultState.UNLOCKED && state == VaultState.LOCKED) track(AnalyticsEvent.APP_LOCKED)
        } catch (_: FfiCoreException) {
            return
        } catch (_: CoreInternalException) {
            return
        } catch (_: FfiInternalException) {
            return
        }
    }

    private fun trackAccess(generation: Long?, codesLock: CodesLock) {
        if (generation != lastGeneration) {
            lastGeneration = generation
            accessEpoch++
        }
        if (codesLock != CodesLock.NONE && lastCodesLock == CodesLock.NONE) accessEpoch++
        lastCodesLock = codesLock
    }

    private fun quotaOf(link: LinkStatusDto): Quota? {
        val used = link.credentialsUsed.toInt()
        val room = link.credentialRoom?.toInt()
        val max = link.planMaxCredentials?.toInt() ?: room?.let { used + it } ?: return null
        return Quota(used, max, room ?: (max - used).coerceAtLeast(0))
    }

    private fun epochMillisOf(text: String): Long? =
        runCatching { OffsetDateTime.parse(text).toInstant() }
            .recoverCatching { LocalDateTime.parse(text).toInstant(ZoneOffset.UTC) }
            .getOrNull()?.toEpochMilli()

    private fun snapshotOf(data: DataDto, policy: PolicyStatusDto, link: LinkStatusDto?) = VaultSnapshot(
        codes = data.credentials.map {
            Code(
                id = it.id,
                label = it.label,
                account = it.account.orEmpty(),
                logo = it.logo,
                algorithm = algorithmOf(it.algorithm),
                digits = it.digits.toInt(),
                period = it.period.toInt(),
                folderIds = it.folderIds,
                collectionIds = it.collectionIds,
                isShared = it.isShared,
                sharedBy = it.sharedBy,
                onAccount = it.serverId != null,
                syncErrorCode = it.rejected.firstOrNull()?.code,
                serverId = it.serverId,
            )
        },
        folders = data.folders.map { Folder(it.id, it.name) },
        collections = data.collections.map { OrgCollection(it.id, it.name) },
        codesLock = when {
            !policy.codesLocked -> CodesLock.NONE
            policy.serverDenied -> CodesLock.ACCOUNT_NOT_ACTIVE
            else -> CodesLock.NEEDS_CONNECTION
        },
        quota = link?.let(::quotaOf),
    )

    private fun policyOf(policy: PolicyStatusDto): PolicyStatus? {
        if (!policy.managed) return null
        val graceHours = policy.offlineGraceHours?.toInt()
        val graceLeft = if (policy.requireServerCheck && graceHours != null) {
            policy.lastServerCheck?.let { last -> ((last + graceHours * SECONDS_PER_HOUR - clock() / MILLIS) / SECONDS_PER_HOUR).coerceAtLeast(0).toInt() }
        } else {
            null
        }
        return PolicyStatus(
            organization = policy.orgName,
            requireServerCheck = policy.requireServerCheck,
            offlineGraceHours = graceHours ?: 0,
            graceLeftHours = graceLeft,
            lastServerCheck = policy.lastServerCheck?.times(MILLIS),
            forbidExport = policy.forbidExport,
            autoLockCeilingMinutes = policy.maxAutolockMinutes?.toInt(),
            requireAccountLink = policy.requireAccountLink,
            failClosed = policy.failClosed,
        )
    }

    private class PendingImport(val items: List<ImportItemDto>, val generation: Long) : ImportBatch()

    companion object {
        const val VAULT_THREAD = "shesh-core-vault"
        const val NETWORK_THREAD = "shesh-core-network"
        const val ANALYTICS_THREAD = "shesh-core-analytics"
        const val SHORTCUT_UNUSABLE = "shortcut_unusable"
        const val SHORTCUT_UNAVAILABLE = "shortcut_unavailable"
        const val INTERNAL_ERROR = "internal_error"
        private const val WRONG_PASSWORD = "wrong_password"
        private const val NOT_FOUND = "not_found"
        private const val NETWORK_ERROR = "network_error"
        private const val LOCKED = "locked"
        private const val INVALID_LINK = "invalid_otpauth_link"
        private const val UNSUPPORTED_OTP_TYPE = "unsupported_otp_type"
        private const val IMPORT_PASSWORD_REQUIRED = "import_password_required"
        private const val FORMAT_AEGIS_ENCRYPTED = "aegis-encrypted"
        private const val FORMAT_JSON = "json"
        private const val FORMAT_CSV = "csv"
        private const val FORMAT_URI = "uri"
        private const val EXT_JSON = "json"
        private const val EXT_CSV = "csv"
        private const val EXT_TXT = "txt"
        private const val MIME_JSON = "application/json"
        private const val MIME_CSV = "text/csv"
        private const val MIME_TEXT = "text/plain"
        private const val EXPORT_PREFIX = "shesh-backup-"
        private const val MASKED_SECRET = "••••••••"
        private const val DEFAULT_DIGITS = 6
        private const val DEFAULT_PERIOD = 30
        private const val MILLIS = 1000L
        private const val SECONDS_PER_HOUR = 3600L
        private val AUTO_LOCK_CHOICES = listOf(1, 5, 15, 30)

        private fun algorithmOf(name: String?): OtpAlgorithm =
            OtpAlgorithm.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OtpAlgorithm.SHA1
    }
}

internal fun coreErrorOf(e: Throwable): Throwable = when (e) {
    is CoreException -> e
    is FfiCoreException.Failed -> CoreException(e.code)
    is CoreInternalException, is FfiInternalException -> CoreException(FfiCore.INTERNAL_ERROR)
    else -> e
}

internal inline fun <T> mapped(block: () -> T): T = try {
    block()
} catch (e: Exception) {
    throw coreErrorOf(e)
}
