package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.VoiceReaderState
import com.example.ui.theme.LocalFirstAidColors

/**
 * Compact, hands-free offline Voice Step Coach control bar.
 * Embeds directly in offline Guide Detail screens and FirstAid AI step screens.
 */
@Composable
fun VoiceCoachBar(
    state: VoiceReaderState,
    onTogglePlayPause: () -> Unit,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onStop: () -> Unit,
    onTogglePace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    val isActive = state.isPlaying || state.isPaused
    val stepLabel = when {
        state.isUnavailable -> "Offline voice unavailable"
        state.isPlaying && state.currentStepIndex >= 0 ->
            "Reading step ${state.currentStepIndex + 1} of ${state.totalSteps}"
        state.isPaused && state.currentStepIndex >= 0 ->
            "Paused at step ${state.currentStepIndex + 1} of ${state.totalSteps}"
        !state.isReady -> "Preparing offline voice..."
        else -> "Read ${state.totalSteps} steps aloud • 100% offline"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) extended.sageSurface else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else extended.borderWidth,
            color = if (isActive) extended.sageBorder else extended.cardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_coach_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isActive) extended.sageText else extended.softSand),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Hands-free voice coach",
                        tint = if (isActive) extended.emergencyCardOnBg else extended.sageText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Hands-Free Voice Coach",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isActive) extended.sageText else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Speed toggle chip (Calm 0.85x / Normal 1.0x)
                if (!state.isUnavailable) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onTogglePace)
                            .testTag("voice_coach_pace_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "Toggle speech pace",
                                tint = extended.sageText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.pace.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (state.isUnavailable) {
                Text(
                    text = state.unavailableReason.ifBlank {
                        "Text-to-speech is not available on this device. Follow the written steps below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.warningText
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Primary Read Aloud / Pause pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (state.isPlaying) extended.emergencyCardBg else extended.sageText,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = state.isReady && state.totalSteps > 0, onClick = onTogglePlayPause)
                            .testTag("voice_coach_play_pause_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause voice readout" else "Read steps aloud",
                                tint = extended.emergencyCardOnBg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.isPlaying -> "Pause"
                                    state.isPaused -> "Resume"
                                    else -> "Read Aloud"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extended.emergencyCardOnBg
                            )
                        }
                    }

                    // Previous step button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, extended.cardBorder)
                    ) {
                        IconButton(
                            onClick = onPreviousStep,
                            enabled = state.isReady && state.totalSteps > 1 && state.currentStepIndex > 0,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_coach_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous step",
                                tint = if (state.currentStepIndex > 0) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    extended.mutedText.copy(alpha = 0.45f)
                                }
                            )
                        }
                    }

                    // Next step button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, extended.cardBorder)
                    ) {
                        IconButton(
                            onClick = onNextStep,
                            enabled = state.isReady && state.totalSteps > 1 &&
                                state.currentStepIndex < state.totalSteps - 1,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_coach_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next step",
                                tint = if (state.currentStepIndex < state.totalSteps - 1) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    extended.mutedText.copy(alpha = 0.45f)
                                }
                            )
                        }
                    }

                    // Stop button (shown whenever active)
                    AnimatedVisibility(visible = isActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.warningSurface,
                            border = BorderStroke(1.dp, extended.warningBorder)
                        ) {
                            IconButton(
                                onClick = onStop,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_coach_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = "Stop voice readout",
                                    tint = extended.warningText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
