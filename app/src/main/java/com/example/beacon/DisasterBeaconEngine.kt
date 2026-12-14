package com.example.beacon

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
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
import kotlin.math.PI
import kotlin.math.sin

enum class TorchMode(val label: String, val subtitle: String) {
    OFF("Off", "Standby"),
    STEADY("Steady", "Blackout torch"),
    SOS_MORSE("SOS Morse", "• • • — — — • • •"),
    STROBE("Strobe", "Fast pulse")
}

enum class WhistlePattern(val label: String) {
    SOS_BLASTS("SOS Blasts"),
    CONTINUOUS("Steady Blast")
}

enum class ScreenBeaconMode(val label: String) {
    OFF("Off"),
    WHITE_LANTERN("White Lantern"),
    AMBER_STROBE("Amber Strobe"),
    RED_SOS("Red SOS")
}

data class MorseStep(
    val isOn: Boolean,
    val durationMs: Long,
    val symbolIndex: Int, // 0..8 for S(0,1,2) O(3,4,5) S(6,7,8), -1 during gaps
    val isDash: Boolean = false
)

/**
 * Pure international Morse SOS timeline (... --- ...) and dual-tone rescue whistle PCM generator.
 */
object MorseSosTimeline {
    const val UNIT_MS = 200L

    val steps: List<MorseStep> = buildList {
        // S: 3 dots
        for (i in 0..2) {
            add(MorseStep(isOn = true, durationMs = UNIT_MS, symbolIndex = i, isDash = false))
            add(MorseStep(isOn = false, durationMs = if (i < 2) UNIT_MS else UNIT_MS * 3, symbolIndex = -1))
        }
        // O: 3 dashes
        for (i in 3..5) {
            add(MorseStep(isOn = true, durationMs = UNIT_MS * 3, symbolIndex = i, isDash = true))
            add(MorseStep(isOn = false, durationMs = if (i < 5) UNIT_MS else UNIT_MS * 3, symbolIndex = -1))
        }
        // S: 3 dots + word pause
        for (i in 6..8) {
            add(MorseStep(isOn = true, durationMs = UNIT_MS, symbolIndex = i, isDash = false))
            add(MorseStep(isOn = false, durationMs = if (i < 8) UNIT_MS else UNIT_MS * 7, symbolIndex = -1))
        }
    }

    fun activeSymbolSteps(): List<MorseStep> = steps.filter { it.isOn }
    fun totalCycleDurationMs(): Long = steps.sumOf { it.durationMs }
}

object RescueWhistleSynth {
    const val SAMPLE_RATE = 44100
    private const val FREQ_PRIMARY_HZ = 3150.0
    private const val FREQ_SECONDARY_HZ = 3420.0

    /**
     * Synthesizes a piercing dual-frequency emergency rescue whistle PCM buffer
     * modeled after pea-less SOLAS / Fox 40 disaster whistles (3.15 kHz + 3.42 kHz).
     */
    fun synthesizeWhistleBlastPcm(durationMs: Int): ShortArray {
        val sampleCount = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val fadeSamples = (SAMPLE_RATE * 0.012).toInt().coerceAtMost(sampleCount / 4).coerceAtLeast(1)
        return ShortArray(sampleCount) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > sampleCount - fadeSamples -> (sampleCount - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val wave = 0.56 * sin(2.0 * PI * FREQ_PRIMARY_HZ * t) +
                0.44 * sin(2.0 * PI * FREQ_SECONDARY_HZ * t)
            (wave * env * 28500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}

data class DisasterBeaconState(
    val hasHardwareFlash: Boolean = false,
    val torchMode: TorchMode = TorchMode.OFF,
    val isTorchLit: Boolean = false,
    val activeMorseIndex: Int = -1,
    val whistleActive: Boolean = false,
    val isWhistleSounding: Boolean = false,
    val whistlePattern: WhistlePattern = WhistlePattern.SOS_BLASTS,
    val screenBeaconMode: ScreenBeaconMode = ScreenBeaconMode.OFF,
    val statusNote: String = "Standby • 100% offline disaster signaling"
) {
    val isAnySignalActive: Boolean
        get() = torchMode != TorchMode.OFF || whistleActive || screenBeaconMode != ScreenBeaconMode.OFF
}

/**
 * 100% offline hardware Disaster SOS Beacon engine.
 * Controls real back-camera LED flash via CameraManager.setTorchMode (no runtime camera
 * permission needed on API 26+) and synthesizes a loud 3.2 kHz dual-tone rescue whistle.
 */
class DisasterBeaconEngine(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val torchCameraId: String? = findFlashCameraId(cameraManager)

    private val _state = MutableStateFlow(
        DisasterBeaconState(
            hasHardwareFlash = torchCameraId != null,
            statusNote = if (torchCameraId != null) {
                "Hardware LED flash & 3.2 kHz whistle ready • 100% offline"
            } else {
                "No camera LED detected — screen beacon & 3.2 kHz whistle ready"
            }
        )
    )
    val state: StateFlow<DisasterBeaconState> = _state.asStateFlow()

    private var torchJob: Job? = null
    private var whistleJob: Job? = null
    private var shortBlastTrack: AudioTrack? = buildStaticTrack(RescueWhistleSynth.synthesizeWhistleBlastPcm(280))
    private var longBlastTrack: AudioTrack? = buildStaticTrack(RescueWhistleSynth.synthesizeWhistleBlastPcm(760))
    private var steadyBlastTrack: AudioTrack? = buildStaticTrack(RescueWhistleSynth.synthesizeWhistleBlastPcm(1500))
    private var fallbackTone: ToneGenerator? = null
    @Volatile
    private var isReleased = false

    fun setTorchMode(mode: TorchMode) {
        if (isReleased) return
        torchJob?.cancel()
        torchJob = null

        _state.update {
            it.copy(
                torchMode = mode,
                activeMorseIndex = -1,
                statusNote = when (mode) {
                    TorchMode.OFF -> if (it.whistleActive) "3.2 kHz rescue whistle sounding" else "Standby • 100% offline"
                    TorchMode.STEADY -> if (it.hasHardwareFlash) "Steady LED flashlight ON" else "Screen lantern recommended (no LED)"
                    TorchMode.SOS_MORSE -> "Transmitting international SOS (• • • — — — • • •)"
                    TorchMode.STROBE -> "High-visibility rescue strobe active"
                }
            )
        }

        when (mode) {
            TorchMode.OFF -> {
                applyHardwareTorch(false)
                _state.update { it.copy(isTorchLit = false, activeMorseIndex = -1) }
            }

            TorchMode.STEADY -> {
                applyHardwareTorch(true)
                _state.update { it.copy(isTorchLit = true, activeMorseIndex = -1) }
            }

            TorchMode.SOS_MORSE -> {
                torchJob = scope.launch {
                    while (isActive && _state.value.torchMode == TorchMode.SOS_MORSE) {
                        for (step in MorseSosTimeline.steps) {
                            if (!isActive || _state.value.torchMode != TorchMode.SOS_MORSE) break
                            applyHardwareTorch(step.isOn)
                            _state.update {
                                it.copy(
                                    isTorchLit = step.isOn,
                                    activeMorseIndex = step.symbolIndex
                                )
                            }
                            delay(step.durationMs)
                        }
                    }
                }
            }

            TorchMode.STROBE -> {
                torchJob = scope.launch {
                    var lit = true
                    while (isActive && _state.value.torchMode == TorchMode.STROBE) {
                        applyHardwareTorch(lit)
                        _state.update { it.copy(isTorchLit = lit, activeMorseIndex = -1) }
                        delay(if (lit) 130L else 190L)
                        lit = !lit
                    }
                }
            }
        }
    }

    fun setWhistlePattern(pattern: WhistlePattern) {
        _state.update { it.copy(whistlePattern = pattern) }
        if (_state.value.whistleActive) {
            startWhistleLoop()
        }
    }

    fun toggleWhistle() {
        if (isReleased) return
        if (_state.value.whistleActive) {
            stopWhistle()
        } else {
            _state.update {
                it.copy(
                    whistleActive = true,
                    statusNote = "3.2 kHz dual-tone rescue whistle active"
                )
            }
            startWhistleLoop()
        }
    }

    fun setScreenBeaconMode(mode: ScreenBeaconMode) {
        _state.update { it.copy(screenBeaconMode = mode) }
    }

    fun activateFullSos() {
        if (isReleased) return
        setTorchMode(TorchMode.SOS_MORSE)
        setWhistlePattern(WhistlePattern.SOS_BLASTS)
        if (!_state.value.whistleActive) {
            _state.update { it.copy(whistleActive = true) }
            startWhistleLoop()
        }
        _state.update { it.copy(statusNote = "FULL SOS ACTIVE • Morse Torch + 3.2 kHz Whistle") }
    }

    fun stopAll() {
        torchJob?.cancel()
        torchJob = null
        applyHardwareTorch(false)
        stopWhistle()
        _state.update {
            it.copy(
                torchMode = TorchMode.OFF,
                isTorchLit = false,
                activeMorseIndex = -1,
                whistleActive = false,
                isWhistleSounding = false,
                screenBeaconMode = ScreenBeaconMode.OFF,
                statusNote = "All signals stopped • Standby"
            )
        }
    }

    private fun stopWhistle() {
        whistleJob?.cancel()
        whistleJob = null
        stopTrackQuietly(shortBlastTrack)
        stopTrackQuietly(longBlastTrack)
        stopTrackQuietly(steadyBlastTrack)
        _state.update { it.copy(whistleActive = false, isWhistleSounding = false) }
    }

    private fun startWhistleLoop() {
        whistleJob?.cancel()
        whistleJob = scope.launch {
            while (isActive && _state.value.whistleActive) {
                when (_state.value.whistlePattern) {
                    WhistlePattern.SOS_BLASTS -> {
                        // 3 short blasts
                        repeat(3) {
                            if (!isActive || !_state.value.whistleActive) return@launch
                            playBlast(shortBlastTrack, 280)
                            delay(280L)
                            _state.update { it.copy(isWhistleSounding = false) }
                            delay(200L)
                        }
                        delay(300L)
                        // 3 long blasts
                        repeat(3) {
                            if (!isActive || !_state.value.whistleActive) return@launch
                            playBlast(longBlastTrack, 760)
                            delay(760L)
                            _state.update { it.copy(isWhistleSounding = false) }
                            delay(240L)
                        }
                        delay(1100L)
                    }

                    WhistlePattern.CONTINUOUS -> {
                        playBlast(steadyBlastTrack, 1500)
                        delay(1500L)
                        _state.update { it.copy(isWhistleSounding = false) }
                        delay(450L)
                    }
                }
            }
        }
    }

    private fun playBlast(track: AudioTrack?, durationMs: Int) {
        _state.update { it.copy(isWhistleSounding = true) }
        val ok = playStaticTrack(track)
        if (!ok) {
            runCatching {
                val tg = fallbackTone ?: ToneGenerator(AudioManager.STREAM_ALARM, 100).also {
                    fallbackTone = it
                }
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, durationMs)
            }
        }
    }

    private fun applyHardwareTorch(on: Boolean) {
        val id = torchCameraId ?: return
        runCatching {
            cameraManager?.setTorchMode(id, on)
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        torchJob?.cancel()
        whistleJob?.cancel()
        applyHardwareTorch(false)
        scope.cancel()

        releaseTrack(shortBlastTrack)
        releaseTrack(longBlastTrack)
        releaseTrack(steadyBlastTrack)
        shortBlastTrack = null
        longBlastTrack = null
        steadyBlastTrack = null

        runCatching { fallbackTone?.release() }
        fallbackTone = null
    }

    companion object {
        private fun findFlashCameraId(manager: CameraManager?): String? {
            if (manager == null) return null
            return runCatching {
                manager.cameraIdList.firstOrNull { id ->
                    val chars = manager.getCameraCharacteristics(id)
                    val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                    hasFlash && isBack
                } ?: manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            }.getOrNull()
        }

        private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
            return runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RescueWhistleSynth.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track
            }.getOrNull()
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

        private fun stopTrackQuietly(track: AudioTrack?) {
            runCatching {
                if (track != null && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
        }

        private fun releaseTrack(track: AudioTrack?) {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }
}
