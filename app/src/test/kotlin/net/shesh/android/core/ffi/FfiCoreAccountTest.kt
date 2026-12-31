package net.shesh.android.core.ffi

import java.io.File
import java.util.UUID
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import net.shesh.android.core.AppWall
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CodesLock
import net.shesh.android.core.CoreException
import net.shesh.android.core.DisconnectResult
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.LinkProgress
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Reauth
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
import uniffi.shesh_core.HttpException
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse
import uniffi.shesh_ffi.Core

class FfiCoreAccountTest {
    private val dir: File = Files.createTempDirectory("vault").toFile()
    private val password = randomPassword()
    private val host = ScriptedHost()
    private val hostsMade = AtomicInteger()

    private fun config() = HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH))

    private fun newCore() = FfiCore(
        config(),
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

    @Test
    fun aSuspendedAccountLocksExportRevealAndEveryCurrentCode() = runBlocking {
        val core = newCore().apply { createVault(password) }
        val code = core.addCode(CodeDraft(LABEL, "", randomOtpSecret(), OtpAlgorithm.SHA1, DIGITS, PERIOD, null, emptyList()))
        assertTrue(core.codeValues().containsKey(code.id))
        link(core) { HttpResponse(FORBIDDEN, emptyList(), SUSPENDED_ANSWER.encodeToByteArray()) }

        assertEquals(ACCOUNT_SUSPENDED, failureOf { core.sync(forced = true) })
        assertEquals(CodesLock.ACCOUNT_NOT_ACTIVE, core.snapshot.value?.codesLock)
        assertEquals(CODES_LOCKED, failureOf { core.export(ExportFormat.JSON, null, Reauth.Password(password)) })
        assertEquals(CODES_LOCKED, failureOf { core.revealSecret(code.id, Reauth.Password(password)) })
        assertTrue(core.codeValues().isEmpty())

        core.lock()
        val direct = Core(config())
        mapped { direct.vaultUnlock(password) }
        assertEquals(CODES_LOCKED, failureOf { mapped { direct.codeFor(code.id, System.currentTimeMillis().toULong() / 1000u) } })
    }

    @Test
    fun anUpdateRefusalHidesCodesUntilADisconnectAndThenTheLocalCodesWork() = runBlocking {
        val core = newCore().apply { createVault(password) }
        link(core) { request ->
            if (request.url.endsWith(SYNC_ROUTE)) HttpResponse(UPGRADE_REQUIRED, emptyList(), EMPTY_JSON.encodeToByteArray())
            else throw HttpException.Unreachable()
        }
        val code = core.addCode(CodeDraft(LABEL, "", randomOtpSecret(), OtpAlgorithm.SHA1, DIGITS, PERIOD, null, emptyList()))
        val prepared = core.export(ExportFormat.JSON, null, Reauth.Password(password))
        assertTrue(core.isCurrent(prepared.generation))

        core.sync(forced = true)

        assertEquals(AppWall.UPDATE_REQUIRED, core.wall.value)
        assertTrue(core.codeValues().isEmpty())
        assertEquals(UPDATE_REQUIRED, failureOf { core.export(ExportFormat.JSON, null, Reauth.Password(password)) })
        assertEquals(UPDATE_REQUIRED, failureOf { core.revealSecret(code.id, Reauth.Password(password)) })
        assertFalse(core.isCurrent(prepared.generation))
        val preview = core.disconnectPreview()
        assertEquals(listOf(LABEL), preview.kept.map { it.label })

        assertTrue(core.disconnect(preview) is DisconnectResult.Disconnected)

        assertEquals(AppWall.NONE, core.wall.value)
        assertNull(core.link.value)
        assertTrue(core.codeValues().containsKey(code.id))
    }

    @Test
    fun aSyncListsTheCodesInTheAccountsOrderWithTheNumbersItGives() = runBlocking {
        val core = newCore().apply { createVault(password) }
        val (first, second) = List(2) { UUID.randomUUID().toString() }
        val withheld = UUID.randomUUID().toString()
        val secrets = mapOf(first to randomOtpSecret(), second to randomOtpSecret())
        fun listed(id: String, position: Int?) =
            """{"id":"$id","label":"$id","secret_base32":"${secrets[id]}","updated_at":1,"revision":1${position?.let { ",\"position\":$it" }.orEmpty()}}"""
        var answer = """{"credentials":[${listed(first, 1)},${listed(second, 3)}],"withheld_ids":["$withheld"]}"""
        link(core) { request ->
            if (!request.url.endsWith(SYNC_ROUTE)) throw HttpException.Unreachable()
            val deviceKey = SealedAnswers.deviceKeyIn(host.sent.first { it.url.endsWith(INIT_ROUTE) })
            SealedAnswers.seal(request, SYNC_ROUTE, deviceKey, core.installId(), answer)
        }
        suspend fun numbersAfterASync(): List<Pair<String, Int?>> {
            assertEquals(emptyList<String>(), core.sync(forced = true).errors)
            return core.snapshot.value?.codes.orEmpty().map { it.label to it.position }
        }

        assertEquals(listOf(first to 1, second to 3), numbersAfterASync())

        answer = """{"credentials":[${listed(second, 1)},${listed(first, 2)}]}"""
        assertEquals(listOf(second to 1, first to 2), numbersAfterASync())

        answer = """{"credentials":[${listed(second, null)},${listed(first, null)}]}"""
        assertEquals(listOf(second to null, first to null), numbersAfterASync())
    }

    @Test
    fun aPhoneListsTheSameCodesBeforeAndAfterTheyAreSyncedHere() = runBlocking {
        val core = newCore().apply { createVault(password) }
        val (synced, withheld) = List(2) { UUID.randomUUID().toString() }
        val codes = """{"credentials":[{"id":"$synced","label":"$LABEL","secret_base32":"${randomOtpSecret()}","updated_at":1,"revision":1}]}"""
        val phones = """[{"id":"${UUID.randomUUID()}","phone_e164":"+15555550100","totp_credential_ids":"$withheld,$synced"}]"""
        link(core) { request ->
            val deviceKey = SealedAnswers.deviceKeyIn(host.sent.first { it.url.endsWith(INIT_ROUTE) })
            when {
                request.url.endsWith(SYNC_ROUTE) -> SealedAnswers.seal(request, SYNC_ROUTE, deviceKey, core.installId(), codes)
                request.url.endsWith(PHONES_ROUTE) -> SealedAnswers.seal(request, PHONES_ROUTE, deviceKey, core.installId(), phones)
                else -> throw HttpException.Unreachable()
            }
        }
        val before = core.phones()
        assertEquals(listOf(withheld, synced), before.single().codeIds)

        core.sync(forced = true)
        assertEquals(listOf(synced), core.snapshot.value?.codes?.map { it.serverId })
        assertEquals(before, core.phones())
    }

    private suspend fun link(core: FfiCore, otherwise: (HttpRequest) -> HttpResponse) {
        val linkAnswer = """{"connected":true,"access_token":"${randomPassword()}","user_id":"${UUID.randomUUID()}",""" +
            """"transport_server_public_key":"${SealedAnswers.newPublicKey()}"}"""
        host.answer = { request ->
            when {
                request.url.endsWith(INIT_ROUTE) -> ok(initAnswer())
                request.url.endsWith(CHECK_ROUTE) -> ok(linkAnswer)
                else -> otherwise(request)
            }
        }
        core.linkStart(SERVER)
        assertEquals(LinkProgress.Approved, core.linkPoll())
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
        const val INIT_ROUTE = "/api/auth/android/init"
        const val CHECK_ROUTE = "/api/auth/android/check"
        const val FORBIDDEN: UShort = 403u
        const val SUSPENDED_ANSWER = """{"detail":"account_suspended"}"""
        const val ACCOUNT_SUSPENDED = "account_suspended"
        const val CODES_LOCKED = "codes_locked"
        const val PHONES_ROUTE = "/api/users/me/phones"
        const val SYNC_ROUTE = "/api/v1/android/sync"
        const val UPGRADE_REQUIRED: UShort = 426u
        const val EMPTY_JSON = "{}"
        const val UPDATE_REQUIRED = "app_update_required"
        const val LABEL = "Locked"
        const val DIGITS = 6
        const val PERIOD = 30
    }
}
