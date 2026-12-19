package net.shesh.android.core.ffi

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import net.shesh.android.core.CoreException
import net.shesh.android.core.LinkProgress
import net.shesh.android.core.shortcut.ShortcutKeys
import net.shesh.android.support.randomPassword
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig
import uniffi.shesh_core.HttpException
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse

class FfiCoreAccountTest {
    private val dir: File = Files.createTempDirectory("vault").toFile()
    private val password = randomPassword()
    private val host = ScriptedHost()
    private val hostsMade = AtomicInteger()

    private fun newCore() = FfiCore(
        HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH)),
        NoShortcutKeys,
        {
            hostsMade.incrementAndGet()
            host
        },
    )

    @After
    fun removeVault() {
        dir.deleteRecursively()
    }

    @Test
    fun theReleaseCoreTellsTheServerItTrustsOnlyTheProductionPolicyKey() = runBlocking {
        val core = newCore().apply { createVault(password) }
        host.answer = { ok(initAnswer()) }
        core.linkStart(SERVER)
        assertEquals(PRODUCTION_POLICY_KEY_ID, host.sent.single().header(POLICY_KEY_IDS))
    }

    @Test
    fun aStartedLinkIsSavedAndSurvivesARestartAndALock() = runBlocking {
        val core = newCore().apply { createVault(password) }
        host.answer = { ok(initAnswer()) }
        val url = core.linkStart(SERVER)
        assertEquals(url, core.pendingLink()?.connectUrl)
        assertEquals(SERVER, core.pendingLink()?.serverUrl)

        core.lock()
        core.unlock(password)
        assertEquals(url, core.pendingLink()?.connectUrl)

        val restarted = newCore().apply { unlock(password) }
        assertEquals(url, restarted.pendingLink()?.connectUrl)
    }

    @Test
    fun pollingWaitsUntilTheServerAnswersAndAnExpiredLinkEndsIt() = runBlocking {
        val core = newCore().apply { createVault(password) }
        host.answer = { ok(initAnswer()) }
        core.linkStart(SERVER)

        host.answer = { ok("""{"connected":false}""") }
        assertEquals(LinkProgress.Waiting, core.linkPoll())

        host.answer = { ok("""{"expired":true}""") }
        assertEquals(LINK_EXPIRED, failureOf { core.linkPoll() })
        assertNull(core.pendingLink())
        assertEquals(NO_PENDING_LINK, failureOf { core.linkPoll() })
    }

    @Test
    fun noConnectionKeepsTheLinkWaiting() = runBlocking {
        val core = newCore().apply { createVault(password) }
        host.answer = { ok(initAnswer()) }
        core.linkStart(SERVER)

        host.answer = { throw HttpException.Unreachable() }
        assertEquals(NETWORK_ERROR, failureOf { core.linkPoll() })
        assertNotNull(core.pendingLink())
    }

    @Test
    fun aCancelledLinkIsForgotten() = runBlocking {
        val core = newCore().apply { createVault(password) }
        host.answer = { ok(initAnswer()) }
        core.linkStart(SERVER)
        core.linkCancel()
        assertNull(core.pendingLink())
    }

    @Test
    fun aCallCancelledBeforeItStartsNeverReachesTheServer() = runBlocking {
        val core = newCore().apply { createVault(password) }
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        host.answer = {
            entered.countDown()
            release.await(WAIT_SECONDS, TimeUnit.SECONDS)
            ok(initAnswer())
        }
        val first = async(Dispatchers.Default) { core.linkStart(SERVER) }
        assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS))
        val made = hostsMade.get()
        val second = async(Dispatchers.Default) { core.linkPoll() }
        withTimeout(WAIT_SECONDS * 1000) { while (hostsMade.get() == made) yield() }
        second.cancel()
        release.countDown()
        withTimeout(WAIT_SECONDS * 1000) { first.await() }
        assertNotNull(core.pendingLink())
        assertEquals(1, host.sent.size)
    }

    private suspend fun failureOf(block: suspend () -> Unit): String? = try {
        block()
        null
    } catch (e: CoreException) {
        e.code
    }

    private fun initAnswer() = """{"token":"${randomPassword()}"}"""

    private fun ok(body: String) = HttpResponse(200u, emptyList(), body.encodeToByteArray())

    private fun HttpRequest.header(name: String): String? = headers.firstOrNull { it.name.equals(name, ignoreCase = true) }?.value

    private class ScriptedHost : HttpHost {
        val sent = CopyOnWriteArrayList<HttpRequest>()
        @Volatile var answer: (HttpRequest) -> HttpResponse = { throw HttpException.Unreachable() }

        override fun send(request: HttpRequest): HttpResponse {
            sent += request
            return answer(request)
        }

        override fun cancel() = Unit
    }

    private object NoShortcutKeys : ShortcutKeys {
        override fun isEnabled(): Boolean = false
        override fun enable(vaultKey: ByteArray) = Unit
        override fun rewrap(vaultKey: ByteArray) = Unit
        override fun cipherForUnwrap(): Cipher = throw UnsupportedOperationException()
        override fun unwrap(cipher: Cipher): ByteArray = throw UnsupportedOperationException()
        override fun clear() = Unit
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HOST = "test-host"
        const val OS = "15"
        const val ARCH = "x86_64"
        const val SERVER = "https://server.example.test"
        const val POLICY_KEY_IDS = "X-Policy-Key-Ids"
        const val PRODUCTION_POLICY_KEY_ID = "cb021d9321ea7e3e"
        const val LINK_EXPIRED = "link_expired"
        const val NO_PENDING_LINK = "no_pending_link"
        const val NETWORK_ERROR = "network_error"
        const val WAIT_SECONDS = 10L
    }
}
