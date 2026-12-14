package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Deliverable
import com.example.data.EmotionalCheckin
import com.example.data.MicroTask
import com.example.data.UserProfile
import com.example.data.formatCheckinTimeOnly
import com.example.data.isTimestampToday
import com.example.ui.DataUiState
import com.example.ui.components.KinaBottomNav
import com.example.ui.components.KinaBottomTab
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDanger
import com.example.ui.theme.KinaInkAlt
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite
import com.example.ui.theme.NunitoSansFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class FocusMicroTaskItem(
    val deliverable: Deliverable,
    val microTask: MicroTask
)

private fun normalizeHomeIsoDate(dateStr: String): String {
    val trimmed = dateStr.trim()
    if (trimmed.length >= 10) {
        val candidate = trimmed.substring(0, 10)
        if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(candidate)) {
            return candidate
        }
    }
    return try {
        val parser = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
        val parsed = parser.parse(trimmed) ?: return trimmed
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
    } catch (_: Exception) {
        trimmed
    }
}

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    deliverablesState: DataUiState<List<Deliverable>>,
    checkinsState: DataUiState<List<EmotionalCheckin>>,
    actionError: String?,
    onClearError: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenRefugio: () -> Unit,
    onOpenWall: () -> Unit,
    onToggleMicroTask: (Deliverable, String) -> Unit,
    onSelectBottomTab: (KinaBottomTab) -> Unit,
    onSessionInvalidated: () -> Unit = {}
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null) {
            onSessionInvalidated()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }

    val deliverables = (deliverablesState as? DataUiState.Success)?.data.orEmpty()
    val checkins = (checkinsState as? DataUiState.Success)?.data.orEmpty()
    val latestCheckin = checkins.firstOrNull()

    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }

    val allMicroTasks by remember(deliverables) {
        derivedStateOf { deliverables.flatMap { it.effectiveMicroTasks() } }
    }
    val completedTasksCount = remember(allMicroTasks) {
        allMicroTasks.count { it.completada }
    }
    val totalTasksCount = allMicroTasks.size
    val progressFraction = if (totalTasksCount > 0) {
        completedTasksCount.toFloat() / totalTasksCount.toFloat()
    } else {
        0f
    }
    val progressPercent = (progressFraction * 100f).toInt()
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(350),
        label = "home_progress"
    )

    val filteredFocusItems by remember(deliverables, searchQuery, todayIso) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val todayItems = deliverables.flatMap { deliverable ->
                deliverable.effectiveMicroTasks().filter { step ->
                    val stepDate = step.fechaSugerida.trim()
                    if (stepDate.isNotEmpty()) {
                        normalizeHomeIsoDate(stepDate) == todayIso
                    } else {
                        normalizeHomeIsoDate(deliverable.dueDate) == todayIso
                    }
                }.map { step -> FocusMicroTaskItem(deliverable, step) }
            }

            if (q.isEmpty()) {
                todayItems
            } else {
                todayItems.filter { item ->
                    item.microTask.titulo.lowercase().contains(q) ||
                        item.deliverable.title.lowercase().contains(q) ||
                        item.deliverable.priority.lowercase().contains(q)
                }
            }
        }
    }

    val firstName = userProfile?.name
        ?.trim()
        ?.substringBefore(" ")
        ?.ifBlank { "Estudiante" }
        ?: "Estudiante"

    KinaMobileShell(
        header = {
            KinaHeader(
                rightAction = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Cerrar sesión",
                                onClick = onSignOutClick
                            )
                            .testTag("home_logout_button"),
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
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Cerrar sesión",
                                tint = KinaWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )
        },
        bottomNav = {
            KinaBottomNav(
                activeTab = KinaBottomTab.HOME,
                onSelectTab = onSelectBottomTab
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Hola $firstName!",
                        color = KinaInkDark,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Avanza a tu ritmo con tus pasos de hoy.",
                        color = KinaMuted,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (!actionError.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = KinaDanger.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, KinaDanger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = actionError,
                                color = KinaDanger,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearError,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar mensaje de aviso",
                                    tint = KinaDanger
                                )
                            }
                        }
                    }
                }
            }

            // Pill Search Bar with clear focus state and 48dp clear button
            item {
                val searchBorderColor by animateColorAsState(
                    targetValue = if (searchFocused) KinaPlum else KinaBorder,
                    animationSpec = tween(180),
                    label = "search_border_color"
                )
                val searchBorderWidth by animateDpAsState(
                    targetValue = if (searchFocused) 2.dp else 1.dp,
                    animationSpec = tween(180),
                    label = "search_border_width"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(9999.dp),
                    color = KinaWhite,
                    border = BorderStroke(searchBorderWidth, searchBorderColor),
                    shadowElevation = if (searchFocused) 2.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Buscar pendientes",
                            tint = if (searchFocused) KinaPlum else KinaMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 14.dp)
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                cursorBrush = SolidColor(KinaPlum),
                                textStyle = TextStyle(
                                    fontFamily = NunitoSansFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KinaInkDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused }
                                    .testTag("home_search_input"),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Buscar pendientes o pequeñas tareas...",
                                            color = KinaMuted,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = "Limpiar búsqueda",
                                        onClick = { searchQuery = "" }
                                    )
                                    .testTag("home_search_clear"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = KinaMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }
                }
            }

            // Ranking emocional card
            item {
                val statusText = latestCheckin?.emotionEnum()?.displayLabel ?: "Sin registro aún"
                val footerText = if (latestCheckin != null && isTimestampToday(latestCheckin.createdAt)) {
                    "Último check-in hoy · ${formatCheckinTimeOnly(latestCheckin.createdAt)}. Toca para abrir El Refugio."
                } else if (latestCheckin != null) {
                    "Toca para registrar cómo te sientes hoy en El Refugio."
                } else {
                    "¿Cómo te sientes hoy frente a tus pendientes? Toca para abrir El Refugio."
                }
                Surface(
                    onClick = onOpenRefugio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "Ranking emocional, estado actual: $statusText. $footerText"
                        }
                        .testTag("home_emotional_ranking_card"),
                    shape = RoundedCornerShape(28.dp),
                    color = KinaLilacBase
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(KinaWhite),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFlorist,
                                    contentDescription = "Bienestar emocional",
                                    tint = KinaPlum,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Ranking emocional",
                                    color = KinaPlum,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Estado actual: $statusText",
                                    color = KinaInkDark,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Refugio",
                                    color = KinaPlum,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Abrir El Refugio",
                                    tint = KinaPlum,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = footerText,
                            color = KinaInkAlt,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Barra de progreso card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Barra de progreso: $progressPercent por ciento, $completedTasksCount de $totalTasksCount pequeñas tareas completadas hoy"
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = KinaWhite,
                    border = BorderStroke(1.dp, KinaBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Barra de progreso",
                                color = KinaInkDark,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$progressPercent%",
                                color = KinaPlum,
                                fontSize = 15.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(9999.dp))
                                .background(KinaLilacTint)
                                .semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(progressFraction, 0f..1f)
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(KinaPlum)
                            )
                        }

                        Text(
                            text = "$completedTasksCount de $totalTasksCount pequeñas tareas completadas hoy",
                            color = KinaMuted,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Enfoque del día header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enfoque del día",
                        color = KinaInkDark,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Ver todas las entregas en el muro",
                                onClick = onOpenWall
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ver muro",
                            color = KinaPlum,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("home_view_wall_button")
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ir a Muro de Entregas",
                            tint = KinaPlum,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            when (deliverablesState) {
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
                        EmptyFocusCard(message = deliverablesState.message)
                    }
                }

                is DataUiState.Success -> {
                    if (filteredFocusItems.isEmpty()) {
                        item {
                            val hasAnyDeliverables = deliverables.isNotEmpty()
                            val msg = if (searchQuery.isNotBlank()) {
                                "No encontramos pequeñas tareas de hoy que coincidan con \"$searchQuery\"."
                            } else if (hasAnyDeliverables) {
                                "No tienes pequeñas tareas programadas para hoy. Toca \"Ver muro\" para ver todas tus entregas."
                            } else {
                                "Aún no tienes pequeñas tareas pendientes. Toca \"Ver muro\" para crear tu primera entrega."
                            }
                            EmptyFocusCard(message = msg)
                        }
                    } else {
                        items(
                            items = filteredFocusItems,
                            key = { "${it.deliverable.id}_${it.microTask.id}" }
                        ) { item ->
                            FocusMicroTaskCard(
                                item = item,
                                onToggle = {
                                    onToggleMicroTask(item.deliverable, item.microTask.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusMicroTaskCard(
    item: FocusMicroTaskItem,
    onToggle: () -> Unit
) {
    val completed = item.microTask.completada
    val badgeBg = if (completed) {
        KinaLilacTint
    } else if (item.deliverable.priority.equals("Alta", ignoreCase = true)) {
        KinaLilacBase
    } else {
        KinaLilacTint
    }

    Surface(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .semantics {
                role = Role.Checkbox
                stateDescription = if (completed) "Completada" else "Pendiente"
            }
            .testTag("focus_task_card_${item.microTask.id}"),
        shape = RoundedCornerShape(24.dp),
        color = KinaWhite,
        border = BorderStroke(1.dp, KinaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KinaCheckbox(
                checked = completed,
                contentDesc = if (completed) {
                    "Desmarcar ${item.microTask.titulo}"
                } else {
                    "Completar ${item.microTask.titulo}"
                },
                onCheckedChange = onToggle
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.microTask.titulo,
                    color = if (completed) KinaMuted else KinaInkDark,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = item.deliverable.title,
                    color = KinaMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (completed) "Hoy" else item.deliverable.priority,
                    color = KinaPlum,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun EmptyFocusCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = KinaWhite,
        border = BorderStroke(1.dp, KinaBorder)
    ) {
        Text(
            text = message,
            color = KinaMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
        )
    }
}

@Composable
fun KinaCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    contentDesc: String = if (checked) "Tarea completada" else "Marcar tarea como completada",
    modifier: Modifier = Modifier
) {
    val boxFill by animateColorAsState(
        targetValue = if (checked) KinaPlum else KinaWhite,
        animationSpec = tween(160),
        label = "checkbox_fill"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Checkbox,
                onClickLabel = contentDesc,
                onClick = onCheckedChange
            )
            .semantics {
                stateDescription = if (checked) "Marcada" else "Sin marcar"
                contentDescription = contentDesc
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(boxFill)
                .border(
                    width = 1.8.dp,
                    color = if (checked) KinaPlum else KinaPlum.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = KinaWhite,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
