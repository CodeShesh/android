package net.shesh.android.account

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import net.shesh.android.core.CoreException
import net.shesh.android.core.LinkProgress
import net.shesh.android.core.SheshCore
import net.shesh.android.core.SyncResult
import net.shesh.android.core.VaultState

sealed interface LinkState {
    data object Idle : LinkState
    data class Waiting(val connectUrl: String, val offline: Boolean = false) : LinkState
    data object Approved : LinkState
    data class Ended(val code: String) : LinkState
}

class AccountSync(
    private val core: SheshCore,
    private val scope: CoroutineScope,
    private val foreground: StateFlow<Boolean>,
) {
    private val _linkState = MutableStateFlow<LinkState>(LinkState.Idle)
    val linkState: StateFlow<LinkState> = _linkState.asStateFlow()

    private var pending: SyncRequest? = null
    private var running = false

    private class SyncRequest(var forced: Boolean) {
        val waiters = mutableListOf<CompletableDeferred<Result<SyncResult>>>()
    }

    fun start() {
        scope.launch { core.vaultState.map { it == VaultState.UNLOCKED }.distinctUntilChanged().collect { if (it) onUnlocked() } }
        scope.launch { foreground.collect { if (it && canSync()) requestSync() } }
        scope.launch { core.localChanges.collectLatest { delay(LOCAL_CHANGE_DELAY_MILLIS); if (canSync()) requestSync() } }
        scope.launch {
            combine(core.vaultState, foreground, core.link) { vault, front, link -> vault == VaultState.UNLOCKED && front && link != null }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (!active) return@collectLatest
                    launch { every(HEARTBEAT_INTERVAL_MILLIS) { runCatching { core.heartbeat() } } }
                    every(SYNC_INTERVAL_MILLIS) { requestSync() }
                }
        }
        scope.launch {
            combine(core.vaultState, foreground, linkState) { vault, front, link -> vault == VaultState.UNLOCKED && front && link is LinkState.Waiting }
                .distinctUntilChanged()
                .collectLatest { active ->
                    while (active) {
                        pollOnce()
                        if (_linkState.value !is LinkState.Waiting) break
                        delay(POLL_INTERVAL_MILLIS)
                    }
                }
        }
    }

    suspend fun startLink(serverUrl: String?): String {
        val url = core.linkStart(serverUrl)
        _linkState.value = LinkState.Waiting(url)
        return url
    }

    fun cancelLink() {
        _linkState.value = LinkState.Idle
        scope.launch { runCatching { core.linkCancel() } }
    }

    fun acknowledgeLink() {
        if (_linkState.value !is LinkState.Waiting) _linkState.value = LinkState.Idle
    }

    fun requestSync(forced: Boolean = false) {
        enqueue(forced, null)
    }

    suspend fun syncNow(): SyncResult {
        val waiter = CompletableDeferred<Result<SyncResult>>()
        enqueue(true, waiter)
        return waiter.await().getOrThrow()
    }

    private fun enqueue(forced: Boolean, waiter: CompletableDeferred<Result<SyncResult>>?) {
        val request = pending ?: SyncRequest(forced).also { pending = it }
        request.forced = request.forced || forced
        if (waiter != null) request.waiters += waiter
        if (running) return
        running = true
        scope.launch { drain() }
    }

    private suspend fun drain() {
        try {
            while (true) {
                val request = pending ?: break
                pending = null
                if (request.waiters.isEmpty() && !canSync()) continue
                val result = try {
                    Result.success(core.sync(request.forced))
                } catch (e: CoreException) {
                    Result.failure(e)
                }
                request.waiters.forEach { it.complete(result) }
            }
        } finally {
            running = false
        }
    }

    private suspend fun onUnlocked() {
        val saved = runCatching { core.pendingLink() }.getOrNull()
        if (saved != null) {
            _linkState.value = LinkState.Waiting(saved.connectUrl)
        } else {
            if (_linkState.value is LinkState.Waiting) _linkState.value = LinkState.Idle
            checkLinkExpiredWhileAway()
        }
        if (canSync()) requestSync()
    }

    private suspend fun checkLinkExpiredWhileAway() {
        try {
            core.linkPoll()
        } catch (e: CoreException) {
            if (e.code == LINK_EXPIRED) _linkState.value = LinkState.Ended(LINK_EXPIRED)
        }
    }

    private suspend fun pollOnce() {
        val waiting = _linkState.value as? LinkState.Waiting ?: return
        try {
            when (core.linkPoll()) {
                LinkProgress.Waiting -> _linkState.value = waiting.copy(offline = false)
                LinkProgress.Approved -> {
                    _linkState.value = LinkState.Approved
                    requestSync(forced = true)
                }
            }
        } catch (e: CoreException) {
            _linkState.value = when (e.code) {
                in STILL_WAITING -> waiting.copy(offline = true)
                LOCKED -> waiting
                NO_PENDING_LINK -> LinkState.Idle
                else -> LinkState.Ended(e.code)
            }
        }
    }

    private fun canSync(): Boolean = core.vaultState.value == VaultState.UNLOCKED && core.link.value != null && foreground.value

    private suspend inline fun every(intervalMillis: Long, action: () -> Unit) {
        while (true) {
            delay(intervalMillis)
            action()
        }
    }

    companion object {
        const val POLL_INTERVAL_MILLIS = 3_000L
        const val HEARTBEAT_INTERVAL_MILLIS = 30_000L
        const val SYNC_INTERVAL_MILLIS = 300_000L
        const val LOCAL_CHANGE_DELAY_MILLIS = 2_000L
        const val LINK_EXPIRED = "link_expired"
        const val LINK_ACCOUNT_MISMATCH = "link_account_mismatch"
        const val LINK_ACCOUNT_UNKNOWN = "link_account_unknown"
        private const val NO_PENDING_LINK = "no_pending_link"
        private const val LOCKED = "locked"
        private val STILL_WAITING = setOf("network_error", "server_unreachable")
    }
}
