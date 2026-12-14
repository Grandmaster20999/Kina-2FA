package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Deliverable
import com.example.data.DeliverableBucket
import com.example.data.formatIsoDateToDisplay
import com.example.data.formatShortSuggestedDate
import com.example.ui.DataUiState
import com.example.ui.components.KinaBottomNav
import com.example.ui.components.KinaBottomTab
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.KinaBackground
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDanger
import com.example.ui.theme.KinaDividerSoft
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaLilacTint
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite

@Composable
fun DeliverablesWallScreen(
    deliverablesState: DataUiState<List<Deliverable>>,
    onBackHome: () -> Unit,
    onCreateNewDeliverable: () -> Unit,
    onToggleMicroTask: (Deliverable, String) -> Unit,
    onDeleteDeliverable: (String) -> Unit,
    onSelectBottomTab: (KinaBottomTab) -> Unit
) {
    var selectedBucket by remember { mutableStateOf(DeliverableBucket.EN_CURSO) }
    var didAutoSelectInitialTab by remember { mutableStateOf(false) }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

    val deliverables = (deliverablesState as? DataUiState.Success)?.data.orEmpty()

    LaunchedEffect(deliverables) {
        if (!didAutoSelectInitialTab && deliverables.isNotEmpty()) {
            val enCursoCount = deliverables.count { it.classifyBucket() == DeliverableBucket.EN_CURSO }
            val proximosCount = deliverables.count { it.classifyBucket() == DeliverableBucket.PROXIMOS }
            val completadosCount = deliverables.count { it.classifyBucket() == DeliverableBucket.COMPLETADOS }
            if (enCursoCount == 0) {
                when {
                    proximosCount > 0 -> {
                        selectedBucket = DeliverableBucket.PROXIMOS
                        didAutoSelectInitialTab = true
                    }
                    completadosCount > 0 -> {
                        selectedBucket = DeliverableBucket.COMPLETADOS
                        didAutoSelectInitialTab = true
                    }
                }
            } else {
                didAutoSelectInitialTab = true
            }
        }
    }

    val filteredDeliverables = remember(deliverables, selectedBucket) {
        deliverables.filter { it.classifyBucket() == selectedBucket }
    }

    KinaMobileShell(
        header = {
            KinaHeader(
                onBackClick = onBackHome,
                rightAction = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Crear nueva entrega",
                                onClick = onCreateNewDeliverable
                            )
                            .testTag("wall_add_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(KinaWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Crear nueva entrega",
                                tint = KinaPlum,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )
        },
        bottomNav = {
            KinaBottomNav(
                activeTab = KinaBottomTab.TAREAS,
                onSelectTab = onSelectBottomTab
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "Muro de Entregas",
                    color = KinaInkDark,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            // 3 Horizontal Tabs (48dp fixed height)
            Row(modifier = Modifier.fillMaxWidth()) {
                WallTabItem(
                    label = "EN CURSO",
                    selected = selectedBucket == DeliverableBucket.EN_CURSO,
                    onClick = {
                        selectedBucket = DeliverableBucket.EN_CURSO
                        didAutoSelectInitialTab = true
                    },
                    testTag = "wall_tab_en_curso",
                    modifier = Modifier.weight(1f)
                )
                WallTabItem(
                    label = "PRÓXIMOS",
                    selected = selectedBucket == DeliverableBucket.PROXIMOS,
                    onClick = {
                        selectedBucket = DeliverableBucket.PROXIMOS
                        didAutoSelectInitialTab = true
                    },
                    testTag = "wall_tab_proximos",
                    modifier = Modifier.weight(1f)
                )
                WallTabItem(
                    label = "COMPLETADOS",
                    selected = selectedBucket == DeliverableBucket.COMPLETADOS,
                    onClick = {
                        selectedBucket = DeliverableBucket.COMPLETADOS
                        didAutoSelectInitialTab = true
                    },
                    testTag = "wall_tab_completados",
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = KinaBorder)

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (deliverablesState) {
                    is DataUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = KinaPlum)
                        }
                    }

                    is DataUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = deliverablesState.message,
                                color = KinaDanger,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is DataUiState.Success -> {
                        if (filteredDeliverables.isEmpty()) {
                            EmptyWallState(
                                bucket = selectedBucket,
                                onCreateNewDeliverable = onCreateNewDeliverable
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredDeliverables,
                                    key = { _, it -> it.id }
                                ) { index, deliverable ->
                                    val expanded = expandedMap[deliverable.id] ?: (index == 0)
                                    DeliverableAccordionItem(
                                        deliverable = deliverable,
                                        expanded = expanded,
                                        onToggleExpand = {
                                            expandedMap[deliverable.id] = !expanded
                                        },
                                        onToggleMicroTask = { stepId ->
                                            onToggleMicroTask(deliverable, stepId)
                                        },
                                        onDelete = {
                                            onDeleteDeliverable(deliverable.id)
                                        }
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

@Composable
private fun WallTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) KinaPlum else KinaMuted,
        animationSpec = tween(180),
        label = "wall_tab_text"
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (selected) KinaPlum else Color.Transparent,
        animationSpec = tween(200),
        label = "wall_tab_indicator"
    )
    Column(
        modifier = modifier
            .height(48.dp)
            .clickable(
                role = Role.Tab,
                onClickLabel = "Ver entregas $label",
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                this.role = Role.Tab
                this.contentDescription = if (selected) "$label, pestaña seleccionada" else "Pestaña $label"
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(indicatorColor)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeliverableAccordionItem(
    deliverable: Deliverable,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMicroTask: (String) -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(KinaDanger)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eliminar",
                    color = KinaWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar entrega",
                    tint = KinaWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        val arrowRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = tween(220),
            label = "accordion_arrow"
        )
        val effectiveTasks = deliverable.effectiveMicroTasks()
        val doneCount = effectiveTasks.count { it.completada }
        val totalCount = effectiveTasks.size
        val progressFraction = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
        val nextPendingStep = effectiveTasks.firstOrNull { !it.completada }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("deliverable_card_${deliverable.id}"),
            shape = RoundedCornerShape(24.dp),
            color = KinaWhite,
            border = BorderStroke(1.dp, KinaBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expanded) "Contraer pasos" else "Expandir pasos",
                        onClick = onToggleExpand
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Fila superior: título y insignia de prioridad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = deliverable.title,
                        color = KinaInkDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(
                                if (deliverable.priority.equals("Alta", ignoreCase = true)) KinaLilacBase else KinaLilacTint
                            )
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Prioridad ${deliverable.priority}",
                            color = KinaPlum,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Línea de resumen: Entrega fecha y N/M subtareas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Entrega: ${formatIsoDateToDisplay(deliverable.dueDate)}",
                        color = KinaMuted,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "$doneCount/$totalCount subtareas",
                        color = KinaInkDark,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Barra de progreso visual (6.dp de altura)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(KinaLilacTint)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(9999.dp))
                            .background(KinaPlum)
                    )
                }

                // Vista previa cuando está contraída
                if (!expanded) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = KinaBackground
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = KinaPlum,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (nextPendingStep != null) {
                                    "Siguiente paso: ${nextPendingStep.titulo}"
                                } else {
                                    "Todas las subtareas completadas"
                                },
                                color = KinaInkDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Botón/píldora explícito con ícono, texto y flecha animada
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = KinaLilacBase.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = KinaPlum,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (expanded) "Ocultar subtareas ($totalCount)" else "Ver subtareas ($totalCount)",
                                color = KinaPlum,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Contraer detalles" else "Expandir detalles",
                            tint = KinaPlum,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }

                // Encabezado interno al expandir
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = KinaDividerSoft)
                        
                        Text(
                            text = "Subtareas ($totalCount)",
                            color = KinaInkDark,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        if (deliverable.description.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = KinaBackground
                            ) {
                                Text(
                                    text = deliverable.description,
                                    color = KinaInkDark,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        effectiveTasks.forEachIndexed { index, step ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        role = Role.Checkbox,
                                        onClickLabel = "Alternar Paso ${index + 1}",
                                        onClick = { onToggleMicroTask(step.id) }
                                    )
                                    .semantics {
                                        stateDescription = if (step.completada) "Completado" else "Pendiente"
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    KinaCheckbox(
                                        checked = step.completada,
                                        contentDesc = "Marcar Paso ${index + 1}: ${step.titulo}",
                                        onCheckedChange = { onToggleMicroTask(step.id) }
                                    )
                                    Text(
                                        text = "Paso ${index + 1}: ${step.titulo}",
                                        color = if (step.completada) KinaMuted else KinaInkDark,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (step.completada) {
                                            TextDecoration.LineThrough
                                        } else {
                                            TextDecoration.None
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                val shortDate = formatShortSuggestedDate(step.fechaSugerida)
                                if (shortDate.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 44.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(KinaLilacTint)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = shortDate,
                                            color = KinaPlum,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("delete_deliverable_${deliverable.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar entrega ${deliverable.title}",
                                    tint = KinaDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Eliminar entrega",
                                    color = KinaDanger,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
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
private fun EmptyWallState(
    bucket: DeliverableBucket,
    onCreateNewDeliverable: () -> Unit
) {
    val (title, subtitle) = when (bucket) {
        DeliverableBucket.EN_CURSO -> "Sin entregas en curso" to
            "Las tareas con fecha cercana o prioridad Alta aparecerán aquí."
        DeliverableBucket.PROXIMOS -> "Sin entregas próximas" to
            "Agrega tus próximas fechas límite para organizarte paso a paso."
        DeliverableBucket.COMPLETADOS -> "Aún no hay completadas" to
            "Marca todas las pequeñas tareas de una entrega para verla aquí."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(KinaLilacBase),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Assignment,
                contentDescription = "Sin entregas en esta sección",
                tint = KinaPlum,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = title,
            color = KinaInkDark,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            color = KinaMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onCreateNewDeliverable,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("wall_empty_new_button"),
            shape = RoundedCornerShape(9999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = KinaPlum,
                contentColor = KinaWhite
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Nueva Entrega",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
