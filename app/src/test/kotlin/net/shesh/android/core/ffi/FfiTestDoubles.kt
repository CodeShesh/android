package net.shesh.android.core.ffi

import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import net.shesh.android.core.shortcut.ShortcutKeys
import uniffi.shesh_core.HttpException
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse

internal class ScriptedHost : HttpHost {
    val sent = CopyOnWriteArrayList<HttpRequest>()
    @Volatile var answer: (HttpRequest) -> HttpResponse = { throw HttpException.Unreachable() }

    override fun send(request: HttpRequest): HttpResponse {
        sent += request
        return answer(request)
    }

    override fun cancel() = Unit
}

internal object NoShortcutKeys : ShortcutKeys {
    override fun isEnabled(): Boolean = false
    override fun enable(vaultKey: ByteArray) = Unit
    override fun rewrap(vaultKey: ByteArray) = Unit
    override fun cipherForUnwrap(): Cipher = throw UnsupportedOperationException()
    override fun unwrap(cipher: Cipher): ByteArray = throw UnsupportedOperationException()
    override fun clear() = Unit
}
