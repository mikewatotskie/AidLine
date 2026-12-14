package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class CprMode(val label: String, val subtitle: String) {
    HANDS_ONLY(label = "Hands-Only", subtitle = "Continuous pushes"),
    CYCLE_30_2(label = "30:2 Trained", subtitle = "30 pushes • 2 breaths")
}

enum class CprPhase {
    IDLE,
    COMPRESSING,
    BREATH_PAUSE
}

data class CprPacerState(
    val isRunning: Boolean = false,
    val bpm: Int = 110,
    val mode: CprMode = CprMode.HANDS_ONLY,
    val phase: CprPhase = CprPhase.IDLE,
    val totalCompressions: Int = 0,
    val compressionsInCycle: Int = 0,
    val completedCycles: Int = 0,
    val breathCountdownSec: Int = 0,
    val elapsedSeconds: Int = 0,
    val beatSequence: Long = 0L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val voiceCoachEnabled: Boolean = true,
    val statusCue: String = "Tap Start for steady 110 BPM chest compressions",
    val switchRescuerReminder: Boolean = false
)

data class CompressionAdvanceResult(
    val totalCompressions: Int,
    val compressionsInCycle: Int,
    val completedCycles: Int,
    val enterBreathPause: Boolean,
    val cueText: String
)

/**
 * Pure, deterministic CPR cadence calculations for unit testing and drift-free timing.
 */
object CprCadenceMath {
    val supportedBpms: List<Int> = listOf(100, 110, 120)
    const val COMPRESSIONS_PER_CYCLE = 30
    const val BREATH_PAUSE_SECONDS = 4
    const val RESCUER_SWITCH_INTERVAL_SECONDS = 120

    fun beatIntervalMs(bpm: Int): Long {
        val clamped = bpm.coerceIn(100, 120)
        return (60_000.0 / clamped).toLong()
    }

    fun advanceCompression(
        totalCompressions: Int,
        compressionsInCycle: Int,
        completedCycles: Int,
        mode: CprMode
    ): CompressionAdvanceResult {
        val nextTotal = totalCompressions + 1
        val nextInCycle = compressionsInCycle + 1

        return when (mode) {
            CprMode.HANDS_ONLY -> {
                if (nextInCycle >= COMPRESSIONS_PER_CYCLE) {
                    CompressionAdvanceResult(
                        totalCompressions = nextTotal,
                        compressionsInCycle = COMPRESSIONS_PER_CYCLE,
                        completedCycles = completedCycles + 1,
                        enterBreathPause = false,
                        cueText = "Push hard and fast • Keep continuous rhythm"
                    )
                } else {
                    CompressionAdvanceResult(
                        totalCompressions = nextTotal,
                        compressionsInCycle = nextInCycle,
                        completedCycles = completedCycles,
                        enterBreathPause = false,
                        cueText = "Push hard & fast • Center of chest (5–6 cm deep)"
                    )
                }
            }

            CprMode.CYCLE_30_2 -> {
                if (nextInCycle >= COMPRESSIONS_PER_CYCLE) {
                    CompressionAdvanceResult(
                        totalCompressions = nextTotal,
                        compressionsInCycle = COMPRESSIONS_PER_CYCLE,
                        completedCycles = completedCycles + 1,
                        enterBreathPause = true,
                        cueText = "Give 2 gentle rescue breaths now"
                    )
                } else {
                    CompressionAdvanceResult(
                        totalCompressions = nextTotal,
                        compressionsInCycle = nextInCycle,
                        completedCycles = completedCycles,
                        enterBreathPause = false,
                        cueText = "Compression $nextInCycle of $COMPRESSIONS_PER_CYCLE • Let chest fully recoil"
                    )
                }
            }
        }
    }

    fun shouldTriggerRescuerSwitch(elapsedSeconds: Int): Boolean {
        return elapsedSeconds > 0 && elapsedSeconds % RESCUER_SWITCH_INTERVAL_SECONDS == 0
    }

    fun formatElapsed(elapsedSeconds: Int): String {
        val safe = elapsedSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%02d:%02d".format(Locale.US, mins, secs)
    }
}

/**
 * 100% offline CPR audio + haptic + voice coaching engine.
 * Synthesizes crisp low-latency PCM clicks in memory (no network or audio files required)
 * and uses SystemClock.elapsedRealtime() for drift-free 100–120 BPM pacing.
 */
class CprMetronomeEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(CprPacerState())
    val state: StateFlow<CprPacerState> = _state.asStateFlow()

    private var pacerJob: Job? = null
    private var timerJob: Job? = null

    private val vibrator: Vibrator? = resolveVibrator(appContext)
    private val beatClickPcm: ShortArray = synthesizeClickPcm(freqHz = 980.0, durationMs = 28)
    private val breathChimePcm: ShortArray = synthesizeDoubleChimePcm(freqHz = 1320.0, durationMs = 130)

    private var beatTrack: AudioTrack? = buildStaticTrack(beatClickPcm)
    private var breathTrack: AudioTrack? = buildStaticTrack(breathChimePcm)
    private var fallbackToneGenerator: ToneGenerator? = null

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var isReleased: Boolean = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (isReleased) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val langResult = tts?.setLanguage(Locale.getDefault())
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                tts?.setSpeechRate(1.0f)
                ttsReady = true
            }
        }
    }

    fun setBpm(bpm: Int) {
        val normalized = if (bpm in CprCadenceMath.supportedBpms) bpm else 110
        _state.update { current ->
            current.copy(
                bpm = normalized,
                statusCue = if (!current.isRunning) {
                    "Tap Start for steady $normalized BPM chest compressions"
                } else {
                    current.statusCue
                }
            )
        }
    }

    fun setMode(mode: CprMode) {
        _state.update { current ->
            current.copy(
                mode = mode,
                compressionsInCycle = if (current.phase == CprPhase.BREATH_PAUSE && mode == CprMode.HANDS_ONLY) 0 else current.compressionsInCycle,
                phase = if (current.isRunning) CprPhase.COMPRESSING else CprPhase.IDLE,
                breathCountdownSec = 0
            )
        }
    }

    fun toggleSound() {
        _state.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun toggleHaptics() {
        _state.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun toggleVoiceCoach() {
        val nextEnabled = !_state.value.voiceCoachEnabled
        _state.update { it.copy(voiceCoachEnabled = nextEnabled) }
        if (!nextEnabled) {
            runCatching { tts?.stop() }
        }
    }

    fun toggleStartPause() {
        if (_state.value.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        if (isReleased || _state.value.isRunning) return

        val startingFresh = _state.value.totalCompressions == 0 && _state.value.elapsedSeconds == 0
        _state.update {
            it.copy(
                isRunning = true,
                phase = CprPhase.COMPRESSING,
                breathCountdownSec = 0,
                switchRescuerReminder = false,
                statusCue = "Push hard & fast • Center of chest (5–6 cm deep)"
            )
        }

        if (startingFresh) {
            speakCoachingCue("Begin chest compressions. Push hard and fast to the beat.")
        } else {
            speakCoachingCue("Resuming chest compressions.")
        }

        startLoops()
    }

    fun pause() {
        pacerJob?.cancel()
        timerJob?.cancel()
        pacerJob = null
        timerJob = null
        runCatching { tts?.stop() }
        _state.update {
            it.copy(
                isRunning = false,
                phase = CprPhase.IDLE,
                breathCountdownSec = 0,
                statusCue = "Paused • Tap Resume to continue pacing"
            )
        }
    }

    fun reset() {
        pacerJob?.cancel()
        timerJob?.cancel()
        pacerJob = null
        timerJob = null
        runCatching { tts?.stop() }
        val bpm = _state.value.bpm
        _state.update { current ->
            current.copy(
                isRunning = false,
                phase = CprPhase.IDLE,
                totalCompressions = 0,
                compressionsInCycle = 0,
                completedCycles = 0,
                breathCountdownSec = 0,
                elapsedSeconds = 0,
                beatSequence = 0L,
                switchRescuerReminder = false,
                statusCue = "Tap Start for steady $bpm BPM chest compressions"
            )
        }
    }

    private fun startLoops() {
        pacerJob?.cancel()
        timerJob?.cancel()

        timerJob = scope.launch {
            while (isActive && _state.value.isRunning) {
                delay(1000L)
                if (!_state.value.isRunning) break
                val nextElapsed = _state.value.elapsedSeconds + 1
                val triggerSwitch = CprCadenceMath.shouldTriggerRescuerSwitch(nextElapsed)
                _state.update { current ->
                    current.copy(
                        elapsedSeconds = nextElapsed,
                        switchRescuerReminder = triggerSwitch || (current.switchRescuerReminder && nextElapsed % 120 < 10)
                    )
                }
                if (triggerSwitch) {
                    val minutes = nextElapsed / 60
                    speakCoachingCue("$minutes minutes elapsed. Switch rescuers now if someone else is trained.")
                }
            }
        }

        pacerJob = scope.launch {
            var nextBeatAtMs = SystemClock.elapsedRealtime()
            while (isActive && _state.value.isRunning) {
                val now = SystemClock.elapsedRealtime()
                val waitMs = nextBeatAtMs - now
                if (waitMs > 2L) {
                    delay(waitMs)
                }
                if (!_state.value.isRunning) break

                val snapshot = _state.value
                val currentCycleCount =
                    if (snapshot.mode == CprMode.HANDS_ONLY && snapshot.compressionsInCycle >= CprCadenceMath.COMPRESSIONS_PER_CYCLE) {
                        0
                    } else {
                        snapshot.compressionsInCycle
                    }

                val advanced = CprCadenceMath.advanceCompression(
                    totalCompressions = snapshot.totalCompressions,
                    compressionsInCycle = currentCycleCount,
                    completedCycles = snapshot.completedCycles,
                    mode = snapshot.mode
                )

                _state.update { current ->
                    current.copy(
                        phase = if (advanced.enterBreathPause) CprPhase.BREATH_PAUSE else CprPhase.COMPRESSING,
                        totalCompressions = advanced.totalCompressions,
                        compressionsInCycle = advanced.compressionsInCycle,
                        completedCycles = advanced.completedCycles,
                        beatSequence = current.beatSequence + 1L,
                        statusCue = advanced.cueText
                    )
                }

                if (advanced.enterBreathPause) {
                    playBreathChime()
                    triggerHaptic(durationMs = 110L)
                    speakCoachingCue("30 compressions complete. Give 2 rescue breaths.")

                    for (sec in CprCadenceMath.BREATH_PAUSE_SECONDS downTo 1) {
                        if (!isActive || !_state.value.isRunning || _state.value.mode != CprMode.CYCLE_30_2) {
                            break
                        }
                        _state.update { it.copy(breathCountdownSec = sec) }
                        delay(1000L)
                    }

                    if (!isActive || !_state.value.isRunning) break
                    _state.update {
                        it.copy(
                            phase = CprPhase.COMPRESSING,
                            compressionsInCycle = 0,
                            breathCountdownSec = 0,
                            statusCue = "Resume chest compressions • Push hard & fast"
                        )
                    }
                    speakCoachingCue("Resume compressions.")
                    nextBeatAtMs = SystemClock.elapsedRealtime()
                } else {
                    playBeatClick()
                    triggerHaptic(durationMs = 42L)
                    if (snapshot.mode == CprMode.CYCLE_30_2 && advanced.compressionsInCycle == 25) {
                        speakCoachingCue("Five more compressions.")
                    }
                    val intervalMs = CprCadenceMath.beatIntervalMs(_state.value.bpm)
                    nextBeatAtMs += intervalMs
                    val currentNow = SystemClock.elapsedRealtime()
                    if (nextBeatAtMs < currentNow - intervalMs) {
                        nextBeatAtMs = currentNow + intervalMs
                    }
                }
            }
        }
    }

    private fun playBeatClick() {
        if (!_state.value.soundEnabled) return
        val played = playStaticTrack(beatTrack)
        if (!played) {
            playFallbackTone(ToneGenerator.TONE_PROP_BEEP, 35)
        }
    }

    private fun playBreathChime() {
        if (!_state.value.soundEnabled) return
        val played = playStaticTrack(breathTrack)
        if (!played) {
            playFallbackTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        }
    }

    private fun playStaticTrack(track: AudioTrack?): Boolean {
        if (track == null || track.state != AudioTrack.STATE_INITIALIZED) return false
        return runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.reloadStaticData()
            track.play()
            true
        }.getOrDefault(false)
    }

    private fun playFallbackTone(toneType: Int, durationMs: Int) {
        runCatching {
            val tg = fallbackToneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 95).also {
                fallbackToneGenerator = it
            }
            tg.startTone(toneType, durationMs)
        }
    }

    private fun triggerHaptic(durationMs: Long) {
        if (!_state.value.hapticsEnabled) return
        val vib = vibrator ?: return
        runCatching {
            if (vib.hasVibrator()) {
                vib.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        }
    }

    private fun speakCoachingCue(text: String) {
        if (!_state.value.voiceCoachEnabled || !ttsReady || isReleased) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cpr_cue_${SystemClock.elapsedRealtime()}")
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        pacerJob?.cancel()
        timerJob?.cancel()
        scope.cancel()

        runCatching {
            beatTrack?.stop()
            beatTrack?.release()
        }
        beatTrack = null

        runCatching {
            breathTrack?.stop()
            breathTrack?.release()
        }
        breathTrack = null

        runCatching {
            fallbackToneGenerator?.release()
        }
        fallbackToneGenerator = null

        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    companion object {
        private const val SAMPLE_RATE = 44100

        private fun resolveVibrator(context: Context): Vibrator? {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }.getOrNull()
        }

        private fun synthesizeClickPcm(freqHz: Double, durationMs: Int): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = exp(-t * 140.0)
                val tone = sin(2.0 * PI * freqHz * t) + 0.35 * sin(2.0 * PI * (freqHz * 2.0) * t)
                (tone * envelope * 26000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeDoubleChimePcm(freqHz: Double, durationMs: Int): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            val half = count / 2
            return ShortArray(count) { i ->
                val localIdx = if (i < half) i else i - half
                val t = localIdx.toDouble() / SAMPLE_RATE
                val f = if (i < half) freqHz else freqHz * 1.25
                val envelope = exp(-t * 45.0)
                val tone = sin(2.0 * PI * f * t)
                (tone * envelope * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
            return runCatching {
                val byteLength = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteLength)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track
            }.getOrNull()
        }
    }
}
