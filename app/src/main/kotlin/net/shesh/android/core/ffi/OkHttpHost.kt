package net.shesh.android.core.ffi

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import okhttp3.Call
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import uniffi.shesh_core.Http
import uniffi.shesh_core.HttpException
import uniffi.shesh_core.HttpHeader
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse

interface HttpHost : Http {
    fun cancel()
}

class OkHttpHost(private val client: OkHttpClient) : HttpHost {
    private val lock = Any()
    private var cancelled = false
    private var current: Call? = null

    override fun send(request: HttpRequest): HttpResponse {
        val call = synchronized(lock) {
            if (cancelled) throw HttpException.Cancelled()
            client.newCall(request.toOkHttp()).also { current = it }
        }
        try {
            call.execute().use { response ->
                return HttpResponse(
                    status = response.code.toUShort(),
                    headers = response.headers.map { (name, value) -> HttpHeader(name, value) },
                    body = response.body.bytes(),
                )
            }
        } catch (_: CancellationException) {
            throw HttpException.Cancelled()
        } catch (_: IOException) {
            if (synchronized(lock) { cancelled }) throw HttpException.Cancelled()
            throw HttpException.Unreachable()
        }
    }

    override fun cancel() {
        synchronized(lock) {
            cancelled = true
            current?.cancel()
        }
    }

    private fun HttpRequest.toOkHttp(): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { builder.addHeader(it.name, it.value) }
        val payload = if (method in BODILESS_METHODS) null else OneShotBody(body ?: ByteArray(0))
        return builder.method(method, payload).build()
    }

    private class OneShotBody(private val bytes: ByteArray) : RequestBody() {
        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = bytes.size.toLong()
        override fun isOneShot(): Boolean = true
        override fun writeTo(sink: BufferedSink) {
            sink.write(bytes)
        }
    }

    companion object {
        private val BODILESS_METHODS = setOf("GET", "HEAD")
        private const val CONNECT_TIMEOUT_SECONDS = 5L
        private const val CALL_TIMEOUT_SECONDS = 15L

        fun client(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build()
    }
}
