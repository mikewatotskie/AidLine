package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MedicalIdEntity
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors

/**
 * Unified Emergency Tools Hub organizing all 6 field utilities cleanly
 * (Rapid Triage, CPR Pacer, GPS SOS, Medical ID, Incident Log, Medicine Scanner)
 * so the Home screen stays clean and uncluttered.
 */
@Composable
fun EmergencyToolsHubScreen(
    isOnline: Boolean,
    medicalIdProfile: MedicalIdEntity,
    incidentEventCount: Int,
    onBack: () -> Unit,
    onCall911: () -> Unit,
    onOpenRapidTriage: () -> Unit,
    onOpenCprMetronome: () -> Unit,
    onOpenGpsSos: () -> Unit,
    onOpenDisasterBeacon: () -> Unit,
    onOpenMedicalId: () -> Unit,
    onOpenIncidentLog: () -> Unit,
    onOpenMedicineScanner: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Emergency Tools Hub",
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
                            .testTag("tools_hub_topbar_911")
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
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Field response & clinical handoff utilities built to work under pressure.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SectionEyebrow(text = "IMMEDIATE CRISIS TOOLS")

                ToolsHubActionCard(
                    title = "Rapid Triage Tree",
                    subtitle = "2–3 tap offline priority assessment linking straight to 911, CPR, or guides",
                    badgeText = "100% OFFLINE",
                    icon = Icons.Filled.MedicalServices,
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    accentColor = extended.emergencyCardBg,
                    onClick = onOpenRapidTriage,
                    modifier = Modifier.testTag("hub_tool_rapid_triage")
                )

                ToolsHubActionCard(
                    title = "CPR Metronome Console",
                    subtitle = "100–120 BPM clicks, haptic beats, 30:2 rescue breath timer & voice coach",
                    badgeText = "110 BPM • OFFLINE",
                    icon = Icons.Filled.Favorite,
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    accentColor = extended.emergencyCardBg,
                    onClick = onOpenCprMetronome,
                    modifier = Modifier.testTag("hub_tool_cpr_pacer")
                )

                ToolsHubActionCard(
                    title = "Live GPS SOS Locator",
                    subtitle = "Satellite coordinates, 911 dispatcher readout & 1-tap SOS SMS to saved contacts",
                    badgeText = "GPS BEACON",
                    icon = Icons.Filled.MyLocation,
                    containerColor = extended.amberSurface,
                    borderColor = extended.amberBorder,
                    accentColor = extended.amberText,
                    onClick = onOpenGpsSos,
                    modifier = Modifier.testTag("hub_tool_gps_sos")
                )

                ToolsHubActionCard(
                    title = "Disaster SOS Beacon",
                    subtitle = "LED Morse SOS torch, 3.2 kHz storm rescue whistle & full-screen blackout lantern",
                    badgeText = "TORCH • 3.2 KHZ",
                    icon = Icons.Filled.FlashlightOn,
                    containerColor = extended.amberSurface,
                    borderColor = extended.amberBorder,
                    accentColor = extended.amberText,
                    onClick = onOpenDisasterBeacon,
                    modifier = Modifier.testTag("hub_tool_disaster_beacon")
                )

                Spacer(modifier = Modifier.height(2.dp))
                SectionEyebrow(text = "CLINICAL PREP & ER HANDOFF")

                val medicalIdBadge = if (medicalIdProfile.isConfigured) {
                    val blood = medicalIdProfile.bloodType.takeIf { it.isNotBlank() && it != "Unknown" }
                    if (blood != null) "READY • BLOOD $blood" else "ID CONFIGURED"
                } else {
                    "TAP TO SET UP"
                }
                ToolsHubActionCard(
                    title = "Personal Medical ID (ICE)",
                    subtitle = "High-contrast Responder View for blood type, severe allergies, meds & ICE contact",
                    badgeText = medicalIdBadge,
                    icon = Icons.Filled.Badge,
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = extended.cardBorder,
                    accentColor = extended.emergencyCardBg,
                    onClick = onOpenMedicalId,
                    modifier = Modifier.testTag("hub_tool_medical_id")
                )

                ToolsHubActionCard(
                    title = "Responder Incident Log",
                    subtitle = "1-tap timestamps for CPR, tourniquet, seizures & meds with ER handoff export",
                    badgeText = if (incidentEventCount > 0) "$incidentEventCount LOGGED" else "OFFLINE TIMELINE",
                    icon = Icons.Filled.History,
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = extended.cardBorder,
                    accentColor = extended.amberText,
                    onClick = onOpenIncidentLog,
                    modifier = Modifier.testTag("hub_tool_incident_log")
                )

                ToolsHubActionCard(
                    title = "Medicine Label Scanner",
                    subtitle = "Snap a medicine box or blister pack for uses, precautions & follow-up Q&A",
                    badgeText = if (isOnline) "AI VISION • ONLINE" else "NEEDS INTERNET",
                    icon = Icons.Filled.CameraAlt,
                    containerColor = extended.sageSurface,
                    borderColor = extended.sageBorder,
                    accentColor = extended.sageText,
                    onClick = onOpenMedicineScanner,
                    modifier = Modifier.testTag("hub_tool_medicine_scanner")
                )
            }
        }
    }
}

@Composable
private fun ToolsHubActionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    EditorialCard(
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = extended.emergencyCardOnBg,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                StatusPillBadge(
                    text = badgeText,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = accentColor,
                    borderColor = borderColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
