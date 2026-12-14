package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.VisualActionStep
import com.example.ai.VisualFirstAidParser
import com.example.audio.SpokenStep
import com.example.audio.VoiceStepReaderEngine
import com.example.data.local.AiMessageEntity
import com.example.ui.AiResponseUiState
import com.example.ui.LiveDiagramUiState
import com.example.ui.components.AiTextFormatter
import com.example.ui.components.AnimatedFirstAidVisualPlayer
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.FirstAidVisuals
import com.example.ui.components.FormattedAiText
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.VerificationNoticeCard
import com.example.ui.components.VoiceCoachBar
import com.example.ui.components.WarningCalloutCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors

private val StarterFirstAidPrompts = listOf(
    "Someone got hit — leg is bleeding and misaligned",
    "Person showing sudden stroke signs (face drooping, slurred speech)",
    "How should I cool a minor kitchen burn safely?",
    "What belongs in a basic first-aid kit?"
)

private val VisualCardBackdrop = Color(0xFFFBF8F3)

/**
 * Screen 05 — FirstAid AI Assistant (Figma 49:352)
 */
@Composable
fun FirstAidAiAssistantScreen(
    isOnline: Boolean,
    history: List<AiMessageEntity>,
    onBack: () -> Unit,
    onCall911: () -> Unit,
    onSubmitQuestion: (String) -> Unit,
    onOpenHistoryMessage: (AiMessageEntity) -> Unit,
    onOpenOfflineAi: () -> Unit,
    onOpenMedicineScanner: () -> Unit
) {
    val extended = LocalFirstAidColors.current
    var questionText by rememberSaveable { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "FirstAid AI",
                onBack = onBack,
                trailingAction = {
                    StatusPillBadge(
                        text = if (isOnline) "Online" else "Offline",
                        containerColor = if (isOnline) extended.sageSurface else extended.warningSurface,
                        contentColor = if (isOnline) extended.sageText else extended.warningText,
                        borderColor = if (isOnline) extended.sageBorder else extended.warningBorder,
                        leadingDot = true,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenOfflineAi)
                            .testTag("ai_connectivity_badge")
                    )
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Send question",
                    onClick = {
                        if (questionText.isNotBlank()) {
                            val prompt = questionText.trim()
                            questionText = ""
                            onSubmitQuestion(prompt)
                        }
                    },
                    enabled = questionText.isNotBlank(),
                    icon = Icons.AutoMirrored.Filled.Send,
                    modifier = Modifier.testTag("ai_send_question_button")
                )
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
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Emergency Warning Callout (clickable to Call 911)
                WarningCalloutCard(
                    title = "Immediate danger? Call 911.",
                    body = "AI answers are informational only. They do not replace emergency services, medical assessment, or certified first-aid training.",
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCall911)
                        .testTag("ai_emergency_warning")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ask for visual first-aid steps.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Describe an injury or emergency to get step-by-step Red Cross style visual guidance paired with concise supporting text.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Medicine Label Photo Scanner Entry Card
                EditorialCard(
                    containerColor = extended.sageSurface,
                    borderColor = extended.sageBorder,
                    onClick = onOpenMedicineScanner,
                    modifier = Modifier.testTag("ai_open_medicine_scanner_card")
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
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Scan medicine label",
                                tint = extended.emergencyCardOnBg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Scan medicine label",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Take a photo of a box or pack to check fever & symptom uses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open medicine scanner",
                            tint = extended.sageText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Suggested starter question chips
                SectionEyebrow(text = "SUGGESTED QUESTIONS")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StarterFirstAidPrompts.forEachIndexed { idx, prompt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(extended.borderWidth, extended.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSubmitQuestion(prompt)
                                }
                                .testTag("ai_prompt_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = extended.mutedText,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Question Input Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Your question",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        placeholder = { Text("Type your first-aid question") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = extended.emergencyCardBg,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_question_input")
                    )
                    Text(
                        text = "Do not delay emergency care to ask AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }

                // Conversation History (Multi-turn persistence)
                if (history.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionEyebrow(text = "RECENT CONVERSATION HISTORY (${history.size})")
                    history.take(5).forEach { msg ->
                        EditorialCard(
                            onClick = { onOpenHistoryMessage(msg) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("ai_history_item_${msg.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = msg.question,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = AiTextFormatter.sanitizePlainPreview(msg.answerText),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (msg.isSaved) {
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkAdded,
                                        contentDescription = "Saved answer",
                                        tint = extended.sageText,
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen 06 — FirstAid AI Response (Figma 49:397 + Visual Step Cards & Optional Live Diagram)
 */
@Composable
fun FirstAidAiResponseScreen(
    isOnline: Boolean,
    uiState: AiResponseUiState,
    liveDiagramState: LiveDiagramUiState,
    onBack: () -> Unit,
    onAskAnotherQuestion: () -> Unit,
    onSubmitFollowUp: (String) -> Unit,
    onRetryQuestion: (String) -> Unit,
    onToggleSaveAnswer: (AiMessageEntity) -> Unit,
    onGenerateCustomDiagram: (String) -> Unit,
    onOpenOfflineGuides: () -> Unit,
    onCall911: () -> Unit
) {
    val extended = LocalFirstAidColors.current
    val context = LocalContext.current
    var followUpText by rememberSaveable { mutableStateOf("") }

    val voiceEngine = remember(context) { VoiceStepReaderEngine(context) }
    val voiceState by voiceEngine.state.collectAsStateWithLifecycle()

    DisposableEffect(voiceEngine) {
        onDispose {
            voiceEngine.release()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "AI visual guidance",
                onBack = onBack,
                trailingAction = {
                    StatusPillBadge(
                        text = if (isOnline) "Online" else "Offline",
                        containerColor = if (isOnline) extended.sageSurface else extended.warningSurface,
                        contentColor = if (isOnline) extended.sageText else extended.warningText,
                        borderColor = if (isOnline) extended.sageBorder else extended.warningBorder,
                        leadingDot = true,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("ai_response_connectivity_badge")
                    )
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                when (uiState) {
                    is AiResponseUiState.Error -> {
                        PrimaryCrimsonButton(
                            text = "Retry question",
                            onClick = { onRetryQuestion(uiState.question) },
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier.testTag("ai_retry_button")
                        )
                        SecondaryOutlinedButton(
                            text = "Browse saved offline guides",
                            onClick = onOpenOfflineGuides,
                            modifier = Modifier.testTag("ai_error_offline_guides_button")
                        )
                    }
                    is AiResponseUiState.Success -> {
                        PrimaryCrimsonButton(
                            text = "Ask another question",
                            onClick = onAskAnotherQuestion,
                            modifier = Modifier.testTag("ai_ask_another_button")
                        )
                        SecondaryOutlinedButton(
                            text = if (uiState.message.isSaved) "Saved to device" else "Save this visual guide",
                            onClick = { onToggleSaveAnswer(uiState.message) },
                            icon = if (uiState.message.isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                            modifier = Modifier.testTag("ai_save_answer_button")
                        )
                    }
                    else -> {
                        SecondaryOutlinedButton(
                            text = "Back to FirstAid AI",
                            onClick = onAskAnotherQuestion
                        )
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
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val displayQuestion = when (uiState) {
                    is AiResponseUiState.Loading -> uiState.question
                    is AiResponseUiState.Success -> uiState.message.question
                    is AiResponseUiState.Error -> uiState.question
                    AiResponseUiState.Idle -> ""
                }

                if (displayQuestion.isNotBlank()) {
                    EditorialCard(
                        containerColor = extended.softSand,
                        borderColor = extended.cardBorder
                    ) {
                        SectionEyebrow(text = "YOUR SITUATION")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = displayQuestion,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                when (uiState) {
                    is AiResponseUiState.Idle -> {
                        EditorialCard {
                            Text(
                                text = "Describe an accident, injury, or first-aid question to view step-by-step visual instructions here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is AiResponseUiState.Loading -> {
                        EditorialCard(contentPadding = PaddingValues(24.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = extended.emergencyCardBg,
                                    strokeWidth = 2.5.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Preparing visual first-aid steps...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = uiState.statusNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is AiResponseUiState.Success -> {
                        val msg = uiState.message
                        val visualSteps = remember(msg.visualStepsJson) {
                            VisualFirstAidParser.deserializeSteps(msg.visualStepsJson)
                        }
                        val spokenSteps = remember(msg.id, msg.answerText, visualSteps) {
                            if (visualSteps.isNotEmpty()) {
                                visualSteps.map { step ->
                                    SpokenStep(
                                        stepNumber = step.stepNumber,
                                        title = step.title,
                                        body = step.supportingText,
                                        warning = step.doNotWarning
                                    )
                                }
                            } else {
                                listOf(
                                    SpokenStep(
                                        stepNumber = "1",
                                        title = "FirstAid AI guidance",
                                        body = msg.answerText,
                                        warning = msg.whenToSeekHelp
                                    )
                                )
                            }
                        }

                        LaunchedEffect(spokenSteps) {
                            voiceEngine.loadSteps(spokenSteps)
                        }

                        // Priority Emergency 911 Banner for major trauma / stroke / severe symptoms
                        if (msg.emergencyPriority) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = extended.emergencyCardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onCall911)
                                    .testTag("ai_emergency_call_911_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(extended.emergencyCardOnBg.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Call 911 emergency hotline",
                                            tint = extended.emergencyCardOnBg,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "IMMEDIATE EMERGENCY • TAP TO CALL 911",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.emergencyCardOnBg
                                        )
                                        Text(
                                            text = "Time-critical injury or symptoms detected. Call 911 on speakerphone right away while following the visual steps below.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.emergencyCardOnBg.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                        }

                        // Hands-Free Offline Voice Step Coach for AI visual steps
                        VoiceCoachBar(
                            state = voiceState,
                            onTogglePlayPause = { voiceEngine.togglePlayPause() },
                            onPreviousStep = { voiceEngine.previousStep() },
                            onNextStep = { voiceEngine.nextStep() },
                            onStop = { voiceEngine.stop() },
                            onTogglePace = { voiceEngine.togglePace() }
                        )

                        // Summary Overview Card
                        EditorialCard(modifier = Modifier.testTag("ai_response_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = extended.sageText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    SectionEyebrow(text = "FIRSTAID AI", color = extended.sageText)
                                }
                                StatusPillBadge(
                                    text = if (visualSteps.isNotEmpty()) "${visualSteps.size} visual steps" else "General reference",
                                    containerColor = extended.sageSurface,
                                    contentColor = extended.sageText
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            FormattedAiText(
                                rawText = msg.answerText
                            )
                        }

                        // Step-by-Step Illustrated Action Cards
                        if (visualSteps.isNotEmpty()) {
                            SectionEyebrow(text = "STEP-BY-STEP VISUAL GUIDANCE")
                            visualSteps.forEachIndexed { index, step ->
                                val isSpoken = voiceState.currentStepIndex == index &&
                                    (voiceState.isPlaying || voiceState.isPaused)
                                VisualActionStepCard(
                                    step = step,
                                    isSpokenActive = isSpoken,
                                    isSpokenPlaying = voiceState.isPlaying,
                                    onTapReadFromHere = { voiceEngine.playFromStep(index) },
                                    modifier = Modifier.testTag("ai_visual_step_card_$index")
                                )
                            }
                        }

                        // Optional On-Demand Custom AI Diagram Card (Gemini Nano Banana 2.1)
                        if (msg.customDiagramPrompt.isNotBlank()) {
                            LiveCustomDiagramCard(
                                diagramPrompt = msg.customDiagramPrompt,
                                liveDiagramState = liveDiagramState,
                                onGenerateDiagram = { onGenerateCustomDiagram(msg.customDiagramPrompt) }
                            )
                        }

                        WarningCalloutCard(
                            title = "WHEN TO SEEK HELP",
                            body = AiTextFormatter.sanitizePlainPreview(msg.whenToSeekHelp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onCall911)
                        )

                        VerificationNoticeCard(
                            title = "SOURCE REFERENCES",
                            body = AiTextFormatter.sanitizePlainPreview(msg.referenceNote)
                        )

                        // Inline Follow-Up Composer so users can keep asking questions on this exact topic
                        EditorialCard(
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = extended.cardBorder,
                            modifier = Modifier.testTag("ai_response_followup_card")
                        ) {
                            SectionEyebrow(text = "ASK A FOLLOW-UP ON THIS TOPIC", color = extended.sageText)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = followUpText,
                                onValueChange = { followUpText = it },
                                placeholder = { Text("Ask a follow-up question about this topic...") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    focusedBorderColor = extended.emergencyCardBg,
                                    unfocusedBorderColor = extended.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_response_followup_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PrimaryCrimsonButton(
                                text = "Send follow-up",
                                onClick = {
                                    val q = followUpText.trim()
                                    if (q.isNotEmpty()) {
                                        followUpText = ""
                                        onSubmitFollowUp(q)
                                    }
                                },
                                enabled = followUpText.isNotBlank(),
                                icon = Icons.AutoMirrored.Filled.Send,
                                modifier = Modifier.testTag("ai_response_followup_send_button")
                            )
                        }
                    }

                    is AiResponseUiState.Error -> {
                        WarningCalloutCard(
                            title = if (uiState.isOfflineError) "No internet connection" else "Unable to generate AI response",
                            body = uiState.errorMessage
                        )
                        EditorialCard {
                            Text(
                                text = "What you can do now",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BulletPointLine("Check your mobile data or Wi-Fi connection and tap Retry.")
                            BulletPointLine("Open your 10 saved first-aid guides — they include verified visuals and work completely offline.")
                            BulletPointLine("For any immediate medical emergency, call 911 without waiting for AI.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualActionStepCard(
    step: VisualActionStep,
    isSpokenActive: Boolean = false,
    isSpokenPlaying: Boolean = false,
    onTapReadFromHere: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    val asset = remember(step.visualKey) { FirstAidVisuals.assetForKey(step.visualKey) }

    EditorialCard(
        containerColor = if (isSpokenActive) extended.warningSurface else MaterialTheme.colorScheme.surface,
        borderColor = if (isSpokenActive) extended.emergencyCardBg else extended.cardBorder,
        contentPadding = PaddingValues(0.dp),
        onClick = onTapReadFromHere,
        modifier = modifier
    ) {
        // 16:9 Looping GIF-Style Animated Real Red Cross Visual
        AnimatedFirstAidVisualPlayer(asset = asset)

        // Concise Supporting Guidance & Safety Warnings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(extended.emergencyCardBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "STEP ${step.stepNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = extended.emergencyCardOnBg
                    )
                }
                StatusPillBadge(
                    text = asset.badgeLabel,
                    containerColor = extended.sageSurface,
                    contentColor = extended.sageText,
                    borderColor = extended.sageBorder
                )
                if (isSpokenActive) {
                    StatusPillBadge(
                        text = if (isSpokenPlaying) "SPEAKING" else "PAUSED",
                        containerColor = extended.emergencyCardBg,
                        contentColor = extended.emergencyCardOnBg
                    )
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (step.supportingText.isNotBlank()) {
                FormattedAiText(rawText = step.supportingText)
            }

            if (step.doNotWarning.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.warningSurface,
                    border = BorderStroke(1.dp, extended.warningBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Safety warning",
                            tint = extended.warningText,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = "DO NOT: ${step.doNotWarning}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extended.warningText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCustomDiagramCard(
    diagramPrompt: String,
    liveDiagramState: LiveDiagramUiState,
    onGenerateDiagram: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    EditorialCard(
        containerColor = extended.softSand,
        borderColor = extended.cardBorder,
        modifier = Modifier.testTag("ai_live_diagram_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                tint = extended.sageText,
                modifier = Modifier.size(18.dp)
            )
            SectionEyebrow(text = "CUSTOM AI VISUAL DIAGRAM (OPTIONAL)", color = extended.sageText)
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (liveDiagramState) {
            is LiveDiagramUiState.Idle -> {
                Text(
                    text = "Need a bespoke diagram tailored specifically to this scenario? Generate a live Red Cross style illustration with Gemini (online, ~30–60s).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SecondaryOutlinedButton(
                    text = "Generate custom visual diagram",
                    onClick = onGenerateDiagram,
                    icon = Icons.Filled.AutoAwesome,
                    modifier = Modifier.testTag("ai_generate_custom_diagram_button")
                )
            }

            is LiveDiagramUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = extended.emergencyCardBg,
                        strokeWidth = 2.5.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Generating custom first-aid illustration...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "This can take 30 to 60 seconds. Follow the verified visual step cards above immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is LiveDiagramUiState.Success -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VisualCardBackdrop),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = liveDiagramState.bitmap.asImageBitmap(),
                        contentDescription = "AI-generated custom first-aid diagram: $diagramPrompt",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "AI-generated custom illustration • Always verify against the Red Cross steps above and emergency dispatcher instructions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )
            }

            is LiveDiagramUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.warningSurface,
                    border = BorderStroke(1.dp, extended.warningBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveDiagramState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.warningText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryOutlinedButton(
                    text = "Retry custom diagram",
                    onClick = onGenerateDiagram,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.testTag("ai_retry_custom_diagram_button")
                )
            }
        }
    }
}

/**
 * Screen 15 — Offline AI Assistant (Figma 49:939)
 */
@Composable
fun OfflineAiAssistantScreen(
    savedAnswers: List<AiMessageEntity>,
    onBack: () -> Unit,
    onOpenSavedGuides: () -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenSavedAnswer: (AiMessageEntity) -> Unit,
    onCall911: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "AI assistant offline",
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Browse saved guides",
                    onClick = onOpenSavedGuides,
                    modifier = Modifier.testTag("offline_ai_browse_guides_button")
                )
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
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(extended.warningSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Offline status icon",
                            tint = extended.warningText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    StatusPillBadge(
                        text = "AI needs an internet connection",
                        containerColor = extended.warningSurface,
                        contentColor = extended.warningText,
                        borderColor = extended.warningBorder
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "AI needs an internet connection",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "The AI assistant cannot answer new questions while offline. Saved guides, checklists, and emergency contacts remain available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                EditorialCard {
                    SectionEyebrow(text = "AVAILABLE OFFLINE", color = extended.sageText)
                    Spacer(modifier = Modifier.height(10.dp))
                    OfflineQuickRow(
                        title = "Open saved first-aid guides",
                        subtitle = "All locally saved step-by-step references",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        onClick = onOpenSavedGuides,
                        testTag = "offline_ai_guides_row"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OfflineQuickRow(
                        title = "Review household checklist",
                        subtitle = "Check off and update 72-hour kit quantities",
                        icon = Icons.Filled.Inventory2,
                        onClick = onOpenChecklist,
                        testTag = "offline_ai_checklist_row"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OfflineQuickRow(
                        title = "Open emergency contacts",
                        subtitle = "911, Philippine Red Cross 143, saved hospitals",
                        icon = Icons.Filled.ContactPhone,
                        onClick = onOpenContacts,
                        testTag = "offline_ai_contacts_row"
                    )
                }

                if (savedAnswers.isNotEmpty()) {
                    EditorialCard {
                        SectionEyebrow(text = "SAVED AI ANSWERS AVAILABLE OFFLINE")
                        Spacer(modifier = Modifier.height(8.dp))
                        savedAnswers.take(3).forEach { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenSavedAnswer(msg) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg.question,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Read saved answer",
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                WarningCalloutCard(
                    title = "Immediate danger reminder",
                    body = "If there is immediate danger, contact emergency services. Do not wait for an AI response.",
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCall911)
                )
            }
        }
    }
}

@Composable
private fun OfflineQuickRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = LocalFirstAidColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = extended.softSand,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extended.sageText,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
