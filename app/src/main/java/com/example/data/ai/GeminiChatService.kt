package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.GeminiModelOption
import com.example.data.model.MessageRole
import com.example.data.model.PersonasAndPrompts
import com.example.data.model.ThinkingBudget
import com.example.data.model.TuningSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

private const val TAG = "GeminiChatService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIM = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface StreamEvent {
    data class Chunk(val delta: String, val modelUsed: String) : StreamEvent
    data class Completed(val fullText: String, val modelUsed: String) : StreamEvent
    data class Failed(val message: String, val partialText: String) : StreamEvent
}

class GeminiChatService {

    private fun thinkingLevelFor(
        model: GeminiModelOption,
        settings: TuningSettings
    ): ThinkingLevel {
        if (!settings.deepThinkingEnabled) return ThinkingLevel.MINIMAL
        return when (model) {
            GeminiModelOption.FLASH_LITE -> ThinkingLevel.MINIMAL
            GeminiModelOption.HYDROGEN, GeminiModelOption.FLASH_38 -> when (settings.thinkingBudget) {
                ThinkingBudget.MINIMAL -> ThinkingLevel.MINIMAL
                ThinkingBudget.LOW -> ThinkingLevel.LOW
                ThinkingBudget.MEDIUM -> ThinkingLevel.MEDIUM
                ThinkingBudget.HIGH -> ThinkingLevel.HIGH
            }
        }
    }

    private fun createModel(
        modelOption: GeminiModelOption,
        settings: TuningSettings,
        systemInstructionOverride: String? = null
    ): GenerativeModel {
        val sysInstructionText = if (systemInstructionOverride != null) {
            if (settings.replyInSelectedLanguage && settings.selectedLanguage != com.example.data.model.AppLanguage.EN) {
                "$systemInstructionOverride\n\nLanguage preference: Respond clearly and naturally in ${settings.selectedLanguage.aiInstructionName} (${settings.selectedLanguage.nativeLabel})."
            } else {
                systemInstructionOverride
            }
        } else {
            PersonasAndPrompts.resolveSystemInstruction(settings)
        }
        return Firebase.ai.generativeModel(
            modelName = modelOption.modelName,
            generationConfig = generationConfig {
                temperature = settings.temperature.coerceIn(0f, 2f)
                maxOutputTokens = settings.maxOutputTokens.coerceIn(512, 8192)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelOption, settings)
                }
            },
            systemInstruction = content { text(sysInstructionText) }
        )
    }

    /**
     * One-shot generation helper used by Tools Hub features (PDF Expert, Presentation Maker,
     * Maps Discovery, Live Voice Chat, and Vision Analyzer).
     */
    suspend fun generateOneShot(
        prompt: String,
        settings: TuningSettings,
        systemInstruction: String? = null,
        imageBitmap: Bitmap? = null,
        preferredModel: GeminiModelOption = settings.selectedModel
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val reqContent = content(role = "user") {
                if (imageBitmap != null) image(imageBitmap)
                text(prompt)
            }
            val model = createModel(preferredModel, settings, systemInstruction)
            val response = try {
                withTimeout(PRIMARY_TIMEOUT_MS) { model.generateContent(reqContent) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (preferredModel != GeminiModelOption.FLASH_LITE && isTransientAiFailure(e)) {
                    val fallback = createModel(GeminiModelOption.FLASH_LITE, settings, systemInstruction)
                    withTimeout(FALLBACK_TIMEOUT_MS) { fallback.generateContent(reqContent) }
                } else {
                    throw e
                }
            }
            val text = response.text?.trim().orEmpty()
            require(text.isNotEmpty()) { "Model returned an empty response." }
            text
        }.recoverCatching { e ->
            if (e is CancellationException) throw e
            throw IllegalStateException(
                friendlyErrorMessage(e as? Exception ?: Exception(e.message)),
                e
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    fun streamReply(
        historyMessages: List<ChatMessage>,
        latestUserMessage: ChatMessage,
        settings: TuningSettings
    ): Flow<StreamEvent> = flow {
        val primaryOption = settings.selectedModel
        val fallbackOption = GeminiModelOption.FLASH_LITE
        val canFallback = primaryOption != fallbackOption

        val historyContents = historyMessages
            .filter { it.errorMessage == null || it.content.isNotBlank() }
            .filter { it.content.isNotBlank() || it.attachments.isNotEmpty() }
            .map { msg -> buildContent(msg.role.apiRole, msg.content, msg.attachments) }

        val userContent = buildContent(
            role = MessageRole.USER.apiRole,
            text = latestUserMessage.content,
            attachments = latestUserMessage.attachments
        )

        var emittedAnyToken = false
        val accumulated = StringBuilder()

        suspend fun runAttempt(option: GeminiModelOption, timeoutMs: Long): String {
            val model = createModel(option, settings)
            val chat = model.startChat(history = historyContents)
            var firstChunkReceived = false
            val streamFlow = chat.sendMessageStream(userContent)

            // Guard against hang before first content arrives; once streaming starts let it finish naturally.
            val collector: suspend () -> Unit = {
                streamFlow.collect { response ->
                    val delta = response.text
                    if (!delta.isNullOrEmpty()) {
                        firstChunkReceived = true
                        emittedAnyToken = true
                        accumulated.append(delta)
                        emit(StreamEvent.Chunk(delta = delta, modelUsed = option.modelName))
                    }
                }
            }

            if (firstChunkReceived) {
                collector()
            } else {
                withTimeout(timeoutMs) {
                    collector()
                }
            }
            return accumulated.toString()
        }

        try {
            val fullText = try {
                runAttempt(primaryOption, PRIMARY_TIMEOUT_MS)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (canFallback && !emittedAnyToken) {
                    Log.w(TAG, "Primary model ${primaryOption.modelName} timed out; failing over to ${fallbackOption.modelName}", e)
                    runAttempt(fallbackOption, FALLBACK_TIMEOUT_MS)
                } else {
                    throw e
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (canFallback && !emittedAnyToken && isTransientAiFailure(e)) {
                    Log.w(TAG, "Primary model ${primaryOption.modelName} hit transient error; failing over", e)
                    runAttempt(fallbackOption, FALLBACK_TIMEOUT_MS)
                } else {
                    throw e
                }
            }

            if (fullText.isBlank()) {
                emit(
                    StreamEvent.Failed(
                        message = "Model returned an empty response. Try adjusting your prompt or temperature.",
                        partialText = ""
                    )
                )
            } else {
                emit(
                    StreamEvent.Completed(
                        fullText = fullText,
                        modelUsed = primaryOption.modelName
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.e(TAG, "Streaming timed out", e)
            emit(
                StreamEvent.Failed(
                    message = "Request timed out. Check your connection and try again.",
                    partialText = accumulated.toString()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            emit(
                StreamEvent.Failed(
                    message = friendlyErrorMessage(e),
                    partialText = accumulated.toString()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private fun buildContent(
        role: String,
        text: String,
        attachments: List<ChatAttachment>
    ): Content = content(role = role) {
        attachments.forEach { attachment ->
            when (attachment.kind) {
                AttachmentKind.IMAGE -> {
                    val bitmap = attachment.localPath?.let { decodeScaledBitmap(it) }
                    if (bitmap != null) {
                        image(bitmap)
                    } else {
                        text("[Attached image unavailable: ${attachment.name}]")
                    }
                }
                AttachmentKind.TEXT_FILE -> {
                    val fileBody = attachment.textContent.orEmpty()
                    if (fileBody.isNotBlank()) {
                        text("Attached file `${attachment.name}`:\n```\n$fileBody\n```")
                    }
                }
            }
        }
        val promptBody = text.ifBlank {
            if (attachments.isNotEmpty()) "Analyze the attached content." else ""
        }
        if (promptBody.isNotEmpty()) {
            text(promptBody)
        }
    }

    private fun decodeScaledBitmap(path: String): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_IMAGE_DIM || bounds.outHeight / sampleSize > MAX_IMAGE_DIM) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap at $path", e)
            null
        }
    }

    private fun friendlyErrorMessage(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is QuotaExceededException || "quota" in lower || "429" in lower ->
                "Rate limit reached. Please wait a moment and retry."
            "app check" in lower || "403" in lower ->
                "App Check attestation failed (HTTP 403). Please verify Firebase AI Logic setup."
            "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
                "Network connection dropped. Check your internet and tap Retry."
            raw.isNotBlank() -> raw
            else -> "Something went wrong while generating a response."
        }
    }
}
