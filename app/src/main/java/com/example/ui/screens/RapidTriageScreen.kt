package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.triage.RapidTriageGraph
import com.example.triage.TriageNode
import com.example.triage.TriageOption
import com.example.triage.TriageOptionTone
import com.example.triage.TriagePriority
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors

/**
 * 100% Offline Rapid Triage Decision Tree Console.
 * Guides bystanders in 2–3 taps to a prioritized RED / AMBER / GREEN action plan
 * linked directly to 911, CPR Metronome, GPS SOS Locator, or verified offline guides.
 */
@Composable
fun RapidTriageScreen(
    onBack: () -> Unit,
    onCall911: () -> Unit,
    onOpenCprMetronome: () -> Unit,
    onOpenGuideDetail: (String) -> Unit,
    onOpenGpsSos: (String) -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    val extended = LocalFirstAidColors.current
    var historyCsv by rememberSaveable { mutableStateOf(RapidTriageGraph.ROOT_NODE_ID) }
    val historyStack = historyCsv.split(",").filter { it.isNotBlank() }
        .ifEmpty { listOf(RapidTriageGraph.ROOT_NODE_ID) }
    val currentNode = RapidTriageGraph.nodeById(historyStack.last())

    fun pushNode(nextId: String) {
        historyCsv = (historyStack + nextId).joinToString(",")
    }

    fun popStep() {
        if (historyStack.size > 1) {
            historyCsv = historyStack.dropLast(1).joinToString(",")
        } else {
            onBack()
        }
    }

    fun resetTree() {
        historyCsv = RapidTriageGraph.ROOT_NODE_ID
    }

    // Step back inside the triage tree before exiting the screen
    BackHandler(enabled = historyStack.size > 1) {
        popStep()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Rapid Triage",
                onBack = { popStep() },
                trailingAction = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extended.emergencyCardBg,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onCall911)
                            .testTag("triage_topbar_call_911")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Confirm 911 call",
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
                if (historyStack.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Previous step",
                            onClick = { popStep() },
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("triage_previous_step_button")
                        )
                        SecondaryOutlinedButton(
                            text = "Start over",
                            onClick = { resetTree() },
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("triage_restart_button")
                        )
                    }
                } else {
                    SecondaryOutlinedButton(
                        text = "Unsure or life-threatening? Confirm 911 Call",
                        onClick = onCall911,
                        icon = Icons.Filled.Call,
                        modifier = Modifier.testTag("triage_root_call_911_button")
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
            AnimatedContent(
                targetState = currentNode,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 6 })
                },
                label = "rapid_triage_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp)
            ) { node ->
                when (node) {
                    is TriageNode.Question -> {
                        TriageQuestionStage(
                            node = node,
                            onSelectOption = { option -> pushNode(option.nextNodeId) }
                        )
                    }

                    is TriageNode.Outcome -> {
                        TriageOutcomeStage(
                            outcome = node,
                            onCall911 = onCall911,
                            onOpenCprMetronome = onOpenCprMetronome,
                            onOpenGuideDetail = { onOpenGuideDetail(node.primaryGuideId) },
                            onOpenGpsSos = { onOpenGpsSos(node.sosReasonPreset) },
                            onOpenAiAssistant = onOpenAiAssistant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriageQuestionStage(
    node: TriageNode.Question,
    onSelectOption: (TriageOption) -> Unit
) {
    val extended = LocalFirstAidColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Step & Offline Badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPillBadge(
                text = node.stepBadge,
                containerColor = extended.warningSurface,
                contentColor = extended.warningText,
                borderColor = extended.warningBorder
            )
            StatusPillBadge(
                text = "100% OFFLINE",
                containerColor = extended.sageSurface,
                contentColor = extended.sageText,
                borderColor = extended.sageBorder,
                leadingDot = true
            )
        }

        // Question Hero Card
        EditorialCard(
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = extended.cardBorder,
            contentPadding = PaddingValues(18.dp)
        ) {
            SectionEyebrow(text = node.categoryTag, color = extended.warningText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = node.prompt,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = node.helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionEyebrow(text = "SELECT BEST MATCH")

        node.options.forEach { option ->
            val containerColor = when (option.tone) {
                TriageOptionTone.CRITICAL -> extended.warningSurface
                TriageOptionTone.URGENT -> extended.amberSurface
                TriageOptionTone.STANDARD -> MaterialTheme.colorScheme.surface
            }
            val borderColor = when (option.tone) {
                TriageOptionTone.CRITICAL -> extended.warningBorder
                TriageOptionTone.URGENT -> extended.amberBorder
                TriageOptionTone.STANDARD -> extended.cardBorder
            }
            val accentColor = when (option.tone) {
                TriageOptionTone.CRITICAL -> extended.warningText
                TriageOptionTone.URGENT -> extended.amberText
                TriageOptionTone.STANDARD -> extended.sageText
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = containerColor,
                border = BorderStroke(1.2.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectOption(option) }
                    .testTag("triage_option_${option.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = option.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Select ${option.label}",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TriageOutcomeStage(
    outcome: TriageNode.Outcome,
    onCall911: () -> Unit,
    onOpenCprMetronome: () -> Unit,
    onOpenGuideDetail: () -> Unit,
    onOpenGpsSos: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    val bannerBg: Color
    val bannerFg: Color
    val bannerBorder: Color
    val bannerIcon = when (outcome.priority) {
        TriagePriority.RED -> {
            bannerBg = extended.emergencyCardBg
            bannerFg = extended.emergencyCardOnBg
            bannerBorder = extended.emergencyCardBg
            Icons.Filled.WarningAmber
        }
        TriagePriority.AMBER -> {
            bannerBg = extended.amberSurface
            bannerFg = extended.amberText
            bannerBorder = extended.amberBorder
            Icons.Filled.WarningAmber
        }
        TriagePriority.GREEN -> {
            bannerBg = extended.sageSurface
            bannerFg = extended.sageText
            bannerBorder = extended.sageBorder
            Icons.Filled.CheckCircle
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("triage_outcome_${outcome.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Priority Verdict Hero Banner
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = bannerBg,
            border = BorderStroke(1.5.dp, bannerBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = bannerIcon,
                        contentDescription = outcome.priority.label,
                        tint = bannerFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = outcome.priority.shortBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = bannerFg,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = outcome.headline,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = bannerFg
                )
                Text(
                    text = outcome.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bannerFg.copy(alpha = if (outcome.priority == TriagePriority.RED) 0.92f else 0.88f)
                )
            }
        }

        // Immediate Action Checklist
        EditorialCard(contentPadding = PaddingValues(16.dp)) {
            SectionEyebrow(text = "DO THIS RIGHT NOW")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                outcome.immediateSteps.forEachIndexed { idx, stepText ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (outcome.priority) {
                                        TriagePriority.RED -> extended.warningSurface
                                        TriagePriority.AMBER -> extended.amberSurface
                                        TriagePriority.GREEN -> extended.sageSurface
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when (outcome.priority) {
                                    TriagePriority.RED -> extended.warningText
                                    TriagePriority.AMBER -> extended.amberText
                                    TriagePriority.GREEN -> extended.sageText
                                }
                            )
                        }
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Direct 1-Tap Action Launchers
        SectionEyebrow(text = "NEXT ACTIONS")

        if (outcome.recommendCall911) {
            PrimaryCrimsonButton(
                text = "Confirm 911 Emergency Call",
                onClick = onCall911,
                icon = Icons.Filled.Call,
                modifier = Modifier.testTag("triage_outcome_call_911")
            )
        }

        if (outcome.recommendCpr) {
            EditorialCard(
                containerColor = Color(0xFF161A20),
                borderColor = Color(0xFF333B46),
                onClick = onOpenCprMetronome,
                modifier = Modifier.testTag("triage_outcome_launch_cpr")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extended.emergencyCardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Launch CPR Metronome",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Launch 110 BPM CPR Metronome",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Audio clicks, haptic beats & 30:2 timer • 100% offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFADB5C2)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Matching Verified Offline Guide with Animated Visuals & Voice Coach
        EditorialCard(
            containerColor = extended.sageSurface,
            borderColor = extended.sageBorder,
            onClick = onOpenGuideDetail,
            modifier = Modifier.testTag("triage_outcome_open_guide")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(extended.sageText),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = outcome.primaryGuideLabel,
                        tint = extended.emergencyCardOnBg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = outcome.primaryGuideLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Step-by-step animated visuals + offline Voice Coach",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = extended.sageText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Share GPS SOS Location + Ask FirstAid AI side-by-side shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryOutlinedButton(
                text = "GPS SOS Card",
                onClick = onOpenGpsSos,
                icon = Icons.Filled.MyLocation,
                modifier = Modifier
                    .weight(1f)
                    .testTag("triage_outcome_gps_sos")
            )
            SecondaryOutlinedButton(
                text = "FirstAid AI",
                onClick = onOpenAiAssistant,
                icon = Icons.Filled.AutoAwesome,
                modifier = Modifier
                    .weight(1f)
                    .testTag("triage_outcome_ai")
            )
        }
    }
}
