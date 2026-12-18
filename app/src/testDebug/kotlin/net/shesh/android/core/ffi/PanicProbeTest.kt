package net.shesh.android.core.ffi

import java.nio.file.Files
import net.shesh.android.core.CoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig
import uniffi.shesh_ffi.Core
import uniffi.shesh_ffi.probePanic

class PanicProbeTest {
    @Test
    fun aPanicInsideTheCoreBecomesAnInternalErrorAndTheCoreKeepsWorking() {
        val dir = Files.createTempDirectory("panic").toFile()
        val core = Core(HostConfig(ClientKind.ANDROID, dir.absolutePath, APP_VERSION, DeviceInfo(HOST, OS, ARCH)))

        val code = try {
            mapped { probePanic() }
            null
        } catch (e: CoreException) {
            e.code
        }

        assertEquals(FfiCore.INTERNAL_ERROR, code)
        assertTrue(core.installState().installId.isNotEmpty())
        dir.deleteRecursively()
    }

    private companion object {
        const val APP_VERSION = "0.1.0"
        const val HOST = "test-host"
        const val OS = "15"
        const val ARCH = "x86_64"
    }
}
