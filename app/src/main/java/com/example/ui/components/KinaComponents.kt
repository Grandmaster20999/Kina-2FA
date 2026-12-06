package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KinaBackground
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDesktopOuterBg
import com.example.ui.theme.KinaInkAlt
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite

enum class KinaBottomTab {
    TAREAS,
    HOME,
    EMOCIONES
}

enum class AuthMode {
    LOGIN,
    REGISTER
}

/**
 * Centered mobile shell (max 448.dp) on neutral outer background (#ECECEF) for large screens.
 */
@Composable
fun KinaMobileShell(
    isSplash: Boolean = false,
    header: (@Composable () -> Unit)? = null,
    bottomNav: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val containerBg = if (isSplash) KinaWhite else KinaBackground
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isSplash) KinaWhite else KinaDesktopOuterBg),
        contentAlignment = Alignment.TopCenter
    ) {
        val showSideBorders = !isSplash && maxWidth > 448.dp
        val borderStroke = if (showSideBorders) BorderStroke(1.dp, KinaBorder) else null
        Surface(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            color = containerBg,
            border = borderStroke
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (header != null) {
                    header()
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }
                if (bottomNav != null) {
                    bottomNav()
                }
            }
        }
    }
}

@Composable
fun KinaHeader(
    onBackClick: (() -> Unit)? = null,
    rightAction: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, clip = false),
        color = KinaPlum
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBackClick != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Regresar a la pantalla anterior",
                                onClick = onBackClick
                            )
                            .testTag("header_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(KinaWhite.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Regresar",
                                tint = KinaWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Text(
                    text = "KINA",
                    color = KinaWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
            }

            if (rightAction != null) {
                rightAction()
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
fun KinaBottomNav(
    activeTab: KinaBottomTab,
    onSelectTab: (KinaBottomTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = KinaWhite,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = KinaBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 6.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "Tareas",
                    contentDesc = "Ir a Muro de Entregas",
                    selected = activeTab == KinaBottomTab.TAREAS,
                    selectedIcon = Icons.Filled.AssignmentTurnedIn,
                    unselectedIcon = Icons.Outlined.AssignmentTurnedIn,
                    testTag = "nav_tab_tareas",
                    onClick = { onSelectTab(KinaBottomTab.TAREAS) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "Home",
                    contentDesc = "Ir a pantalla principal Home",
                    selected = activeTab == KinaBottomTab.HOME,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    testTag = "nav_tab_home",
                    onClick = { onSelectTab(KinaBottomTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "Emociones",
                    contentDesc = "Ir a El Refugio de bienestar emocional",
                    selected = activeTab == KinaBottomTab.EMOCIONES,
                    selectedIcon = Icons.Filled.Favorite,
                    unselectedIcon = Icons.Outlined.FavoriteBorder,
                    testTag = "nav_tab_emociones",
                    onClick = { onSelectTab(KinaBottomTab.EMOCIONES) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    contentDesc: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) KinaPlum else KinaMuted,
        animationSpec = tween(180),
        label = "nav_tint"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) KinaLilacTint else Color.Transparent,
        animationSpec = tween(200),
        label = "nav_pill_bg"
    )
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                role = Role.Tab,
                onClickLabel = contentDesc,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                this.role = Role.Tab
                this.contentDescription = if (selected) "$label, pestaña activa" else contentDesc
            }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9999.dp))
                .background(pillColor)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tintColor,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun AuthModeSwitcher(
    mode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9999.dp))
            .background(KinaLilacBase)
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / 2
        val indicatorOffset by animateDpAsState(
            targetValue = if (mode == AuthMode.LOGIN) 0.dp else tabWidth,
            animationSpec = tween(durationMillis = 300, easing = easing),
            label = "auth_switcher_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .height(44.dp)
                .shadow(2.dp, RoundedCornerShape(9999.dp))
                .clip(RoundedCornerShape(9999.dp))
                .background(KinaPlum)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            val loginSelected = mode == AuthMode.LOGIN
            val registerSelected = mode == AuthMode.REGISTER

            val loginTextColor by animateColorAsState(
                targetValue = if (loginSelected) KinaWhite else KinaInkAlt,
                animationSpec = tween(200),
                label = "login_text"
            )
            val registerTextColor by animateColorAsState(
                targetValue = if (registerSelected) KinaWhite else KinaInkAlt,
                animationSpec = tween(200),
                label = "register_text"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(9999.dp))
                    .clickable(
                        role = Role.Tab,
                        onClickLabel = "Cambiar a Inicio Sesión",
                        onClick = { onModeChange(AuthMode.LOGIN) }
                    )
                    .semantics {
                        selected = loginSelected
                        role = Role.Tab
                    }
                    .testTag("auth_tab_login"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Inicio Sesión",
                    color = loginTextColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(9999.dp))
                    .clickable(
                        role = Role.Tab,
                        onClickLabel = "Cambiar a Registro",
                        onClick = { onModeChange(AuthMode.REGISTER) }
                    )
                    .semantics {
                        selected = registerSelected
                        role = Role.Tab
                    }
                    .testTag("auth_tab_register"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Registro",
                    color = registerTextColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun KinaLogo(
    size: Dp = 192.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) {
                contentDescription = "Logotipo de KINA, plataforma de organización académica y bienestar emocional"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val strokeWidth = w * 0.055f

            val leftBrain = Path().apply {
                moveTo(w * 0.47f, h * 0.16f)
                cubicTo(w * 0.25f, h * 0.12f, w * 0.12f, h * 0.28f, w * 0.14f, h * 0.45f)
                cubicTo(w * 0.08f, h * 0.54f, w * 0.12f, h * 0.72f, w * 0.25f, h * 0.78f)
                cubicTo(w * 0.30f, h * 0.88f, w * 0.45f, h * 0.88f, w * 0.47f, h * 0.78f)
                close()
            }
            val rightBrain = Path().apply {
                moveTo(w * 0.53f, h * 0.16f)
                cubicTo(w * 0.75f, h * 0.12f, w * 0.88f, h * 0.28f, w * 0.86f, h * 0.45f)
                cubicTo(w * 0.92f, h * 0.54f, w * 0.88f, h * 0.72f, w * 0.75f, h * 0.78f)
                cubicTo(w * 0.70f, h * 0.88f, w * 0.55f, h * 0.88f, w * 0.53f, h * 0.78f)
                close()
            }

            drawPath(path = leftBrain, color = KinaLilacBase.copy(alpha = 0.35f))
            drawPath(path = rightBrain, color = KinaLilacBase.copy(alpha = 0.35f))

            drawPath(
                path = leftBrain,
                color = KinaPlum,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rightBrain,
                color = KinaPlum,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val nodesLeft = listOf(
                Offset(w * 0.31f, h * 0.33f),
                Offset(w * 0.24f, h * 0.52f),
                Offset(w * 0.37f, h * 0.65f)
            )
            val nodesRight = listOf(
                Offset(w * 0.69f, h * 0.33f),
                Offset(w * 0.76f, h * 0.52f),
                Offset(w * 0.63f, h * 0.65f)
            )

            drawLine(KinaPlum, nodesLeft[0], nodesLeft[1], strokeWidth = strokeWidth * 0.7f, cap = StrokeCap.Round)
            drawLine(KinaPlum, nodesLeft[1], nodesLeft[2], strokeWidth = strokeWidth * 0.7f, cap = StrokeCap.Round)
            drawLine(KinaPlum, nodesLeft[0], nodesLeft[2], strokeWidth = strokeWidth * 0.5f, cap = StrokeCap.Round)

            drawLine(KinaPlum, nodesRight[0], nodesRight[1], strokeWidth = strokeWidth * 0.7f, cap = StrokeCap.Round)
            drawLine(KinaPlum, nodesRight[1], nodesRight[2], strokeWidth = strokeWidth * 0.7f, cap = StrokeCap.Round)
            drawLine(KinaPlum, nodesRight[0], nodesRight[2], strokeWidth = strokeWidth * 0.5f, cap = StrokeCap.Round)

            (nodesLeft + nodesRight).forEach { node ->
                drawCircle(color = KinaWhite, radius = w * 0.055f, center = node)
                drawCircle(
                    color = KinaPlum,
                    radius = w * 0.055f,
                    center = node,
                    style = Stroke(width = strokeWidth * 0.65f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "KINA",
            color = KinaPlum,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.2.sp,
            style = MaterialTheme.typography.displaySmall
        )
    }
}
