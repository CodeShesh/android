package net.shesh.android.support

import java.security.SecureRandom

private val random = SecureRandom()
private val PASSWORD_ALPHABET: List<Char> = ('a'..'z') + ('A'..'Z') + ('0'..'9')
private val BASE32_ALPHABET: List<Char> = ('A'..'Z') + ('2'..'7')
private const val DEFAULT_PASSWORD_LENGTH = 20
private const val OTP_SECRET_LENGTH = 32

private fun randomString(alphabet: List<Char>, length: Int): String =
    String(CharArray(length) { alphabet[random.nextInt(alphabet.size)] })

fun randomPassword(length: Int = DEFAULT_PASSWORD_LENGTH): String = randomString(PASSWORD_ALPHABET, length)

fun randomOtpSecret(): String = randomString(BASE32_ALPHABET, OTP_SECRET_LENGTH)

val MASTER_PASSWORD: String = randomPassword()
