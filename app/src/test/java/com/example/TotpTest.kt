package com.example

import com.example.security.Base32
import com.example.security.Totp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpTest {
    // Secreto de prueba del RFC 6238 (SHA1): "12345678901234567890"
    private val secret = "12345678901234567890".toByteArray()

    @Test fun rfc6238_vectors() {
        // Vectores del RFC 6238 Apéndice B (8 dígitos)
        assertEquals("94287082", Totp.codeAt(secret, 59_000L, 8))
        assertEquals("07081804", Totp.codeAt(secret, 1_111_111_109_000L, 8))
        assertEquals("14050471", Totp.codeAt(secret, 1_111_111_111_000L, 8))
        assertEquals("89005924", Totp.codeAt(secret, 1_234_567_890_000L, 8))
        assertEquals("69279037", Totp.codeAt(secret, 2_000_000_000_000L, 8))
    }

    @Test fun base32_roundtrip_and_known_value() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", Base32.encode(secret))
        assertTrue(secret.contentEquals(Base32.decode(Base32.encode(secret))))
    }

    @Test fun correct_code_is_valid() {
        val t = 1_700_000_000_000L
        val code = Totp.codeAt(secret, t)
        val r = Totp.verify(secret, code, t, -1)
        assertEquals(Totp.Result.Valid(Totp.counterFor(t)), r)
    }

    @Test fun wrong_code_is_invalid() {
        val t = 1_700_000_000_000L
        val good = Totp.codeAt(secret, t)
        val bad = if (good == "000000") "000001" else "000000"
        assertEquals(Totp.Result.Invalid, Totp.verify(secret, bad, t, -1))
        assertEquals(Totp.Result.Invalid, Totp.verify(secret, "12ab56", t, -1))
        assertEquals(Totp.Result.Invalid, Totp.verify(secret, "123", t, -1))
    }

    @Test fun old_code_is_expired() {
        val t = 1_700_000_000_000L
        val old = Totp.codeAt(secret, t - 5 * 30_000L) // 150 s atrás
        assertEquals(Totp.Result.Expired, Totp.verify(secret, old, t, -1))
    }

    @Test fun drift_of_one_step_is_accepted() {
        val t = 1_700_000_000_000L
        val prev = Totp.codeAt(secret, t - 30_000L)
        assertTrue(Totp.verify(secret, prev, t, -1) is Totp.Result.Valid)
    }

    @Test fun reused_code_is_rejected() {
        val t = 1_700_000_000_000L
        val code = Totp.codeAt(secret, t)
        val first = Totp.verify(secret, code, t, -1) as Totp.Result.Valid
        assertEquals(Totp.Result.Reused, Totp.verify(secret, code, t + 5_000L, first.counter))
    }
}
