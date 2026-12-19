package com.example.data.local

import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatRepository(private val chatDao: ChatDao) {
    val sessions: Flow<List<ChatSession>> = chatDao.observeSessions()
        .map { list -> list.map { it.toDomain() } }

    fun observeMessages(sessionId: String): Flow<List<ChatMessage>> =
        chatDao.observeMessages(sessionId)
            .map { list -> list.map { it.toDomain() } }

    suspend fun getMessages(sessionId: String): List<ChatMessage> =
        chatDao.getMessages(sessionId).map { it.toDomain() }

    suspend fun upsertSession(session: ChatSession) {
        chatDao.upsertSession(session.toEntity())
    }

    suspend fun renameSession(sessionId: String, title: String) {
        chatDao.renameSession(sessionId, title.trim(), System.currentTimeMillis())
    }

    suspend fun togglePin(sessionId: String, isPinned: Boolean) {
        chatDao.setSessionPinned(sessionId, isPinned)
    }

    suspend fun updateSessionPersona(sessionId: String, personaId: String) {
        chatDao.updateSessionPersona(sessionId, personaId)
    }

    suspend fun touchSession(sessionId: String) {
        chatDao.touchSession(sessionId, System.currentTimeMillis())
    }

    suspend fun deleteSession(sessionId: String) {
        chatDao.deleteSession(sessionId)
    }

    suspend fun deleteAllSessions() {
        chatDao.deleteAllSessions()
    }

    suspend fun upsertMessage(message: ChatMessage) {
        chatDao.upsertMessage(message.toEntity())
    }

    suspend fun updateMessageContent(
        messageId: String,
        content: String,
        errorMessage: String? = null,
        modelUsed: String? = null
    ) {
        chatDao.updateMessageContent(messageId, content, errorMessage, modelUsed)
    }

    suspend fun deleteMessagesFrom(sessionId: String, fromTimestamp: Long) {
        chatDao.deleteMessagesFrom(sessionId, fromTimestamp)
    }

    suspend fun deleteMessageById(messageId: String) {
        chatDao.deleteMessageById(messageId)
    }
}
