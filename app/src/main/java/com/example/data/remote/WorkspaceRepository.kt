package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.CommandRouter
import com.example.data.model.ContactItem
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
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
import java.util.UUID

class WorkspaceRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- NOTES & TO-DOS ---

    fun observeNotes(userId: String): Flow<List<NoteItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteItemDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .map { it.toDomain() }
                        .sortedWith(
                            compareByDescending<NoteItem> { it.isPinned }
                                .thenBy { if (it.kind == NoteKind.TODO) it.isCompleted else false }
                                .thenByDescending { it.updatedAt }
                        )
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

    suspend fun createNote(
        kind: NoteKind,
        title: String,
        body: String = "",
        pinned: Boolean = false
    ): Result<NoteItem> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanedTitle = title.trim().take(200)
            require(cleanedTitle.isNotEmpty()) { "Title cannot be empty." }
            val cleanedBody = body.trim().take(10_000)
            val id = UUID.randomUUID().toString()
            val ref = db.collection("users").document(uid).collection("notes").document(id)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "kind" to kind.wireValue,
                "title" to cleanedTitle,
                "body" to cleanedBody,
                "completed" to false,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                NoteItem(
                    id = id,
                    kind = kind,
                    title = cleanedTitle,
                    body = cleanedBody,
                    isCompleted = false,
                    isPinned = pinned
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        noteId: String,
        kind: NoteKind,
        title: String,
        body: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            val cleanedTitle = title.trim().take(200)
            require(cleanedTitle.isNotEmpty()) { "Title cannot be empty." }
            val ref = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "kind" to kind.wireValue,
                    "title" to cleanedTitle,
                    "body" to body.trim().take(10_000),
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

    suspend fun toggleNoteCompleted(noteId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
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

    suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(noteId)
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

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCompletedTodos(noteIds: List<String>): Result<Unit> {
        if (noteIds.isEmpty()) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("notes")
            docPath = col.path
            val batch = db.batch()
            noteIds.forEach { batch.delete(col.document(it)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CONTACTS ---

    fun observeContacts(userId: String): Flow<List<ContactItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/contacts"
        emitAll(
            db.collection("users").document(userId).collection("contacts")
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ContactDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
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

    suspend fun createContact(
        name: String,
        nickname: String,
        phone: String,
        fixedId: String? = null
    ): Result<ContactItem> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts"
        return try {
            val uid = requireUserId()
            val cleanedName = name.trim().take(80)
            val cleanedNickname = nickname.trim().take(40)
            val digits = CommandRouter.cleanDigits(phone).take(20)
            require(cleanedName.isNotEmpty()) { "Contact name is required." }
            require(digits.length >= 3) { "Enter a valid phone number (at least 3 digits)." }
            val id = fixedId ?: UUID.randomUUID().toString()
            val ref = db.collection("users").document(uid).collection("contacts").document(id)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanedName,
                "nickname" to cleanedNickname,
                "phone" to digits,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                ContactItem(
                    id = id,
                    name = cleanedName,
                    nickname = cleanedNickname,
                    phone = digits
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateContact(
        contactId: String,
        name: String,
        nickname: String,
        phone: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts/$contactId"
        return try {
            val uid = requireUserId()
            val cleanedName = name.trim().take(80)
            val cleanedNickname = nickname.trim().take(40)
            val digits = CommandRouter.cleanDigits(phone).take(20)
            require(cleanedName.isNotEmpty()) { "Contact name is required." }
            require(digits.length >= 3) { "Enter a valid phone number." }
            val ref = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to cleanedName,
                    "nickname" to cleanedNickname,
                    "phone" to digits,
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

    suspend fun deleteContact(contactId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts/$contactId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedSampleContactsIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val snap = db.collection("users").document(uid).collection("contacts").limit(1).get().await()
            if (snap.isEmpty) {
                createContact(name = "Mom", nickname = "Home", phone = "9876543210", fixedId = "sample_mom")
                createContact(name = "Brother", nickname = "Bro", phone = "9876543211", fixedId = "sample_brother")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
