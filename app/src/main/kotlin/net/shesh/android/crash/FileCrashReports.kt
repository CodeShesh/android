package net.shesh.android.crash

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class CrashDevice(val installId: () -> String, val appVersion: String, val osVersion: String, val deviceModel: String?)

class FileCrashReports(
    private val file: CrashFile,
    private val client: OkHttpClient,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CrashReports {
    private val _reportWaiting = MutableStateFlow(file.exists())
    override val reportWaiting: StateFlow<Boolean> = _reportWaiting.asStateFlow()
    private var attempted = false

    fun capture(error: Throwable, destination: String, device: CrashDevice) {
        val report = CrashReport(
            installId = device.installId(),
            appVersion = device.appVersion,
            osVersion = device.osVersion,
            deviceModel = device.deviceModel,
            message = error.javaClass.name,
            log = CrashLog.of(error),
        )
        file.write(StoredCrash(destination.trimEnd('/'), report))
    }

    fun installHandler(destination: () -> String, device: CrashDevice) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { capture(error, destination(), device) }
            previous?.uncaughtException(thread, error)
        }
    }

    override suspend fun send() {
        if (attempted) return
        attempted = true
        withContext(io) {
            val stored = file.read()
            if (stored == null) {
                file.delete()
                return@withContext
            }
            val body = CrashFile.json.encodeToString(CrashReport.serializer(), stored.report).toRequestBody(JSON)
            val request = Request.Builder().url(stored.destination + CRASH_PATH).post(body).build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.code < SERVER_ERROR) file.delete()
                }
            } catch (_: IOException) {
                return@withContext
            } catch (_: IllegalArgumentException) {
                file.delete()
            }
        }
        _reportWaiting.value = file.exists()
    }

    override suspend fun discard() {
        withContext(io) { file.delete() }
        _reportWaiting.value = false
    }

    companion object {
        const val FILE_NAME = "crash-report.json"
        const val CRASH_PATH = "/api/v1/android/crash"
        const val BUILT_IN_SERVER = "https://shesh.net"
        private const val SERVER_ERROR = 500
        private val JSON = "application/json".toMediaType()
    }
}
