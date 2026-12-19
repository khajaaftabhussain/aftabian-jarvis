package com.example.data.remote

import androidx.annotation.Keep
import com.example.core.ActionCardCodec
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ContactItem
import com.example.data.model.GeminiModelOption
import com.example.data.model.MessageRole
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
import com.example.data.model.PersonaId
import com.example.data.model.TuningSettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ChatSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val pinned: Boolean = false,
    val personaId: String = PersonaId.GENERAL.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ChatSession = ChatSession(
        id = id,
        title = title,
        isPinned = pinned,
        personaId = personaId,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = MessageRole.USER.apiRole,
    val content: String = "",
    val attachmentNames: List<String> = emptyList(),
    val modelUsed: String? = null,
    val errorMessage: String? = null,
    val actionJson: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(sessionId: String): ChatMessage = ChatMessage(
        id = id,
        sessionId = sessionId,
        role = if (role == MessageRole.USER.apiRole) MessageRole.USER else MessageRole.ASSISTANT,
        content = content,
        attachments = attachmentNames.mapIndexed { idx, name ->
            ChatAttachment(
                id = "${id}_att_$idx",
                name = name,
                mimeType = "application/octet-stream",
                kind = AttachmentKind.TEXT_FILE,
                sizeBytes = 0L
            )
        },
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isStreaming = false,
        errorMessage = errorMessage,
        modelUsed = modelUsed,
        actionCard = ActionCardCodec.decode(actionJson)
    )
}

@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val darkMode: Boolean = true,
    val modelName: String = GeminiModelOption.HYDROGEN.modelName,
    val temperature: Double = 0.7,
    val maxOutputTokens: Long = 4096L,
    val personaId: String = PersonaId.GENERAL.id,
    val customSystemInstruction: String = "You are a helpful, concise AI assistant tailored to my preferences.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): TuningSettings = TuningSettings(
        isDarkMode = darkMode,
        selectedModel = GeminiModelOption.fromModelName(modelName),
        temperature = temperature.toFloat().coerceIn(0f, 2f),
        maxOutputTokens = maxOutputTokens.toInt().coerceIn(512, 8192),
        selectedPersonaId = PersonaId.entries.firstOrNull { it.id == personaId } ?: PersonaId.GENERAL,
        customSystemInstruction = customSystemInstruction
    )
}

@Keep
@IgnoreExtraProperties
data class NoteItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = NoteKind.NOTE.wireValue,
    val title: String = "",
    val body: String = "",
    val completed: Boolean = false,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): NoteItem = NoteItem(
        id = id,
        kind = NoteKind.fromWire(kind),
        title = title,
        body = body,
        isCompleted = completed,
        isPinned = pinned,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class ContactDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val nickname: String = "",
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ContactItem = ContactItem(
        id = id,
        name = name,
        nickname = nickname,
        phone = phone,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}
