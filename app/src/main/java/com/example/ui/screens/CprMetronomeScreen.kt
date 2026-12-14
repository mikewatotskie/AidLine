package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.CprCadenceMath
import com.example.audio.CprMetronomeEngine
import com.example.audio.CprMode
import com.example.audio.CprPacerState
import com.example.audio.CprPhase
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors

// High-contrast clinical obsidian console palette (matches Optics Console visual language)
private val ConsoleVoid = Color(0xFF121417)
private val ConsoleCard = Color(0xFF1A1E24)
private val ConsoleBorder = Color(0xFF2D333D)
private val ConsoleInk = Color(0xFFF6F7F9)
private val ConsoleMuted = Color(0xFF98A2B3)
private val ConsoleCrimson = Color(0xFFE53935)
private val ConsoleEmerald = Color(0xFF22C55E)
private val ConsoleAmber = Color(0xFFF59E0B)

/**
 * 100% Offline Hands-Free CPR Metronome & Rhythm Console.
 * Provides drift-free 100–120 BPM acoustic clicks, rhythmic vibration, visual pulse ring,
 * Hands-Only vs 30:2 cycle pacing, and voice coaching cues.
 */
@Composable
fun CprMetronomeScreen(
    onBack: () -> Unit,
    onCall911: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val engine = remember(context) { CprMetronomeEngine(context) }
    val state by engine.state.collectAsStateWithLifecycle()

    // Ensure audio tracks, vibrator, and TTS are cleanly released when navigating away
    DisposableEffect(engine) {
        onDispose {
            engine.release()
        }
    }

    // Keep screen awake ONLY while CPR pacing is actively running
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, state.isRunning) {
        if (state.isRunning) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "CPR Metronome",
                onBack = onBack,
                trailingAction = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extended.emergencyCardBg,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onCall911)
                            .testTag("cpr_topbar_call_911")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Confirm 911 emergency call",
                                tint = extended.emergencyCardOnBg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "911",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extended.emergencyCardOnBg
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryCrimsonButton(
                        text = when {
                            state.isRunning -> "Pause CPR Pacer"
                            state.totalCompressions > 0 -> "Resume CPR Pacer"
                            else -> "Start ${state.bpm} BPM Pacer"
                        },
                        onClick = { engine.toggleStartPause() },
                        icon = if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cpr_start_pause_button")
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(extended.borderWidth, extended.cardBorder),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = { engine.reset() })
                            .testTag("cpr_reset_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "Reset CPR counter and timer",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dark Obsidian Clinical Pulse Instrument Stage
                CprObsidianPulseStage(
                    state = state,
                    onTapPulseRing = { engine.toggleStartPause() }
                )

                // Target Cadence Selector (100 / 110 / 120 BPM)
                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionEyebrow(text = "COMPRESSION CADENCE")
                        Text(
                            text = "AHA / ILCOR 100–120 BPM",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.sageText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CprCadenceMath.supportedBpms.forEach { targetBpm ->
                            val selected = state.bpm == targetBpm
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) extended.emergencyCardBg else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (selected) 0.dp else 1.dp,
                                    color = if (selected) Color.Transparent else extended.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { engine.setBpm(targetBpm) }
                                    .testTag("cpr_bpm_$targetBpm")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$targetBpm",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (targetBpm == 110) "Recommended" else "BPM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            extended.emergencyCardOnBg.copy(alpha = 0.88f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Protocol Mode Selector: Hands-Only vs 30:2
                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    SectionEyebrow(text = "CPR PROTOCOL MODE")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CprMode.entries.forEach { mode ->
                            val selected = state.mode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) extended.sageSurface else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) extended.sageText else extended.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { engine.setMode(mode) }
                                    .testTag("cpr_mode_${mode.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) extended.sageText else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Audio / Haptics / Voice Feedback Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CprFeedbackToggleTile(
                        label = "Click Sound",
                        enabled = state.soundEnabled,
                        activeIcon = Icons.AutoMirrored.Filled.VolumeUp,
                        inactiveIcon = Icons.AutoMirrored.Filled.VolumeOff,
                        onClick = { engine.toggleSound() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cpr_toggle_sound")
                    )
                    CprFeedbackToggleTile(
                        label = "Haptic Beat",
                        enabled = state.hapticsEnabled,
                        activeIcon = Icons.Filled.Vibration,
                        inactiveIcon = Icons.Filled.Vibration,
                        onClick = { engine.toggleHaptics() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cpr_toggle_haptics")
                    )
                    CprFeedbackToggleTile(
                        label = "Voice Coach",
                        enabled = state.voiceCoachEnabled,
                        activeIcon = Icons.Filled.RecordVoiceOver,
                        inactiveIcon = Icons.Filled.VoiceOverOff,
                        onClick = { engine.toggleVoiceCoach() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cpr_toggle_voice")
                    )
                }

                // Compact Clinical Technique Reminder Card
                EditorialCard(
                    containerColor = extended.softSand,
                    borderColor = extended.cardBorder,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    SectionEyebrow(text = "QUICK TECHNIQUE CHECKLIST")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Place heel of one hand on the center of the chest, other hand on top, fingers interlocked.\n" +
                            "• Push hard (5–6 cm deep for adults) and allow the chest to recoil fully between pushes.\n" +
                            "• Put 911 on speakerphone and use an AED as soon as one arrives.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CprObsidianPulseStage(
    state: CprPacerState,
    onTapPulseRing: () -> Unit
) {
    val pulseShockwave = remember { Animatable(0f) }

    LaunchedEffect(state.beatSequence) {
        if (state.beatSequence > 0L) {
            pulseShockwave.snapTo(1f)
            pulseShockwave.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
    }

    val cycleSweepTarget = when (state.phase) {
        CprPhase.BREATH_PAUSE -> {
            (state.breathCountdownSec.toFloat() / CprCadenceMath.BREATH_PAUSE_SECONDS.toFloat()).coerceIn(0f, 1f) * 360f
        }
        else -> {
            val count = if (state.compressionsInCycle == 0 && state.totalCompressions > 0 && state.mode == CprMode.HANDS_ONLY) {
                0
            } else {
                state.compressionsInCycle
            }
            (count.toFloat() / CprCadenceMath.COMPRESSIONS_PER_CYCLE.toFloat()).coerceIn(0f, 1f) * 360f
        }
    }
    val animatedSweep by animateFloatAsState(
        targetValue = cycleSweepTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cpr_cycle_sweep"
    )

    val phaseAccent = when {
        state.phase == CprPhase.BREATH_PAUSE -> ConsoleAmber
        state.isRunning -> ConsoleCrimson
        else -> ConsoleEmerald
    }

    val statusBadgeText = when {
        state.phase == CprPhase.BREATH_PAUSE -> "BREATH PAUSE • 2 BREATHS"
        state.isRunning -> "ACTIVE PACER • OFFLINE"
        else -> "STANDBY • 100% OFFLINE"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ConsoleVoid,
        border = BorderStroke(1.dp, ConsoleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ConsoleCard, ConsoleVoid)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Telemetry Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = phaseAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(phaseAccent)
                        )
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ConsoleInk,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // Elapsed Timer Readout
                Text(
                    text = CprCadenceMath.formatElapsed(state.elapsedSeconds),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ConsoleInk,
                    modifier = Modifier.testTag("cpr_elapsed_timer")
                )
            }

            // Center Interactive Pulse Dial
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTapPulseRing)
                    .testTag("cpr_pulse_dial"),
                contentAlignment = Alignment.Center
            ) {
                val wave = pulseShockwave.value
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.42f

                    // Expanding beat shockwave
                    if (wave > 0.01f) {
                        val rippleRadius = baseRadius + (1f - wave) * (size.minDimension * 0.08f)
                        drawCircle(
                            color = phaseAccent.copy(alpha = wave * 0.42f),
                            radius = rippleRadius,
                            center = center,
                            style = Stroke(width = (6.dp.toPx() * wave).coerceAtLeast(1.5f))
                        )
                    }

                    // Inner glow fill on beat impact
                    drawCircle(
                        color = phaseAccent.copy(alpha = 0.08f + (wave * 0.16f)),
                        radius = baseRadius - 8.dp.toPx(),
                        center = center
                    )

                    // Track ring
                    val arcDiameter = baseRadius * 2f
                    val arcTopLeft = Offset(center.x - baseRadius, center.y - baseRadius)
                    drawArc(
                        color = ConsoleBorder,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(arcDiameter, arcDiameter),
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Active 30-compression progress or breath countdown arc
                    if (animatedSweep > 0.5f) {
                        drawArc(
                            color = phaseAccent,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = Size(arcDiameter, arcDiameter),
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = phaseAccent,
                        modifier = Modifier.size((20 + (pulseShockwave.value * 7)).dp)
                    )
                    val primaryReadout = when {
                        state.phase == CprPhase.BREATH_PAUSE -> "${state.breathCountdownSec}s"
                        state.mode == CprMode.CYCLE_30_2 && state.totalCompressions > 0 ->
                            "${state.compressionsInCycle}/30"
                        else -> "${state.totalCompressions}"
                    }
                    Text(
                        text = primaryReadout,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ConsoleInk,
                        modifier = Modifier.testTag("cpr_primary_counter")
                    )
                    Text(
                        text = when {
                            state.phase == CprPhase.BREATH_PAUSE -> "GIVE 2 BREATHS"
                            state.isRunning -> "PUSH • ${state.bpm} BPM"
                            else -> "TAP TO START"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = phaseAccent,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // Coaching Cue Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (state.switchRescuerReminder) {
                    ConsoleAmber.copy(alpha = 0.2f)
                } else {
                    ConsoleCard
                },
                border = BorderStroke(
                    1.dp,
                    if (state.switchRescuerReminder) ConsoleAmber else ConsoleBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.switchRescuerReminder) {
                        "2 MIN MARK • Switch rescuers if another trained person is present"
                    } else {
                        state.statusCue
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.switchRescuerReminder) ConsoleAmber else ConsoleInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            // Bottom Mini Telemetry Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CprMiniTelemetryMetric(label = "TOTAL PUSHES", value = "${state.totalCompressions}")
                CprMiniTelemetryMetric(label = "CYCLES", value = "${state.completedCycles}")
                CprMiniTelemetryMetric(label = "TARGET", value = "${state.bpm} BPM")
            }
        }
    }
}

@Composable
private fun CprMiniTelemetryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ConsoleInk
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ConsoleMuted,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun CprFeedbackToggleTile(
    label: String,
    enabled: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) extended.sageSurface else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (enabled) 1.5.dp else 1.dp,
            color = if (enabled) extended.sageBorder else extended.cardBorder
        ),
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (enabled) activeIcon else inactiveIcon,
                contentDescription = "$label ${if (enabled) "on" else "off"}",
                tint = if (enabled) extended.sageText else extended.mutedText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) extended.sageText else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (enabled) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (enabled) extended.sageText else extended.mutedText,
                fontSize = 10.sp
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
