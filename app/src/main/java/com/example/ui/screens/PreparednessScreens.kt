package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.HouseholdProfileEntity
import com.example.ui.ChecklistGenUiState
import com.example.ui.components.ChecklistItemVisuals
import com.example.ui.components.EditorialCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.FirstAidBottomBar
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.VerificationNoticeCard
import com.example.ui.components.WarningCalloutCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.navigation.FirstAidRoutes
import com.example.ui.theme.LocalFirstAidColors

private val AvailableHazards = listOf(
    "Flooding",
    "Strong winds",
    "Earthquake",
    "Power outage",
    "Extreme heat",
    "Ashfall"
)

/**
 * Screen 07 — Household Setup (Figma 49:433)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseholdSetupScreen(
    profile: HouseholdProfileEntity,
    genState: ChecklistGenUiState,
    onBack: () -> Unit,
    onGenerateChecklist: (HouseholdProfileEntity) -> Unit,
    onOpenSavedChecklist: () -> Unit,
    onResetGenState: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    var adults by rememberSaveable(profile.updatedAtMillis) { mutableIntStateOf(profile.adults) }
    var children by rememberSaveable(profile.updatedAtMillis) { mutableIntStateOf(profile.children) }
    var olderAdults by rememberSaveable(profile.updatedAtMillis) { mutableIntStateOf(profile.olderAdults) }
    var pets by rememberSaveable(profile.updatedAtMillis) { mutableIntStateOf(profile.pets) }
    var selectedHazards by rememberSaveable(profile.updatedAtMillis) {
        mutableStateOf(profile.hazards.ifEmpty { listOf("Flooding", "Strong winds", "Earthquake") })
    }
    var specialNotes by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.specialNotes) }

    val totalPeople = adults + children + olderAdults
    val isLoading = genState is ChecklistGenUiState.Loading

    fun buildCurrentProfile(): HouseholdProfileEntity = HouseholdProfileEntity(
        id = 1,
        adults = adults,
        children = children,
        olderAdults = olderAdults,
        pets = pets,
        hazardsCsv = selectedHazards.joinToString(","),
        specialNotes = specialNotes.trim()
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Household setup",
                onBack = {
                    onResetGenState()
                    onBack()
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = if (isLoading) "Generating with Gemini AI..." else "Generate household checklist",
                    onClick = { onGenerateChecklist(buildCurrentProfile()) },
                    enabled = !isLoading && totalPeople > 0,
                    icon = Icons.Filled.AutoAwesome,
                    modifier = Modifier.testTag("household_generate_checklist_button")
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Personalize your 72-hour kit.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Set household details so checklist quantities can be tailored and reviewed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Household Size Summary Card
                EditorialCard(
                    containerColor = extended.sageSurface,
                    borderColor = extended.sageBorder
                ) {
                    SectionEyebrow(text = "HOUSEHOLD SIZE", color = extended.sageText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$totalPeople ${if (totalPeople == 1) "person" else "people"}" +
                            if (pets > 0) " • $pets ${if (pets == 1) "pet" else "pets"}" else "",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Include everyone who may rely on the kit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Member Steppers Card
                EditorialCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                    MemberStepperRow(
                        label = "Adults",
                        count = adults,
                        minCount = 1,
                        onDecrement = { if (adults > 1) adults-- },
                        onIncrement = { if (adults < 20) adults++ },
                        tagPrefix = "adults"
                    )
                    MemberStepperRow(
                        label = "Children",
                        count = children,
                        minCount = 0,
                        onDecrement = { if (children > 0) children-- },
                        onIncrement = { if (children < 20) children++ },
                        tagPrefix = "children"
                    )
                    MemberStepperRow(
                        label = "Older adults",
                        count = olderAdults,
                        minCount = 0,
                        onDecrement = { if (olderAdults > 0) olderAdults-- },
                        onIncrement = { if (olderAdults < 20) olderAdults++ },
                        tagPrefix = "older_adults"
                    )
                    MemberStepperRow(
                        label = "Pets",
                        count = pets,
                        minCount = 0,
                        onDecrement = { if (pets > 0) pets-- },
                        onIncrement = { if (pets < 15) pets++ },
                        tagPrefix = "pets"
                    )
                }

                // Primary Hazard Concerns
                EditorialCard {
                    Text(
                        text = "Primary hazard concerns",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose hazards relevant to your household and location.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvailableHazards.forEach { hazard ->
                            val isSelected = hazard in selectedHazards
                            FilterChipPill(
                                label = hazard,
                                selected = isSelected,
                                onClick = {
                                    selectedHazards = if (isSelected) {
                                        if (selectedHazards.size > 1) selectedHazards - hazard else selectedHazards
                                    } else {
                                        selectedHazards + hazard
                                    }
                                },
                                modifier = Modifier.testTag("hazard_chip_${hazard.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                // Additional Household Needs (optional)
                EditorialCard {
                    Text(
                        text = "Additional needs (optional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = specialNotes,
                        onValueChange = { specialNotes = it },
                        placeholder = { Text("e.g., infant formula, maintenance medicines, eyewear") },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = extended.emergencyCardBg,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("household_special_notes_input")
                    )
                }

                // Loading / Error feedback for Gemini Track C
                when (genState) {
                    is ChecklistGenUiState.Loading -> {
                        EditorialCard(
                            containerColor = extended.softSand,
                            borderColor = extended.cardBorder
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = extended.emergencyCardBg,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Gemini is building a structured 72-hour checklist tailored for $totalPeople people...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    is ChecklistGenUiState.Error -> {
                        WarningCalloutCard(
                            title = if (genState.isOffline) "Offline — AI generation unavailable" else "Could not generate checklist",
                            body = genState.message
                        )
                        SecondaryOutlinedButton(
                            text = "Open saved offline 72-hour checklist",
                            onClick = {
                                onResetGenState()
                                onOpenSavedChecklist()
                            },
                            modifier = Modifier.testTag("household_open_saved_offline_button")
                        )
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun MemberStepperRow(
    label: String,
    count: Int,
    minCount: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String
) {
    val extended = LocalFirstAidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = extended.softSand,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = count > minCount,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("stepper_${tagPrefix}_minus")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease $label",
                        tint = if (count > minCount) MaterialTheme.colorScheme.onSurface else extended.mutedText
                    )
                }
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(min = 24.dp)
                    .testTag("stepper_${tagPrefix}_value")
            )
            Surface(
                shape = CircleShape,
                color = extended.softSand,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("stepper_${tagPrefix}_plus")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase $label",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Screen 08 — 72-Hour Checklist (Figma 49:485 + Add / Remove / Restore Kit Items)
 */
@Composable
fun SeventyTwoHourChecklistScreen(
    items: List<ChecklistItemEntity>,
    profile: HouseholdProfileEntity,
    onBack: () -> Unit,
    onOpenHouseholdSetup: () -> Unit,
    onToggleItem: (Long, Boolean) -> Unit,
    onOpenItemDetail: (Long) -> Unit,
    onAddItem: (title: String, category: String, quantity: String, storageLocation: String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onRestoreDefaults: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    var selectedCategory by rememberSaveable { mutableStateOf("All items") }
    var isManageMode by rememberSaveable { mutableStateOf(false) }
    var showAddItemDialog by rememberSaveable { mutableStateOf(false) }

    val categories = remember(items) {
        val dynamic = items.map { it.category }.distinct()
        listOf("All items") + listOf("Water", "Food", "Power", "First Aid", "Documents", "Safety")
            .filter { it in dynamic }
    }

    val filteredItems = remember(items, selectedCategory) {
        if (selectedCategory == "All items") items
        else items.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val total = items.size
    val checked = items.count { it.isCompleted }
    val pct = if (total > 0) ((checked * 100f) / total).toInt() else 0
    val fraction = if (total > 0) checked.toFloat() / total.toFloat() else 0f

    if (showAddItemDialog) {
        AddChecklistItemDialog(
            onDismiss = { showAddItemDialog = false },
            onSave = { title, category, quantity, storage ->
                onAddItem(title, category, quantity, storage)
                showAddItemDialog = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "72-hour emergency kit",
                onBack = onBack,
                trailingAction = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showAddItemDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("checklist_add_item_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add item to 72-hour kit",
                                tint = extended.sageText
                            )
                        }
                        IconButton(
                            onClick = onOpenHouseholdSetup,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("checklist_open_setup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Edit household setup",
                                tint = extended.emergencyCardBg
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            FirstAidBottomBar(
                currentRoute = FirstAidRoutes.CHECKLIST,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Prepare your household.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tap any item for its focused details, or add and remove supplies to customize your kit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Progress Summary Card
                item {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = extended.cardBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$checked / $total",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPillBadge(
                                text = "$pct% complete",
                                containerColor = extended.sageSurface,
                                contentColor = extended.sageText,
                                borderColor = extended.sageBorder
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = extended.sageText,
                            trackColor = extended.softSand,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extended.sageSurface,
                                border = BorderStroke(1.dp, extended.sageBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showAddItemDialog = true }
                                    .testTag("checklist_add_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = extended.sageText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Add item",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.sageText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isManageMode) extended.emergencyCardBg else extended.softSand,
                                border = BorderStroke(1.dp, if (isManageMode) extended.emergencyCardBg else extended.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { isManageMode = !isManageMode }
                                    .testTag("checklist_manage_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = null,
                                        tint = if (isManageMode) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isManageMode) "Done" else "Remove items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isManageMode) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extended.warningSurface,
                                border = BorderStroke(1.dp, extended.warningBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenHouseholdSetup)
                                    .testTag("checklist_personalize_ai_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = extended.warningText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "AI (${profile.totalPeople})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.warningText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Category Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            FilterChipPill(
                                label = category,
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                modifier = Modifier.testTag("checklist_cat_${category.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item {
                        EditorialCard {
                            Text(
                                text = "No items in this view",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add the exact supplies you want in your emergency kit, or restore the default 18 household essentials.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryOutlinedButton(
                                    text = "Add custom item",
                                    onClick = { showAddItemDialog = true },
                                    icon = Icons.Filled.Add,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            SecondaryOutlinedButton(
                                text = "Restore default 18 items",
                                onClick = onRestoreDefaults,
                                icon = Icons.Filled.Restore,
                                modifier = Modifier.testTag("checklist_restore_defaults_button")
                            )
                        }
                    }
                } else {
                    // Checklist Items
                    items(filteredItems, key = { it.id }) { item ->
                        EditorialCard(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            onClick = { onOpenItemDetail(item.id) },
                            modifier = Modifier.testTag("checklist_item_row_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val itemSpec = remember(item.title, item.category) {
                                    ChecklistItemVisuals.resolve(item.title, item.category)
                                }
                                Checkbox(
                                    checked = item.isCompleted,
                                    onCheckedChange = { checkedNow ->
                                        onToggleItem(item.id, checkedNow)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = extended.sageText,
                                        uncheckedColor = extended.mutedText
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("checklist_checkbox_${item.id}")
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 52.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFBF8F3))
                                        .border(1.dp, extended.cardBorder, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = itemSpec.drawableRes),
                                        contentDescription = itemSpec.contentDescription,
                                        contentScale = if (itemSpec.useCropScale) ContentScale.Crop else ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (itemSpec.useCropScale) 0.dp else 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = item.quantity.ifBlank { item.subtitle },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isManageMode) {
                                    IconButton(
                                        onClick = { onDeleteItem(item.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("checklist_delete_item_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove ${item.title} from kit",
                                            tint = extended.warningText
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${item.title} details",
                                        tint = extended.mutedText,
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isManageMode) {
                        item {
                            SecondaryOutlinedButton(
                                text = "Restore default 18 household items",
                                onClick = {
                                    onRestoreDefaults()
                                    isManageMode = false
                                },
                                icon = Icons.Filled.Restore,
                                modifier = Modifier.testTag("checklist_manage_restore_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddChecklistItemDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, quantity: String, storage: String) -> Unit
) {
    val categories = listOf("Power", "Water", "Food", "First Aid", "Documents", "Safety")
    var title by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Power") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var storage by rememberSaveable { mutableStateOf("Emergency kit shelf") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add kit item",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Item name") },
                    placeholder = { Text("e.g., LED Flashlight, Whistle, Bandages") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_checklist_title_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChipPill(
                            label = cat,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity") },
                    placeholder = { Text("e.g., 1 LED flashlight + 2 AA batteries") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_checklist_quantity_input")
                )
                OutlinedTextField(
                    value = storage,
                    onValueChange = { storage = it },
                    label = { Text("Storage location") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_checklist_storage_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, selectedCategory, quantity, storage)
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("add_checklist_confirm_button")
            ) {
                Text("Add item", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Screen 09 — Checklist Item Detail (Figma 49:578 + Focused Item-Only Visual & Remove)
 */
@Composable
fun ChecklistItemDetailScreen(
    item: ChecklistItemEntity?,
    onBack: () -> Unit,
    onSaveAndToggleComplete: (ChecklistItemEntity) -> Unit,
    onSaveOnly: (ChecklistItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    val extended = LocalFirstAidColors.current

    if (item == null) {
        Scaffold(
            contentWindowInsets = ZeroWindowInsets,
            topBar = { FirstAidSubTopBar(title = "Checklist item", onBack = onBack) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Checklist item not found.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    var quantityText by rememberSaveable(item.id) { mutableStateOf(item.quantity) }
    var storageLocationText by rememberSaveable(item.id) { mutableStateOf(item.storageLocation) }

    LaunchedEffect(item.id, item.quantity, item.storageLocation) {
        if (quantityText.isEmpty() && item.quantity.isNotEmpty()) quantityText = item.quantity
        if (storageLocationText.isEmpty() && item.storageLocation.isNotEmpty()) {
            storageLocationText = item.storageLocation
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = item.title,
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = {
                            onDeleteItem(item.id)
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("checklist_detail_remove_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove ${item.title} from kit",
                            tint = extended.warningText
                        )
                    }
                }
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = if (item.isCompleted) "Save & mark incomplete" else "Mark item complete",
                    onClick = {
                        val updated = item.copy(
                            quantity = quantityText.trim().ifEmpty { item.quantity },
                            storageLocation = storageLocationText.trim().ifEmpty { "Emergency kit shelf" },
                            isCompleted = !item.isCompleted
                        )
                        onSaveAndToggleComplete(updated)
                        onBack()
                    },
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.testTag("checklist_detail_mark_complete_button")
                )
                SecondaryOutlinedButton(
                    text = "Save quantity & location",
                    onClick = {
                        val updated = item.copy(
                            quantity = quantityText.trim().ifEmpty { item.quantity },
                            storageLocation = storageLocationText.trim().ifEmpty { "Emergency kit shelf" }
                        )
                        onSaveOnly(updated)
                        onBack()
                    },
                    modifier = Modifier.testTag("checklist_detail_save_only_button")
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPillBadge(
                        text = if (item.isCompleted) "Completed" else "Not yet completed",
                        containerColor = if (item.isCompleted) extended.sageSurface else extended.softSand,
                        contentColor = if (item.isCompleted) extended.sageText else extended.mutedText,
                        borderColor = if (item.isCompleted) extended.sageBorder else extended.cardBorder,
                        leadingDot = item.isCompleted
                    )
                    StatusPillBadge(
                        text = item.category.uppercase(),
                        containerColor = extended.softSand,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Focused Item-Only Visual Card (shows ONLY the selected supply, never unrelated full-kit clutter)
                ChecklistFocusedItemVisual(item = item)

                EditorialCard {
                    SectionEyebrow(text = "ITEM GUIDANCE")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.guidanceNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Editable Quantity Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quantity",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        placeholder = { Text("Enter quantity and unit") },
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
                            .testTag("checklist_detail_quantity_input")
                    )
                    Text(
                        text = "Customize this quantity for your household.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }

                // Editable Storage Location Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Storage location",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedTextField(
                        value = storageLocationText,
                        onValueChange = { storageLocationText = it },
                        placeholder = { Text("Emergency kit shelf") },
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
                            .testTag("checklist_detail_storage_input")
                    )
                    Text(
                        text = "Record where the household can find it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }

                VerificationNoticeCard(
                    title = "Rotation reminder",
                    body = "Review stored supplies regularly and replace items before they expire."
                )

                SecondaryOutlinedButton(
                    text = "Remove ${item.title} from my kit",
                    onClick = {
                        onDeleteItem(item.id)
                        onBack()
                    },
                    icon = Icons.Filled.DeleteOutline,
                    modifier = Modifier.testTag("checklist_detail_remove_bottom_button")
                )
            }
        }
    }
}

@Composable
private fun ChecklistFocusedItemVisual(item: ChecklistItemEntity) {
    val extended = LocalFirstAidColors.current
    val spec = remember(item.title, item.category) {
        ChecklistItemVisuals.resolve(item.title, item.category)
    }

    EditorialCard(
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.testTag("checklist_item_focused_visual")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFFFBF8F3)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = spec.contentDescription,
                contentScale = if (spec.useCropScale) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (spec.useCropScale) 0.dp else 8.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = spec.caption,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPillBadge(
                text = spec.badgeLabel,
                containerColor = extended.sageSurface,
                contentColor = extended.sageText
            )
        }
    }
}
