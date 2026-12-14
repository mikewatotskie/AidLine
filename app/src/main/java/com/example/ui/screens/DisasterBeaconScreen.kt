package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.beacon.DisasterBeaconEngine
import com.example.beacon.DisasterBeaconState
import com.example.beacon.MorseSosTimeline
import com.example.beacon.ScreenBeaconMode
import com.example.beacon.TorchMode
import com.example.beacon.WhistlePattern
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors
import kotlinx.coroutines.delay

private val BeaconVoid = Color(0xFF121417)
private val BeaconCard = Color(0xFF1A1E24)
private val BeaconBorder = Color(0xFF2D333D)
private val BeaconInk = Color(0xFFF6F7F9)
private val BeaconMuted = Color(0xFF98A2B3)
private val BeaconCrimson = Color(0xFFE53935)
private val BeaconAmber = Color(0xFFF59E0B)
private val BeaconEmerald = Color(0xFF22C55E)

/**
 * 100% Offline Disaster SOS Beacon Console.
 * Combines real Camera LED Morse SOS / Steady Torch, a synthesized 3.2 kHz dual-tone
 * rescue whistle, and a max-brightness Full-Screen Blackout Lantern & Hazard Strobe.
 */
@Composable
fun DisasterBeaconScreen(
    onBack: () -> Unit,
    onCall911: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val engine = remember(context) { DisasterBeaconEngine(context) }
    val state by engine.state.collectAsStateWithLifecycle()
    val activity = remember(context) { context.findBeaconActivity() }

    // Guarantee hardware LED flash & audio tracks shut off on dispose
    DisposableEffect(engine) {
        onDispose {
            engine.release()
        }
    }

    // Keep screen awake ONLY while any disaster signal is transmitting
    DisposableEffect(activity, state.isAnySignalActive) {
        if (state.isAnySignalActive) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Boost screen brightness to 100% ONLY while full-screen lantern/strobe overlay is active
    val isFullScreenOverlay = state.screenBeaconMode != ScreenBeaconMode.OFF
    DisposableEffect(activity, isFullScreenOverlay) {
        val window = activity?.window
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (isFullScreenOverlay && window != null) {
            val attrs = window.attributes
            attrs.screenBrightness = 1.0f
            window.attributes = attrs
        }
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    BackHandler(enabled = isFullScreenOverlay) {
        engine.setScreenBeaconMode(ScreenBeaconMode.OFF)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = ZeroWindowInsets,
            topBar = {
                FirstAidSubTopBar(
                    title = "Disaster Beacon",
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
                                .testTag("beacon_topbar_911")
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
                    if (state.isAnySignalActive) {
                        PrimaryCrimsonButton(
                            text = "Stop All Signals",
                            onClick = { engine.stopAll() },
                            icon = Icons.Filled.Stop,
                            modifier = Modifier.testTag("beacon_stop_all_button")
                        )
                    } else {
                        PrimaryCrimsonButton(
                            text = "Activate Full SOS (Torch + Whistle)",
                            onClick = { engine.activateFullSos() },
                            icon = Icons.Filled.Campaign,
                            modifier = Modifier.testTag("beacon_full_sos_button")
                        )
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
                    // Obsidian Beacon Telemetry & Morse SOS Visualizer
                    ObsidianBeaconStage(state = state)

                    // Module 1: Camera LED Flashlight & Morse SOS
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionEyebrow(text = "LED FLASHLIGHT & MORSE SOS")
                            Text(
                                text = if (state.hasHardwareFlash) "LED Ready" else "Screen Fallback",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.hasHardwareFlash) extended.sageText else extended.amberText
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TorchMode.entries.forEach { mode ->
                                val selected = state.torchMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) extended.emergencyCardBg else MaterialTheme.colorScheme.background,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) extended.emergencyCardBg else extended.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { engine.setTorchMode(mode) }
                                        .testTag("beacon_torch_${mode.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Module 2: 3.2 kHz Dual-Tone Disaster Rescue Whistle
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionEyebrow(text = "3.2 KHZ RESCUE WHISTLE")
                            Text(
                                text = "Dual-tone SOLAS freq",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.amberText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        // Pattern chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WhistlePattern.entries.forEach { pattern ->
                                val selected = state.whistlePattern == pattern
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) extended.amberSurface else MaterialTheme.colorScheme.background,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) extended.amberText else extended.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { engine.setWhistlePattern(pattern) }
                                        .testTag("beacon_whistle_pattern_${pattern.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pattern.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) extended.amberText else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Whistle Start / Silence button
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (state.whistleActive) extended.emergencyCardBg else Color(0xFF1A1E24),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { engine.toggleWhistle() }
                                .testTag("beacon_whistle_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (state.whistleActive) {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = if (state.whistleActive) "Silence whistle" else "Sound rescue whistle",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.whistleActive) "Silence Rescue Whistle" else "Sound 3.2 kHz Rescue Whistle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hold phone away from ears. Designed to cut through typhoon wind, rain, or rubble.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Module 3: Full-Screen Blackout Lantern & Hazard Strobe
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        SectionEyebrow(text = "FULL-SCREEN BLACKOUT LANTERN & STROBE")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScreenBeaconLaunchChip(
                                label = "White\nLantern",
                                bg = extended.softSand,
                                border = extended.cardBorder,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                onClick = { engine.setScreenBeaconMode(ScreenBeaconMode.WHITE_LANTERN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beacon_screen_white")
                            )
                            ScreenBeaconLaunchChip(
                                label = "Amber\nStrobe",
                                bg = extended.amberSurface,
                                border = extended.amberBorder,
                                textColor = extended.amberText,
                                onClick = { engine.setScreenBeaconMode(ScreenBeaconMode.AMBER_STROBE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beacon_screen_amber")
                            )
                            ScreenBeaconLaunchChip(
                                label = "Red SOS\nScreen",
                                bg = extended.warningSurface,
                                border = extended.warningBorder,
                                textColor = extended.warningText,
                                onClick = { engine.setScreenBeaconMode(ScreenBeaconMode.RED_SOS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beacon_screen_red")
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen High-Visibility Lantern / Hazard Strobe Overlay (tap anywhere to exit)
        if (isFullScreenOverlay) {
            FullScreenBeaconOverlay(
                mode = state.screenBeaconMode,
                onExit = { engine.setScreenBeaconMode(ScreenBeaconMode.OFF) }
            )
        }
    }
}

@Composable
private fun ObsidianBeaconStage(state: DisasterBeaconState) {
    val accentColor = when {
        state.isTorchLit || state.isWhistleSounding -> BeaconCrimson
        state.isAnySignalActive -> BeaconAmber
        else -> BeaconEmerald
    }
    val animatedGlow by animateColorAsState(
        targetValue = if (state.isTorchLit || state.isWhistleSounding) BeaconCrimson else BeaconBorder,
        animationSpec = tween(durationMillis = 120),
        label = "beacon_glow"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = BeaconVoid,
        border = BorderStroke(1.5.dp, animatedGlow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(BeaconCard, BeaconVoid)))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Status Pill Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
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
                                .background(accentColor)
                        )
                        Text(
                            text = if (state.isAnySignalActive) "BEACON TRANSMITTING" else "STANDBY • OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BeaconInk,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                Text(
                    text = if (state.whistleActive) "3.2 kHz ON" else state.torchMode.label.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            // Center Beacon Lamp & Acoustic Wave Reticle
            Box(
                modifier = Modifier.size(118.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.46f
                    val innerR = size.minDimension * 0.30f

                    if (state.isTorchLit || state.isWhistleSounding) {
                        drawCircle(
                            color = BeaconCrimson.copy(alpha = 0.24f),
                            radius = outerR,
                            center = center
                        )
                        drawCircle(
                            color = BeaconAmber.copy(alpha = 0.45f),
                            radius = outerR,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = BeaconBorder,
                            radius = outerR,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    drawCircle(
                        color = if (state.isTorchLit) Color(0xFFFFF4D6) else BeaconCard,
                        radius = innerR,
                        center = center
                    )
                    drawCircle(
                        color = accentColor,
                        radius = innerR,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                Icon(
                    imageVector = if (state.whistleActive && state.torchMode == TorchMode.OFF) {
                        Icons.Filled.Campaign
                    } else {
                        Icons.Filled.FlashlightOn
                    },
                    contentDescription = "Disaster beacon indicator",
                    tint = if (state.isTorchLit) Color(0xFF1A1200) else accentColor,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Live International Morse SOS Symbol Strip (• • •   — — —   • • •)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("beacon_morse_strip")
            ) {
                for (i in 0..8) {
                    val isDash = i in 3..5
                    val isLitNow = state.activeMorseIndex == i
                    if (i == 3 || i == 6) {
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(if (isDash) 24.dp else 10.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                when {
                                    isLitNow -> BeaconAmber
                                    state.torchMode == TorchMode.SOS_MORSE -> BeaconCrimson.copy(alpha = 0.4f)
                                    else -> BeaconBorder
                                }
                            )
                    )
                }
            }

            Text(
                text = state.statusNote,
                style = MaterialTheme.typography.bodySmall,
                color = BeaconMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScreenBeaconLaunchChip(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.WbSunny,
                contentDescription = label.replace("\n", " "),
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun FullScreenBeaconOverlay(
    mode: ScreenBeaconMode,
    onExit: () -> Unit
) {
    var lit by remember(mode) { mutableStateOf(true) }

    LaunchedEffect(mode) {
        when (mode) {
            ScreenBeaconMode.WHITE_LANTERN -> lit = true
            ScreenBeaconMode.AMBER_STROBE -> {
                while (true) {
                    lit = true
                    delay(260L)
                    lit = false
                    delay(240L)
                }
            }
            ScreenBeaconMode.RED_SOS -> {
                while (true) {
                    for (step in MorseSosTimeline.steps) {
                        lit = step.isOn
                        delay(step.durationMs)
                    }
                }
            }
            ScreenBeaconMode.OFF -> lit = false
        }
    }

    val screenBg = when (mode) {
        ScreenBeaconMode.WHITE_LANTERN -> Color.White
        ScreenBeaconMode.AMBER_STROBE -> if (lit) Color(0xFFFFB300) else Color(0xFF14110A)
        ScreenBeaconMode.RED_SOS -> if (lit) Color(0xFFD50000) else Color(0xFF160808)
        ScreenBeaconMode.OFF -> Color.Black
    }

    val hintTextColor = if (mode == ScreenBeaconMode.WHITE_LANTERN || (mode == ScreenBeaconMode.AMBER_STROBE && lit)) {
        Color.Black.copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .clickable(onClick = onExit)
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("beacon_fullscreen_overlay")
    ) {
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = hintTextColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "${mode.label.uppercase()} • TAP ANYWHERE TO EXIT",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = hintTextColor,
                letterSpacing = 0.8.sp
            )
        }
    }
}

private tailrec fun Context.findBeaconActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBeaconActivity()
    else -> null
}
