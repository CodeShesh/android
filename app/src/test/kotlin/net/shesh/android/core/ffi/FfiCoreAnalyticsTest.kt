package net.shesh.android.core.ffi

import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.AnalyticsFields
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.support.randomPassword
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse

class FfiCoreAnalyticsTest {
    private val dir: File = Files.createTempDirectory("vault").toFile()
    private val host = ScriptedHost()
    private val website = UUID.randomUUID().toString()
    @Volatile private var statsStatus: UShort = OK

    init {
        host.answer = { request ->
            when {
                request.url.startsWith(STATS) -> HttpResponse(statsStatus, emptyList(), "{}".encodeToByteArray())
                request.url.endsWith(CONFIG_ROUTE) -> HttpResponse(OK, emptyList(), """{"umami_url":"$STATS","umami_website_id":"$website"}""".encodeToByteArray())
                else -> HttpResponse(NOT_FOUND, emptyList(), ByteArray(0))
            }
        }
    }

    private fun newCore() = FfiCore(HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH)), NoShortcutKeys, { host })

    private fun statsRequests(): List<HttpRequest> = host.sent.filter { it.url.startsWith(STATS) }

    private fun payloadOf(request: HttpRequest): JsonObject =
        Json.parseToJsonElement(requireNotNull(request.body).decodeToString()).jsonObject.getValue(PAYLOAD).jsonObject

    private fun eventNames(): List<String> = statsRequests().map { payloadOf(it).getValue(NAME).jsonPrimitive.content }

    @After
    fun removeVault() {
        dir.deleteRecursively()
    }

    @Test
    fun anOptOutSurvivesARestartAndHoldsBeforeTheAppOpens() = runBlocking {
        val first = newCore()
        first.sendUsage(appOpened = true)
        assertEquals(listOf(AnalyticsEvent.APP_OPENED.key), eventNames())
        first.setAnalyticsEnabled(false)
        assertFalse(first.analyticsEnabled.value)
        val second = newCore()
        assertFalse(second.analyticsEnabled.value)
        second.sendUsage(appOpened = true)
        second.track(AnalyticsEvent.CODE_COPIED)
        second.sendUsage(appOpened = false)
        assertEquals(listOf(AnalyticsEvent.APP_OPENED.key), eventNames())
    }

    @Test
    fun turningAnalyticsOffEmptiesTheQueue() = runBlocking {
        statsStatus = UNAVAILABLE
        val core = newCore()
        assertTrue(core.analyticsEnabled.value)
        core.sendUsage(appOpened = true)
        core.sendUsage(appOpened = false)
        assertEquals(listOf(AnalyticsEvent.APP_OPENED.key, AnalyticsEvent.APP_OPENED.key), eventNames())
        core.setAnalyticsEnabled(false)
        core.setAnalyticsEnabled(true)
        assertTrue(core.analyticsEnabled.value)
        statsStatus = OK
        core.sendUsage(appOpened = false)
        assertEquals(2, statsRequests().size)
    }

    @Test
    fun turningAnalyticsOffDoesNotWaitForASendInProgress() = runBlocking {
        val sendStarted = CountDownLatch(1)
        val releaseSend = CountDownLatch(1)
        val scripted = host.answer
        host.answer = { request ->
            if (request.url.startsWith(STATS)) {
                sendStarted.countDown()
                releaseSend.await(WAIT_SECONDS, TimeUnit.SECONDS)
            }
            scripted(request)
        }
        val core = newCore()
        val sending = launch(Dispatchers.IO) { core.sendUsage(appOpened = true) }
        assertTrue(sendStarted.await(WAIT_SECONDS, TimeUnit.SECONDS))
        val turningOff = async(Dispatchers.IO) { core.setAnalyticsEnabled(false) }
        val finished = withTimeoutOrNull(TURN_OFF_MILLIS) { turningOff.await() }
        releaseSend.countDown()
        sending.join()
        turningOff.await()
        assertNotNull(finished)
        assertFalse(core.analyticsEnabled.value)
    }

    @Test
    fun noEventCarriesALabelAnAccountOrASecret() = runBlocking {
        val core = newCore()
        core.sendUsage(appOpened = false)
        core.createVault(randomPassword())
        val secret = randomOtpSecret()
        core.addCode(CodeDraft(LABEL, ACCOUNT, secret, OtpAlgorithm.SHA1, DIGITS, PERIOD, null, emptyList()))
        core.showScreen(AnalyticsScreen.MAIN)
        core.track(AnalyticsEvent.CODE_COPIED)
        core.track(AnalyticsEvent.SYNC_COMPLETED, mapOf(AnalyticsFields.PULLED to 2L, LABEL_FIELD to 7L))
        core.sendUsage(appOpened = false)
        assertEquals(
            listOf(AnalyticsEvent.VAULT_CREATED.key, AnalyticsEvent.CODE_COPIED.key, AnalyticsEvent.SYNC_COMPLETED.key),
            eventNames(),
        )
        statsRequests().forEach { request ->
            val body = requireNotNull(request.body).decodeToString()
            listOf(LABEL, ACCOUNT, secret).forEach { assertFalse(body.contains(it, ignoreCase = true)) }
            assertTrue(payloadOf(request).getValue(DATA).jsonObject.keys.all { it in ALLOWED_FIELDS })
            assertEquals(setOf(USER_AGENT, CONTENT_TYPE), request.headers.map { it.name.lowercase() }.toSet())
        }
        assertEquals("/main", payloadOf(statsRequests().last()).getValue(URL).jsonPrimitive.content)
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HOST = "test-host"
        const val OS = "15"
        const val ARCH = "x86_64"
        const val STATS = "https://stats.example.test"
        const val CONFIG_ROUTE = "/api/v1/android/config"
        const val OK: UShort = 200u
        const val NOT_FOUND: UShort = 404u
        const val UNAVAILABLE: UShort = 503u
        const val PAYLOAD = "payload"
        const val NAME = "name"
        const val DATA = "data"
        const val URL = "url"
        const val USER_AGENT = "user-agent"
        const val CONTENT_TYPE = "content-type"
        const val LABEL = "Riverbank Savings"
        const val ACCOUNT = "someone@example.com"
        const val LABEL_FIELD = "label"
        const val DIGITS = 6
        const val WAIT_SECONDS = 10L
        const val TURN_OFF_MILLIS = 2_000L
        const val PERIOD = 30
        val ALLOWED_FIELDS = setOf("install_id", AnalyticsFields.PULLED, AnalyticsFields.PUSHED, AnalyticsFields.DELETED, AnalyticsFields.COUNT)
    }
}
