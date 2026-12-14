package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Deliverable
import com.example.data.DeliverablePriority
import com.example.data.EmotionType
import com.example.data.EmotionalCheckin
import com.example.data.GeminiService
import com.example.data.KinaRepository
import com.example.data.MicroTask
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiStepsUiState {
    data object Idle : AiStepsUiState
    data object Loading : AiStepsUiState
    data class Success(val steps: List<MicroTask>) : AiStepsUiState
    data class Error(val message: String) : AiStepsUiState
}

class KinaViewModel(
    private val repository: KinaRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    preferredNameOnSignup: String?
) : ViewModel() {

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
            emit(
                UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    name = initialDisplayName.ifBlank { "Estudiante" },
                    email = initialEmail
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile(
                id = currentUserId,
                userId = currentUserId,
                name = preferredNameOnSignup?.takeIf { it.isNotBlank() }
                    ?: initialDisplayName.ifBlank { "Estudiante" },
                email = initialEmail
            )
        )

    val deliverablesState: StateFlow<DataUiState<List<Deliverable>>> =
        repository.observeDeliverables(currentUserId)
            .map<List<Deliverable>, DataUiState<List<Deliverable>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing deliverables", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "No se pudieron cargar las entregas"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val checkinsState: StateFlow<DataUiState<List<EmotionalCheckin>>> =
        repository.observeEmotionalCheckins(currentUserId)
            .map<List<EmotionalCheckin>, DataUiState<List<EmotionalCheckin>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing checkins", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "No se pudo cargar tu historial emocional"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _aiStepsState = MutableStateFlow<AiStepsUiState>(AiStepsUiState.Idle)
    val aiStepsState: StateFlow<AiStepsUiState> = _aiStepsState.asStateFlow()

    fun clearAiStepsState() {
        _aiStepsState.value = AiStepsUiState.Idle
    }

    fun generateAiSteps(title: String, description: String, dueDate: String) {
        viewModelScope.launch {
            val trimmedTitle = title.trim()
            val trimmedDesc = description.trim()
            if (trimmedTitle.isEmpty() || trimmedDesc.isEmpty() || !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dueDate)) {
                _aiStepsState.value = AiStepsUiState.Error("Ingresa título, descripción y fecha límite válida (AAAA-MM-DD) antes de dividir con IA.")
                return@launch
            }

            _aiStepsState.value = AiStepsUiState.Loading
            val result = GeminiService.generateSteps(trimmedTitle, trimmedDesc, dueDate)
            if (result.isSuccess) {
                val steps = result.getOrNull().orEmpty()
                _aiStepsState.value = AiStepsUiState.Success(steps)
            } else {
                val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "Error al generar pasos con IA."
                _aiStepsState.value = AiStepsUiState.Error(errorMsg)
            }
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                preferredName = preferredNameOnSignup,
                email = initialEmail
            )
        }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun toggleMicroTask(deliverable: Deliverable, microTaskId: String) {
        viewModelScope.launch {
            val result = repository.toggleMicroTask(currentUserId, deliverable, microTaskId)
            if (result.isFailure) {
                _actionError.value = result.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar la pequeña tarea."
            }
        }
    }

    fun deleteDeliverable(deliverableId: String) {
        viewModelScope.launch {
            val result = repository.deleteDeliverable(currentUserId, deliverableId)
            if (result.isFailure) {
                _actionError.value = result.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo eliminar la entrega."
            }
        }
    }

    fun createDeliverable(
        title: String,
        description: String,
        dueDate: String,
        priority: DeliverablePriority,
        microTasks: List<MicroTask>,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createDeliverable(
                userId = currentUserId,
                title = title,
                description = description,
                dueDate = dueDate,
                priority = priority,
                microTasks = microTasks
            )
            if (result.isSuccess) {
                onSuccess()
            } else {
                onError(
                    result.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo guardar la entrega."
                )
            }
        }
    }

    fun recordEmotionalCheckin(emotion: EmotionType, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addEmotionalCheckin(currentUserId, emotion)
            if (result.isSuccess) {
                onSaved()
            } else {
                _actionError.value = result.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar tu check-in emocional."
            }
        }
    }

    private companion object {
        const val TAG = "KinaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
