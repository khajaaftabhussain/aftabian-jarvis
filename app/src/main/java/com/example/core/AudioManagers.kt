package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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

class VoiceDictationController(
    private val context: Context,
    private val onFinalText: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var cancelledByUser = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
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
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var activeUtteranceId: String? = null
    private var currentGender: com.example.data.model.VoiceGender = com.example.data.model.VoiceGender.FEMALE

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            if (isReady) {
                applyVoiceForGender(currentGender)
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
    }

    fun setVoiceGender(gender: com.example.data.model.VoiceGender) {
        currentGender = gender
        if (isReady) {
            applyVoiceForGender(gender)
        }
    }

    private fun applyVoiceForGender(gender: com.example.data.model.VoiceGender) {
        val engine = tts ?: return
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val (selectedVoice, matchedGender) = selectBestVoice(voices, gender)
        if (selectedVoice != null) {
            runCatching { engine.voice = selectedVoice }
            // Keep natural neural voice close to 1.0 pitch; gently nudge only if no matching gender voice was found.
            engine.setPitch(
                when {
                    matchedGender -> 1.0f
                    gender == com.example.data.model.VoiceGender.MALE -> 0.86f
                    else -> 1.08f
                }
            )
            engine.setSpeechRate(if (gender == com.example.data.model.VoiceGender.MALE) 0.96f else 0.99f)
        } else {
            runCatching { engine.language = Locale.getDefault() }
            engine.setPitch(if (gender == com.example.data.model.VoiceGender.MALE) 0.86f else 1.08f)
            engine.setSpeechRate(if (gender == com.example.data.model.VoiceGender.MALE) 0.96f else 0.99f)
        }
    }

    private fun selectBestVoice(
        voices: Set<android.speech.tts.Voice>,
        gender: com.example.data.model.VoiceGender
    ): Pair<android.speech.tts.Voice?, Boolean> {
        if (voices.isEmpty()) return null to false

        val englishVoices = voices.filter { v ->
            v.locale.language.equals("en", ignoreCase = true)
        }
        val pool = if (englishVoices.isNotEmpty()) englishVoices else voices.toList()

        val maleHints = listOf(
            "male", "rishi", "daniel", "arthur", "alex", "david", "mark", "george",
            "james", "oliver", "aaron", "en-in-x-enc", "en-in-x-ene", "en-in-x-end-local",
            "en-us-x-tpd", "en-us-x-iol", "en-us-x-iom", "en-gb-x-rjs", "en-gb-x-gbd",
            "en-gb-x-gbb"
        )
        val femaleHints = listOf(
            "female", "veena", "samantha", "karen", "aria", "ava", "zira", "susan",
            "kate", "moira", "tessa", "en-in-x-ena", "en-in-x-end", "en-in-x-ahp",
            "en-us-x-sfg", "en-us-x-tpf", "en-us-x-tpc", "en-us-x-iob", "en-us-x-iog",
            "en-gb-x-gba", "en-gb-x-gbc"
        )
        val targetHints = if (gender == com.example.data.model.VoiceGender.MALE) maleHints else femaleHints
        val oppositeHints = if (gender == com.example.data.model.VoiceGender.MALE) femaleHints else maleHints

        fun scoreVoice(voice: android.speech.tts.Voice): Pair<Int, Boolean> {
            val name = voice.name.lowercase(Locale.US)
            val localeTag = "${voice.locale.language}-${voice.locale.country}".lowercase(Locale.US)
            var score = 0

            // Locale preference: en-IN -> en-US -> other English
            when {
                localeTag == "en-in" -> score += 36
                localeTag == "en-us" -> score += 28
                localeTag == "en-gb" -> score += 22
                voice.locale.language.equals("en", ignoreCase = true) -> score += 12
            }

            // Quality & neural/enhanced preference over compact robotic voices
            score += when {
                voice.quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH -> 35
                voice.quality >= android.speech.tts.Voice.QUALITY_HIGH -> 25
                voice.quality >= android.speech.tts.Voice.QUALITY_NORMAL -> 10
                else -> -10
            }
            if (name.contains("neural") || name.contains("natural") || name.contains("wavenet")) score += 26
            if (name.contains("network")) score += 8
            if (name.contains("compact") || name.contains("espeak")) score -= 25

            val matchesTarget = targetHints.any { name.contains(it) }
            val matchesOpposite = oppositeHints.any { name.contains(it) }
            if (matchesTarget && !matchesOpposite) score += 60
            else if (matchesOpposite && !matchesTarget) score -= 45

            return score to (matchesTarget && !matchesOpposite)
        }

        var bestVoice: android.speech.tts.Voice? = null
        var bestScore = Int.MIN_VALUE
        var bestMatchedGender = false

        for (v in pool) {
            val (s, matched) = scoreVoice(v)
            if (s > bestScore) {
                bestScore = s
                bestVoice = v
                bestMatchedGender = matched
            }
        }
        return bestVoice to bestMatchedGender
    }

    /**
     * Cancels any active speech immediately before speaking a new utterance so voices never overlap.
     */
    fun speakWithPersona(
        messageId: String,
        markdownText: String,
        gender: com.example.data.model.VoiceGender = currentGender
    ): Boolean {
        stop()
        currentGender = gender
        if (!isReady) return false
        val cleanText = stripMarkdownForSpeech(markdownText)
        if (cleanText.isBlank()) return false

        applyVoiceForGender(gender)
        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId = utteranceId
        _speakingMessageId.value = messageId
        tts?.speak(
            cleanText.take(3900),
            TextToSpeech.QUEUE_FLUSH,
            null,
            utteranceId
        )
        return true
    }

    fun toggleSpeak(
        messageId: String,
        markdownText: String,
        gender: com.example.data.model.VoiceGender = currentGender
    ): Boolean {
        if (_speakingMessageId.value == messageId) {
            stop()
            return true
        }
        return speakWithPersona(messageId, markdownText, gender)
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
