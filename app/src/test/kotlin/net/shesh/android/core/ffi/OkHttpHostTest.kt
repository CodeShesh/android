package net.shesh.android.core.ffi

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uniffi.shesh_core.HttpException
import uniffi.shesh_core.HttpRequest

class OkHttpHostTest {
    private val server = MockWebServer()
    private val host = OkHttpHost(OkHttpHost.client())

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun aCallConnectsWithinFiveSecondsAndEndsWithinFifteenLikeTheDesktopApp() {
        val client = OkHttpHost.client()
        assertEquals(5_000, client.connectTimeoutMillis)
        assertEquals(15_000, client.callTimeoutMillis)
        assertTrue(client.readTimeoutMillis >= client.callTimeoutMillis)
        assertTrue(client.writeTimeoutMillis >= client.callTimeoutMillis)
    }

    @Test
    fun aRequestWithABodyIsSentOnceEvenWhenTheServerAsksForAnImmediateRetry() {
        enqueueRetryThenSuccess()
        val response = host.send(request(POST, BODY.toByteArray()))
        assertEquals(UNAVAILABLE, response.status.toInt())
        assertEquals(1, server.requestCount)
        assertEquals(BODY, server.takeRequest().body?.utf8())
    }

    @Test
    fun aDeleteIsSentOnceWithAnEmptyBody() {
        enqueueRetryThenSuccess()
        val response = host.send(request(DELETE, null))
        assertEquals(UNAVAILABLE, response.status.toInt())
        assertEquals(1, server.requestCount)
        assertEquals(ZERO_LENGTH, server.takeRequest().headers[CONTENT_LENGTH])
    }

    @Test
    fun aGetMayBeRepeatedOnceAfterAnImmediateRetry() {
        enqueueRetryThenSuccess()
        val response = host.send(request(GET, null))
        assertEquals(OK, response.status.toInt())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun aRedirectIsReturnedWithoutBeingFollowed() {
        server.enqueue(MockResponse.Builder().code(FOUND).addHeader(LOCATION, server.url(OTHER_PATH).toString()).build())
        val response = host.send(request(GET, null))
        assertEquals(FOUND, response.status.toInt())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun anUnreachableServerIsReportedAsUnreachable() {
        val url = server.url(PATH).toString()
        server.close()
        assertThrows(HttpException.Unreachable::class.java) { host.send(HttpRequest(GET, url, emptyList(), null)) }
    }

    @Test
    fun aCancelledHostSendsNothing() {
        host.cancel()
        assertThrows(HttpException.Cancelled::class.java) { host.send(request(GET, null)) }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun cancellingDuringARequestEndsItAsCancelled() {
        server.enqueue(MockResponse.Builder().code(OK).headersDelay(SLOW_SECONDS, TimeUnit.SECONDS).build())
        val executor = Executors.newSingleThreadExecutor()
        val pending = executor.submit<Throwable?> { runCatching { host.send(request(GET, null)) }.exceptionOrNull() }
        server.takeRequest()
        host.cancel()
        assertEquals(HttpException.Cancelled::class.java, pending.get(WAIT_SECONDS, TimeUnit.SECONDS)?.javaClass)
        executor.shutdownNow()
    }

    @Test
    fun aCallThatRunsOutOfTimeIsReportedAsUnreachableNotCancelled() {
        server.enqueue(MockResponse.Builder().code(OK).headersDelay(SLOW_SECONDS, TimeUnit.SECONDS).build())
        val impatient = OkHttpHost(OkHttpHost.client().newBuilder().callTimeout(SHORT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS).build())
        assertThrows(HttpException.Unreachable::class.java) { impatient.send(request(GET, null)) }
    }

    private fun enqueueRetryThenSuccess() {
        server.enqueue(MockResponse.Builder().code(UNAVAILABLE).addHeader(RETRY_AFTER, "0").build())
        server.enqueue(MockResponse.Builder().code(OK).build())
    }

    private fun request(method: String, body: ByteArray?) = HttpRequest(method, server.url(PATH).toString(), emptyList(), body)

    private companion object {
        const val GET = "GET"
        const val POST = "POST"
        const val DELETE = "DELETE"
        const val PATH = "/api/test"
        const val OTHER_PATH = "/elsewhere"
        const val BODY = "{}"
        const val OK = 200
        const val FOUND = 302
        const val UNAVAILABLE = 503
        const val RETRY_AFTER = "Retry-After"
        const val LOCATION = "Location"
        const val CONTENT_LENGTH = "Content-Length"
        const val ZERO_LENGTH = "0"
        const val SLOW_SECONDS = 3L
        const val WAIT_SECONDS = 10L
        const val SHORT_TIMEOUT_MILLIS = 300L
    }
}
