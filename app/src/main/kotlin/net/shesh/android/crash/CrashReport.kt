package net.shesh.android.crash

import androidx.core.util.AtomicFile
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.IdentityHashMap
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CrashReport(
    @SerialName("install_id") val installId: String,
    @SerialName("app_version") val appVersion: String,
    @SerialName("os_version") val osVersion: String,
    @SerialName("device_model") val deviceModel: String?,
    val message: String,
    val log: String,
)

@Serializable
class StoredCrash(val destination: String, val report: CrashReport)

class CrashFile(file: File) {
    private val atomic = AtomicFile(file)
    private val path = file

    fun exists(): Boolean = path.exists()

    fun write(crash: StoredCrash) {
        val stream = atomic.startWrite()
        try {
            stream.write(json.encodeToString(StoredCrash.serializer(), crash).encodeToByteArray())
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }

    fun read(): StoredCrash? = try {
        json.decodeFromString(StoredCrash.serializer(), atomic.readFully().decodeToString())
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        delete()
        null
    }

    fun delete() = atomic.delete()

    companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

object CrashLog {
    const val MAX_LOG_CHARS = 64_000

    fun of(error: Throwable): String {
        val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
        val text = buildString {
            var current: Throwable? = error
            while (current != null && seen.add(current)) {
                if (current !== error) append(CAUSED_BY)
                append(current.javaClass.name).append('\n')
                current.stackTrace.forEach { append(FRAME_PREFIX).append(it.toString()).append('\n') }
                current = current.cause
            }
        }
        return text.take(MAX_LOG_CHARS)
    }

    private const val CAUSED_BY = "Caused by: "
    private const val FRAME_PREFIX = "\tat "
}
