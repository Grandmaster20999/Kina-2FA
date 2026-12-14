package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeliverablePriority
import com.example.data.MicroTask
import com.example.data.defaultDueDatePlusDays
import com.example.data.formatIsoDateToDisplay
import com.example.data.formatShortSuggestedDate
import com.example.ui.AiStepsUiState
import com.example.ui.components.KinaHeader
import com.example.ui.components.KinaMobileShell
import com.example.ui.theme.KinaBorder
import com.example.ui.theme.KinaDanger
import com.example.ui.theme.KinaInkDark
import com.example.ui.theme.KinaLilacBase
import com.example.ui.theme.KinaMuted
import com.example.ui.theme.KinaPlum
import com.example.ui.theme.KinaWhite
import com.example.ui.theme.NunitoSansFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewDeliverableScreen(
    aiStepsState: AiStepsUiState = AiStepsUiState.Idle,
    onGenerateAiSteps: (String, String, String) -> Unit = { _, _, _ -> },
    onClearAiStepsState: () -> Unit = {},
    onBackClick: () -> Unit,
    onSaveDeliverable: (
        title: String,
        description: String,
        dueDate: String,
        priority: DeliverablePriority,
        microTasks: List<MicroTask>,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(defaultDueDatePlusDays(2)) }
    var priority by remember { mutableStateOf(DeliverablePriority.MEDIA) }
    var stepDraft by remember { mutableStateOf("") }
    val steps = remember { mutableStateListOf<MicroTask>() }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(aiStepsState) {
        when (val state = aiStepsState) {
            is AiStepsUiState.Success -> {
                steps.clear()
                steps.addAll(state.steps)
                validationError = "¡${state.steps.size} micro-tareas generadas con éxito con IA!"
                onClearAiStepsState()
            }
            is AiStepsUiState.Error -> {
                validationError = state.message
                onClearAiStepsState()
            }
            else -> {}
        }
    }

    fun addManualStep() {
        val cleaned = stepDraft.trim()
        if (cleaned.isNotEmpty() && steps.size < 30) {
            steps.add(
                MicroTask(
                    id = UUID.randomUUID().toString(),
                    titulo = cleaned,
                    completada = false,
                    fechaSugerida = dueDate
                )
            )
            stepDraft = ""
            validationError = null
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dueDate) {
            try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(dueDate)?.time
            } catch (_: Exception) {
                null
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dueDate = fmt.format(Date(millis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Aceptar", color = KinaPlum, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar", color = KinaMuted, fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = KinaPlum,
                    todayDateBorderColor = KinaPlum,
                    todayContentColor = KinaPlum
                )
            )
        }
    }

    KinaMobileShell(
        header = {
            KinaHeader(onBackClick = onBackClick)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Nueva Entrega",
                color = KinaInkDark,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.semantics { heading() }
            )

            // 1. Título de la tarea
            FieldGroup(label = "Título de la tarea") {
                RoundedWhiteTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    placeholder = "Ej. Tarea: Proyecto de Redes",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("new_deliverable_title_input")
                )
            }

            // 2. Redacta a detalle la tarea
            FieldGroup(label = "Redacta a detalle la tarea") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RoundedWhiteTextField(
                        value = description,
                        onValueChange = {
                            description = it
                            validationError = null
                        },
                        placeholder = "Describe instrucciones, rúbrica o materiales necesarios...",
                        singleLine = false,
                        minLines = 3,
                        modifier = Modifier.testTag("new_deliverable_description_input")
                    )

                    val isAiLoading = aiStepsState is AiStepsUiState.Loading
                    OutlinedButton(
                        onClick = {
                            onGenerateAiSteps(title, description, dueDate)
                        },
                        enabled = !isAiLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("ai_split_button"),
                        shape = RoundedCornerShape(9999.dp),
                        border = BorderStroke(1.5.dp, KinaPlum),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KinaLilacBase.copy(alpha = 0.3f),
                            contentColor = KinaPlum
                        )
                    ) {
                        if (isAiLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = KinaPlum,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Generando pasos con IA...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Dividir pasos con IA",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Fecha límite
            FieldGroup(label = "Fecha límite") {
                val formattedDue = formatIsoDateToDisplay(dueDate)
                Surface(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .semantics {
                            contentDescription = "Fecha límite seleccionada: $formattedDue. Toca para cambiar"
                        }
                        .testTag("new_deliverable_date_picker"),
                    shape = RoundedCornerShape(20.dp),
                    color = KinaWhite,
                    border = BorderStroke(1.dp, KinaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Calendario de fecha límite",
                                tint = KinaPlum,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formattedDue,
                                color = KinaInkDark,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Cambiar",
                            color = KinaPlum,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 4. Nivel de prioridad
            FieldGroup(label = "Nivel de prioridad") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeliverablePriority.entries.forEach { option ->
                        val isSelected = priority == option
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) KinaPlum else KinaLilacBase,
                            animationSpec = tween(180),
                            label = "priority_bg_${option.name}"
                        )
                        Surface(
                            onClick = { priority = option },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                    contentDescription = "Prioridad ${option.label}"
                                }
                                .testTag("priority_${option.label.lowercase()}"),
                            shape = RoundedCornerShape(9999.dp),
                            color = pillBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = KinaWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = option.label,
                                    color = if (isSelected) KinaWhite else KinaInkDark,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 5. Módulo "Pequeñas tareas / Pasos" (Editable / Manual o IA)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = KinaLilacBase.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Pequeñas tareas / Pasos",
                            color = KinaInkDark,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Edita textos, cambia o quita fechas sugeridas, borra pasos o agrega más manualmente.",
                            color = KinaMuted,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    RoundedWhiteTextField(
                        value = stepDraft,
                        onValueChange = { stepDraft = it },
                        placeholder = "Ej. Paso 1: Leer instrucciones y hacer esquema",
                        singleLine = true,
                        cornerRadius = 18,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { addManualStep() }
                        ),
                        modifier = Modifier.testTag("new_step_input")
                    )

                    OutlinedButton(
                        onClick = { addManualStep() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_step_button"),
                        shape = RoundedCornerShape(9999.dp),
                        border = BorderStroke(1.2.dp, KinaPlum),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KinaWhite,
                            contentColor = KinaPlum
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Agregar pequeña tarea",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    steps.forEachIndexed { index, step ->
                        ManualStepRow(
                            index = index,
                            step = step,
                            onRemove = { steps.remove(step) },
                            onUpdateTitle = { newTitle ->
                                val idx = steps.indexOfFirst { it.id == step.id }
                                if (idx != -1) {
                                    steps[idx] = steps[idx].copy(titulo = newTitle)
                                }
                            },
                            onUpdateDate = { newDate ->
                                val idx = steps.indexOfFirst { it.id == step.id }
                                if (idx != -1) {
                                    steps[idx] = steps[idx].copy(fechaSugerida = newDate)
                                }
                            }
                        )
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError.orEmpty(),
                    color = KinaDanger,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        validationError = "Ingresa el título de la entrega."
                        return@Button
                    }
                    if (steps.isEmpty()) {
                        validationError = "Agrega al menos 1 pequeña tarea o usa la IA antes de guardar."
                        return@Button
                    }
                    validationError = null
                    isSaving = true
                    onSaveDeliverable(
                        trimmedTitle,
                        description.trim(),
                        dueDate,
                        priority,
                        steps.toList(),
                        {
                            isSaving = false
                            onBackClick()
                        },
                        { err ->
                            isSaving = false
                            validationError = err
                        }
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_deliverable_button"),
                shape = RoundedCornerShape(9999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinaPlum,
                    contentColor = KinaWhite
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = KinaWhite,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = KinaWhite,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardar Entrega",
                        color = KinaWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FieldGroup(
    label: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            color = KinaInkDark,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun RoundedWhiteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    minLines: Int = 1,
    cornerRadius: Int = 20,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Sentences
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) KinaPlum else KinaBorder,
        animationSpec = tween(180),
        label = "field_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 1.dp,
        animationSpec = tween(180),
        label = "field_border_width"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(cornerRadius.dp),
        color = KinaWhite,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = SolidColor(KinaPlum),
            textStyle = TextStyle(
                fontFamily = NunitoSansFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = KinaInkDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = KinaMuted,
                            fontSize = 14.sp
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualStepRow(
    index: Int,
    step: MicroTask,
    onRemove: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateDate: (String) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(step.titulo) }
    var showStepDatePicker by remember { mutableStateOf(false) }

    if (showStepDatePicker) {
        val initialMillis = remember(step.fechaSugerida) {
            try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(step.fechaSugerida)?.time
            } catch (_: Exception) {
                null
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showStepDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            onUpdateDate(fmt.format(Date(millis)))
                        }
                        showStepDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Aceptar", color = KinaPlum, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStepDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar", color = KinaMuted, fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = KinaPlum,
                    todayDateBorderColor = KinaPlum,
                    todayContentColor = KinaPlum
                )
            )
        }
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRemove()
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
                    .clip(RoundedCornerShape(18.dp))
                    .background(KinaDanger)
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eliminar",
                    color = KinaWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Borrar paso ${index + 1}",
                    tint = KinaWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(18.dp),
            color = KinaWhite,
            border = BorderStroke(1.dp, KinaBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Paso ${index + 1}",
                        color = KinaPlum,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isEditing) {
                                    onUpdateTitle(editText)
                                }
                                isEditing = !isEditing
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (isEditing) "Guardar edición" else "Editar paso",
                                tint = KinaPlum,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Eliminar paso ${index + 1}",
                                tint = KinaDanger,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (isEditing) {
                    RoundedWhiteTextField(
                        value = editText,
                        onValueChange = {
                            editText = it
                            onUpdateTitle(it)
                        },
                        placeholder = "Descripción del paso...",
                        singleLine = true,
                        cornerRadius = 14
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = step.titulo,
                            color = KinaInkDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { showStepDatePicker = true },
                                shape = RoundedCornerShape(99.dp),
                                color = KinaLilacBase.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = KinaPlum,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (step.fechaSugerida.isNotBlank()) formatShortSuggestedDate(step.fechaSugerida) else "Asignar fecha",
                                        color = KinaPlum,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (step.fechaSugerida.isNotBlank()) {
                                TextButton(
                                    onClick = { onUpdateDate("") },
                                    modifier = Modifier.heightIn(min = 24.dp)
                                ) {
                                    Text("Quitar fecha", color = KinaMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
