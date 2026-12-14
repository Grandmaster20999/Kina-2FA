package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AuthMode
import com.example.ui.components.AuthModeSwitcher
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDanger
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaPlumHover
import com.example.ui.theme.KinaWhite
import com.example.ui.theme.NunitoSansFontFamily
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthMultiFactorException
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
    initialMode: AuthMode,
    pendingMultiFactorResolver: MultiFactorResolver?,
    onMultiFactorRequired: (MultiFactorResolver) -> Unit,
    onClearMultiFactor: () -> Unit,
    onBackToSplash: () -> Unit,
    onAuthSuccess: (preferredName: String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }

    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    // Login state
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Register state
    var registerName by remember { mutableStateOf("") }
    var registerEmail by remember { mutableStateOf("") }
    var registerPassword by remember { mutableStateOf("") }
    var registerPasswordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val primaryButtonInteraction = remember { MutableInteractionSource() }
    val primaryPressed by primaryButtonInteraction.collectIsPressedAsState()
    val primaryScale by animateFloatAsState(
        targetValue = if (primaryPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "auth_btn_scale"
    )

    fun submitLogin() {
        val email = loginEmail.trim()
        val password = loginPassword
        if (email.isEmpty() || !email.contains("@")) {
            errorMessage = "Ingresa un correo electrónico válido."
            return
        }
        if (password.isEmpty()) {
            errorMessage = "Ingresa tu contraseña."
            return
        }
        errorMessage = null
        onClearMultiFactor()
        isLoading = true
        scope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                isLoading = false
                onAuthSuccess(null)
            } catch (mfa: FirebaseAuthMultiFactorException) {
                isLoading = false
                onMultiFactorRequired(mfa.resolver)
            } catch (e: Exception) {
                isLoading = false
                errorMessage = mapFirebaseAuthError(e)
            }
        }
    }

    fun submitRegister() {
        val name = registerName.trim()
        val email = registerEmail.trim()
        val password = registerPassword
        if (name.isEmpty()) {
            errorMessage = "Ingresa tu nombre para continuar."
            return
        }
        if (email.isEmpty() || !email.contains("@")) {
            errorMessage = "Ingresa un correo electrónico válido con '@'."
            return
        }
        if (password.length < 6) {
            errorMessage = "La contraseña debe tener al menos 6 caracteres."
            return
        }
        errorMessage = null
        onClearMultiFactor()
        isLoading = true
        scope.launch {
            try {
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val createdUser = result.user
                if (createdUser != null) {
                    val profileRequest = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    createdUser.updateProfile(profileRequest).await()
                    try {
                        createdUser.sendEmailVerification().await()
                    } catch (_: Exception) {
                        // Verification email failure should not crash account creation
                    }
                }
                isLoading = false
                onAuthSuccess(name)
            } catch (e: Exception) {
                isLoading = false
                errorMessage = mapFirebaseAuthError(e)
            }
        }
    }

    KinaMobileShell(
        header = {
            KinaHeader(onBackClick = onBackToSplash)
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 472.dp),
                shape = RoundedCornerShape(28.dp),
                color = KinaWhite,
                border = BorderStroke(1.dp, KinaBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthModeSwitcher(
                        mode = mode,
                        onModeChange = { nextMode ->
                            mode = nextMode
                            errorMessage = null
                            onClearMultiFactor()
                        }
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    AnimatedContent(
                        targetState = mode,
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = {
                            val direction = if (targetState == AuthMode.REGISTER) 1 else -1
                            (slideInHorizontally(tween(220)) { it / 6 * direction } + fadeIn(tween(220)))
                                .togetherWith(
                                    slideOutHorizontally(tween(200)) { -it / 6 * direction } + fadeOut(tween(180))
                                )
                        },
                        label = "auth_mode_content"
                    ) { currentMode ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (currentMode == AuthMode.LOGIN) {
                                    "Bienvenido a Kina"
                                } else {
                                    "Registro - Kina App"
                                },
                                color = KinaInkDark,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() }
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            if (currentMode == AuthMode.LOGIN) {
                                AuthUnderlineField(
                                    value = loginEmail,
                                    onValueChange = {
                                        loginEmail = it
                                        errorMessage = null
                                        onClearMultiFactor()
                                    },
                                    placeholder = "Correo electrónico",
                                    leadingIcon = Icons.Rounded.Email,
                                    leadingIconDesc = "Campo de correo electrónico",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.testTag("login_email_input")
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                AuthUnderlineField(
                                    value = loginPassword,
                                    onValueChange = {
                                        loginPassword = it
                                        errorMessage = null
                                        onClearMultiFactor()
                                    },
                                    placeholder = "Contraseña",
                                    leadingIcon = Icons.Rounded.Lock,
                                    leadingIconDesc = "Campo de contraseña",
                                    isPassword = true,
                                    passwordVisible = loginPasswordVisible,
                                    onTogglePasswordVisibility = {
                                        loginPasswordVisible = !loginPasswordVisible
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitLogin() }
                                    ),
                                    modifier = Modifier.testTag("login_password_input")
                                )

                                if (pendingMultiFactorResolver != null) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mfa_pending_banner"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = KinaLilacTint,
                                        border = BorderStroke(1.dp, KinaPlum.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = "Segundo factor requerido",
                                                tint = KinaPlum,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Tu cuenta tiene verificación en dos pasos (2FA) activa. Acceso detenido hasta completar el segundo factor.",
                                                color = KinaInkDark,
                                                fontSize = 12.5.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            } else {
                                AuthUnderlineField(
                                    value = registerName,
                                    onValueChange = {
                                        registerName = it
                                        errorMessage = null
                                    },
                                    placeholder = "Nombre",
                                    leadingIcon = Icons.Rounded.Person,
                                    leadingIconDesc = "Campo de nombre",
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.testTag("register_name_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                AuthUnderlineField(
                                    value = registerEmail,
                                    onValueChange = {
                                        registerEmail = it
                                        errorMessage = null
                                    },
                                    placeholder = "Correo electrónico",
                                    leadingIcon = Icons.Rounded.Email,
                                    leadingIconDesc = "Campo de correo electrónico",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.testTag("register_email_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                AuthUnderlineField(
                                    value = registerPassword,
                                    onValueChange = {
                                        registerPassword = it
                                        errorMessage = null
                                    },
                                    placeholder = "Contraseña (mín. 6 caracteres)",
                                    leadingIcon = Icons.Rounded.Lock,
                                    leadingIconDesc = "Campo de contraseña",
                                    isPassword = true,
                                    passwordVisible = registerPasswordVisible,
                                    onTogglePasswordVisibility = {
                                        registerPasswordVisible = !registerPasswordVisible
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitRegister() }
                                    ),
                                    modifier = Modifier.testTag("register_password_input")
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 24.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        color = KinaDanger,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    if (currentMode == AuthMode.LOGIN) {
                                        submitLogin()
                                    } else {
                                        submitRegister()
                                    }
                                },
                                enabled = !isLoading,
                                interactionSource = primaryButtonInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .scale(primaryScale)
                                    .testTag(
                                        if (currentMode == AuthMode.LOGIN) {
                                            "auth_login_button"
                                        } else {
                                            "auth_signup_button"
                                        }
                                    ),
                                shape = RoundedCornerShape(9999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (primaryPressed) KinaPlumHover else KinaPlum,
                                    contentColor = KinaWhite,
                                    disabledContainerColor = KinaPlum.copy(alpha = 0.7f),
                                    disabledContentColor = KinaWhite
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = KinaWhite,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (currentMode == AuthMode.LOGIN) {
                                            Icons.AutoMirrored.Rounded.Login
                                        } else {
                                            Icons.Rounded.PersonAdd
                                        },
                                        contentDescription = null,
                                        tint = KinaWhite,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (currentMode == AuthMode.LOGIN) {
                                            "Iniciar sesión"
                                        } else {
                                            "Crear cuenta"
                                        },
                                        color = KinaWhite,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = if (currentMode == AuthMode.LOGIN) {
                                            "Ir a crear cuenta"
                                        } else {
                                            "Ir a iniciar sesión"
                                        },
                                        onClick = {
                                            mode = if (currentMode == AuthMode.LOGIN) {
                                                AuthMode.REGISTER
                                            } else {
                                                AuthMode.LOGIN
                                            }
                                            errorMessage = null
                                            onClearMultiFactor()
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("auth_switch_mode_link"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = KinaMuted,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        ) {
                                            append(
                                                if (currentMode == AuthMode.LOGIN) {
                                                    "¿No tienes cuenta? "
                                                } else {
                                                    "¿Ya tienes cuenta? "
                                                }
                                            )
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = KinaPlum,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        ) {
                                            append(
                                                if (currentMode == AuthMode.LOGIN) {
                                                    "Regístrate"
                                                } else {
                                                    "Inicia sesión"
                                                }
                                            )
                                        }
                                    },
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthUnderlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    leadingIconDesc: String,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val lineColor by animateColorAsState(
        targetValue = if (isFocused) KinaPlum else KinaLilacBase,
        animationSpec = tween(180),
        label = "underline_color"
    )
    val focusBg by animateColorAsState(
        targetValue = if (isFocused) KinaLilacTint.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(180),
        label = "underline_bg"
    )
    val lineWidth = if (isFocused) 2.dp else 1.dp

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(KinaPlum),
        textStyle = TextStyle(
            fontFamily = NunitoSansFontFamily,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = KinaInkDark
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(focusBg, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .drawBehind {
                val y = size.height - lineWidth.toPx() / 2
                drawLine(
                    color = lineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = lineWidth.toPx()
                )
            }
            .padding(start = 8.dp, end = if (isPassword) 0.dp else 8.dp, top = 6.dp, bottom = 6.dp),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = leadingIconDesc,
                    tint = if (isFocused) KinaPlum else KinaMuted,
                    modifier = Modifier.size(19.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = KinaMuted,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    innerTextField()
                }
                if (isPassword && onTogglePasswordVisibility != null) {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (passwordVisible) {
                                "Ocultar contraseña"
                            } else {
                                "Mostrar contraseña"
                            },
                            tint = KinaMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}

private fun mapFirebaseAuthError(exception: Exception): String {
    if (exception is FirebaseAuthException) {
        return when (exception.errorCode) {
            "ERROR_INVALID_EMAIL" -> "El formato del correo electrónico no es válido."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                "Correo o contraseña incorrectos."
            "ERROR_USER_NOT_FOUND" -> "No existe una cuenta registrada con ese correo."
            "ERROR_USER_DISABLED" -> "Esta cuenta ha sido deshabilitada."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Este correo electrónico ya está registrado."
            "ERROR_WEAK_PASSWORD" -> "La contraseña es muy débil (mínimo 6 caracteres)."
            "ERROR_TOO_MANY_REQUESTS" -> "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Sin conexión a internet. Verifica tu red."
            else -> exception.localizedMessage ?: "No pudimos completar la autenticación."
        }
    }
    return exception.localizedMessage ?: "No pudimos completar la autenticación."
}
