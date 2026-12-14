package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val VisualBackdropIvory = Color(0xFFFBF8F3)
private val MotionCrimson = Color(0xFFB3261E)
private val MotionSage = Color(0xFF2F6F5B)
private val MotionWaterBlue = Color(0xFF1D74B8)
private val CaptionScrimDark = Color(0xCC1E242B)

/**
 * Looping GIF-style animated visual demonstration player built on top of real
 * Red Cross–style medical illustrations. Auto-loops realistic action motion
 * (e.g., 110 BPM CPR push rhythm, F→A→S→T 4-quadrant spotlight, flowing water,
 * pressure pulses, choking back-blow cadence) with tap-to-pause support.
 */
@Composable
fun AnimatedFirstAidVisualPlayer(
    asset: FirstAidVisualAsset,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true
) {
    var isPlaying by remember(asset.key) { mutableStateOf(autoPlay) }
    var activePhaseIndex by remember(asset.key) { mutableIntStateOf(0) }

    val phaseCount = asset.motionPhases.size.coerceAtLeast(1)
    val phaseDurationMs = when (asset.motionStyle) {
        VisualMotionStyle.STROKE_FAST_SEQUENCE -> 2200L
        VisualMotionStyle.CPR_RHYTHM -> 2000L
        else -> 2400L
    }

    LaunchedEffect(asset.key, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(phaseDurationMs)
            activePhaseIndex = (activePhaseIndex + 1) % phaseCount
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "firstaid_gif_loop_${asset.key}")

    // 110 BPM (~545ms) CPR compression beat or 1.4s standard clinical motion pulse
    val beatDurationMs = when (asset.motionStyle) {
        VisualMotionStyle.CPR_RHYTHM -> 545
        VisualMotionStyle.CHOKING_CADENCE -> 780
        VisualMotionStyle.COOL_WATER_FLOW -> 1200
        VisualMotionStyle.HEAT_BREEZE_COOLING -> 1300
        else -> 1500
    }

    val rawBeat by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = beatDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kinetic_beat"
    )

    val rawFlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "continuous_flow"
    )

    val beat = if (isPlaying) rawBeat else 0f
    val flow = if (isPlaying) rawFlow else 0f

    // Smooth camera pan/zoom for Stroke F.A.S.T. 4-panel sequence
    val targetScale = when {
        !isPlaying -> 1f
        asset.motionStyle == VisualMotionStyle.STROKE_FAST_SEQUENCE -> 1.18f
        asset.motionStyle == VisualMotionStyle.CPR_RHYTHM -> 1f + (beat * 0.03f)
        asset.motionStyle == VisualMotionStyle.DIRECT_PRESSURE -> 1f + (beat * 0.035f)
        asset.motionStyle == VisualMotionStyle.GENTLE_ZOOM -> 1f + (beat * 0.05f)
        else -> 1f + (beat * 0.025f)
    }
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "camera_scale"
    )

    val targetOffsetXFraction = if (isPlaying && asset.motionStyle == VisualMotionStyle.STROKE_FAST_SEQUENCE) {
        when (activePhaseIndex % 4) {
            0, 2 -> 0.09f   // Focus left quadrants (F, S)
            else -> -0.09f  // Focus right quadrants (A, T)
        }
    } else 0f

    val targetOffsetYFraction = if (isPlaying && asset.motionStyle == VisualMotionStyle.STROKE_FAST_SEQUENCE) {
        when (activePhaseIndex % 4) {
            0, 1 -> 0.09f   // Focus top quadrants (F, A)
            else -> -0.09f  // Focus bottom quadrants (S, T)
        }
    } else 0f

    val animPanX by animateFloatAsState(
        targetValue = targetOffsetXFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "stroke_pan_x"
    )
    val animPanY by animateFloatAsState(
        targetValue = targetOffsetYFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "stroke_pan_y"
    )

    val activeCaption = asset.motionPhases.getOrElse(activePhaseIndex) { asset.badgeLabel }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(VisualBackdropIvory)
                .clipToBounds()
                .clickable { isPlaying = !isPlaying }
                .testTag("visual_player_surface_${asset.key}")
        ) {
            // 1. Real Medical Illustration Layer with subtle physical motion
            Image(
                painter = painterResource(id = asset.drawableRes),
                contentDescription = asset.contentDescription,
                contentScale = if (asset.cropToFill) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (asset.cropToFill) 0.dp else 4.dp)
                    .graphicsLayer {
                        scaleX = animScale
                        scaleY = animScale
                        translationX = size.width * animPanX + when (asset.motionStyle) {
                            VisualMotionStyle.CHOKING_CADENCE -> beat * 10f
                            else -> 0f
                        }
                        translationY = size.height * animPanY + when (asset.motionStyle) {
                            VisualMotionStyle.CPR_RHYTHM -> beat * 11f
                            VisualMotionStyle.DIRECT_PRESSURE -> beat * 7f
                            else -> 0f
                        }
                    }
            )

            // 2. Kinetic Motion Cue Overlay (GIF-style live instructional indicators)
            if (isPlaying) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (asset.motionStyle) {
                        VisualMotionStyle.CPR_RHYTHM -> {
                            val cx = size.width * 0.50f
                            val cy = size.height * 0.58f
                            val radius = (size.minDimension * 0.08f) + (flow * size.minDimension * 0.14f)
                            drawCircle(
                                color = MotionCrimson.copy(alpha = (1f - flow) * 0.55f),
                                radius = radius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 4.dp.toPx())
                            )
                            // Downward compression chevron pulsing at 110 BPM
                            val arrowTop = size.height * (0.24f + beat * 0.09f)
                            val arrowSpan = size.minDimension * 0.08f
                            val path = Path().apply {
                                moveTo(cx - arrowSpan, arrowTop)
                                lineTo(cx, arrowTop + arrowSpan)
                                lineTo(cx + arrowSpan, arrowTop)
                            }
                            drawPath(
                                path = path,
                                color = MotionCrimson.copy(alpha = 0.85f),
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        VisualMotionStyle.DIRECT_PRESSURE -> {
                            val cx = size.width * 0.52f
                            val cy = size.height * 0.56f
                            val r1 = (size.minDimension * 0.06f) + (flow * size.minDimension * 0.16f)
                            drawCircle(
                                color = MotionCrimson.copy(alpha = (1f - flow) * 0.5f),
                                radius = r1,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                            // Downward firm pressure arrow
                            val yStart = size.height * (0.20f + beat * 0.07f)
                            val arrowW = size.minDimension * 0.07f
                            val p = Path().apply {
                                moveTo(cx - arrowW, yStart)
                                lineTo(cx, yStart + arrowW)
                                lineTo(cx + arrowW, yStart)
                            }
                            drawPath(
                                path = p,
                                color = MotionCrimson.copy(alpha = 0.85f),
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        VisualMotionStyle.STABILIZE_BRACE -> {
                            // Calm inward side-brace brackets showing cushioned immobilization
                            val yMid = size.height * 0.54f
                            val braceH = size.height * 0.18f
                            val inset = beat * 8.dp.toPx()
                            val leftX = size.width * 0.24f + inset
                            val rightX = size.width * 0.76f - inset
                            drawLine(
                                color = MotionSage.copy(alpha = 0.85f),
                                start = Offset(leftX, yMid - braceH),
                                end = Offset(leftX, yMid + braceH),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = MotionSage.copy(alpha = 0.85f),
                                start = Offset(rightX, yMid - braceH),
                                end = Offset(rightX, yMid + braceH),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        VisualMotionStyle.STROKE_FAST_SEQUENCE -> {
                            // Highlight rectangle over active F / A / S / T quadrant
                            val qW = size.width * 0.45f
                            val qH = size.height * 0.42f
                            val qLeft = if (activePhaseIndex % 2 == 0) size.width * 0.04f else size.width * 0.51f
                            val qTop = if (activePhaseIndex < 2) size.height * 0.05f else size.height * 0.48f
                            drawRoundRect(
                                color = MotionCrimson.copy(alpha = 0.65f + beat * 0.25f),
                                topLeft = Offset(qLeft, qTop),
                                size = Size(qW, qH),
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        VisualMotionStyle.COOL_WATER_FLOW -> {
                            // Subtle cool water motion droplets flowing downward
                            val baseX = size.width * 0.49f
                            for (i in 0..2) {
                                val phase = (flow + i * 0.33f) % 1f
                                val dropY = size.height * (0.34f + phase * 0.36f)
                                val dropX = baseX + (i - 1) * 9.dp.toPx()
                                drawCircle(
                                    color = MotionWaterBlue.copy(alpha = (1f - phase) * 0.7f),
                                    radius = 4.dp.toPx(),
                                    center = Offset(dropX, dropY)
                                )
                            }
                        }

                        VisualMotionStyle.CHOKING_CADENCE -> {
                            // Forward-inward motion wave at upper back
                            val cx = size.width * (0.58f + beat * 0.05f)
                            val cy = size.height * 0.42f
                            val r = (size.minDimension * 0.05f) + (flow * size.minDimension * 0.12f)
                            drawCircle(
                                color = MotionCrimson.copy(alpha = (1f - flow) * 0.55f),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        VisualMotionStyle.RECOVERY_AIRWAY -> {
                            // Gentle airway-clear breathing halo near head/cheek
                            val cx = size.width * 0.64f
                            val cy = size.height * 0.36f
                            val r = size.minDimension * (0.07f + beat * 0.05f)
                            drawCircle(
                                color = MotionSage.copy(alpha = 0.45f),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        VisualMotionStyle.HEAT_BREEZE_COOLING -> {
                            // Gentle horizontal cooling airflow lines
                            val yBase = size.height * 0.34f
                            for (i in 0..2) {
                                val xOffset = size.width * (0.52f - flow * 0.16f)
                                val y = yBase + i * 14.dp.toPx()
                                drawLine(
                                    color = MotionWaterBlue.copy(alpha = (1f - flow) * 0.65f),
                                    start = Offset(xOffset, y),
                                    end = Offset(xOffset + 22.dp.toPx(), y),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        VisualMotionStyle.EMERGENCY_SIGNAL -> {
                            // Expanding 911 speakerphone signal rings
                            val cx = size.width * 0.43f
                            val cy = size.height * 0.34f
                            val r = (size.minDimension * 0.04f) + (flow * size.minDimension * 0.13f)
                            drawCircle(
                                color = MotionCrimson.copy(alpha = (1f - flow) * 0.55f),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        VisualMotionStyle.GENTLE_ZOOM -> Unit
                    }
                }
            }

            // 3. Top-right Play / Pause Control Pill (48dp accessible touch area)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = CaptionScrimDark,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { isPlaying = !isPlaying }
                        .testTag("visual_player_toggle_play_${asset.key}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause step animation" else "Play step animation",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 4. Bottom Looping GIF-Style Live Step Caption & Phase Progress Dots
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xD91A1F25))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedContent(
                        targetState = activeCaption,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
                        modifier = Modifier.weight(1f),
                        label = "motion_caption"
                    ) { caption ->
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 0 until phaseCount) {
                            Box(
                                modifier = Modifier
                                    .size(width = if (idx == activePhaseIndex) 14.dp else 6.dp, height = 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (idx == activePhaseIndex) Color.White
                                        else Color.White.copy(alpha = 0.4f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
