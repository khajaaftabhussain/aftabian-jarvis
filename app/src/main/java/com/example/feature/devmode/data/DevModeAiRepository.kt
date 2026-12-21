package com.example.feature.devmode.data

import android.util.Log
import com.example.feature.devmode.model.CodeLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.withTimeout

private const val TAG = "DevModeAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface DevStreamEvent {
    data class Chunk(val accumulated: String, val modelUsed: String) : DevStreamEvent
    data class Done(val fullText: String, val modelUsed: String) : DevStreamEvent
    data class Failed(val message: String) : DevStreamEvent
}

/**
 * Isolated Firebase AI Logic client for Developer Mode.
 * Uses Gemini via Firebase.ai + App Check (no hardcoded API keys).
 */
class DevModeAiRepository {

    private val primaryModel: GenerativeModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Aftabian Jarvis Developer Mode — a senior software architect and algorithms mentor. " +
                        "Produce clean, idiomatic, production-minded code and clear technical explanations. " +
                        "STRICT HONESTY RULE: You do NOT have a live compiler or code execution sandbox. " +
                        "Never claim you executed, compiled, or tested code. Clearly state when analysis or output is a static review or dry-run trace. " +
                        "For technical research, explicitly separate verified facts from uncertain/unverified items, and never fabricate URLs or dates."
                )
            }
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    fun streamPrompt(prompt: String): Flow<DevStreamEvent> = flow {
        var emitted = false
        val buffer = StringBuilder()

        suspend fun runAttempt(model: GenerativeModel, modelLabel: String, timeoutMs: Long): String {
            var firstChunk = false
            val flow = model.generateContentStream(prompt)
            val collectBlock: suspend () -> Unit = {
                flow.collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        firstChunk = true
                        emitted = true
                        buffer.append(delta)
                        emit(DevStreamEvent.Chunk(buffer.toString(), modelLabel))
                    }
                }
            }
            if (firstChunk) collectBlock() else withTimeout(timeoutMs) { collectBlock() }
            return buffer.toString()
        }

        try {
            var usedModel = "gemini-4-hydrogen"
            val result = try {
                runAttempt(primaryModel, usedModel, PRIMARY_TIMEOUT_MS)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (!emitted) {
                    usedModel = "gemini-3.5-flash-lite"
                    runAttempt(fallbackModel, usedModel, FALLBACK_TIMEOUT_MS)
                } else throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!emitted && isTransient(e)) {
                    usedModel = "gemini-3.5-flash-lite"
                    runAttempt(fallbackModel, usedModel, FALLBACK_TIMEOUT_MS)
                } else throw e
            }
            if (result.isBlank()) {
                emit(DevStreamEvent.Failed("Model returned an empty response. Please try again."))
            } else {
                emit(DevStreamEvent.Done(result, usedModel))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.e(TAG, "DevMode AI timed out", e)
            emit(DevStreamEvent.Failed("Request timed out. Check your connection and retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "DevMode AI failed", e)
            emit(DevStreamEvent.Failed(friendlyError(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun buildCodeAssistantPrompt(language: CodeLanguage, request: String, currentCode: String): String = """
        Task: Code Assistant (${language.displayName})
        User Request: $request

        Current Editor Context (use only if relevant):
        ```${language.id}
        ${currentCode.take(4000)}
        ```

        Respond with:
        1. Short direct solution summary
        2. Clean, idiomatic ${language.displayName} code block
        3. Key concepts & edge cases
        4. Brief usage example (static illustration — do not claim it was executed)
    """.trimIndent()

    fun buildExplainPrompt(language: CodeLanguage, code: String): String = """
        Task: Structural & Line-by-Line Code Explainer (${language.displayName})
        Analyze the code below without claiming it was executed:
        ```${language.id}
        ${code.take(6000)}
        ```

        Provide structured Markdown sections:
        ### Overview
        ### Structural Breakdown
        (List classes, objects, functions, methods, loops, conditionals, and data structures)
        ### Line-by-Line Walkthrough
        ### Algorithm & Complexity
        (Estimated Time & Space Complexity)
        ### Suggestions for Clarity
    """.trimIndent()

    fun buildDebugPrompt(language: CodeLanguage, code: String, errorLog: String, stdin: String): String = """
        Task: Static Debugging Assistant (${language.displayName})
        IMPORTANT: You have NOT executed or compiled this code. State clearly that this is a static inspection.

        Code:
        ```${language.id}
        ${code.take(6000)}
        ```

        Reported Error / Symptom:
        ${errorLog.ifBlank { "No error log provided — inspect for syntax, null-safety, off-by-one, edge-case, and logic bugs." }}

        Sample Input:
        ${stdin.ifBlank { "(none provided)" }}

        Provide structured Markdown sections:
        ### Inspection Disclaimer
        (Confirm this is static analysis only, not executed)
        ### Identified Bugs & Root Causes
        ### Fixed Code
        (Provide complete corrected ${language.displayName} code block)
        ### Verification Steps
        (Manual test cases the developer should run locally)
    """.trimIndent()

    fun buildConvertPrompt(source: CodeLanguage, target: CodeLanguage, code: String): String = """
        Task: Language Converter (${source.displayName} -> ${target.displayName})
        Convert the following ${source.displayName} code into idiomatic ${target.displayName}, preserving exact logic and edge-case behavior.

        Source Code (${source.displayName}):
        ```${source.id}
        ${code.take(6000)}
        ```

        Provide:
        ### Converted Code (${target.displayName})
        (Single clean ```${target.id} code block)
        ### Key Differences & Caveats
        (Typing, memory/GC, integer division, collections, error handling, runtime differences)
        ### Verification Note
        (Remind that conversion has not been compiled or executed)
    """.trimIndent()

    fun buildDryRunTracePrompt(language: CodeLanguage, code: String, stdin: String): String = """
        Task: Manual Dry-Run Trace (SIMULATION ONLY — NOT EXECUTED)
        Trace the code below step-by-step on paper using the provided input.
        State prominently at the top: "SIMULATED DRY-RUN TRACE — Not actually compiled or executed on this device."

        Code (${language.displayName}):
        ```${language.id}
        ${code.take(5000)}
        ```

        Input (stdin):
        ${stdin.ifBlank { "(use code's default/sample values)" }}

        Provide:
        ### Notice
        ### Step-by-Step State Trace
        ### Expected Output (Estimated)
        ### Potential Runtime Issues / Edge Cases
    """.trimIndent()

    fun buildResearchPrompt(query: String): String = """
        Task: Technical Research Brief
        Topic: $query

        Strict Epistemic Rules:
        - Do NOT invent URLs, DOIs, release numbers, or publication dates.
        - Only cite official documentation domains you are confident exist (e.g., https://kotlinlang.org/docs/, https://docs.oracle.com/javase/, https://docs.python.org/3/, https://en.cppreference.com/, https://developer.mozilla.org/) and note that live web browsing is not attached so links/dates should be double-checked.

        Format with exact sections:
        ### Executive Summary
        ### Verified Core Knowledge
        (Established standards, specs, and stable fundamentals)
        ### Uncertain / Verify Against Current Docs
        (Fast-changing versions, benchmarks, APIs, or claims requiring live verification)
        ### Recommended Official References
        (List authoritative doc portals and suggested search queries)
    """.trimIndent()

    private fun friendlyError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is QuotaExceededException || "429" in lower || "quota" in lower ->
                "Gemini API rate limit reached. Wait a moment and retry."
            "app check" in lower || "403" in lower ->
                "Firebase App Check rejected the request (HTTP 403)."
            "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
                "Offline or network unavailable. Reconnect to use Gemini AI."
            raw.isNotBlank() -> raw
            else -> "Developer AI request failed. Please retry."
        }
    }
}
