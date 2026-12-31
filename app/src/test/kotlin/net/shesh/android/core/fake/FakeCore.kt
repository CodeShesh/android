package net.shesh.android.core.fake

import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.AccountUnlinked
import net.shesh.android.core.AnalyticsEvent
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
import net.shesh.android.core.OrgCollection
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.OtpLink
import net.shesh.android.core.PendingLink
import net.shesh.android.core.Phone
import net.shesh.android.core.PhoneSelection
import net.shesh.android.core.PolicyStatus
import net.shesh.android.core.QrScan
import net.shesh.android.core.Quota
import net.shesh.android.core.Reauth
import net.shesh.android.core.SecuritySettings
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.core.SyncResult
import net.shesh.android.core.SyncStatus
import net.shesh.android.core.VaultSnapshot
import net.shesh.android.core.VaultState

class FakeCore(
    private val clock: () -> Long = System::currentTimeMillis,
    private val latencyMillis: Long = 400,
) : SheshCore {

    private val random = SecureRandom()
    private val installId = UUID.randomUUID().toString()
    private var masterPassword: String? = null
    private var conditions = FakeConditions()
    private var codes = mutableListOf<Code>()
    private var folders = mutableListOf<Folder>()
    private var collections = listOf<OrgCollection>()
    private var phones = mutableListOf<Phone>()
    private var devices = mutableListOf<Device>()
    private var autoLockMinutes: Int? = 5
    private var generation = 0L
    private var linkWhileLocked: LinkInfo? = null
    private var pendingChanges = 0
    private var previewIds = 0L
    private var issuedPreview: Long? = null
    private var linkAttempt: Int = 0
    private var pending: PendingLink? = null
    private var expiredWhileAway = false
    var syncCalls: Int = 0
        private set
    var forcedSyncs: Int = 0
        private set
    var heartbeats: Int = 0
        private set
    var codeValuesWithheld: Boolean = false
    private val values = HashMap<Pair<String, Long>, String>()

    private val _vaultState = MutableStateFlow(VaultState.NO_VAULT)
    private val _snapshot = MutableStateFlow<VaultSnapshot?>(null)
    private val _link = MutableStateFlow<LinkInfo?>(null)
    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    private val _policy = MutableStateFlow<PolicyStatus?>(null)
    private val _wall = MutableStateFlow(AppWall.NONE)
    private val _shortcut = MutableStateFlow(ShortcutState.OFF)
    private val _crashReportWaiting = MutableStateFlow(false)
    private val _analyticsEnabled = MutableStateFlow(true)
    private val _accountUnlinked = MutableStateFlow<AccountUnlinked?>(null)
    private val _localChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override val vaultState: StateFlow<VaultState> = _vaultState.asStateFlow()
    override val snapshot: StateFlow<VaultSnapshot?> = _snapshot.asStateFlow()
    override val link: StateFlow<LinkInfo?> = _link.asStateFlow()
    override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()
    override val policy: StateFlow<PolicyStatus?> = _policy.asStateFlow()
    override val wall: StateFlow<AppWall> = _wall.asStateFlow()
    override val shortcut: StateFlow<ShortcutState> = _shortcut.asStateFlow()
    val crashReportWaiting: StateFlow<Boolean> = _crashReportWaiting.asStateFlow()
    override val analyticsEnabled: StateFlow<Boolean> = _analyticsEnabled.asStateFlow()
    override val accountUnlinked: StateFlow<AccountUnlinked?> = _accountUnlinked.asStateFlow()
    override val localChanges: Flow<Unit> = _localChanges.asSharedFlow()

    fun applyScenario(scenario: FakeScenario) {
        conditions = scenario.conditions
        pendingChanges = if (conditions.disconnect == DisconnectOutcome.PENDING_CHANGES) PENDING_CHANGES else 0
        seedDemo()
        _shortcut.value = when {
            conditions.shortcutInvalidated -> ShortcutState.INVALIDATED
            _shortcut.value == ShortcutState.INVALIDATED -> ShortcutState.OFF
            else -> _shortcut.value
        }
        _crashReportWaiting.value = conditions.crashReportWaiting
        _syncStatus.value = if (conditions.linked) syncOutcome() else SyncStatus.IDLE
        _accountUnlinked.value = null
        if (conditions.unlinkedByServer) unlinkByServer() else publish()
    }

    fun requireUpdate() {
        conditions = conditions.copy(updateRequired = true)
        generation++
        publish()
    }

    fun unlinkByServer() {
        _accountUnlinked.value = AccountUnlinked(codes.count { it.onAccount }, 0, codes.count { !it.onAccount })
        codes.removeAll { it.onAccount }
        collections = emptyList()
        generation++
        unlink()
    }

    private fun unlink() {
        conditions = conditions.copy(linked = false, organization = false, needsReauth = false, updateRequired = false)
        linkWhileLocked = null
        _syncStatus.value = SyncStatus.IDLE
        seedAccount()
        publish()
    }

    fun resolveCrashReport() {
        _crashReportWaiting.value = false
    }

    override suspend fun setAnalyticsEnabled(enabled: Boolean) {
        _analyticsEnabled.value = enabled
    }

    val tracked: MutableList<Pair<AnalyticsEvent, AnalyticsScreen>> = mutableListOf()
    var shownScreen: AnalyticsScreen = AnalyticsScreen.FIRSTRUN
        private set
    var usageSends: Int = 0
        private set

    override fun showScreen(screen: AnalyticsScreen) {
        shownScreen = screen
    }

    override fun track(event: AnalyticsEvent, data: Map<String, Long>) {
        tracked += event to shownScreen
    }

    override suspend fun sendUsage(appOpened: Boolean) {
        if (appOpened) track(AnalyticsEvent.APP_OPENED)
        usageSends++
    }

    override suspend fun createVault(masterPassword: String) {
        work()
        if (masterPassword.length < MIN_PASSWORD) throw CoreException("password_too_short")
        this.masterPassword = masterPassword
        seedDemo()
        generation++
        _vaultState.value = VaultState.UNLOCKED
        publish()
    }

    override suspend fun unlock(masterPassword: String) {
        work()
        if (masterPassword != this.masterPassword) throw CoreException("wrong_password")
        generation++
        _vaultState.value = VaultState.UNLOCKED
        publish()
    }

    override suspend fun shortcutCipher(): Cipher {
        if (_shortcut.value != ShortcutState.ON) throw CoreException("shortcut_unusable")
        return Cipher.getInstance(SHORTCUT_CIPHER)
    }

    override suspend fun unlockWithShortcut(cipher: Cipher) {
        work()
        if (_shortcut.value != ShortcutState.ON) throw CoreException("shortcut_unusable")
        generation++
        _vaultState.value = VaultState.UNLOCKED
        publish()
    }

    override suspend fun lock() {
        generation++
        _vaultState.value = VaultState.LOCKED
        _snapshot.value = null
        linkWhileLocked = _link.value ?: linkWhileLocked
        _link.value = null
    }

    override suspend fun isCurrent(generation: Long): Boolean =
        _vaultState.value == VaultState.UNLOCKED && generation == this.generation

    override suspend fun changeMasterPassword(current: String, new: String) {
        work()
        if (current != masterPassword) throw CoreException("wrong_password")
        if (new.length < MIN_PASSWORD) throw CoreException("password_too_short")
        masterPassword = new
    }

    private fun checkReauth(reauth: Reauth) {
        when (reauth) {
            is Reauth.Password -> if (reauth.password != masterPassword) throw CoreException("wrong_password")
            is Reauth.Shortcut -> if (_shortcut.value != ShortcutState.ON) throw CoreException("shortcut_unusable")
        }
    }

    override suspend fun setShortcutEnabled(enabled: Boolean) {
        work()
        _shortcut.value = if (enabled) ShortcutState.ON else ShortcutState.OFF
    }

    override suspend fun codeValues(): Map<String, CodeValue> =
        if (conditions.updateRequired || codeValuesWithheld) emptyMap() else codeValuesAt(clock())

    fun failSyncOf(codeId: String) {
        codes.replaceAll { if (it.id == codeId) it.copy(syncErrorCode = SYNC_ERROR_CODE) else it }
        publish()
    }

    fun disableEveryPhone() {
        phones.replaceAll { it.copy(isDisabled = true) }
    }

    fun changePhones(change: (Phone) -> Phone?) {
        phones = phones.mapNotNull(change).toMutableList()
    }

    fun codeValuesAt(now: Long): Map<String, CodeValue> = codes.associate { code ->
        val window = now / 1000 / code.period
        val secondsLeft = (code.period - (now / 1000 % code.period)).toInt()
        code.id to CodeValue(
            current = digitsFor(code, window),
            next = digitsFor(code, window + 1),
            secondsLeft = secondsLeft,
            period = code.period,
        )
    }

    override suspend fun addCode(draft: CodeDraft): Code {
        work()
        validate(draft)
        quotaLeft()?.let { if (it <= 0) throw CoreException("credential_limit_reached") }
        val code = Code(
            id = UUID.randomUUID().toString(),
            label = draft.label.trim(),
            account = draft.account.trim(),
            logo = draft.logo,
            algorithm = draft.algorithm,
            digits = draft.digits,
            period = draft.period,
            folderIds = draft.folderIds,
            collectionIds = emptyList(),
            isShared = false,
            sharedBy = null,
            onAccount = false,
            syncErrorCode = null,
        )
        codes.add(code)
        publish()
        _localChanges.tryEmit(Unit)
        return code
    }

    override suspend fun updateCode(id: String, draft: CodeDraft) {
        work()
        val index = codes.indexOfFirst { it.id == id }
        if (index < 0) throw CoreException("not_found")
        val code = codes[index]
        if (code.isShared) {
            codes[index] = code.copy(folderIds = draft.folderIds)
        } else {
            validate(draft, requireSecret = false)
            codes[index] = code.copy(
                label = draft.label.trim(),
                account = draft.account.trim(),
                logo = draft.logo,
                algorithm = draft.algorithm,
                digits = draft.digits,
                period = draft.period,
                folderIds = draft.folderIds,
            )
        }
        publish()
        _localChanges.tryEmit(Unit)
    }

    override suspend fun deleteCode(id: String) {
        work()
        val code = codes.firstOrNull { it.id == id } ?: throw CoreException("not_found")
        if (code.isShared) throw CoreException("credential_read_only")
        codes.remove(code)
        publish()
        _localChanges.tryEmit(Unit)
    }

    override suspend fun revealSecret(id: String, reauth: Reauth): String {
        work()
        checkReauth(reauth)
        if (lockState() != CodesLock.NONE) throw CoreException("server_check_required_by_org")
        if (conditions.updateRequired) throw CoreException(APP_UPDATE_REQUIRED)
        if (codes.none { it.id == id }) throw CoreException("not_found")
        return randomBase32(32)
    }

    override suspend fun parseOtpLink(link: String): OtpLink {
        work()
        return try {
            parseLink(link)
        } catch (_: IllegalArgumentException) {
            throw CoreException("invalid_otpauth_link")
        }
    }

    override suspend fun scanQr(image: ByteArray, fileName: String): QrScan {
        work()
        val text = String(image, Charsets.UTF_8)
        if (!text.trim().lowercase().startsWith(OTPAUTH_PREFIX)) throw CoreException("qr_decode_failed")
        return QrScan.OneCode(parseLink(text))
    }

    private fun parseLink(link: String): OtpLink {
        if (!link.trim().lowercase().startsWith(OTPAUTH_PREFIX)) throw CoreException("invalid_otpauth_link")
        val path = link.substringAfter(OTPAUTH_PREFIX).substringBefore('?')
        val name = java.net.URLDecoder.decode(path.substringAfter('/'), UTF_8)
        val params = link.substringAfter('?', "").split('&').mapNotNull {
            val parts = it.split('=', limit = 2)
            if (parts.size == 2) parts[0].lowercase() to java.net.URLDecoder.decode(parts[1], UTF_8) else null
        }.toMap()
        val secret = params[PARAM_SECRET] ?: throw CoreException("invalid_otpauth_link")
        val issuer = params[PARAM_ISSUER] ?: name.substringBefore(':', "")
        val account = name.substringAfter(':', name)
        return OtpLink(
            label = issuer.ifBlank { account },
            account = if (issuer.isBlank()) "" else account,
            secret = secret,
            algorithm = params[PARAM_ALGORITHM]?.let { runCatching { OtpAlgorithm.valueOf(it.uppercase()) }.getOrNull() } ?: OtpAlgorithm.SHA1,
            digits = params[PARAM_DIGITS]?.toIntOrNull() ?: DEFAULT_DIGITS,
            period = params[PARAM_PERIOD]?.toIntOrNull() ?: DEFAULT_PERIOD,
        )
    }

    override suspend fun bulkPreview(action: BulkAction, ids: List<String>, targetId: String?): BulkPreview {
        val selected = codes.filter { it.id in ids }
        return when (action) {
            BulkAction.DELETE -> {
                val own = selected.filterNot { it.isShared }
                BulkPreview(
                    action = action,
                    changed = own.size,
                    sharedSkipped = selected.count { it.isShared },
                    syncedToTrash = own.count { it.onAccount },
                    localDeletedForGood = own.count { !it.onAccount },
                    notOnAccountSkipped = 0,
                )
            }
            BulkAction.ASSIGN_PHONE, BulkAction.UNASSIGN_PHONE -> BulkPreview(
                action = action,
                changed = selected.count { it.onAccount },
                sharedSkipped = 0,
                syncedToTrash = 0,
                localDeletedForGood = 0,
                notOnAccountSkipped = selected.count { !it.onAccount },
            )
            BulkAction.ADD_TO_FOLDER, BulkAction.CLEAR_FOLDERS -> BulkPreview(action, selected.size, 0, 0, 0, 0)
        }
    }

    override suspend fun bulkApply(action: BulkAction, ids: List<String>, targetId: String?): BulkResult {
        work()
        val preview = bulkPreview(action, ids, targetId)
        when (action) {
            BulkAction.DELETE -> codes.removeAll { it.id in ids && !it.isShared }
            BulkAction.ADD_TO_FOLDER -> {
                val folder = targetId ?: throw CoreException("not_found")
                codes.replaceAll { if (it.id in ids && folder !in it.folderIds) it.copy(folderIds = it.folderIds + folder) else it }
            }
            BulkAction.CLEAR_FOLDERS -> codes.replaceAll { if (it.id in ids) it.copy(folderIds = emptyList()) else it }
            BulkAction.ASSIGN_PHONE, BulkAction.UNASSIGN_PHONE -> {
                val phoneId = targetId ?: throw CoreException("not_found")
                val eligible = ids.filter { id -> codes.any { it.id == id && it.onAccount } }
                if (action == BulkAction.ASSIGN_PHONE) assign(phoneId, eligible, emptyList()) else assign(phoneId, emptyList(), eligible)
            }
        }
        publish()
        val skipped = preview.sharedSkipped + preview.notOnAccountSkipped
        return BulkResult(action, preview.changed, skipped)
    }

    override suspend fun addFolder(name: String): Folder {
        work()
        val clean = name.trim()
        if (clean.isEmpty()) throw CoreException("folder_name_empty")
        if (clean.length > MAX_FOLDER_NAME) throw CoreException("folder_name_too_long")
        if (folders.any { it.name.equals(clean, ignoreCase = true) }) throw CoreException("folder_name_taken")
        return Folder(UUID.randomUUID().toString(), clean).also {
            folders.add(it)
            publish()
        }
    }

    override suspend fun renameFolder(id: String, name: String) {
        work()
        val clean = name.trim()
        if (clean.isEmpty()) throw CoreException("folder_name_empty")
        if (clean.length > MAX_FOLDER_NAME) throw CoreException("folder_name_too_long")
        if (folders.any { it.id != id && it.name.equals(clean, ignoreCase = true) }) throw CoreException("folder_name_taken")
        folders.replaceAll { if (it.id == id) it.copy(name = clean) else it }
        publish()
    }

    override suspend fun deleteFolder(id: String) {
        work()
        folders.removeAll { it.id == id }
        codes.replaceAll { it.copy(folderIds = it.folderIds - id) }
        publish()
    }

    override suspend fun importPreview(content: ByteArray, fileName: String, password: String?): ImportPreview {
        work()
        if (fileName.contains(ENCRYPTED_MARKER) && password == null) return ImportPreview(emptyList(), 0, needsPassword = true)
        val count = 6
        val items = List(count) { index ->
            ImportItem(
                index = index,
                label = DEMO_IMPORT_LABELS[index % DEMO_IMPORT_LABELS.size],
                account = DEMO_ACCOUNT,
                maskedSecret = MASKED_SECRET,
                tags = if (index % 2 == 0) listOf(DEMO_IMPORT_TAG) else emptyList(),
            )
        }
        return ImportPreview(items, skippedUnsupported = 1, needsPassword = false, batch = FakeBatch(items, generation))
    }

    override suspend fun importApply(batch: ImportBatch, selected: List<Int>, skipDuplicates: Boolean): ImportResult {
        work()
        val pending = batch as? FakeBatch
        if (pending == null || !isCurrent(pending.generation)) throw CoreException("locked")
        val chosen = pending.items.filter { it.index in selected }
        val duplicates = if (skipDuplicates) chosen.count { it.index == 0 } else 0
        val wanted = chosen.filterNot { skipDuplicates && it.index == 0 }
        val room = quotaLeft() ?: Int.MAX_VALUE
        val accepted = wanted.take(room)
        val foldersBefore = folders.size
        val folderId = if (accepted.any { it.tags.isNotEmpty() }) ensureFolder(DEMO_IMPORT_TAG) else null
        accepted.forEach { item ->
            codes.add(demoCode(item.label, item.account, logo = null, folderIds = listOfNotNull(folderId.takeIf { item.tags.isNotEmpty() })))
        }
        publish()
        return ImportResult(accepted.size, duplicates, wanted.size - accepted.size, folders.size - foldersBefore)
    }

    override suspend fun export(format: ExportFormat, filePassword: String?, reauth: Reauth): ExportFile {
        work()
        checkReauth(reauth)
        if (conditions.forbidExport || conditions.failClosed) throw CoreException("export_forbidden_by_org")
        if (lockState() != CodesLock.NONE) throw CoreException("server_check_required_by_org")
        if (conditions.updateRequired) throw CoreException(APP_UPDATE_REQUIRED)
        if (format == ExportFormat.AEGIS_ENCRYPTED && (filePassword?.length ?: 0) < MIN_PASSWORD) throw CoreException("password_too_short")
        val (extension, mime) = when (format) {
            ExportFormat.AEGIS_ENCRYPTED -> EXT_JSON to MIME_JSON
            ExportFormat.JSON -> EXT_JSON to MIME_JSON
            ExportFormat.CSV -> EXT_CSV to MIME_CSV
            ExportFormat.URI -> EXT_TXT to MIME_TEXT
        }
        return ExportFile(EXPORT_NAME + extension, mime, EXPORT_CONTENT.toByteArray(), generation)
    }

    override suspend fun securitySettings(): SecuritySettings {
        val ceiling = conditions.autoLockCeilingMinutes ?: if (conditions.failClosed) 1 else null
        val effective = when {
            ceiling == null -> autoLockMinutes
            autoLockMinutes == null -> ceiling
            else -> minOf(autoLockMinutes!!, ceiling)
        }
        val choices = buildList<Int?> {
            AUTO_LOCK_CHOICES.filter { ceiling == null || it <= ceiling }.forEach { add(it) }
            if (effective != null && effective !in this) add(effective)
            if (ceiling == null) add(null)
        }.sortedWith(compareBy(nullsLast()) { it })
        return SecuritySettings(effective, choices)
    }

    override suspend fun setAutoLock(minutes: Int?) {
        work()
        autoLockMinutes = minutes
    }

    override suspend fun activityPing() = Unit

    override suspend fun autoLockTick() = Unit

    override suspend fun linkStart(serverUrl: String?): String {
        work()
        if (serverUrl != null && !serverUrl.startsWith(HTTPS)) throw CoreException("server_url_invalid")
        if (conditions.offline) throw CoreException("link_init_failed")
        if (conditions.linked && conditions.linkOutcome == LinkOutcome.ACCOUNT_UNKNOWN) throw CoreException("link_account_unknown")
        linkAttempt = 0
        val server = serverUrl ?: DEFAULT_SERVER
        val url = server + CONNECT_PATH + UUID.randomUUID()
        pending = PendingLink(url, server, clock())
        return url
    }

    override suspend fun linkPoll(): LinkProgress {
        delay(latencyMillis)
        if (pending == null) {
            if (expiredWhileAway) {
                expiredWhileAway = false
                throw CoreException("link_expired")
            }
            throw CoreException("no_pending_link")
        }
        linkAttempt++
        if (linkAttempt < 3) return LinkProgress.Waiting
        when (conditions.linkOutcome) {
            LinkOutcome.EXPIRED -> {
                pending = null
                throw CoreException("link_expired")
            }
            LinkOutcome.ACCOUNT_MISMATCH -> {
                pending = null
                throw CoreException("link_account_mismatch")
            }
            LinkOutcome.ACCOUNT_UNKNOWN -> {
                pending = null
                throw CoreException("link_account_unknown")
            }
            LinkOutcome.OFFLINE -> throw CoreException("network_error")
            LinkOutcome.APPROVED -> {
                pending = null
                conditions = conditions.copy(linked = true, needsReauth = false)
                codes.replaceAll { it.copy(onAccount = true) }
                seedAccount()
                publish()
                return LinkProgress.Approved
            }
        }
    }

    override suspend fun linkCancel() {
        linkAttempt = 0
        pending = null
    }

    override suspend fun pendingLink(): PendingLink? = pending

    fun expirePendingLink() {
        if (pending == null) return
        pending = null
        expiredWhileAway = true
    }

    override suspend fun sync(forced: Boolean): SyncResult = withContext(NonCancellable) {
        syncCalls++
        if (forced) forcedSyncs++
        if (!conditions.linked) return@withContext SyncResult(0, 0, 0, emptyList(), skipped = true, offline = false)
        _syncStatus.value = SyncStatus.SYNCING
        delay(latencyMillis * 2)
        _syncStatus.value = syncOutcome()
        if (_syncStatus.value == SyncStatus.SYNCED) {
            codes.replaceAll { if (it.isShared) it else it.copy(onAccount = true) }
            _link.value = _link.value?.copy(lastSyncAt = clock())
        }
        publish()
        SyncResult(0, 0, 0, emptyList(), skipped = false, offline = conditions.offline)
    }

    override suspend fun heartbeat(): Boolean {
        heartbeats++
        return conditions.linked
    }

    private fun syncOutcome(): SyncStatus = when {
        conditions.offline -> SyncStatus.OFFLINE
        conditions.syncErrorOnCode -> SyncStatus.ERROR
        else -> SyncStatus.SYNCED
    }

    override suspend fun accountInfo(): AccountInfo {
        work()
        requireLinked()
        return AccountInfo(
            email = DEMO_EMAIL,
            organization = if (conditions.organization) DEMO_ORG else null,
            codesUsed = codes.count { !it.isShared && it.onAccount },
            codesMax = PLAN_MAX_CODES,
            phonesUsed = phones.size,
            phonesMax = PLAN_MAX_PHONES,
        )
    }

    override suspend fun devices(): List<Device> {
        work()
        requireLinked()
        return devices.toList()
    }

    override suspend fun revokeDevice(id: String) {
        work()
        if (conditions.revokeFails) throw CoreException("network_error")
        val device = devices.firstOrNull { it.id == id } ?: throw CoreException("device_not_found")
        if (device.isThisDevice) throw CoreException("device_is_this_device")
        devices.remove(device)
    }

    override suspend fun disconnectPreview(): DisconnectPreview {
        work()
        requireUnlocked()
        return currentPreview()
    }

    private fun requireUnlocked() {
        if (_vaultState.value != VaultState.UNLOCKED) throw CoreException("locked")
    }

    private fun currentPreview(): DisconnectPreview {
        val unknownKept = unknownOutcomeCodeId()
        val deleted = codes.filter { it.onAccount && it.id != unknownKept }
        val kept = codes.filter { !it.isShared && (!it.onAccount || it.id == unknownKept) }
        return DisconnectPreview(
            id = ++previewIds,
            pendingChanges = pendingChanges,
            deletedCount = deleted.size,
            keptCount = kept.size,
            deleted = deleted.map { DisconnectCode(it.label, it.account.ifBlank { null }) },
            kept = kept.map { DisconnectCode(it.label, it.account.ifBlank { null }) },
        ).also { issuedPreview = it.id }
    }

    override suspend fun disconnect(preview: DisconnectPreview): DisconnectResult {
        work()
        requireUnlocked()
        if (pendingChanges > 0) {
            pendingChanges = 0
            return DisconnectResult.Changed(currentPreview())
        }
        if (preview.id != issuedPreview) return DisconnectResult.Changed(currentPreview())
        val unknownKept = unknownOutcomeCodeId()
        codes.removeAll { it.onAccount && it.id != unknownKept }
        codes.replaceAll { if (it.id == unknownKept) it.copy(onAccount = false) else it }
        collections = emptyList()
        val outcome = conditions.disconnect
        unlink()
        if (outcome == DisconnectOutcome.SAVE_FAILS) throw CoreException("io_error")
        return DisconnectResult.Disconnected(serverReached = outcome != DisconnectOutcome.SERVER_UNREACHABLE)
    }

    private fun unknownOutcomeCodeId(): String? =
        if (conditions.disconnect == DisconnectOutcome.OFFLINE_UNKNOWN_KEPT) codes.firstOrNull { it.onAccount && !it.isShared }?.id else null

    override suspend fun dismissWall() {
        _accountUnlinked.value = null
        publish()
    }

    override suspend fun phones(): List<Phone> {
        work()
        requireLinked()
        return phones.toList()
    }

    override suspend fun setPhoneCodes(phoneId: String, selection: PhoneSelection) {
        work()
        phones.replaceAll {
            when {
                it.id != phoneId -> it
                selection is PhoneSelection.Chosen -> it.copy(codeIds = selection.codeIds)
                else -> it.copy(codeIds = null)
            }
        }
    }

    override suspend fun changePhoneCodes(phoneId: String, add: List<String>, remove: List<String>) {
        work()
        requireLinked()
        if ((add + remove).any { id -> codes.none { it.id == id && it.onAccount } }) throw CoreException("credential_not_synced")
        assign(phoneId, add, remove)
    }

    private fun assign(phoneId: String, add: List<String>, remove: List<String>) {
        val accountCodes = codes.filter { it.onAccount }.map(::serverIdOf)
        phones.replaceAll { phone ->
            when {
                phone.id != phoneId -> phone
                phone.codeIds == null && remove.isEmpty() -> phone
                else -> phone.copy(codeIds = ((phone.codeIds ?: accountCodes) + serverIdsOf(add) - serverIdsOf(remove).toSet()).distinct())
            }
        }
    }

    private fun serverIdOf(code: Code): String = SERVER_ID_PREFIX + code.id

    private fun serverIdsOf(ids: List<String>): List<String> = ids.map { id -> serverIdOf(codes.first { it.id == id }) }

    override suspend fun setPhonePin(phoneId: String, pin: String, accountPassword: String) {
        work()
        val phone = phones.firstOrNull { it.id == phoneId } ?: throw CoreException("not_found")
        if (phone.isDisabled) throw CoreException("phone_disabled")
        if (accountPassword.isEmpty()) throw CoreException("current_password_verification_failed")
        if (pin.length !in PIN_LENGTHS) throw CoreException("personal_code_length_invalid")
        phones.replaceAll { if (it.id == phoneId) it.copy(hasPin = true) else it }
    }

    override suspend fun revealPhonePin(phoneId: String, accountPassword: String): String {
        work()
        val phone = phones.firstOrNull { it.id == phoneId } ?: throw CoreException("not_found")
        if (phone.isDisabled) throw CoreException("phone_disabled")
        if (accountPassword.isEmpty()) throw CoreException("current_password_verification_failed")
        return (1..4).joinToString("") { random.nextInt(10).toString() }
    }

    override fun installId(): String = installId

    private suspend fun work() = delay(latencyMillis)

    private fun requireLinked() {
        if (!conditions.linked) throw CoreException("not_linked")
        if (conditions.offline) throw CoreException("network_error")
    }

    private fun validate(draft: CodeDraft, requireSecret: Boolean = true) {
        if (draft.label.isBlank()) throw CoreException("label_required")
        if (requireSecret && draft.secret.isBlank()) throw CoreException("secret_required")
        if (draft.digits !in 6..8) throw CoreException("invalid_digits")
        if (draft.period !in 1..120) throw CoreException("invalid_totp_period")
    }

    private fun quotaLeft(): Int? = if (conditions.linked) {
        if (conditions.quotaReached) 0 else PLAN_MAX_CODES - codes.count { !it.isShared }
    } else {
        null
    }

    private fun lockState(): CodesLock = when {
        conditions.denied -> CodesLock.ACCOUNT_NOT_ACTIVE
        conditions.graceExpired -> CodesLock.NEEDS_CONNECTION
        else -> CodesLock.NONE
    }

    private fun digitsFor(code: Code, window: Long): String = values.getOrPut(code.id to window) {
        (1..code.digits).joinToString("") { random.nextInt(10).toString() }
    }

    private fun randomBase32(length: Int): String = (1..length).map { BASE32[random.nextInt(BASE32.length)] }.joinToString("")

    private fun ensureFolder(name: String): String =
        folders.firstOrNull { it.name == name }?.id ?: Folder(UUID.randomUUID().toString(), name).also { folders.add(it) }.id

    private fun demoCode(
        label: String,
        account: String,
        logo: String?,
        folderIds: List<String> = emptyList(),
        shared: Boolean = false,
        collectionIds: List<String> = emptyList(),
        digits: Int = DEFAULT_DIGITS,
        period: Int = DEFAULT_PERIOD,
        syncError: String? = null,
    ) = Code(
        id = UUID.randomUUID().toString(),
        label = label,
        account = account,
        logo = logo,
        algorithm = OtpAlgorithm.SHA1,
        digits = digits,
        period = period,
        folderIds = folderIds,
        collectionIds = collectionIds,
        isShared = shared,
        sharedBy = if (shared) DEMO_ORG else null,
        onAccount = conditions.linked,
        syncErrorCode = syncError,
    )

    private fun seedDemo() {
        val work = Folder(UUID.randomUUID().toString(), DEMO_FOLDER)
        folders = mutableListOf(work)
        collections = if (conditions.organization) {
            listOf(OrgCollection(UUID.randomUUID().toString(), DEMO_COLLECTION_SERVERS), OrgCollection(UUID.randomUUID().toString(), DEMO_COLLECTION_MARKETING))
        } else {
            emptyList()
        }
        val shared = conditions.organization && !conditions.denied
        codes = buildList {
            add(demoCode(DEMO_GOOGLE, DEMO_EMAIL, logo = LOGO_GOOGLE))
            add(demoCode(DEMO_GITHUB, DEMO_USER, logo = LOGO_GITHUB, folderIds = listOf(work.id), syncError = if (conditions.syncErrorOnCode) SYNC_ERROR_CODE else null))
            add(demoCode(DEMO_BANK, DEMO_EMAIL, logo = null, digits = 8))
            if (shared) {
                add(demoCode(DEMO_SLACK, DEMO_TEAM, logo = LOGO_SLACK, shared = true, collectionIds = listOf(collections[1].id)))
                add(demoCode(DEMO_AWS, DEMO_ROOT, logo = null, shared = true, collectionIds = listOf(collections[0].id)))
            }
        }.toMutableList()
        if (conditions.linked && codes.isNotEmpty()) {
            codes.add(demoCode(DEMO_LOCAL_ONLY, DEMO_EMAIL, logo = null).copy(onAccount = false))
        }
        seedAccount()
    }

    private fun seedAccount() {
        if (!conditions.linked) {
            _link.value = null
            phones.clear()
            devices.clear()
            return
        }
        _link.value = LinkInfo(
            email = DEMO_EMAIL,
            organization = if (conditions.organization) DEMO_ORG else null,
            language = LANGUAGE_HE,
            needsReauth = conditions.needsReauth,
            lastSyncAt = clock() - 120_000,
        )
        phones = if (conditions.phonesHoldChosenCodes) {
            val onAccount = codes.filter { it.onAccount && !it.isShared }.map(::serverIdOf)
            mutableListOf(
                Phone(UUID.randomUUID().toString(), DEMO_PHONE_1, isPrimary = true, hasPin = true, isVerified = true, isDisabled = false, codeIds = onAccount.take(1)),
                Phone(UUID.randomUUID().toString(), DEMO_PHONE_2, isPrimary = false, hasPin = true, isVerified = true, isDisabled = false, codeIds = onAccount.drop(1).take(1)),
            )
        } else {
            mutableListOf(
                Phone(UUID.randomUUID().toString(), DEMO_PHONE_1, isPrimary = true, hasPin = true, isVerified = true, isDisabled = false, codeIds = null),
                Phone(UUID.randomUUID().toString(), DEMO_PHONE_2, isPrimary = false, hasPin = false, isVerified = true, isDisabled = true, codeIds = emptyList()),
            )
        }
        devices = mutableListOf(
            Device(UUID.randomUUID().toString(), DEMO_DEVICE_THIS, APP_VERSION, clock(), isThisDevice = true),
            Device(UUID.randomUUID().toString(), DEMO_DEVICE_OTHER, APP_VERSION, clock() - 86_400_000L * 3, isThisDevice = false),
        )
    }

    private fun publish() {
        _wall.value = when {
            conditions.updateRequired -> AppWall.UPDATE_REQUIRED
            _accountUnlinked.value != null -> AppWall.UNLINKED_BY_SERVER
            else -> AppWall.NONE
        }
        if (_vaultState.value != VaultState.UNLOCKED) {
            _snapshot.value = null
        } else {
            linkWhileLocked?.let { _link.value = it }
            linkWhileLocked = null
            _snapshot.value = VaultSnapshot(
                codes = if (lockState() == CodesLock.NONE) codesAsTheAccountListsThem() else emptyList(),
                folders = folders.toList(),
                collections = collections,
                codesLock = lockState(),
                quota = if (conditions.linked) Quota(if (conditions.quotaReached) PLAN_MAX_CODES else codes.count { !it.isShared }, PLAN_MAX_CODES) else null,
            )
        }
        _policy.value = if (conditions.organization || conditions.failClosed) {
            PolicyStatus(
                organization = DEMO_ORG,
                requireServerCheck = true,
                offlineGraceHours = 72,
                graceLeftHours = if (conditions.graceExpired) 0 else 70,
                lastServerCheck = clock() - if (conditions.graceExpired) 80 * 3_600_000L else 7_200_000L,
                forbidExport = conditions.forbidExport || conditions.failClosed,
                autoLockCeilingMinutes = conditions.autoLockCeilingMinutes ?: if (conditions.failClosed) 1 else null,
                failClosed = conditions.failClosed,
            )
        } else {
            null
        }
    }

    private fun codesAsTheAccountListsThem(): List<Code> {
        val (synced, local) = codes.partition { it.onAccount }
        return synced.mapIndexed { index, code -> code.copy(serverId = serverIdOf(code), position = index + 1) } +
            local.map { it.copy(serverId = null, position = null) }
    }

    private companion object {
        const val MIN_PASSWORD = 8
        const val PENDING_CHANGES = 2
        const val APP_UPDATE_REQUIRED = "app_update_required"
        private const val UTF_8 = "UTF-8"
        const val MAX_FOLDER_NAME = 100
        const val DEFAULT_DIGITS = 6
        const val DEFAULT_PERIOD = 30
        const val PLAN_MAX_CODES = 50
        const val PLAN_MAX_PHONES = 2
        val PIN_LENGTHS = 4..12
        val AUTO_LOCK_CHOICES = listOf(1, 5, 15, 30)
        const val BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        const val OTPAUTH_PREFIX = "otpauth://totp/"
        const val PARAM_SECRET = "secret"
        const val PARAM_ISSUER = "issuer"
        const val PARAM_ALGORITHM = "algorithm"
        const val PARAM_DIGITS = "digits"
        const val PARAM_PERIOD = "period"
        const val HTTPS = "https://"
        const val DEFAULT_SERVER = "https://shesh.net"
        const val SERVER_ID_PREFIX = "server-"
        const val CONNECT_PATH = "/connect/android?token="
        const val EXPORT_NAME = "code-shesh-export"
        const val EXPORT_CONTENT = "{}"
        const val ENCRYPTED_MARKER = "encrypted"
        const val SHORTCUT_CIPHER = "AES/GCM/NoPadding"
        const val EXT_JSON = ".json"
        const val EXT_CSV = ".csv"
        const val EXT_TXT = ".txt"
        const val MIME_JSON = "application/json"
        const val MIME_CSV = "text/csv"
        const val MIME_TEXT = "text/plain"
        const val MASKED_SECRET = "••••••••"
        const val LANGUAGE_HE = "he"
        const val APP_VERSION = "0.1.0"
        const val SYNC_ERROR_CODE = "credential_in_trash"
        const val DEMO_EMAIL = "demo@example.com"
        const val DEMO_USER = "demo-user"
        const val DEMO_TEAM = "demo-team"
        const val DEMO_ROOT = "demo-root"
        const val DEMO_ACCOUNT = "demo@example.com"
        const val DEMO_ORG = "Acme"
        const val DEMO_FOLDER = "Work"
        const val DEMO_COLLECTION_SERVERS = "Servers"
        const val DEMO_COLLECTION_MARKETING = "Marketing"
        const val DEMO_GOOGLE = "Google"
        const val DEMO_GITHUB = "GitHub"
        const val DEMO_BANK = "Example Bank"
        const val DEMO_SLACK = "Slack"
        const val DEMO_AWS = "AWS"
        const val DEMO_LOCAL_ONLY = "Router"
        const val DEMO_IMPORT_TAG = "Imported"
        val DEMO_IMPORT_LABELS = listOf("Dropbox", "GitLab", "Microsoft", "Discord", "Proton", "Notion")
        const val LOGO_GOOGLE = "google"
        const val LOGO_GITHUB = "github"
        const val LOGO_SLACK = "slack"
        const val DEMO_PHONE_1 = "+15555550100"
        const val DEMO_PHONE_2 = "+15555550101"
        const val DEMO_DEVICE_THIS = "Pixel 8"
        const val DEMO_DEVICE_OTHER = "Galaxy S24"
    }
}

private class FakeBatch(val items: List<ImportItem>, val generation: Long) : ImportBatch()
