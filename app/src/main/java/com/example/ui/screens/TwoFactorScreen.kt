package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.runtime.saveable.rememberSaveable
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.Base32
import com.example.security.Totp
import com.example.security.TwoFactorManager
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDanger
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Pantalla del segundo factor.
 * - Si el usuario NO tiene 2FA: muestra QR/secreto y pide un primer código para activarlo.
 * - Si ya lo tiene: pide el código de 6 dígitos de su app autenticadora.
 * Mientras esta pantalla esté visible, el Panel Principal no existe en el árbol de la UI.
 */
@Composable
fun TwoFactorScreen(
    uid: String,
    accountLabel: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember(uid) { TwoFactorManager(context, uid) }
    val enrolled = remember(uid) { manager.isEnrolled() }
    // El secreto nuevo solo vive en memoria hasta que el usuario confirma con un código válido.
    val secretText: String = rememberSaveable(uid) { Base32.encode(Totp.generateSecret()) }
    val newSecret: ByteArray? = remember(secretText, enrolled) {
        if (enrolled) null else Base32.decode(secretText)
    }

    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var lockedUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Reloj para el contador de bloqueo y los segundos restantes del código.
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    val locked = now < lockedUntil
    val secondsLeftInStep = Totp.STEP_SECONDS - (now / 1000L) % Totp.STEP_SECONDS

    fun submit() {
        if (locked) return
        if (newSecret != null) {
            if (manager.confirmEnrollment(newSecret, code)) onVerified()
            else error = "Código incorrecto. Revisa que tu app muestre el código actual."
            return
        }
        when (val o = manager.verifyLogin(code)) {
            TwoFactorManager.Outcome.Success -> onVerified()
            is TwoFactorManager.Outcome.LockedOut -> {
                lockedUntil = System.currentTimeMillis() + o.remainingMillis
                error = "Demasiados intentos. Espera ${o.remainingMillis / 1000} s."
            }
            is TwoFactorManager.Outcome.Failure -> {
                error = when (o.result) {
                    Totp.Result.Expired -> "Ese código ya expiró. Usa el que aparece ahora."
                    Totp.Result.Reused -> "Ese código ya fue usado. Espera al siguiente (cambia cada 30 s)."
                    else -> "Código incorrecto."
                } + " Intentos restantes: ${o.attemptsLeft}."
            }
            TwoFactorManager.Outcome.NotEnrolled -> error = "No hay 2FA configurado en este dispositivo."
        }
        code = ""
    }

    KinaMobileShell(header = { KinaHeader(onBackClick = onCancel) }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = KinaWhite,
                border = BorderStroke(1.dp, KinaBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (newSecret != null) "Activa la verificación en dos pasos" else "Verificación en dos pasos",
                        color = KinaInkDark, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    if (newSecret != null) {
                        Text(
                            "1. Escanea el QR con Google Authenticator, Authy u otra app.\n" +
                                "2. Escribe el código de 6 dígitos que te muestre.",
                            color = KinaMuted, fontSize = 13.sp
                        )
                        val uri = remember(newSecret) { Totp.otpAuthUri("Kina", accountLabel, newSecret) }
                        val qr = remember(uri) { qrBitmap(uri, 512) }
                        Image(
                            bitmap = qr.asImageBitmap(),
                            contentDescription = "Código QR para la app autenticadora",
                            modifier = Modifier.size(200.dp).testTag("totp_qr")
                        )
                        Text("¿No puedes escanear? Ingresa esta clave manualmente:", color = KinaMuted, fontSize = 12.sp)
                        Surface(shape = RoundedCornerShape(12.dp), color = KinaLilacTint) {
                            Text(
                                Base32.encode(newSecret).chunked(4).joinToString(" "),
                                modifier = Modifier.padding(12.dp).testTag("totp_secret_text"),
                                color = KinaPlum, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                            )
                        }
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                                } catch (e: Exception) {
                                    error = "No encontré una app autenticadora instalada."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("totp_open_authenticator"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinaLilacTint, contentColor = KinaPlum)
                        ) { Text("Abrir en mi app autenticadora", fontWeight = FontWeight.Bold) }

                        TextButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("clave", Base32.encode(newSecret)))
                            }
                        ) { Text("Copiar clave", color = KinaMuted) }
                    } else {
                        Text(
                            "Abre tu app autenticadora y escribe el código de 6 dígitos de Kina.",
                            color = KinaMuted, fontSize = 13.sp, textAlign = TextAlign.Center
                        )
                    }

                    OutlinedTextField(
                        value = code,
                        onValueChange = { v ->
                            code = v.filter { it.isDigit() }.take(Totp.DIGITS)
                            error = null
                        },
                        label = { Text("Código de 6 dígitos") },
                        singleLine = true,
                        enabled = !locked,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("totp_code_input")
                    )
                    Text(
                        "El código cambia en ${secondsLeftInStep} s",
                        color = KinaMuted, fontSize = 12.sp
                    )

                    val msg = if (locked) "Bloqueado ${((lockedUntil - now) / 1000) + 1} s por demasiados intentos." else error
                    if (msg != null) {
                        Text(msg, color = KinaDanger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("totp_error"))
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { submit() },
                        enabled = code.length == Totp.DIGITS && !locked,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("totp_submit"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KinaPlum, contentColor = KinaWhite)
                    ) { Text(if (newSecret != null) "Activar y entrar" else "Verificar", color = KinaWhite, fontWeight = FontWeight.Bold) }

                    TextButton(onClick = onCancel) { Text("Cancelar y cerrar sesión", color = KinaMuted) }
                }
            }
        }
    }
}

private fun qrBitmap(text: String, size: Int): Bitmap {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) {
        bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
    }
    return bmp
}
