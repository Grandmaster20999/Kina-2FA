package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KinaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun ensureUserProfile(
        userId: String,
        preferredName: String?,
        email: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión inválida para actualizar el perfil." }
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            val cleanPreferred = preferredName?.trim()?.take(80).orEmpty()
            val cleanEmail = email?.trim()?.take(160).orEmpty()
            if (!existing.exists()) {
                val resolvedName = cleanPreferred.ifBlank {
                    auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { null }
                        ?: cleanEmail.substringBefore('@').ifBlank { "Estudiante" }
                }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to resolvedName,
                        "email" to cleanEmail,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (cleanPreferred.isNotBlank()) {
                docRef.update(
                    mapOf(
                        "name" to cleanPreferred,
                        "email" to (cleanEmail.ifBlank { existing.getString("email").orEmpty() }),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeDeliverables(userId: String): Flow<List<Deliverable>> {
        val path = "users/$userId/deliverables"
        return db.collection("users").document(userId).collection("deliverables")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Deliverable::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun createDeliverable(
        userId: String,
        title: String,
        description: String,
        dueDate: String,
        priority: DeliverablePriority,
        microTasks: List<MicroTask>
    ): Result<Unit> {
        var docPath = "users/$userId/deliverables"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió; operación cancelada." }
            val trimmedTitle = title.trim().take(160)
            val trimmedDesc = description.trim().take(1500)
            require(trimmedTitle.isNotEmpty()) { "El título de la entrega es obligatorio." }
            require(microTasks.isNotEmpty()) { "Agrega al menos 1 pequeña tarea manual." }
            require(microTasks.size <= 30) { "Máximo 30 pequeñas tareas por entrega." }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dueDate)) {
                "La fecha límite debe tener formato AAAA-MM-DD."
            }

            val docRef = db.collection("users").document(uid).collection("deliverables").document()
            docPath = docRef.path

            val serializedTasks = microTasks.map { task ->
                mapOf(
                    "id" to task.id,
                    "titulo" to task.titulo.trim().take(200),
                    "completada" to task.completada,
                    "fechaSugerida" to task.fechaSugerida
                )
            }

            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "description" to trimmedDesc,
                "dueDate" to dueDate,
                "priority" to priority.label,
                "microTasks" to serializedTasks,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMicroTask(
        userId: String,
        deliverable: Deliverable,
        microTaskId: String
    ): Result<Unit> {
        val docPath = "users/$userId/deliverables/${deliverable.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió; operación cancelada." }
            require(deliverable.id.isNotBlank()) { "ID de entrega inválido." }

            val updatedTasks = deliverable.microTasks.map { step ->
                if (step.id == microTaskId) {
                    step.copy(completada = !step.completada)
                } else {
                    step
                }
            }

            val serializedTasks = updatedTasks.map { task ->
                mapOf(
                    "id" to task.id,
                    "titulo" to task.titulo,
                    "completada" to task.completada,
                    "fechaSugerida" to task.fechaSugerida
                )
            }

            db.collection("users").document(uid)
                .collection("deliverables").document(deliverable.id)
                .update(
                    mapOf(
                        "microTasks" to serializedTasks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDeliverable(userId: String, deliverableId: String): Result<Unit> {
        val docPath = "users/$userId/deliverables/$deliverableId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió; operación cancelada." }
            require(deliverableId.isNotBlank()) { "ID de entrega inválido." }
            db.collection("users").document(uid)
                .collection("deliverables").document(deliverableId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeEmotionalCheckins(userId: String): Flow<List<EmotionalCheckin>> {
        val path = "users/$userId/checkins"
        return db.collection("users").document(userId).collection("checkins")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    EmotionalCheckin::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun addEmotionalCheckin(userId: String, emotion: EmotionType): Result<Unit> {
        var docPath = "users/$userId/checkins"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió; operación cancelada." }
            val docRef = db.collection("users").document(uid).collection("checkins").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "emotion" to emotion.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
