package net.shesh.android.core.ffi

import java.nio.file.Files
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig
import uniffi.shesh_core.Http
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse
import uniffi.shesh_ffi.Core

class CoreBindingTest {
    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun theHostLibraryAnswersThroughAnOkHttpCallback() {
        server.enqueue(MockResponse.Builder().code(200).body(CONFIG_BODY).build())
        val dir = Files.createTempDirectory("core").toFile()
        val core = Core(HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH)))

        val config = core.fetchConfig(ToServer(OkHttpHost(OkHttpHost.client()), server.url("/").toString()))

        assertEquals(WEBSITE_ID, config.umamiWebsiteId)
        assertEquals(1, server.requestCount)
        dir.deleteRecursively()
    }

    private class ToServer(private val host: Http, private val base: String) : Http {
        override fun send(request: HttpRequest): HttpResponse {
            val original = request.url.toHttpUrl()
            val target = base.toHttpUrl().newBuilder().encodedPath(original.encodedPath).encodedQuery(original.encodedQuery).build()
            return host.send(request.copy(url = target.toString()))
        }
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HOST = "test-host"
        const val OS = "15"
        const val ARCH = "x86_64"
        const val WEBSITE_ID = "site"
        const val CONFIG_BODY = """{"umami_url":"https://example.test","umami_website_id":"site"}"""
    }
}
