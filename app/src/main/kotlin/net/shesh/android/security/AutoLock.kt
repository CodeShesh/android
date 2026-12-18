package net.shesh.android.security

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import net.shesh.android.core.CoreException
import net.shesh.android.core.SheshCore
import net.shesh.android.core.VaultState

class AutoLock(
    private val core: SheshCore,
    private val scope: CoroutineScope,
    private val clock: () -> Long,
) {
    @Volatile private var minutes: Int? = null
    @Volatile private var deadline: Long? = null
    @Volatile private var lastPing: Long? = null
    private var ticks = 0

    fun start() {
        scope.launch {
            combine(core.vaultState, core.policy) { state, policy -> state to policy }.collectLatest { (state, _) ->
                if (state == VaultState.UNLOCKED) reload() else clear()
            }
        }
    }

    suspend fun reload() {
        val effective = try {
            core.securitySettings().autoLockMinutes
        } catch (_: CoreException) {
            return
        }
        minutes = effective
        deadline = effective?.let { clock() + it * MILLIS_PER_MINUTE }
    }

    fun expired(): Boolean = deadline?.let { clock() >= it } == true

    fun lockIfExpired(): Boolean {
        if (!expired()) return false
        clear()
        runBlocking { core.lock() }
        return true
    }

    fun onInteraction() {
        if (lockIfExpired()) return
        val current = minutes ?: return
        val now = clock()
        deadline = now + current * MILLIS_PER_MINUTE
        if (lastPing.let { it == null || now - it >= PING_INTERVAL_MILLIS }) {
            lastPing = now
            scope.launch { ignoreCoreErrors { core.activityPing() } }
        }
    }

    suspend fun tick() {
        if (lockIfExpired()) return
        ticks = (ticks + 1) % CORE_TICK_EVERY
        if (ticks == 0) ignoreCoreErrors { core.autoLockTick() }
    }

    private inline fun ignoreCoreErrors(block: () -> Unit) {
        try {
            block()
        } catch (_: CoreException) {
        }
    }

    private fun clear() {
        minutes = null
        deadline = null
        lastPing = null
    }

    companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val PING_INTERVAL_MILLIS = 15_000L
        const val TICK_INTERVAL_MILLIS = 1_000L
        const val CORE_TICK_EVERY = 15
    }
}
