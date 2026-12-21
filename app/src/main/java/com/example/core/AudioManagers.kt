package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.AppLanguage
import com.example.data.model.VoiceGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class SpeechStatus {
    STARTED,
    STOPPED,
    NOT_READY,
    VOICE_UNAVAILABLE,
    EMPTY,
    ERROR
}

data class SpeechResult(
    val status: SpeechStatus,
    val message: String? = null
)

class VoiceDictationController(
    private val context: Context,
    private val onFinalText: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var cancelledByUser = false
    private var languageTag: String = AppLanguage.EN.locale

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    fun setLanguageTag(tag: String) {
        languageTag = tag.ifBlank { AppLanguage.EN.locale }
    }

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening() {
        if (!isAvailable()) {
            onError("Speech recognition is not available on this device.")
            return
        }
        cancelListening()
        cancelledByUser = false
        _partialTranscript.value = ""
        _rmsLevel.value = 0f
        _elapsedSeconds.value = 0

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                startTimer()
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                // Typical SpeechRecognizer rmsdB spans roughly -2f (silence) to 10f (loud).
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                stopTimer()
                _isListening.value = false
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                stopTimer()
                _isListening.value = false
                _rmsLevel.value = 0f
                if (!cancelledByUser &&
                    error != SpeechRecognizer.ERROR_CLIENT &&
                    error != SpeechRecognizer.ERROR_NO_MATCH
                ) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network error during voice dictation."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission is required for voice dictation."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "Speech service is busy. Try again."
                        else -> "Could not transcribe speech."
                    }
                    onError(message)
                }
            }

            override fun onResults(results: Bundle?) {
                stopTimer()
                _isListening.value = false
                _rmsLevel.value = 0f
                if (cancelledByUser) {
                    _partialTranscript.value = ""
                    return
                }
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty().trim()
                    .ifEmpty { _partialTranscript.value.trim() }
                _partialTranscript.value = ""
                if (text.isNotEmpty()) {
                    onFinalText(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty().trim()
                if (text.isNotEmpty()) {
                    _partialTranscript.value = text
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
        }
        try {
            sr.startListening(intent)
            _isListening.value = true
            startTimer()
        } catch (e: Exception) {
            stopTimer()
            _isListening.value = false
            onError(e.localizedMessage ?: "Failed to start voice dictation.")
        }
    }

    fun finishAndCommit() {
        cancelledByUser = false
        val partial = _partialTranscript.value.trim()
        stopTimer()
        _isListening.value = false
        _rmsLevel.value = 0f
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        if (partial.isNotEmpty()) {
            _partialTranscript.value = ""
            onFinalText(partial)
        }
        destroyRecognizer()
    }

    fun cancelListening() {
        cancelledByUser = true
        stopTimer()
        _isListening.value = false
        _rmsLevel.value = 0f
        _partialTranscript.value = ""
        _elapsedSeconds.value = 0
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        destroyRecognizer()
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }
    }

    private fun startTimer() {
        if (timerJob?.isActive == true) return
        timerJob = timerScope.launch {
            while (true) {
                delay(1000L)
                _elapsedSeconds.value += 1
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun release() {
        cancelListening()
        timerScope.cancel()
    }
}

class ReadAloudController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitializing = false
    private var isReady = false
    private var activeUtteranceId: String? = null
    private var currentGender: VoiceGender = VoiceGender.FEMALE
    private var currentLanguage: AppLanguage = AppLanguage.EN

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    /**
     * Initializes TextToSpeech after the first frame draws so Binder IPC does not stall
     * Activity startup or trigger SurfaceSyncGroup timeouts.
     */
    fun ensureInitialized() {
        if (tts != null || isInitializing) return
        isInitializing = true
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                isInitializing = false
                isReady = (status == TextToSpeech.SUCCESS)
                if (isReady) {
                    runCatching { applyVoiceFor(currentLanguage, currentGender) }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                _speakingMessageId.value = null
                                activeUtteranceId = null
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                _speakingMessageId.value = null
                                activeUtteranceId = null
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                _speakingMessageId.value = null
                                activeUtteranceId = null
                            }
                        }
                    })
                }
            }
        }.onFailure {
            isInitializing = false
            isReady = false
        }
    }

    fun setVoiceGender(gender: VoiceGender) {
        currentGender = gender
        if (isReady) {
            runCatching { applyVoiceFor(currentLanguage, gender) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        currentLanguage = language
        if (isReady) {
            runCatching { applyVoiceFor(language, currentGender) }
        }
    }

    /**
     * Configures the best matching natural voice for [language] and [gender].
     * Returns false if no voice pack is installed for that language on the device.
     */
    private fun applyVoiceFor(language: AppLanguage, gender: VoiceGender): Boolean {
        val engine = tts ?: return false
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val (selectedVoice, matchedLanguage, matchedGender) = selectBestVoice(voices, language, gender)

        if (selectedVoice != null && matchedLanguage) {
            runCatching { engine.voice = selectedVoice }
            engine.setPitch(
                when {
                    matchedGender -> 1.0f
                    gender == VoiceGender.MALE -> 0.86f
                    else -> 1.08f
                }
            )
            engine.setSpeechRate(if (gender == VoiceGender.MALE) 0.96f else 0.99f)
            return true
        }

        // Check Android TTS engine language availability as fallback if engine.voices didn't expose it
        val primaryLocale = language.toJavaLocale()
        val primaryStatus = runCatching { engine.isLanguageAvailable(primaryLocale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (primaryStatus >= TextToSpeech.LANG_AVAILABLE) {
            runCatching { engine.language = primaryLocale }
            engine.setPitch(if (gender == VoiceGender.MALE) 0.86f else 1.08f)
            engine.setSpeechRate(if (gender == VoiceGender.MALE) 0.96f else 0.99f)
            return true
        }

        val fallbackLocale = language.toFallbackJavaLocale()
        if (fallbackLocale != null) {
            val fallbackStatus = runCatching { engine.isLanguageAvailable(fallbackLocale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (fallbackStatus >= TextToSpeech.LANG_AVAILABLE) {
                runCatching { engine.language = fallbackLocale }
                engine.setPitch(if (gender == VoiceGender.MALE) 0.86f else 1.08f)
                engine.setSpeechRate(if (gender == VoiceGender.MALE) 0.96f else 0.99f)
                return true
            }
        }

        return false
    }

    private data class VoiceSelection(
        val voice: Voice?,
        val matchedLanguage: Boolean,
        val matchedGender: Boolean
    )

    private fun selectBestVoice(
        voices: Set<Voice>,
        language: AppLanguage,
        gender: VoiceGender
    ): VoiceSelection {
        if (voices.isEmpty()) return VoiceSelection(null, matchedLanguage = false, matchedGender = false)

        val targetTag = language.locale.lowercase(Locale.US)
        val fallbackTag = language.fallbackLocale?.lowercase(Locale.US)
        val targetLangPrefix = language.code.lowercase(Locale.US)

        val matchingVoices = voices.filter { v ->
            val vLang = v.locale.language.lowercase(Locale.US)
            val vTag = "${v.locale.language}-${v.locale.country}".lowercase(Locale.US)
            vTag == targetTag ||
                (fallbackTag != null && (vTag == fallbackTag || vLang == fallbackTag)) ||
                vLang == targetLangPrefix
        }
        if (matchingVoices.isEmpty()) {
            return VoiceSelection(null, matchedLanguage = false, matchedGender = false)
        }

        val maleHints = listOf(
            "male", "rishi", "daniel", "arthur", "alex", "david", "mark", "george",
            "james", "oliver", "aaron", "thomas", "nicolas", "henri", "tarik", "majed",
            "en-in-x-enc", "en-in-x-ene", "en-us-x-tpd", "en-us-x-iol", "en-us-x-iom",
            "en-gb-x-rjs", "en-gb-x-gbd", "en-gb-x-gbb", "hi-in-x-hid", "hi-in-x-hie",
            "ar-xa-x-ard", "fr-fr-x-frb", "fr-fr-x-frd"
        )
        val femaleHints = listOf(
            "female", "veena", "samantha", "karen", "aria", "ava", "zira", "susan",
            "kate", "moira", "tessa", "amelie", "audrey", "laila", "salma", "fatima",
            "en-in-x-ena", "en-in-x-end", "en-in-x-ahp", "en-us-x-sfg", "en-us-x-tpf",
            "en-us-x-tpc", "en-us-x-iob", "en-us-x-iog", "en-gb-x-gba", "en-gb-x-gbc",
            "hi-in-x-hia", "hi-in-x-hic", "ar-xa-x-arc", "ar-xa-x-are", "fr-fr-x-fra", "fr-fr-x-frc"
        )
        val targetHints = if (gender == VoiceGender.MALE) maleHints else femaleHints
        val oppositeHints = if (gender == VoiceGender.MALE) femaleHints else maleHints

        var bestVoice: Voice? = null
        var bestScore = Int.MIN_VALUE
        var bestMatchedGender = false

        for (v in matchingVoices) {
            val name = v.name.lowercase(Locale.US)
            val vLang = v.locale.language.lowercase(Locale.US)
            val vTag = "${v.locale.language}-${v.locale.country}".lowercase(Locale.US)
            var score = 0

            when {
                vTag == targetTag -> score += 45
                fallbackTag != null && (vTag == fallbackTag || vLang == fallbackTag) -> score += 32
                vLang == targetLangPrefix -> score += 20
            }

            score += when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> 35
                v.quality >= Voice.QUALITY_HIGH -> 25
                v.quality >= Voice.QUALITY_NORMAL -> 10
                else -> -10
            }
            if (name.contains("neural") || name.contains("natural") || name.contains("wavenet")) score += 26
            if (name.contains("network")) score += 8
            if (name.contains("compact") || name.contains("espeak")) score -= 25

            val matchesTarget = targetHints.any { name.contains(it) }
            val matchesOpposite = oppositeHints.any { name.contains(it) }
            if (matchesTarget && !matchesOpposite) score += 60
            else if (matchesOpposite && !matchesTarget) score -= 45

            if (score > bestScore) {
                bestScore = score
                bestVoice = v
                bestMatchedGender = matchesTarget && !matchesOpposite
            }
        }
        return VoiceSelection(bestVoice, matchedLanguage = true, matchedGender = bestMatchedGender)
    }

    /**
     * Cancels any active speech immediately before speaking a new utterance in [language] and [gender].
     */
    fun speakInLanguage(
        messageId: String,
        markdownText: String,
        language: AppLanguage = currentLanguage,
        gender: VoiceGender = currentGender
    ): SpeechResult {
        stop()
        currentLanguage = language
        currentGender = gender
        ensureInitialized()
        if (!isReady) {
            return SpeechResult(SpeechStatus.NOT_READY, "Text-to-speech is still warming up.")
        }
        val cleanText = stripMarkdownForSpeech(markdownText)
        if (cleanText.isBlank()) {
            return SpeechResult(SpeechStatus.EMPTY)
        }

        return try {
            val languageAvailable = applyVoiceFor(language, gender)
            if (!languageAvailable) {
                return SpeechResult(
                    SpeechStatus.VOICE_UNAVAILABLE,
                    "Voice pack unavailable for ${language.label} on this device; showing text only"
                )
            }
            val utteranceId = UUID.randomUUID().toString()
            activeUtteranceId = utteranceId
            _speakingMessageId.value = messageId
            val rc = tts?.speak(
                cleanText.take(3900),
                TextToSpeech.QUEUE_FLUSH,
                null,
                utteranceId
            ) ?: TextToSpeech.ERROR
            if (rc == TextToSpeech.SUCCESS) {
                SpeechResult(SpeechStatus.STARTED)
            } else {
                _speakingMessageId.value = null
                activeUtteranceId = null
                SpeechResult(SpeechStatus.ERROR, "Unable to play speech audio.")
            }
        } catch (e: Exception) {
            _speakingMessageId.value = null
            activeUtteranceId = null
            SpeechResult(SpeechStatus.ERROR, e.localizedMessage ?: "Speech playback error.")
        }
    }

    fun speakWithPersona(
        messageId: String,
        markdownText: String,
        gender: VoiceGender = currentGender,
        language: AppLanguage = currentLanguage
    ): SpeechResult = speakInLanguage(messageId, markdownText, language, gender)

    fun toggleSpeak(
        messageId: String,
        markdownText: String,
        gender: VoiceGender = currentGender,
        language: AppLanguage = currentLanguage
    ): SpeechResult {
        if (_speakingMessageId.value == messageId) {
            stop()
            return SpeechResult(SpeechStatus.STOPPED)
        }
        return speakInLanguage(messageId, markdownText, language, gender)
    }

    fun stop() {
        activeUtteranceId = null
        _speakingMessageId.value = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }

    private fun stripMarkdownForSpeech(input: String): String {
        return input
            .replace(Regex("```[\\s\\S]*?```"), " code block omitted. ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\*\\*|__|\\*|_|~~|#|>"), " ")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
