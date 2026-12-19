package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.PersonaId
import com.example.data.model.TuningSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val MAX_TITLE_LEN = 120
private const val MAX_CONTENT_LEN = 50_000
private const val MAX_ERROR_LEN = 500
private const val MAX_CUSTOM_INSTRUCTION_LEN = 2000
private const val MAX_ATTACHMENTS = 10
private const val PREF_DOC_ID = "settings"

class FirestoreChatRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizePersonaId(personaId: String): String =
        if (PersonaId.entries.any { it.id == personaId }) personaId else PersonaId.GENERAL.id

    private fun sanitizeTitle(title: String): String =
        title.trim().ifBlank { "New Chat" }.take(MAX_TITLE_LEN)

    fun observeSessions(userId: String): Flow<List<ChatSession>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .map { it.toDomain() }
                        .sortedWith(compareByDescending<ChatSession> { it.isPinned }.thenByDescending { it.updatedAt })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> = flow {
        require(userId.isNotBlank() && sessionId.isNotBlank()) { "User/Session ID must not be blank" }
        val path = "users/$userId/sessions/$sessionId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("sessions").document(sessionId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain(sessionId) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<TuningSettings?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/preferences/$PREF_DOC_ID"
        emitAll(
            db.collection("users").document(userId)
                .collection("preferences").document(PREF_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserPreferencesDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSession(session: ChatSession): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/${session.id}"
        return try {
            val uid = requireUserId()
            require(session.id.isNotBlank()) { "Session ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("sessions").document(session.id)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to sanitizeTitle(session.title),
                "pinned" to session.isPinned,
                "personaId" to sanitizePersonaId(session.personaId),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameSession(sessionId: String, title: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to sanitizeTitle(title),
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

    suspend fun setSessionPinned(sessionId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "pinned" to pinned,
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

    suspend fun updateSessionPersona(sessionId: String, personaId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "personaId" to sanitizePersonaId(personaId),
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

    suspend fun touchSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = ref.path
            ref.update(mapOf("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = sessionRef.path
            val messagesSnap = sessionRef.collection("messages").get().await()
            val batch = db.batch()
            messagesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(sessionRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllSessions(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val sessionsRef = db.collection("users").document(uid).collection("sessions")
            docPath = sessionsRef.path
            val sessionsSnap = sessionsRef.get().await()
            for (sessionDoc in sessionsSnap.documents) {
                deleteSession(sessionDoc.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createMessage(message: ChatMessage): Result<Unit> {
        var docPath =
            "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/${message.sessionId}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("sessions").document(message.sessionId)
                .collection("messages").document(message.id)
            docPath = ref.path
            val attachmentNames = message.attachments
                .map { it.name.take(200) }
                .take(MAX_ATTACHMENTS)
            val payload = mapOf(
                "userId" to uid,
                "role" to message.role.apiRole,
                "content" to message.content.take(MAX_CONTENT_LEN),
                "attachmentNames" to attachmentNames,
                "modelUsed" to message.modelUsed?.take(80),
                "errorMessage" to message.errorMessage?.take(MAX_ERROR_LEN),
                "actionJson" to com.example.core.ActionCardCodec.encode(message.actionCard)?.take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessageContent(
        sessionId: String,
        messageId: String,
        content: String,
        errorMessage: String?,
        modelUsed: String?
    ): Result<Unit> {
        var docPath =
            "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .collection("messages").document(messageId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "content" to content.take(MAX_CONTENT_LEN),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (modelUsed != null) {
                updates["modelUsed"] = modelUsed.take(80)
            }
            if (errorMessage != null) {
                updates["errorMessage"] = errorMessage.take(MAX_ERROR_LEN)
            } else {
                updates["errorMessage"] = FieldValue.delete()
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessages(sessionId: String, messageIds: List<String>): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId/messages"
        return try {
            val uid = requireUserId()
            val messagesRef = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .collection("messages")
            docPath = messagesRef.path
            val batch = db.batch()
            messageIds.forEach { id -> batch.delete(messagesRef.document(id)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(settings: TuningSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/$PREF_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("preferences").document(PREF_DOC_ID)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "darkMode" to settings.isDarkMode,
                        "modelName" to settings.selectedModel.modelName,
                        "temperature" to settings.temperature.toDouble().coerceIn(0.0, 2.0),
                        "maxOutputTokens" to settings.maxOutputTokens.coerceIn(512, 8192),
                        "personaId" to settings.selectedPersonaId.id,
                        "customSystemInstruction" to settings.customSystemInstruction.take(MAX_CUSTOM_INSTRUCTION_LEN),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "darkMode" to settings.isDarkMode,
                        "modelName" to settings.selectedModel.modelName,
                        "temperature" to settings.temperature.toDouble().coerceIn(0.0, 2.0),
                        "maxOutputTokens" to settings.maxOutputTokens.coerceIn(512, 8192),
                        "personaId" to settings.selectedPersonaId.id,
                        "customSystemInstruction" to settings.customSystemInstruction.take(MAX_CUSTOM_INSTRUCTION_LEN),
                        "createdAt" to FieldValue.serverTimestamp(),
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
}
