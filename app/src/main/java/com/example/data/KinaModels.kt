package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class DeliverablePriority(val label: String) {
    ALTA("Alta"),
    MEDIA("Media"),
    BAJA("Baja");

    companion object {
        fun fromRaw(raw: String?): DeliverablePriority {
            val cleaned = raw?.trim()
            return entries.firstOrNull {
                it.label.equals(cleaned, ignoreCase = true) || it.name.equals(cleaned, ignoreCase = true)
            } ?: MEDIA
        }
    }
}

enum class DeliverableBucket {
    EN_CURSO,
    PROXIMOS,
    COMPLETADOS
}

enum class EmotionType(
    val displayLabel: String,
    val message: String,
    val tip: String
) {
    MOTIVADO(
        displayLabel = "Motivado",
        message = "Excelente impulso. Aprovecha este momento con una sola micro-tarea concreta a la vez.",
        tip = "Bloque sugerido: 25 min de foco + 5 min de estiramiento."
    ),
    TRANQUILO(
        displayLabel = "Tranquilo",
        message = "Tu mente está en calma. Es el ritmo ideal para avanzar paso a paso sin prisa.",
        tip = "Bloque sugerido: Completa 2 pasos pequeños e hidrátate."
    ),
    SATURADO(
        displayLabel = "Saturado",
        message = "Es válido sentir la carga. Elige únicamente el Paso 1 de una entrega y pausa 5 minutos después.",
        tip = "Pausa recomendada: Toma agua y aléjate de la pantalla 5 minutos."
    ),
    ESTRESADO(
        displayLabel = "Estresado",
        message = "Respira profundo: inhala 4 segundos, sostén 4 y exhala 6. No tienes que resolver todo hoy.",
        tip = "Pausa recomendada: 3 ciclos de respiración lenta antes de volver."
    );

    companion object {
        fun fromRaw(raw: String?): EmotionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TRANQUILO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MicroTask(
    val id: String = "",
    val titulo: String = "",
    val completada: Boolean = false,
    val fechaSugerida: String = ""
)

@Keep
@IgnoreExtraProperties
data class Deliverable(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val priority: String = DeliverablePriority.MEDIA.label,
    val microTasks: List<MicroTask> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): DeliverablePriority = DeliverablePriority.fromRaw(priority)

    fun effectiveMicroTasks(): List<MicroTask> {
        val mapped = microTasks.map { task ->
            if (task.fechaSugerida.isBlank() && dueDate.isNotBlank()) {
                task.copy(fechaSugerida = dueDate)
            } else {
                task
            }
        }
        return mapped.sortedWith(
            compareBy<MicroTask> { task ->
                if (task.fechaSugerida.isBlank()) 1 else 0
            }.thenBy { task ->
                task.fechaSugerida.ifBlank { "9999-12-31" }
            }.thenBy { task ->
                if (task.completada) 1 else 0
            }.thenBy { task ->
                microTasks.indexOf(task)
            }
        )
    }

    fun isCompletedBucket(): Boolean {
        val tasks = effectiveMicroTasks()
        return tasks.isNotEmpty() && tasks.all { it.completada }
    }

    fun classifyBucket(): DeliverableBucket {
        if (isCompletedBucket()) return DeliverableBucket.COMPLETADOS
        val tasks = effectiveMicroTasks()
        val hasStarted = tasks.isNotEmpty() && tasks.any { it.completada }
        if (priorityEnum() == DeliverablePriority.ALTA || isDueWithinDays(dueDate, 3) || hasStarted) {
            return DeliverableBucket.EN_CURSO
        }
        return DeliverableBucket.PROXIMOS
    }
}

@Keep
@IgnoreExtraProperties
data class EmotionalCheckin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val emotion: String = EmotionType.TRANQUILO.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun emotionEnum(): EmotionType = EmotionType.fromRaw(emotion)
}

fun defaultDueDatePlusDays(days: Int = 2): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun formatIsoDateToDisplay(isoDate: String): String {
    return try {
        val trimmed = isoDate.trim()
        val normalized = if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val date = parser.parse(normalized) ?: run {
            val fallback = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
            fallback.parse(trimmed) ?: return isoDate
        }
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date)
    } catch (_: Exception) {
        isoDate
    }
}

fun formatShortSuggestedDate(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    return try {
        val trimmed = isoDate.trim()
        val normalized = if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = parser.parse(normalized) ?: return ""

        val targetCal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = (targetCal.timeInMillis - todayCal.timeInMillis) / 86_400_000L

        when (diffDays) {
            0L -> "Hoy"
            1L -> "Mañana"
            else -> {
                val fmt = SimpleDateFormat("d MMM", Locale.forLanguageTag("es"))
                fmt.format(parsed)
            }
        }
    } catch (_: Exception) {
        ""
    }
}

fun isDueWithinDays(isoDate: String, maxDays: Int): Boolean {
    return try {
        val trimmed = isoDate.trim()
        val normalizedIso = if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = parser.parse(normalizedIso) ?: run {
            val fallbackParser = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
            fallbackParser.parse(trimmed) ?: return false
        }
        val dueCal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = (dueCal.timeInMillis - todayCal.timeInMillis) / 86_400_000L
        diffDays <= maxDays.toLong()
    } catch (_: Exception) {
        false
    }
}

fun formatCheckinTimeOnly(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

fun formatCheckinDateAndTime(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("dd/MM · HH:mm", Locale.getDefault()).format(date)
}

fun isTimestampToday(timestamp: Timestamp?): Boolean {
    if (timestamp == null) return false
    val cal = Calendar.getInstance().apply { time = timestamp.toDate() }
    val now = Calendar.getInstance()
    return cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
}
