package net.shesh.android.crash

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import net.shesh.android.support.randomPassword
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FileCrashReportsTest {
    private val dir: File = Files.createTempDirectory("crash").toFile()
    private val file = CrashFile(File(dir, FileCrashReports.FILE_NAME))
    private val server = MockWebServer()
    private val device = CrashDevice({ INSTALL_ID }, "1.2.3", "15 (SDK 35)", "Pixel")

    private fun reports() = FileCrashReports(file, OkHttpClient(), Dispatchers.Unconfined)

    @Before
    fun start() = server.start()

    @After
    fun stop() {
        server.close()
        dir.deleteRecursively()
    }

    @Test
    fun theReportHoldsNoExceptionMessage() {
        val secret = randomPassword()
        val error = IllegalStateException("outer $secret", IllegalArgumentException("inner $secret"))
        reports().capture(error, destination(), device)
        val stored = requireNotNull(file.read())
        assertFalse(stored.report.log.contains(secret))
        assertFalse(stored.report.message.contains(secret))
        assertEquals(IllegalStateException::class.java.name, stored.report.message)
        assertTrue(stored.report.log.contains(IllegalArgumentException::class.java.name))
        assertTrue(stored.report.log.length <= CrashLog.MAX_LOG_CHARS)
    }

    @Test
    fun theReportGoesToTheServerFixedAtCrashTimeAndIsThenDeleted() = runBlocking {
        reports().capture(RuntimeException(), destination(), device)
        server.enqueue(MockResponse.Builder().code(201).body("""{"detail":"crash_report_received"}""").build())
        val reports = reports()
        assertTrue(reports.reportWaiting.value)
        reports.send()

        val request = server.takeRequest()
        assertEquals(FileCrashReports.CRASH_PATH, request.url.encodedPath)
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals(INSTALL_ID, body.getValue("install_id").jsonPrimitive.content)
        assertEquals("1.2.3", body.getValue("app_version").jsonPrimitive.content)
        assertFalse(body.containsKey("destination"))
        assertFalse(reports.reportWaiting.value)
        assertNull(file.read())
    }

    @Test
    fun aRefusedReportIsDeletedSoItIsNotRetriedForever() = runBlocking {
        reports().capture(RuntimeException(), destination(), device)
        server.enqueue(MockResponse.Builder().code(429).body("""{"detail":"too_many_requests"}""").build())
        reports().send()
        assertEquals(1, server.requestCount)
        assertFalse(file.exists())
    }

    @Test
    fun aReportIsKeptWhenTheServerCannotBeReached() = runBlocking {
        val unreachable = destination()
        server.close()
        reports().capture(RuntimeException(), unreachable, device)
        val reports = reports()
        reports.send()
        assertTrue(file.exists())
        assertTrue(reports.reportWaiting.value)
    }

    @Test
    fun aReportIsSentOncePerStart() = runBlocking {
        reports().capture(RuntimeException(), destination(), device)
        server.enqueue(MockResponse.Builder().code(500).build())
        val reports = reports()
        reports.send()
        reports.send()
        assertEquals(1, server.requestCount)
        assertTrue(file.exists())
    }

    @Test
    fun aDiscardedReportIsNeverSent() = runBlocking {
        reports().capture(RuntimeException(), destination(), device)
        val reports = reports()
        reports.discard()
        reports.send()
        assertEquals(0, server.requestCount)
        assertFalse(reports.reportWaiting.value)
    }

    private fun destination(): String = server.url("/").toString().trimEnd('/')

    private companion object {
        const val INSTALL_ID = "00000000-0000-4000-8000-000000000001"
    }
}
