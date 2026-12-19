package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.MessageRole
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "chat_sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isPinned: Boolean,
    val personaId: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val attachmentsJson: String,
    val createdAt: Long,
    val errorMessage: String?,
    val modelUsed: String?
)

fun SessionEntity.toDomain(): ChatSession = ChatSession(
    id = id,
    title = title,
    isPinned = isPinned,
    personaId = personaId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ChatSession.toEntity(): SessionEntity = SessionEntity(
    id = id,
    title = title,
    isPinned = isPinned,
    personaId = personaId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    sessionId = sessionId,
    role = if (role == MessageRole.USER.apiRole) MessageRole.USER else MessageRole.ASSISTANT,
    content = content,
    attachments = decodeAttachments(attachmentsJson),
    createdAt = createdAt,
    isStreaming = false,
    errorMessage = errorMessage,
    modelUsed = modelUsed
)

fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
    id = id,
    sessionId = sessionId,
    role = role.apiRole,
    content = content,
    attachmentsJson = encodeAttachments(attachments),
    createdAt = createdAt,
    errorMessage = errorMessage,
    modelUsed = modelUsed
)

private fun encodeAttachments(attachments: List<ChatAttachment>): String {
    if (attachments.isEmpty()) return "[]"
    val array = JSONArray()
    attachments.forEach { item ->
        val obj = JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("mimeType", item.mimeType)
            put("kind", item.kind.name)
            put("sizeBytes", item.sizeBytes)
            put("localPath", item.localPath ?: JSONObject.NULL)
            put("textContent", item.textContent ?: JSONObject.NULL)
        }
        array.put(obj)
    }
    return array.toString()
}

private fun decodeAttachments(raw: String): List<ChatAttachment> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ChatAttachment(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        kind = runCatching {
                            AttachmentKind.valueOf(obj.getString("kind"))
                        }.getOrDefault(AttachmentKind.TEXT_FILE),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        localPath = obj.optString("localPath").takeIf {
                            it.isNotEmpty() && !obj.isNull("localPath")
                        },
                        textContent = obj.optString("textContent").takeIf {
                            it.isNotEmpty() && !obj.isNull("textContent")
                        }
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
