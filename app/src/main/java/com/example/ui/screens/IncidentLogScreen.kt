package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.IncidentEventEntity
import com.example.data.local.MedicalIdEntity
import com.example.responder.QuickClinicalStamps
import com.example.responder.ResponderHandoffFormatter
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 100% Offline Responder Incident Timeline Logger.
 * Provides 1-tap timestamped clinical stamps (CPR started, Tourniquet applied, Med given,
 * Seizure started/stopped) and exports a unified Paramedic / ER Handoff report.
 */
@Composable
fun IncidentLogScreen(
    medicalIdProfile: MedicalIdEntity,
    events: List<IncidentEventEntity>,
    onBack: () -> Unit,
    onLogEvent: (eventType: String, title: String, detailNote: String) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onClearAllEvents: () -> Unit,
    onOpenMedicalId: () -> Unit,
    onCall911: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var customNote by rememberSaveable { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Keep elapsed duration fresh while viewing an active incident
    LaunchedEffect(events.isNotEmpty()) {
        while (events.isNotEmpty()) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val firstEventMillis = remember(events) {
        events.minOfOrNull { it.timestampMillis }
    }

    val handoffReport = remember(medicalIdProfile, events) {
        ResponderHandoffFormatter.buildErHandoffReport(medicalIdProfile, events)
    }

    fun copyHandoff() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("ER Handoff Summary", handoffReport))
        scope.launch {
            snackbarHostState.showSnackbar("ER handoff summary copied to clipboard.")
        }
    }

    fun shareHandoff() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Paramedic / ER Handoff Summary")
            putExtra(Intent.EXTRA_TEXT, handoffReport)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share ER Handoff Summary"))
        }.onFailure {
            Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Start new incident log?") },
            text = {
                Text("This clears all ${events.size} logged timestamps from the current timeline. Make sure you have shared or copied your ER handoff first.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllEvents()
                        scope.launch {
                            snackbarHostState.showSnackbar("Incident timeline cleared.")
                        }
                    }
                ) {
                    Text("Clear timeline", color = extended.emergencyCardBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FirstAidSubTopBar(
                title = "Incident Log",
                onBack = onBack,
                trailingAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        if (events.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("incident_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear incident log",
                                    tint = extended.mutedText
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extended.emergencyCardBg,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onCall911)
                                .testTag("incident_topbar_911")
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
                        text = "Share ER Handoff",
                        onClick = { shareHandoff() },
                        icon = Icons.Filled.Share,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("incident_share_handoff_button")
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(extended.borderWidth, extended.cardBorder),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = { copyHandoff() })
                            .testTag("incident_copy_handoff_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy ER handoff report",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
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
                // Active Incident Summary Strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF15181E),
                    border = BorderStroke(1.dp, Color(0xFF2D333D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (events.isEmpty()) "READY TO LOG • OFFLINE" else "${events.size} EVENTS STAMPED",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF6F7F9),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = if (firstEventMillis != null) {
                                    ResponderHandoffFormatter.formatElapsedSummary(firstEventMillis, nowMillis)
                                } else {
                                    "Tap any clinical stamp below for exact timestamps"
                                },
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF22C55E)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF232832),
                            border = BorderStroke(1.dp, Color(0xFF394150)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenMedicalId)
                                .testTag("incident_medical_id_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = "Medical ID status",
                                    tint = if (medicalIdProfile.isConfigured) Color(0xFF22C55E) else Color(0xFFF59E0B),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (medicalIdProfile.isConfigured) "ID Linked" else "Set ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF6F7F9)
                                )
                            }
                        }
                    }
                }

                // 1-Tap Quick-Stamp Pad (2-column grid)
                SectionEyebrow(text = "1-TAP CLINICAL STAMPS")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickClinicalStamps.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPair.forEach { stamp ->
                                val bg = when (stamp.eventType) {
                                    "CRITICAL" -> extended.warningSurface
                                    "INTERVENTION" -> extended.amberSurface
                                    else -> extended.sageSurface
                                }
                                val border = when (stamp.eventType) {
                                    "CRITICAL" -> extended.warningBorder
                                    "INTERVENTION" -> extended.amberBorder
                                    else -> extended.sageBorder
                                }
                                val accent = when (stamp.eventType) {
                                    "CRITICAL" -> extended.warningText
                                    "INTERVENTION" -> extended.amberText
                                    else -> extended.sageText
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onLogEvent(stamp.eventType, stamp.title, stamp.defaultDetail)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Stamped: ${stamp.title}")
                                            }
                                        }
                                        .testTag("incident_stamp_${stamp.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Text(
                                            text = stamp.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom Vitals / Medication / Observation Entry
                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    SectionEyebrow(text = "CUSTOM VITALS OR NOTE")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customNote,
                            onValueChange = { customNote = it },
                            placeholder = { Text("e.g., Gave 500mg Paracetamol, BP 150/90") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedBorderColor = extended.emergencyCardBg,
                                unfocusedBorderColor = extended.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("incident_custom_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (customNote.isNotBlank()) extended.emergencyCardBg else extended.softSand,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = customNote.isNotBlank()) {
                                    val entry = customNote.trim()
                                    if (entry.isNotEmpty()) {
                                        onLogEvent("OBSERVATION", entry, "")
                                        customNote = ""
                                    }
                                }
                                .testTag("incident_custom_add_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add custom incident entry",
                                    tint = if (customNote.isNotBlank()) extended.emergencyCardOnBg else extended.mutedText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Chronological Timeline Feed
                SectionEyebrow(text = "TIMESTAMPED TIMELINE (NEWEST FIRST)")
                if (events.isEmpty()) {
                    EditorialCard(
                        containerColor = extended.softSand,
                        borderColor = extended.cardBorder,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = extended.mutedText,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "No events logged yet. Tap any quick clinical stamp above during an emergency to build an accurate ER handoff timeline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        events.forEachIndexed { idx, event ->
                            val dotColor = when (event.eventType) {
                                "CRITICAL" -> extended.emergencyCardBg
                                "INTERVENTION" -> extended.amberText
                                else -> extended.sageText
                            }
                            val deltaText = firstEventMillis?.let {
                                ResponderHandoffFormatter.formatRelativeDelta(it, event.timestampMillis)
                            }.orEmpty()

                            EditorialCard(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("incident_timeline_row_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.width(68.dp)
                                    ) {
                                        Text(
                                            text = ResponderHandoffFormatter.formatClockTime(event.timestampMillis),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        StatusPillBadge(
                                            text = deltaText,
                                            containerColor = extended.softSand,
                                            contentColor = dotColor
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (event.detailNote.isNotBlank()) {
                                            Text(
                                                text = event.detailNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeleteEvent(event.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("incident_delete_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete event ${event.title}",
                                            tint = extended.mutedText,
                                            modifier = Modifier.size(20.dp)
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
