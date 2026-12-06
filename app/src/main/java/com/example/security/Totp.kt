package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * TOTP (RFC 6238) construido sobre HOTP (RFC 4226).
 * Lógica pura (sin Android) para poder probarla con pruebas unitarias.
 *
 * Idea: código = últimos 6 dígitos de HMAC-SHA1(secreto, contador),
 * donde contador = segundos_unix / 30. Cada 30 s el contador cambia y el código también.
 */
object Totp {
    const val DIGITS = 6
    const val STEP_SECONDS = 30L

    /** Cuántos pasos hacia atrás/adelante se aceptan por desfase de reloj (±30 s). */
    const val ALLOWED_DRIFT_STEPS = 1

    /** Hasta cuántos pasos atrás se reconoce un código como "expirado" (solo para el mensaje). */
    private const val EXPIRED_LOOKBACK_STEPS = 10

    sealed interface Result {
        /** Código correcto. [counter] es el paso de tiempo usado; se guarda para impedir reutilización. */
        data class Valid(val counter: Long) : Result
        data object Invalid : Result
        data object Expired : Result
        data object Reused : Result
    }

    fun generateSecret(bytes: Int = 20): ByteArray =
        ByteArray(bytes).also { SecureRandom().nextBytes(it) }

    fun counterFor(timeMillis: Long): Long = timeMillis / 1000L / STEP_SECONDS

    /** HOTP: HMAC-SHA1 + "dynamic truncation" (RFC 4226 §5.3). */
    fun hotp(secret: ByteArray, counter: Long, digits: Int = DIGITS): String {
        val msg = ByteArray(8) { i -> (counter ushr (8 * (7 - i))).toByte() }
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(secret, "HmacSHA1"))
        val hash = mac.doFinal(msg)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        var mod = 1
        repeat(digits) { mod *= 10 }
        return (binary % mod).toString().padStart(digits, '0')
    }

    fun codeAt(secret: ByteArray, timeMillis: Long, digits: Int = DIGITS): String =
        hotp(secret, counterFor(timeMillis), digits)

    /**
     * Valida [input] contra el secreto.
     * @param lastUsedCounter último contador aceptado (-1 si ninguno); un código con contador <= a este es reutilización.
     */
    fun verify(secret: ByteArray, input: String, timeMillis: Long, lastUsedCounter: Long): Result {
        val code = input.trim()
        if (code.length != DIGITS || !code.all { it in '0'..'9' }) return Result.Invalid

        val now = counterFor(timeMillis)
        for (c in (now - ALLOWED_DRIFT_STEPS)..(now + ALLOWED_DRIFT_STEPS)) {
            if (constantTimeEquals(hotp(secret, c), code)) {
                return if (c <= lastUsedCounter) Result.Reused else Result.Valid(c)
            }
        }
        for (c in (now - ALLOWED_DRIFT_STEPS - EXPIRED_LOOKBACK_STEPS) until (now - ALLOWED_DRIFT_STEPS)) {
            if (c >= 0 && constantTimeEquals(hotp(secret, c), code)) return Result.Expired
        }
        return Result.Invalid
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(), b.toByteArray())

    /** URI que leen Google Authenticator / Authy al escanear el QR. */
    fun otpAuthUri(issuer: String, account: String, secret: ByteArray): String {
        fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        return "otpauth://totp/${enc(issuer)}:${enc(account)}" +
            "?secret=${Base32.encode(secret)}&issuer=${enc(issuer)}" +
            "&algorithm=SHA1&digits=$DIGITS&period=$STEP_SECONDS"
    }
}

/** Base32 (RFC 4648) sin relleno: el formato en que las apps autenticadoras reciben el secreto. */
object Base32 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun encode(data: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0
        var bits = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                sb.append(ALPHABET[(buffer shr (bits - 5)) and 31])
                bits -= 5
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        if (bits > 0) sb.append(ALPHABET[(buffer shl (5 - bits)) and 31])
        return sb.toString()
    }

    fun decode(text: String): ByteArray {
        val clean = text.uppercase().filter { it != '=' && !it.isWhitespace() }
        val out = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            val v = ALPHABET.indexOf(ch)
            require(v >= 0) { "Carácter Base32 inválido: $ch" }
            buffer = (buffer shl 5) or v
            bits += 5
            if (bits >= 8) {
                out.write((buffer shr (bits - 8)) and 0xFF)
                bits -= 8
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return out.toByteArray()
    }
}
