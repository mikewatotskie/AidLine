package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.BitmapUtils
import com.example.ui.MedicineScanUiState
import com.example.ui.components.EditorialCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.FormattedAiText
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.VerificationNoticeCard
import com.example.ui.components.WarningCalloutCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors

private val ScannerQuickQuestions = listOf(
    "Is this medicine used for high fever?",
    "What is this medicine commonly used for?",
    "Check active ingredients and safety warnings"
)

private val MedicineFollowUpQuickChips = listOf(
    "What side effects should I watch for?",
    "What should I avoid mixing with this?",
    "When should I stop and see a doctor?"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineScannerScreen(
    isOnline: Boolean,
    scanState: MedicineScanUiState,
    onBack: () -> Unit,
    onAnalyzeUri: (Uri, String) -> Unit,
    onRetryLastScan: (String) -> Unit,
    onResetScan: () -> Unit,
    onAskMedicineFollowUp: (String) -> Unit,
    onToggleSaveScan: () -> Unit,
    onOpenSavedHistory: () -> Unit,
    onCall911: () -> Unit,
    onOpenOfflineGuides: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val scrollState = rememberScrollState()

    var questionText by rememberSaveable { mutableStateOf("Is this medicine used for high fever?") }
    var followUpInput by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDenied by rememberSaveable { mutableStateOf(false) }

    val followUpCount = (scanState as? MedicineScanUiState.Success)?.followUpTurns?.size ?: 0
    val isFollowUpLoading = (scanState as? MedicineScanUiState.Success)?.isFollowUpLoading == true
    LaunchedEffect(followUpCount, isFollowUpLoading) {
        if (followUpCount > 0 || isFollowUpLoading) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAnalyzeUri(uri, questionText)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionDenied = !granted
        if (granted) {
            val uri = BitmapUtils.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionDenied = false
            onAnalyzeUri(uri, questionText)
        }
    }

    fun launchCameraCapture() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            cameraPermissionDenied = false
            val uri = BitmapUtils.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchPhotoPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Medicine scanner",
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
                            .testTag("scanner_connectivity_badge")
                    )
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                when (scanState) {
                    is MedicineScanUiState.Loading -> {
                        PrimaryCrimsonButton(
                            text = "Scanning medicine label...",
                            onClick = {},
                            enabled = false,
                            icon = Icons.Filled.AutoAwesome
                        )
                    }

                    is MedicineScanUiState.Success -> {
                        PrimaryCrimsonButton(
                            text = "Take another photo",
                            onClick = { launchCameraCapture() },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.testTag("scanner_retake_button")
                        )
                        SecondaryOutlinedButton(
                            text = "View saved conversation history",
                            onClick = onOpenSavedHistory,
                            icon = Icons.Filled.History,
                            modifier = Modifier.testTag("scanner_open_history_button")
                        )
                    }

                    is MedicineScanUiState.Error -> {
                        if (scanState.isOfflineError) {
                            PrimaryCrimsonButton(
                                text = "Browse offline first-aid guides",
                                onClick = onOpenOfflineGuides
                            )
                        } else {
                            PrimaryCrimsonButton(
                                text = "Retry scan",
                                onClick = { onRetryLastScan(questionText) },
                                icon = Icons.Filled.Refresh,
                                modifier = Modifier.testTag("scanner_retry_button")
                            )
                            SecondaryOutlinedButton(
                                text = "Take a clearer photo",
                                onClick = { launchCameraCapture() },
                                icon = Icons.Filled.CameraAlt
                            )
                        }
                    }

                    MedicineScanUiState.Idle -> {
                        PrimaryCrimsonButton(
                            text = "Take photo of medicine",
                            onClick = { launchCameraCapture() },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.testTag("scanner_take_photo_button")
                        )
                        SecondaryOutlinedButton(
                            text = "Choose photo from gallery",
                            onClick = { launchPhotoPicker() },
                            icon = Icons.Filled.PhotoLibrary,
                            modifier = Modifier.testTag("scanner_pick_photo_button")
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
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionEyebrow(text = "MULTIMODAL LABEL READER")
                    Text(
                        text = "Scan a medicine label.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Take a clear photo of a medicine box, blister pack, or bottle to check its common uses, ask follow-up questions, and save the conversation automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                WarningCalloutCard(
                    title = "Verify before taking any medicine",
                    body = "AI label scanning is for educational reference only. Always verify the printed label and expiry date, and consult a doctor or pharmacist — especially for children or high persistent fever.",
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCall911)
                )

                if (!isOnline) {
                    EditorialCard(
                        containerColor = extended.warningSurface,
                        borderColor = extended.warningBorder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = extended.warningText
                            )
                            Text(
                                text = "Internet connection required to scan labels or ask follow-up questions. Previously scanned medicines remain saved in your AI conversation history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (cameraPermissionDenied) {
                    EditorialCard(
                        containerColor = extended.amberSurface,
                        borderColor = extended.amberBorder
                    ) {
                        Text(
                            text = "Camera permission was denied",
                            style = MaterialTheme.typography.titleSmall,
                            color = extended.amberText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You can grant Camera permission when prompted to capture medicine labels directly, or tap \"Choose photo from gallery\" to scan an existing photo without camera access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Captured Image Preview or Viewfinder Placeholder
                val previewBitmap = when (scanState) {
                    is MedicineScanUiState.Loading -> scanState.bitmap
                    is MedicineScanUiState.Success -> scanState.bitmap
                    is MedicineScanUiState.Error -> scanState.bitmap
                    MedicineScanUiState.Idle -> null
                }

                if (previewBitmap != null) {
                    val imageBitmap = remember(previewBitmap) { previewBitmap.asImageBitmap() }
                    EditorialCard(contentPadding = PaddingValues(10.dp)) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Captured medicine packaging photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Captured medicine photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.mutedText
                            )
                            Text(
                                text = "Change photo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extended.emergencyCardBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onResetScan()
                                        launchPhotoPicker()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.softSand,
                        border = BorderStroke(extended.borderWidth, extended.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { launchCameraCapture() }
                            .testTag("scanner_capture_placeholder")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(extended.warningSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Medication,
                                    contentDescription = "Scan medicine label",
                                    tint = extended.warningText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Center the printed medicine label",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Use good lighting so the generic name, strength (mg/mL), and packaging text are sharp and readable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Focus question chips + input (shown in Idle or Error so user can specify "high fever", etc.)
                if (scanState is MedicineScanUiState.Idle || scanState is MedicineScanUiState.Error) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow(text = "WHAT DO YOU WANT TO CHECK?")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScannerQuickQuestions.forEachIndexed { idx, prompt ->
                                FilterChipPill(
                                    label = prompt,
                                    selected = questionText == prompt,
                                    onClick = { questionText = prompt },
                                    modifier = Modifier.testTag("scanner_chip_$idx")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it },
                            placeholder = { Text("e.g., Is this used for high fever or body pain?") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = extended.emergencyCardBg,
                                unfocusedBorderColor = extended.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanner_question_input")
                        )
                    }
                }

                // Dynamic State Cards (Loading / Success / Error)
                when (scanState) {
                    is MedicineScanUiState.Loading -> {
                        EditorialCard(contentPadding = PaddingValues(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = extended.emergencyCardBg,
                                    strokeWidth = 2.5.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Analyzing medicine label...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Reading printed drug name, active ingredients, and safety information.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is MedicineScanUiState.Success -> {
                        val res = scanState.result
                        val confidenceBg = when (res.readabilityConfidence) {
                            "Clear" -> extended.sageSurface
                            "Partially readable" -> extended.amberSurface
                            else -> extended.warningSurface
                        }
                        val confidenceFg = when (res.readabilityConfidence) {
                            "Clear" -> extended.sageText
                            "Partially readable" -> extended.amberText
                            else -> extended.warningText
                        }

                        // Auto-saved confirmation banner with bookmark toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = extended.sageSurface,
                            border = BorderStroke(1.dp, extended.sageBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onToggleSaveScan)
                                .testTag("scanner_saved_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (scanState.isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        tint = extended.sageText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (scanState.isSaved) {
                                            "Saved to conversation history — ask follow-ups below"
                                        } else {
                                            "In recent history — tap to bookmark for offline view"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = extended.sageText
                                    )
                                }
                            }
                        }

                        // Identity Card
                        EditorialCard(modifier = Modifier.testTag("scanner_result_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionEyebrow(
                                    text = if (res.isMedicineDetected) "IDENTIFIED LABEL" else "LABEL NOT CLEAR",
                                    color = confidenceFg
                                )
                                StatusPillBadge(
                                    text = res.readabilityConfidence,
                                    containerColor = confidenceBg,
                                    contentColor = confidenceFg,
                                    leadingDot = true
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = res.medicineName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = res.medicineCategory,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (res.activeIngredients.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                SectionEyebrow(text = "ACTIVE INGREDIENTS")
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    res.activeIngredients.forEach { ing ->
                                        StatusPillBadge(
                                            text = ing,
                                            containerColor = extended.softSand,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            borderColor = extended.cardBorder
                                        )
                                    }
                                }
                            }
                        }

                        // Fever & Symptom Answer Card
                        EditorialCard(
                            containerColor = extended.sageSurface,
                            borderColor = extended.sageBorder
                        ) {
                            SectionEyebrow(text = "FEVER & SYMPTOM USE", color = extended.sageText)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = res.feverAndSymptomNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Common Uses
                        if (res.commonUses.isNotEmpty()) {
                            EditorialCard {
                                SectionEyebrow(text = "COMMON USES")
                                Spacer(modifier = Modifier.height(6.dp))
                                res.commonUses.forEach { use ->
                                    BulletPointLine(use)
                                }
                            }
                        }

                        // Safety Precautions
                        if (res.generalSafetyPrecautions.isNotEmpty()) {
                            EditorialCard {
                                SectionEyebrow(text = "SAFETY PRECAUTIONS")
                                Spacer(modifier = Modifier.height(6.dp))
                                res.generalSafetyPrecautions.forEach { tip ->
                                    BulletPointLine(tip)
                                }
                            }
                        }

                        // Emergency Escalation Warning
                        WarningCalloutCard(
                            title = "WHEN TO SEEK URGENT HELP",
                            body = res.whenToSeekEmergencyCare,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onCall911)
                        )

                        VerificationNoticeCard(
                            title = "Medical safety notice",
                            body = res.medicalDisclaimer
                        )

                        // --- Multi-Turn Follow-Up Conversation About This Scanned Medicine ---
                        SectionEyebrow(text = "CONTINUE ASKING ABOUT ${res.medicineName.uppercase().take(28)}")

                        // Render saved follow-up Q&A turns inline
                        scanState.followUpTurns.forEachIndexed { idx, turn ->
                            EditorialCard(
                                containerColor = extended.softSand,
                                borderColor = extended.cardBorder,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.testTag("scanner_followup_turn_$idx")
                            ) {
                                SectionEyebrow(text = "YOU ASKED")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = turn.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = extended.sageText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    SectionEyebrow(text = "FIRSTAID AI • SAVED", color = extended.sageText)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                FormattedAiText(rawText = turn.answerText)
                                if (turn.whenToSeekHelp.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "When to seek help: ${turn.whenToSeekHelp}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.warningText,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        if (scanState.isFollowUpLoading) {
                            EditorialCard(contentPadding = PaddingValues(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = extended.emergencyCardBg,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Answering your question about ${res.medicineName}...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (!scanState.followUpError.isNullOrBlank()) {
                            WarningCalloutCard(
                                title = "Could not send follow-up",
                                body = scanState.followUpError
                            )
                        }

                        // Inline Follow-Up Composer Card
                        EditorialCard(
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = extended.cardBorder,
                            modifier = Modifier.testTag("scanner_followup_composer")
                        ) {
                            Text(
                                text = "Ask a follow-up question about ${res.medicineName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Every follow-up answer stays focused on this scanned medicine and is saved automatically to your history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MedicineFollowUpQuickChips.forEachIndexed { idx, chip ->
                                    FilterChipPill(
                                        label = chip,
                                        selected = false,
                                        onClick = {
                                            if (!scanState.isFollowUpLoading) {
                                                onAskMedicineFollowUp(chip)
                                            }
                                        },
                                        modifier = Modifier.testTag("scanner_followup_chip_$idx")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = followUpInput,
                                onValueChange = { followUpInput = it },
                                placeholder = { Text("Ask anything about ${res.medicineName}...") },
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
                                    .testTag("scanner_followup_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PrimaryCrimsonButton(
                                text = if (scanState.isFollowUpLoading) "Sending..." else "Ask follow-up question",
                                onClick = {
                                    val prompt = followUpInput.trim()
                                    if (prompt.isNotEmpty()) {
                                        followUpInput = ""
                                        onAskMedicineFollowUp(prompt)
                                    }
                                },
                                enabled = followUpInput.isNotBlank() && !scanState.isFollowUpLoading,
                                icon = Icons.AutoMirrored.Filled.Send,
                                modifier = Modifier.testTag("scanner_followup_send_button")
                            )
                        }
                    }

                    is MedicineScanUiState.Error -> {
                        WarningCalloutCard(
                            title = if (scanState.isOfflineError) "Scanner needs internet" else "Could not scan photo",
                            body = scanState.message
                        )
                    }

                    MedicineScanUiState.Idle -> Unit
                }
            }
        }
    }
}
