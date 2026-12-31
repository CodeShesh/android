package net.shesh.android.core.ffi

import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import uniffi.shesh_core.HttpHeader
import uniffi.shesh_core.HttpRequest
import uniffi.shesh_core.HttpResponse

internal object SealedAnswers {
    fun newPublicKey(): String = base64(rawPoint(newKeyPair().public as ECPublicKey))

    fun deviceKeyIn(initRequest: HttpRequest): String =
        Json.parseToJsonElement(requireNotNull(initRequest.body).decodeToString())
            .jsonObject.getValue("device").jsonObject.getValue("transport_public_key").jsonPrimitive.content

    fun seal(request: HttpRequest, route: String, deviceKey: String, installId: String, body: String): HttpResponse {
        val ephemeral = newKeyPair()
        val salt = random(SALT_BYTES)
        val nonce = random(NONCE_BYTES)
        val shared = KeyAgreement.getInstance("ECDH").run {
            init(ephemeral.private)
            doPhase(publicKeyOf(deviceKey), true)
            generateSecret()
        }
        val requestNonce = request.headers.first { it.name.equals(NONCE_HEADER, ignoreCase = true) }.value
        val boundTo = listOf(RESPONSE_LABEL, request.method.uppercase(), route, OK, installId, requestNonce).joinToString("\n")
        val ciphertext = Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(derivedKey(shared, salt), "AES"), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(boundTo.encodeToByteArray())
            doFinal(framed(body.encodeToByteArray()))
        }
        val envelope = """{"v":1,"alg":"p256-hkdf-sha256-aes256gcm",""" +
            """"ephemeral_public_key":"${base64(rawPoint(ephemeral.public as ECPublicKey))}",""" +
            """"salt":"${base64(salt)}","nonce":"${base64(nonce)}","ciphertext":"${base64(ciphertext)}"}"""
        return HttpResponse(OK, listOf(HttpHeader(TRANSPORT_HEADER, SEALED)), envelope.encodeToByteArray())
    }

    private fun newKeyPair() = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun rawPoint(key: ECPublicKey): ByteArray = byteArrayOf(UNCOMPRESSED_POINT) + fixed(key.w.affineX) + fixed(key.w.affineY)

    private fun fixed(number: BigInteger): ByteArray =
        number.toByteArray().takeLast(COORDINATE_BYTES).toByteArray().let { ByteArray(COORDINATE_BYTES - it.size) + it }

    private fun publicKeyOf(encoded: String): ECPublicKey {
        val raw = Base64.getUrlDecoder().decode(encoded)
        val x = BigInteger(1, raw.copyOfRange(1, 1 + COORDINATE_BYTES))
        val y = BigInteger(1, raw.copyOfRange(1 + COORDINATE_BYTES, raw.size))
        val curve = (newKeyPair().public as ECPublicKey).params
        return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(ECPoint(x, y), curve)) as ECPublicKey
    }

    private fun derivedKey(shared: ByteArray, salt: ByteArray): ByteArray {
        val extracted = hmac(salt, shared)
        return hmac(extracted, RESPONSE_LABEL.encodeToByteArray() + byteArrayOf(1))
    }

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(data)

    private fun framed(body: ByteArray): ByteArray {
        val media = "application/json".encodeToByteArray()
        return ByteBuffer.allocate(MAGIC.length + Short.SIZE_BYTES + Int.SIZE_BYTES + media.size + body.size)
            .put(MAGIC.encodeToByteArray())
            .putShort(media.size.toShort())
            .putInt(body.size)
            .put(media)
            .put(body)
            .array()
    }

    private fun random(size: Int) = ByteArray(size).also(SecureRandom()::nextBytes)

    private fun base64(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private const val TRANSPORT_HEADER = "X-Shesh-Transport"
    private const val NONCE_HEADER = "X-Shesh-Request-Nonce"
    private const val SEALED = "sealed-v1"
    private const val RESPONSE_LABEL = "shesh-android-response-v1"
    private const val MAGIC = "SAR1"
    private const val OK: UShort = 200u
    private const val UNCOMPRESSED_POINT: Byte = 4
    private const val COORDINATE_BYTES = 32
    private const val SALT_BYTES = 32
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
}
