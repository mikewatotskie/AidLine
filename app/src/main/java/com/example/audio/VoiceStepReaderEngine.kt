package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

enum class VoicePace(val label: String, val rate: Float) {
    CALM(label = "Calm 0.85×", rate = 0.85f),
    NORMAL(label = "Normal 1.0×", rate = 1.0f)
}

data class SpokenStep(
    val stepNumber: String,
    val title: String,
    val body: String,
    val warning: String = ""
) {
    fun buildNarrationText(): String {
        val cleanNumber = stepNumber.trim().trimStart('0').ifBlank { stepNumber.trim() }
        val cleanTitle = cleanSpeechText(title)
        val cleanBody = cleanSpeechText(body)
        val cleanWarning = cleanSpeechText(warning)

        return buildString {
            if (cleanNumber.isNotBlank()) {
                append("Step ")
                append(cleanNumber)
                append(". ")
            }
            if (cleanTitle.isNotBlank()) {
                append(cleanTitle)
                if (!cleanTitle.endsWith(".") && !cleanTitle.endsWith("!") && !cleanTitle.endsWith("?")) {
                    append(".")
                }
                append(" ")
            }
            if (cleanBody.isNotBlank()) {
                append(cleanBody)
                if (!cleanBody.endsWith(".") && !cleanBody.endsWith("!") && !cleanBody.endsWith("?")) {
                    append(".")
                }
            }
            if (cleanWarning.isNotBlank()) {
                append(" Important safety warning: ")
                append(cleanWarning)
                if (!cleanWarning.endsWith(".") && !cleanWarning.endsWith("!")) {
                    append(".")
                }
            }
        }.trim()
    }

    companion object {
        fun cleanSpeechText(raw: String): String {
            return raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace(Regex("(?m)^\\s*[-*•]+\\s*"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}

data class VoiceReaderState(
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val unavailableReason: String = "",
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentStepIndex: Int = -1,
    val totalSteps: Int = 0,
    val pace: VoicePace = VoicePace.CALM
)

/**
 * 100% offline hands-free step-by-step voice readout engine backed by Android TextToSpeech.
 * Tracks utterance progress so the UI highlights whichever first-aid step is currently spoken.
 */
class VoiceStepReaderEngine(context: Context) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(VoiceReaderState())
    val state: StateFlow<VoiceReaderState> = _state.asStateFlow()

    private var steps: List<SpokenStep> = emptyList()
    private var tts: TextToSpeech? = null
    private val speechToken = AtomicInteger(0)
    @Volatile
    private var isReleased = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (isReleased) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val defaultResult = engine.setLanguage(Locale.getDefault())
                val langOk = if (
                    defaultResult == TextToSpeech.LANG_MISSING_DATA ||
                    defaultResult == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    val usResult = engine.setLanguage(Locale.US)
                    usResult != TextToSpeech.LANG_MISSING_DATA && usResult != TextToSpeech.LANG_NOT_SUPPORTED
                } else {
                    true
                }

                if (!langOk) {
                    _state.update {
                        it.copy(
                            isReady = false,
                            isUnavailable = true,
                            unavailableReason = "Offline voice pack not installed on this device. Install English speech data in Android Settings."
                        )
                    }
                } else {
                    engine.setSpeechRate(_state.value.pace.rate)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            handleUtteranceCompleted(utteranceId)
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            handleUtteranceError(utteranceId)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            handleUtteranceError(utteranceId)
                        }
                    })
                    _state.update { it.copy(isReady = true, isUnavailable = false, unavailableReason = "") }
                }
            } else {
                _state.update {
                    it.copy(
                        isReady = false,
                        isUnavailable = true,
                        unavailableReason = "Text-to-speech is unavailable on this device."
                    )
                }
            }
        }
    }

    fun loadSteps(newSteps: List<SpokenStep>) {
        if (steps == newSteps) return
        stop()
        steps = newSteps
        _state.update {
            it.copy(
                totalSteps = newSteps.size,
                currentStepIndex = -1,
                isPlaying = false,
                isPaused = false
            )
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.isUnavailable || steps.isEmpty()) return
        if (current.isPlaying) {
            pause()
        } else {
            val startIndex = when {
                current.isPaused && current.currentStepIndex in steps.indices -> current.currentStepIndex
                current.currentStepIndex in steps.indices -> current.currentStepIndex
                else -> 0
            }
            speakStepAt(startIndex)
        }
    }

    fun playFromStep(index: Int) {
        if (_state.value.isUnavailable || index !in steps.indices) return
        speakStepAt(index)
    }

    fun nextStep() {
        if (steps.isEmpty()) return
        val currentIdx = _state.value.currentStepIndex
        val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1).coerceAtMost(steps.lastIndex)
        if (_state.value.isPlaying || _state.value.isPaused || currentIdx < 0) {
            speakStepAt(nextIdx)
        } else {
            _state.update { it.copy(currentStepIndex = nextIdx) }
        }
    }

    fun previousStep() {
        if (steps.isEmpty()) return
        val currentIdx = _state.value.currentStepIndex
        val prevIdx = if (currentIdx <= 0) 0 else currentIdx - 1
        if (_state.value.isPlaying || _state.value.isPaused) {
            speakStepAt(prevIdx)
        } else {
            _state.update { it.copy(currentStepIndex = prevIdx) }
        }
    }

    fun pause() {
        speechToken.incrementAndGet()
        runCatching { tts?.stop() }
        _state.update { current ->
            current.copy(
                isPlaying = false,
                isPaused = current.currentStepIndex in steps.indices
            )
        }
    }

    fun stop() {
        speechToken.incrementAndGet()
        runCatching { tts?.stop() }
        _state.update {
            it.copy(
                isPlaying = false,
                isPaused = false,
                currentStepIndex = -1
            )
        }
    }

    fun togglePace() {
        val nextPace = if (_state.value.pace == VoicePace.CALM) VoicePace.NORMAL else VoicePace.CALM
        setPace(nextPace)
    }

    fun setPace(pace: VoicePace) {
        _state.update { it.copy(pace = pace) }
        runCatching { tts?.setSpeechRate(pace.rate) }
        val current = _state.value
        if (current.isPlaying && current.currentStepIndex in steps.indices) {
            speakStepAt(current.currentStepIndex)
        }
    }

    private fun speakStepAt(index: Int) {
        val engine = tts ?: return
        if (isReleased || !_state.value.isReady || index !in steps.indices) return

        val token = speechToken.incrementAndGet()
        val utteranceId = "step_${token}_$index"
        val narration = steps[index].buildNarrationText()

        _state.update {
            it.copy(
                isPlaying = true,
                isPaused = false,
                currentStepIndex = index
            )
        }

        runCatching {
            engine.setSpeechRate(_state.value.pace.rate)
            engine.speak(narration, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    private fun handleUtteranceCompleted(utteranceId: String?) {
        if (isReleased || utteranceId == null) return
        val expectedToken = speechToken.get()
        val parts = utteranceId.split("_")
        if (parts.size != 3) return
        val token = parts[1].toIntOrNull() ?: return
        val finishedIndex = parts[2].toIntOrNull() ?: return
        if (token != expectedToken) return

        val nextIndex = finishedIndex + 1
        if (nextIndex in steps.indices && _state.value.isPlaying) {
            speakStepAt(nextIndex)
        } else {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isPaused = false,
                    currentStepIndex = -1
                )
            }
        }
    }

    private fun handleUtteranceError(utteranceId: String?) {
        if (isReleased) return
        val expectedToken = speechToken.get()
        if (utteranceId != null && !utteranceId.startsWith("step_${expectedToken}_")) return
        _state.update {
            it.copy(
                isPlaying = false,
                isPaused = false
            )
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        speechToken.incrementAndGet()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
