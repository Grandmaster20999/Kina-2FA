package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.EmotionType
import com.example.data.EmotionalCheckin
import com.example.data.formatCheckinDateAndTime
import com.example.ui.DataUiState
import com.example.ui.components.KinaBottomNav
import com.example.ui.components.KinaBottomTab
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.KinaBackground
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaModalBackdrop
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite

@Composable
fun RefugioScreen(
    checkinsState: DataUiState<List<EmotionalCheckin>>,
    onBackHome: () -> Unit,
    onRecordCheckin: (EmotionType) -> Unit,
    onSelectBottomTab: (KinaBottomTab) -> Unit
) {
    val checkins = (checkinsState as? DataUiState.Success)?.data.orEmpty()
    val latestEmotion = checkins.firstOrNull()?.emotionEnum()
    var activeModalEmotion by remember { mutableStateOf<EmotionType?>(null) }

    if (activeModalEmotion != null) {
        EmotionalContainmentModal(
            emotion = activeModalEmotion!!,
            onDismiss = { activeModalEmotion = null }
        )
    }

    KinaMobileShell(
        header = {
            KinaHeader(onBackClick = onBackHome)
        },
        bottomNav = {
            KinaBottomNav(
                activeTab = KinaBottomTab.EMOCIONES,
                onSelectTab = onSelectBottomTab
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = "El Refugio",
                    color = KinaInkDark,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            item {
                Text(
                    text = "¿Cómo te sientes hoy frente a tus pendientes?",
                    color = KinaInkDark,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // 2x2 Grid of 4 Emotion Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EmotionGridCard(
                            emotion = EmotionType.MOTIVADO,
                            selected = latestEmotion == EmotionType.MOTIVADO,
                            onClick = {
                                onRecordCheckin(EmotionType.MOTIVADO)
                                activeModalEmotion = EmotionType.MOTIVADO
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EmotionGridCard(
                            emotion = EmotionType.TRANQUILO,
                            selected = latestEmotion == EmotionType.TRANQUILO,
                            onClick = {
                                onRecordCheckin(EmotionType.TRANQUILO)
                                activeModalEmotion = EmotionType.TRANQUILO
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EmotionGridCard(
                            emotion = EmotionType.SATURADO,
                            selected = latestEmotion == EmotionType.SATURADO,
                            onClick = {
                                onRecordCheckin(EmotionType.SATURADO)
                                activeModalEmotion = EmotionType.SATURADO
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EmotionGridCard(
                            emotion = EmotionType.ESTRESADO,
                            selected = latestEmotion == EmotionType.ESTRESADO,
                            onClick = {
                                onRecordCheckin(EmotionType.ESTRESADO)
                                activeModalEmotion = EmotionType.ESTRESADO
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Historial reciente",
                    color = KinaInkDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            when (checkinsState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = KinaPlum)
                        }
                    }
                }

                is DataUiState.Error -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = KinaWhite,
                            border = BorderStroke(1.dp, KinaBorder)
                        ) {
                            Text(
                                text = checkinsState.message,
                                color = KinaMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(20.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is DataUiState.Success -> {
                    if (checkins.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = KinaWhite,
                                border = BorderStroke(1.dp, KinaBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(KinaLilacBase),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = "Sin registros emocionales aún",
                                            tint = KinaPlum,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = "Sin registros emocionales",
                                        color = KinaInkDark,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = {
                                            onRecordCheckin(EmotionType.TRANQUILO)
                                            activeModalEmotion = EmotionType.TRANQUILO
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("refugio_first_checkin_button"),
                                        shape = RoundedCornerShape(9999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinaPlum,
                                            contentColor = KinaWhite
                                        )
                                    ) {
                                        Text(
                                            text = "Registrar primer check-in",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = checkins.take(6),
                            key = { it.id }
                        ) { checkin ->
                            val emotion = checkin.emotionEnum()
                            val formattedTime = formatCheckinDateAndTime(checkin.createdAt)
                            Surface(
                                onClick = { activeModalEmotion = emotion },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .semantics {
                                        contentDescription = "Registro emocional ${emotion.displayLabel}, $formattedTime. Toca para ver consejo"
                                    }
                                    .testTag("checkin_history_${checkin.id}"),
                                shape = RoundedCornerShape(20.dp),
                                color = KinaWhite,
                                border = BorderStroke(1.dp, KinaBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(KinaLilacTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = emotionIcon(emotion),
                                            contentDescription = emotion.displayLabel,
                                            tint = KinaPlum,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = emotion.displayLabel,
                                            color = KinaInkDark,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formattedTime,
                                            color = KinaMuted,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Consejo",
                                            color = KinaPlum,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Ver recomendación de bienestar",
                                            tint = KinaPlum,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmotionGridCard(
    emotion: EmotionType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "emotion_card_scale"
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) KinaLilacBase else KinaWhite,
        animationSpec = tween(200),
        label = "emotion_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) KinaPlum else KinaBorder,
        animationSpec = tween(200),
        label = "emotion_card_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(200),
        label = "emotion_card_border_w"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 124.dp)
            .scale(scale)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = "Registrar estado emocional ${emotion.displayLabel}"
            }
            .testTag("emotion_card_${emotion.name.lowercase()}"),
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (selected) KinaPlum else KinaLilacTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = emotionIcon(emotion),
                    contentDescription = "Ícono de ${emotion.displayLabel}",
                    tint = if (selected) KinaWhite else KinaPlum,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = emotion.name,
                color = if (selected) KinaPlum else KinaInkDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun EmotionalContainmentModal(
    emotion: EmotionType,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KinaModalBackdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .semantics {
                        paneTitle = "Registro emocional: ${emotion.displayLabel}"
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("emotional_containment_modal"),
                shape = RoundedCornerShape(28.dp),
                color = KinaWhite,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(KinaLilacBase),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = emotionIcon(emotion),
                            contentDescription = "Estado ${emotion.displayLabel}",
                            tint = KinaPlum,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = "Registro: ${emotion.displayLabel}",
                        color = KinaInkDark,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = emotion.message,
                        color = KinaInkDark,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = KinaBackground
                    ) {
                        Text(
                            text = emotion.tip,
                            color = KinaPlum,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("modal_understood_button"),
                        shape = RoundedCornerShape(9999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KinaPlum,
                            contentColor = KinaWhite
                        )
                    ) {
                        Text(
                            text = "Entendido",
                            color = KinaWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun emotionIcon(emotion: EmotionType): ImageVector = when (emotion) {
    EmotionType.MOTIVADO -> Icons.Rounded.LocalFireDepartment
    EmotionType.TRANQUILO -> Icons.Rounded.Eco
    EmotionType.SATURADO -> Icons.Rounded.Cloud
    EmotionType.ESTRESADO -> Icons.Rounded.Air
}
