package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda y valida el segundo factor (TOTP) de cada usuario, solo en este dispositivo.
 *
 * - El secreto se cifra con AES-GCM usando una llave del Android Keystore (no exportable).
 * - Se guarda el último contador usado para impedir reutilizar un código.
 * - Tras [MAX_FAILED_ATTEMPTS] fallos seguidos se bloquea [LOCKOUT_MILLIS] (anti fuerza bruta).
 */
class TwoFactorManager(context: Context, private val uid: String) {

    sealed interface Outcome {
        data object Success : Outcome
        data class Failure(val result: Totp.Result, val attemptsLeft: Int) : Outcome
        data class LockedOut(val remainingMillis: Long) : Outcome
        data object NotEnrolled : Outcome
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnrolled(): Boolean = prefs.contains(k(KEY_SECRET))

    /** Activa el 2FA: solo se guarda si el usuario demuestra que su app genera códigos válidos. */
    fun confirmEnrollment(secret: ByteArray, code: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val r = Totp.verify(secret, code, nowMillis, -1)
        if (r !is Totp.Result.Valid) return false
        prefs.edit()
            .putString(k(KEY_SECRET), encrypt(secret))
            .putLong(k(KEY_LAST_COUNTER), r.counter)
            .putInt(k(KEY_FAILS), 0)
            .putLong(k(KEY_LOCK_UNTIL), 0L)
            .apply()
        return true
    }

    fun verifyLogin(code: String, nowMillis: Long = System.currentTimeMillis()): Outcome {
        val stored = prefs.getString(k(KEY_SECRET), null) ?: return Outcome.NotEnrolled

        val lockUntil = prefs.getLong(k(KEY_LOCK_UNTIL), 0L)
        if (nowMillis < lockUntil) return Outcome.LockedOut(lockUntil - nowMillis)

        val secret = decrypt(stored)
        val last = prefs.getLong(k(KEY_LAST_COUNTER), -1L)
        return when (val r = Totp.verify(secret, code, nowMillis, last)) {
            is Totp.Result.Valid -> {
                prefs.edit()
                    .putLong(k(KEY_LAST_COUNTER), r.counter)
                    .putInt(k(KEY_FAILS), 0)
                    .apply()
                Outcome.Success
            }
            else -> {
                val fails = prefs.getInt(k(KEY_FAILS), 0) + 1
                if (fails >= MAX_FAILED_ATTEMPTS) {
                    prefs.edit()
                        .putInt(k(KEY_FAILS), 0)
                        .putLong(k(KEY_LOCK_UNTIL), nowMillis + LOCKOUT_MILLIS)
                        .apply()
                    Outcome.LockedOut(LOCKOUT_MILLIS)
                } else {
                    prefs.edit().putInt(k(KEY_FAILS), fails).apply()
                    Outcome.Failure(r, MAX_FAILED_ATTEMPTS - fails)
                }
            }
        }
    }

    /** Solo para demo/pruebas: quita el 2FA de este usuario en este dispositivo. */
    fun reset() {
        prefs.edit()
            .remove(k(KEY_SECRET)).remove(k(KEY_LAST_COUNTER))
            .remove(k(KEY_FAILS)).remove(k(KEY_LOCK_UNTIL))
            .apply()
    }

    private fun k(name: String) = "${name}_$uid"

    // ---- Cifrado con Android Keystore (AES-256-GCM) ----

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val ct = cipher.doFinal(plain)
        return Base64.encodeToString(cipher.iv + ct, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): ByteArray {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = raw.copyOfRange(0, GCM_IV_BYTES)
        val ct = raw.copyOfRange(GCM_IV_BYTES, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_MILLIS = 30_000L
        private const val PREFS = "kina_2fa"
        private const val KEY_ALIAS = "kina_2fa_key"
        private const val KEY_SECRET = "secret"
        private const val KEY_LAST_COUNTER = "last_counter"
        private const val KEY_FAILS = "fails"
        private const val KEY_LOCK_UNTIL = "lock_until"
        private const val GCM_IV_BYTES = 12
    }
}
