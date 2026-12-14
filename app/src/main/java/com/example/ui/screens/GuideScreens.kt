package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SpokenStep
import com.example.audio.VoiceStepReaderEngine
import com.example.data.local.SavedGuideSnapshotEntity
import com.example.data.model.FirstAidCatalog
import com.example.data.model.FirstAidGuide
import com.example.ui.components.AnimatedFirstAidVisualPlayer
import com.example.ui.components.EditorialCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.FirstAidBottomBar
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.FirstAidVisuals
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SavedOfflineIndicatorRow
import com.example.ui.components.VoiceCoachBar
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.VerificationNoticeCard
import com.example.ui.components.WarningCalloutCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.navigation.FirstAidRoutes
import com.example.ui.theme.LocalFirstAidColors
import kotlinx.coroutines.launch

/**
 * Screen 03 — First Aid Guides (Figma 49:144)
 */
@Composable
fun FirstAidGuidesScreen(
    savedGuideIds: Set<String>,
    onBack: () -> Unit,
    onOpenGuideDetail: (String) -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("All topics") }

    val filteredGuides = remember(searchQuery, selectedFilter) {
        FirstAidCatalog.guides.filter { guide ->
            val matchesFilter = when (selectedFilter) {
                "Injury" -> guide.category.equals("Injury", ignoreCase = true)
                "Medical" -> guide.category.equals("Medical", ignoreCase = true)
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                guide.title.contains(searchQuery, ignoreCase = true) ||
                guide.shortSummary.contains(searchQuery, ignoreCase = true) ||
                guide.category.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "First-aid guides",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = onOpenOfflineLibrary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("guides_open_offline_library_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OfflinePin,
                            contentDescription = "Open offline saved guides",
                            tint = extended.sageText
                        )
                    }
                }
            )
        },
        bottomBar = {
            FirstAidBottomBar(
                currentRoute = FirstAidRoutes.GUIDES,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Find a first-aid reference.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Ten concise topics designed for quick access and offline reading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search bleeding, burns, choking, CPR...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = extended.mutedText
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = extended.emergencyCardBg,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guides_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("All topics", "Injury", "Medical").forEach { filter ->
                            FilterChipPill(
                                label = filter,
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                modifier = Modifier.testTag("guide_filter_${filter.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                if (filteredGuides.isEmpty()) {
                    item {
                        EditorialCard {
                            Text(
                                text = "No matching guides found",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching another keyword or reset the filter to view all 10 offline first-aid topics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredGuides, key = { it.id }) { guide ->
                        val isSaved = guide.id in savedGuideIds
                        EditorialCard(
                            onClick = { onOpenGuideDetail(guide.id) },
                            modifier = Modifier.testTag("guide_card_${guide.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = guide.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = guide.shortSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SavedOfflineIndicatorRow(
                                        isSaved = isSaved,
                                        reviewDate = guide.reviewDate
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open ${guide.title}",
                                    tint = extended.mutedText,
                                    modifier = Modifier
                                        .padding(start = 8.dp, top = 4.dp)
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

/**
 * Screen 04 — Guide Detail (Figma 49:298)
 */
@Composable
fun GuideDetailScreen(
    guide: FirstAidGuide,
    isSavedOffline: Boolean,
    onBack: () -> Unit,
    onSaveOfflineSnapshot: () -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onOpenCprMetronome: () -> Unit,
    onCall911: () -> Unit
) {
    val extended = LocalFirstAidColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val voiceEngine = remember(context) { VoiceStepReaderEngine(context) }
    val voiceState by voiceEngine.state.collectAsStateWithLifecycle()

    val spokenSteps = remember(guide.id) {
        guide.steps.map { step ->
            SpokenStep(
                stepNumber = step.number,
                title = step.title,
                body = step.description
            )
        }
    }

    LaunchedEffect(spokenSteps) {
        voiceEngine.loadSteps(spokenSteps)
    }

    DisposableEffect(voiceEngine) {
        onDispose {
            voiceEngine.release()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FirstAidSubTopBar(
                title = "Guide details",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = onOpenOfflineLibrary,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isSavedOffline) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                            contentDescription = "View offline library",
                            tint = extended.sageText
                        )
                    }
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = if (isSavedOffline) "Update offline snapshot" else "Save offline snapshot",
                    onClick = {
                        onSaveOfflineSnapshot()
                        scope.launch {
                            snackbarHostState.showSnackbar("Saved \"${guide.title}\" snapshot to device for offline access.")
                        }
                    },
                    icon = Icons.Filled.DownloadDone,
                    modifier = Modifier.testTag("guide_detail_save_offline_button")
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
                // Status pills row: Available offline + 3 MIN READ
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPillBadge(
                        text = if (isSavedOffline) "Available offline" else "Not saved yet",
                        containerColor = if (isSavedOffline) extended.sageSurface else extended.softSand,
                        contentColor = if (isSavedOffline) extended.sageText else extended.mutedText,
                        borderColor = if (isSavedOffline) extended.sageBorder else extended.cardBorder,
                        leadingDot = isSavedOffline
                    )
                    StatusPillBadge(
                        text = "${guide.readTimeMinutes} MIN READ",
                        containerColor = extended.softSand,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Title & Intro
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = guide.intro,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Looping GIF-Style Animated Real Medical Visual (100% offline)
                val guideVisual = remember(guide.id) { FirstAidVisuals.assetForGuideId(guide.id) }
                EditorialCard(contentPadding = PaddingValues(0.dp)) {
                    AnimatedFirstAidVisualPlayer(asset = guideVisual)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = guideVisual.badgeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPillBadge(
                            text = "Animated • Offline",
                            containerColor = extended.sageSurface,
                            contentColor = extended.sageText
                        )
                    }
                }

                // Scene-Safety & Emergency Escalation Banner
                WarningCalloutCard(
                    title = guide.safetyNoticeTitle,
                    body = guide.safetyNoticeBody
                )

                SecondaryOutlinedButton(
                    text = "Need immediate help? Confirm 911 Call",
                    onClick = onCall911,
                    modifier = Modifier.testTag("guide_detail_call_911_button")
                )

                // Direct 1-tap CPR Metronome shortcut on the CPR & Cardiac Arrest guide
                if (guide.id == "cpr_cardiac") {
                    EditorialCard(
                        containerColor = extended.warningSurface,
                        borderColor = extended.warningBorder,
                        onClick = onOpenCprMetronome,
                        modifier = Modifier.testTag("guide_detail_launch_cpr_metronome")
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
                                    contentDescription = "Launch 110 BPM CPR Metronome",
                                    tint = extended.emergencyCardOnBg,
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
                                    color = extended.warningText
                                )
                                Text(
                                    text = "Audio clicks, haptic beats & 30:2 rescue breath timer • 100% offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open CPR Metronome",
                                tint = extended.warningText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Hands-Free Offline Voice Step Coach
                VoiceCoachBar(
                    state = voiceState,
                    onTogglePlayPause = { voiceEngine.togglePlayPause() },
                    onPreviousStep = { voiceEngine.previousStep() },
                    onNextStep = { voiceEngine.nextStep() },
                    onStop = { voiceEngine.stop() },
                    onTogglePace = { voiceEngine.togglePace() }
                )

                // Step-by-step Reference
                SectionEyebrow(text = "STEP-BY-STEP REFERENCE")

                guide.steps.forEachIndexed { index, step ->
                    val isBeingSpoken = voiceState.currentStepIndex == index &&
                        (voiceState.isPlaying || voiceState.isPaused)
                    EditorialCard(
                        containerColor = if (isBeingSpoken) extended.warningSurface else MaterialTheme.colorScheme.surface,
                        borderColor = if (isBeingSpoken) extended.emergencyCardBg else extended.cardBorder,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { voiceEngine.playFromStep(index) },
                        modifier = Modifier.testTag("guide_step_card_$index")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isBeingSpoken) extended.emergencyCardBg else extended.warningSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = step.number,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBeingSpoken) extended.emergencyCardOnBg else extended.warningText
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isBeingSpoken) {
                                        StatusPillBadge(
                                            text = if (voiceState.isPlaying) "SPEAKING" else "PAUSED",
                                            containerColor = extended.emergencyCardBg,
                                            contentColor = extended.emergencyCardOnBg
                                        )
                                    }
                                }
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // When to escalate immediately
                EditorialCard(
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "Escalation warning signs",
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.warningText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    guide.escalateSigns.forEach { sign ->
                        BulletPointLine(sign)
                    }
                }

                // Source & Verification Card
                VerificationNoticeCard(
                    title = "${guide.sourceOrganization} • Reviewed ${guide.reviewDate}",
                    body = "${guide.sourceTitle}\n\n${guide.verificationNote}"
                )
            }
        }
    }
}

/**
 * Screen 13 — Offline Saved Guides (Figma 49:771)
 */
@Composable
fun OfflineSavedGuidesScreen(
    savedGuides: List<SavedGuideSnapshotEntity>,
    onBack: () -> Unit,
    onOpenGuideDetail: (String) -> Unit,
    onRemoveSavedGuide: (String) -> Unit,
    onRestoreAllGuides: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    var isManageMode by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Offline library",
                onBack = onBack
            )
        },
        bottomBar = {
            Column {
                StickyBottomActionBar {
                    PrimaryCrimsonButton(
                        text = if (isManageMode) "Done managing guides" else "Manage saved guides",
                        onClick = { isManageMode = !isManageMode },
                        modifier = Modifier.testTag("offline_library_manage_button")
                    )
                }
                FirstAidBottomBar(
                    currentRoute = FirstAidRoutes.OFFLINE_LIBRARY,
                    onNavigateTab = onNavigateTab
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPillBadge(
                            text = "Available without internet",
                            containerColor = extended.sageSurface,
                            contentColor = extended.sageText,
                            borderColor = extended.sageBorder,
                            leadingDot = true
                        )
                        StatusPillBadge(
                            text = "${savedGuides.size} GUIDES",
                            containerColor = extended.softSand,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Your saved reference guides.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "These snapshots remain available on this device when internet access is unavailable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (savedGuides.size < FirstAidCatalog.guides.size) {
                    item {
                        EditorialCard(
                            containerColor = extended.sageSurface,
                            borderColor = extended.sageBorder,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${FirstAidCatalog.guides.size - savedGuides.size} guide(s) not saved locally.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.sageText,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onRestoreAllGuides,
                                    modifier = Modifier.testTag("offline_library_save_all_button")
                                ) {
                                    Text(
                                        text = "Save all 10",
                                        color = extended.sageText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (savedGuides.isEmpty()) {
                    item {
                        EditorialCard {
                            Text(
                                text = "No offline snapshots saved",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Save all 10 first-aid guides to this device so they remain readable without mobile data or Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SecondaryOutlinedButton(
                                text = "Save all 10 guides offline",
                                onClick = onRestoreAllGuides
                            )
                        }
                    }
                } else {
                    items(savedGuides, key = { it.guideId }) { snapshot ->
                        EditorialCard(
                            onClick = { onOpenGuideDetail(snapshot.guideId) },
                            modifier = Modifier.testTag("saved_guide_card_${snapshot.guideId}")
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
                                        text = snapshot.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Saved first-aid reference.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = extended.sageText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Saved offline • Reviewed ${snapshot.reviewDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.sageText
                                        )
                                    }
                                }
                                if (isManageMode) {
                                    IconButton(
                                        onClick = { onRemoveSavedGuide(snapshot.guideId) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("remove_saved_guide_${snapshot.guideId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove ${snapshot.title} offline snapshot",
                                            tint = extended.warningText
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${snapshot.title}",
                                        tint = extended.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    VerificationNoticeCard(
                        title = "Local device storage",
                        body = "Saved snapshots use local device storage (Room database). Remove outdated copies after an updated guide is available."
                    )
                }
            }
        }
    }
}
