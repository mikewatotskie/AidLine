package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MedicalIdEntity
import com.example.responder.BloodTypeOptions
import com.example.responder.ResponderHandoffFormatter
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors
import kotlinx.coroutines.launch

private val IceObsidianVoid = Color(0xFF121417)
private val IceObsidianCard = Color(0xFF1A1E24)
private val IceObsidianBorder = Color(0xFF2D333D)
private val IceObsidianInk = Color(0xFFF6F7F9)
private val IceObsidianMuted = Color(0xFF98A2B3)
private val IceCrimson = Color(0xFFE53935)
private val IceAmber = Color(0xFFF59E0B)
private val IceEmerald = Color(0xFF22C55E)

/**
 * 100% Offline Personal Medical ID (ICE) Screen.
 * Displays an ultra-high-contrast Obsidian Responder Card for EMTs and bystanders,
 * plus a clean offline editor saved locally in Room.
 */
@Composable
fun MedicalIdScreen(
    profile: MedicalIdEntity,
    onBack: () -> Unit,
    onSaveProfile: (MedicalIdEntity) -> Unit,
    onCallIceContact: (String, String) -> Unit,
    onOpenIncidentLog: () -> Unit,
    onCall911: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isEditing by rememberSaveable { mutableStateOf(false) }

    // Draft fields synchronized whenever entering edit mode
    var fullName by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.fullName) }
    var ageOrBirthYear by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.ageOrBirthYear) }
    var bloodType by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.bloodType.ifBlank { "Unknown" }) }
    var allergies by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.allergies) }
    var medicalConditions by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.medicalConditions) }
    var medications by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.medications) }
    var emergencyNotes by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.emergencyNotes) }
    var iceContactName by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.iceContactName) }
    var iceContactRelation by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.iceContactRelation) }
    var iceContactPhone by rememberSaveable(profile.updatedAtMillis) { mutableStateOf(profile.iceContactPhone) }

    fun openEditor() {
        fullName = profile.fullName
        ageOrBirthYear = profile.ageOrBirthYear
        bloodType = profile.bloodType.ifBlank { "Unknown" }
        allergies = profile.allergies
        medicalConditions = profile.medicalConditions
        medications = profile.medications
        emergencyNotes = profile.emergencyNotes
        iceContactName = profile.iceContactName
        iceContactRelation = profile.iceContactRelation
        iceContactPhone = profile.iceContactPhone
        isEditing = true
    }

    BackHandler(enabled = isEditing) {
        isEditing = false
    }

    val shareText = remember(profile) {
        ResponderHandoffFormatter.buildMedicalIdShareCard(profile)
    }

    fun copyCard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Emergency Medical ID", shareText))
        scope.launch {
            snackbarHostState.showSnackbar("Medical ID copied to clipboard.")
        }
    }

    fun shareCard() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Emergency Medical ID (ICE)")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Medical ID"))
        }.onFailure {
            Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FirstAidSubTopBar(
                title = if (isEditing) "Edit Medical ID" else "Medical ID (ICE)",
                onBack = {
                    if (isEditing) isEditing = false else onBack()
                },
                trailingAction = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extended.emergencyCardBg,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onCall911)
                            .testTag("medical_id_topbar_911")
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
                if (isEditing) {
                    PrimaryCrimsonButton(
                        text = "Save Medical ID Offline",
                        onClick = {
                            onSaveProfile(
                                MedicalIdEntity(
                                    id = 1,
                                    fullName = fullName.trim(),
                                    ageOrBirthYear = ageOrBirthYear.trim(),
                                    bloodType = bloodType.ifBlank { "Unknown" },
                                    allergies = allergies.trim(),
                                    medicalConditions = medicalConditions.trim(),
                                    medications = medications.trim(),
                                    emergencyNotes = emergencyNotes.trim(),
                                    iceContactName = iceContactName.trim(),
                                    iceContactRelation = iceContactRelation.trim(),
                                    iceContactPhone = iceContactPhone.trim()
                                )
                            )
                            isEditing = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Medical ID saved locally for instant offline access.")
                            }
                        },
                        icon = Icons.Filled.Check,
                        modifier = Modifier.testTag("medical_id_save_button")
                    )
                } else if (profile.isConfigured) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryCrimsonButton(
                            text = "Share Medical ID",
                            onClick = { shareCard() },
                            icon = Icons.Filled.Share,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medical_id_share_button")
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(extended.borderWidth, extended.cardBorder),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = { copyCard() })
                                .testTag("medical_id_copy_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Medical ID",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    PrimaryCrimsonButton(
                        text = "Set Up My Medical ID",
                        onClick = { openEditor() },
                        icon = Icons.Filled.Edit,
                        modifier = Modifier.testTag("medical_id_setup_button")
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
                if (isEditing) {
                    MedicalIdEditForm(
                        fullName = fullName,
                        onFullNameChange = { fullName = it },
                        ageOrBirthYear = ageOrBirthYear,
                        onAgeOrBirthYearChange = { ageOrBirthYear = it },
                        bloodType = bloodType,
                        onBloodTypeSelect = { bloodType = it },
                        allergies = allergies,
                        onAllergiesChange = { allergies = it },
                        medicalConditions = medicalConditions,
                        onMedicalConditionsChange = { medicalConditions = it },
                        medications = medications,
                        onMedicationsChange = { medications = it },
                        emergencyNotes = emergencyNotes,
                        onEmergencyNotesChange = { emergencyNotes = it },
                        iceContactName = iceContactName,
                        onIceContactNameChange = { iceContactName = it },
                        iceContactRelation = iceContactRelation,
                        onIceContactRelationChange = { iceContactRelation = it },
                        iceContactPhone = iceContactPhone,
                        onIceContactPhoneChange = { iceContactPhone = it }
                    )
                } else if (!profile.isConfigured) {
                    // Inviting Empty State before first setup
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = IceObsidianVoid,
                        border = BorderStroke(1.dp, IceObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(IceObsidianCard, IceObsidianVoid)))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(IceCrimson),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MedicalInformation,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Create Your Offline Medical ID",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = IceObsidianInk
                            )
                            Text(
                                text = "Store your blood type, severe drug or food allergies, chronic conditions, daily medications, and primary ICE contact directly on this device so paramedics can read them immediately with zero internet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceObsidianMuted
                            )
                        }
                    }

                    SecondaryOutlinedButton(
                        text = "Open Responder Incident Log",
                        onClick = onOpenIncidentLog,
                        icon = Icons.Filled.History,
                        modifier = Modifier.testTag("medical_id_open_log_empty")
                    )
                } else {
                    // High-Contrast Obsidian Responder ID Card
                    ResponderMedicalIdCard(
                        profile = profile,
                        onCallIceContact = onCallIceContact
                    )

                    // Quick Action Row: Edit Medical ID & Open Incident Log
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Edit ID",
                            onClick = { openEditor() },
                            icon = Icons.Filled.Edit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medical_id_edit_button")
                        )
                        SecondaryOutlinedButton(
                            text = "Incident Log",
                            onClick = onOpenIncidentLog,
                            icon = Icons.Filled.History,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medical_id_open_log_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponderMedicalIdCard(
    profile: MedicalIdEntity,
    onCallIceContact: (String, String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IceObsidianVoid,
        border = BorderStroke(1.5.dp, IceObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("medical_id_responder_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Bold Crimson Top Responder Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IceCrimson)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = "Emergency Medical ID",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "MEDICAL ID • ICE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "RESPONDER VIEW • 100% OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp
                        )
                    }
                }

                // Oversized Blood Type Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "BLOOD",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = profile.bloodType.ifBlank { "?" },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            // Patient Identity + Clinical Details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(IceObsidianCard, IceObsidianVoid)))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.fullName.ifBlank { "Name not entered" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = IceObsidianInk
                    )
                    if (profile.ageOrBirthYear.isNotBlank()) {
                        Text(
                            text = "Age / Birth Year: ${profile.ageOrBirthYear}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceObsidianMuted
                        )
                    }
                }

                // High-Visibility Allergies Alert Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (profile.allergies.isNotBlank()) {
                        IceAmber.copy(alpha = 0.16f)
                    } else {
                        IceObsidianCard
                    },
                    border = BorderStroke(
                        1.dp,
                        if (profile.allergies.isNotBlank()) IceAmber else IceObsidianBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Allergies",
                                tint = if (profile.allergies.isNotBlank()) IceAmber else IceObsidianMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SEVERE ALLERGIES",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (profile.allergies.isNotBlank()) IceAmber else IceObsidianMuted,
                                letterSpacing = 0.7.sp
                            )
                        }
                        Text(
                            text = profile.allergies.ifBlank { "None listed" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (profile.allergies.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                            color = IceObsidianInk
                        )
                    }
                }

                ResponderInfoRow(
                    label = "MEDICAL CONDITIONS",
                    value = profile.medicalConditions.ifBlank { "None listed" }
                )
                ResponderInfoRow(
                    label = "CURRENT MEDICATIONS",
                    value = profile.medications.ifBlank { "None listed" }
                )
                if (profile.emergencyNotes.isNotBlank()) {
                    ResponderInfoRow(
                        label = "RESPONDER NOTES",
                        value = profile.emergencyNotes
                    )
                }

                // ICE Emergency Contact with 1-tap Call Handoff
                if (profile.iceContactName.isNotBlank() || profile.iceContactPhone.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = IceEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, IceEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "IN CASE OF EMERGENCY (ICE)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IceEmerald,
                                    letterSpacing = 0.6.sp
                                )
                                val relSuffix = profile.iceContactRelation
                                    .takeIf { it.isNotBlank() }
                                    ?.let { " • $it" }
                                    .orEmpty()
                                Text(
                                    text = "${profile.iceContactName.ifBlank { "Emergency Contact" }}$relSuffix",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IceObsidianInk
                                )
                                if (profile.iceContactPhone.isNotBlank()) {
                                    Text(
                                        text = profile.iceContactPhone,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IceObsidianMuted
                                    )
                                }
                            }
                            if (profile.iceContactPhone.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = IceEmerald,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onCallIceContact(
                                                profile.iceContactName.ifBlank { "ICE Emergency Contact" },
                                                profile.iceContactPhone
                                            )
                                        }
                                        .testTag("medical_id_call_ice_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Call ICE emergency contact",
                                            tint = Color(0xFF062111),
                                            modifier = Modifier.size(22.dp)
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
}

@Composable
private fun ResponderInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = IceObsidianMuted,
            letterSpacing = 0.7.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = IceObsidianInk
        )
    }
}

@Composable
private fun MedicalIdEditForm(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    ageOrBirthYear: String,
    onAgeOrBirthYearChange: (String) -> Unit,
    bloodType: String,
    onBloodTypeSelect: (String) -> Unit,
    allergies: String,
    onAllergiesChange: (String) -> Unit,
    medicalConditions: String,
    onMedicalConditionsChange: (String) -> Unit,
    medications: String,
    onMedicationsChange: (String) -> Unit,
    emergencyNotes: String,
    onEmergencyNotesChange: (String) -> Unit,
    iceContactName: String,
    onIceContactNameChange: (String) -> Unit,
    iceContactRelation: String,
    onIceContactRelationChange: (String) -> Unit,
    iceContactPhone: String,
    onIceContactPhoneChange: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.background,
        unfocusedContainerColor = MaterialTheme.colorScheme.background,
        focusedBorderColor = extended.emergencyCardBg,
        unfocusedBorderColor = extended.cardBorder
    )

    EditorialCard(contentPadding = PaddingValues(16.dp)) {
        SectionEyebrow(text = "PERSONAL IDENTITY")
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = fullName,
            onValueChange = onFullNameChange,
            label = { Text("Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("medical_id_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = ageOrBirthYear,
            onValueChange = onAgeOrBirthYearChange,
            label = { Text("Age or Birth Year (optional)") },
            placeholder = { Text("e.g., 32 / 1994") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        SectionEyebrow(text = "BLOOD TYPE")
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BloodTypeOptions.forEach { option ->
                val selected = bloodType == option
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) extended.emergencyCardBg else MaterialTheme.colorScheme.background,
                    border = BorderStroke(
                        1.dp,
                        if (selected) extended.emergencyCardBg else extended.cardBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onBloodTypeSelect(option) }
                        .testTag("medical_id_blood_$option")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    EditorialCard(contentPadding = PaddingValues(16.dp)) {
        SectionEyebrow(text = "CRITICAL HEALTH DETAILS")
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = allergies,
            onValueChange = onAllergiesChange,
            label = { Text("Severe Allergies (drugs, food, latex)") },
            placeholder = { Text("e.g., Penicillin, shellfish, NSAIDs") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("medical_id_allergies_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = medicalConditions,
            onValueChange = onMedicalConditionsChange,
            label = { Text("Medical Conditions") },
            placeholder = { Text("e.g., Asthma, Hypertension, Type 2 Diabetes") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = medications,
            onValueChange = onMedicationsChange,
            label = { Text("Current Daily Medications") },
            placeholder = { Text("e.g., Losartan 50mg, Salbutamol inhaler") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = emergencyNotes,
            onValueChange = onEmergencyNotesChange,
            label = { Text("Extra Notes for Paramedics (optional)") },
            placeholder = { Text("e.g., Preferred hospital, pacemaker, organ donor") },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
    }

    EditorialCard(contentPadding = PaddingValues(16.dp)) {
        SectionEyebrow(text = "PRIMARY ICE CONTACT")
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = iceContactName,
            onValueChange = onIceContactNameChange,
            label = { Text("Contact Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("medical_id_ice_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = iceContactRelation,
                onValueChange = onIceContactRelationChange,
                label = { Text("Relation") },
                placeholder = { Text("Spouse / Mom") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = iceContactPhone,
                onValueChange = onIceContactPhoneChange,
                label = { Text("Phone") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("medical_id_ice_phone_input")
            )
        }
    }
}
