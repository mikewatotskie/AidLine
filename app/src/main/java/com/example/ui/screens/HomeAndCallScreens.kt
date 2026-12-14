package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChecklistItemEntity
import com.example.data.model.FirstAidGuide
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidBottomBar
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.WarningCalloutCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.navigation.FirstAidRoutes
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalFirstAidColors

/**
 * Screen 01 — Emergency Home (Figma 49:6)
 */
@Composable
fun EmergencyHomeScreen(
    isOnline: Boolean,
    checklistItems: List<ChecklistItemEntity>,
    savedGuidesCount: Int,
    incidentEventCount: Int,
    continueGuide: FirstAidGuide,
    onCall911Click: () -> Unit,
    onOpenGuides: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenGuideDetail: (String) -> Unit,
    onOpenCprMetronome: () -> Unit,
    onOpenRapidTriage: () -> Unit,
    onOpenToolsHub: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    val totalItems = checklistItems.size
    val checkedItems = checklistItems.count { it.isCompleted }
    val progressPercent = if (totalItems > 0) ((checkedItems * 100f) / totalItems).toInt() else 0
    val progressFraction = if (totalItems > 0) checkedItems.toFloat() / totalItems.toFloat() else 0f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        bottomBar = {
            FirstAidBottomBar(
                currentRoute = FirstAidRoutes.HOME,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row: FIRSTAID / PHILIPPINES + OFFLINE READY pill + Accessibility icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extended.emergencyCardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HealthAndSafety,
                                contentDescription = "AidLine emblem",
                                tint = extended.emergencyCardOnBg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AIDLINE",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "PHILIPPINES",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.mutedText
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPillBadge(
                            text = if (isOnline) "ONLINE" else "OFFLINE",
                            containerColor = if (isOnline) extended.sageSurface else extended.warningSurface,
                            contentColor = if (isOnline) extended.sageText else extended.warningText,
                            borderColor = if (isOnline) extended.sageBorder else extended.warningBorder,
                            leadingDot = true,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenOfflineLibrary)
                                .testTag("home_offline_badge")
                        )
                        IconButton(
                            onClick = onOpenAccessibility,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_accessibility_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Editorial Headline Block
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionEyebrow(text = "PREPAREDNESS / OFFLINE FIRST")
                    Text(
                        text = "Be prepared. Act responsibly.",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Practical first-aid references and household readiness tools, even without internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Immediate Emergency Panel — Call 911
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = extended.emergencyCardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_emergency_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "IMMEDIATE DANGER?",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.emergencyCardOnBg.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Call 911",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = extended.emergencyCardOnBg
                        )
                        Text(
                            text = "Use for immediate danger. Your phone dialer opens for confirmation; the app does not place a call automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.emergencyCardOnBg.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = onCall911Click,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_call_911_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = extended.emergencyCardBg
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Call 911",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 2x2 Quick Access Grid (Matches Figma: First-aid guides, Ask FirstAid AI, 72-hour kit, Contacts)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickAccessCard(
                            title = "First-aid guides",
                            subtitle = "10 topics",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            iconTint = extended.emergencyCardBg,
                            iconBg = extended.warningSurface,
                            onClick = onOpenGuides,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_access_guides")
                        )
                        HomeQuickAccessCard(
                            title = "Ask FirstAid AI",
                            subtitle = if (isOnline) "Online assistant" else "Offline — view options",
                            icon = Icons.Filled.AutoAwesome,
                            iconTint = extended.sageText,
                            iconBg = extended.sageSurface,
                            onClick = onOpenAiAssistant,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_access_ai")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickAccessCard(
                            title = "72-hour kit",
                            subtitle = "$checkedItems of $totalItems ready",
                            icon = Icons.Filled.Inventory2,
                            iconTint = extended.sageText,
                            iconBg = extended.sageSurface,
                            onClick = onOpenChecklist,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_access_kit")
                        )
                        HomeQuickAccessCard(
                            title = "Contacts",
                            subtitle = "Local directory",
                            icon = Icons.Filled.ContactPhone,
                            iconTint = extended.emergencyCardBg,
                            iconBg = extended.warningSurface,
                            onClick = onOpenContacts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_access_contacts")
                        )
                    }
                }

                // Streamlined Emergency Tools: 2 instant crisis tiles + compact Tools Hub bar
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionEyebrow(text = "EMERGENCY TOOLS")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeEmergencyToolTile(
                            title = "Rapid Triage",
                            subtitle = "2-tap decision",
                            badge = "OFFLINE",
                            icon = Icons.Filled.MedicalServices,
                            containerColor = extended.warningSurface,
                            borderColor = extended.warningBorder,
                            accentColor = extended.emergencyCardBg,
                            onClick = onOpenRapidTriage,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_rapid_triage_card")
                        )
                        HomeEmergencyToolTile(
                            title = "CPR Pacer",
                            subtitle = "110 BPM • Offline",
                            badge = "HANDS-FREE",
                            icon = Icons.Filled.Favorite,
                            containerColor = extended.warningSurface,
                            borderColor = extended.warningBorder,
                            accentColor = extended.emergencyCardBg,
                            onClick = onOpenCprMetronome,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_cpr_metronome_card")
                        )
                    }

                    // Compact Emergency Tools Hub Bar (Medical ID, Incident Log, GPS SOS, Med Scanner)
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = extended.cardBorder,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = onOpenToolsHub,
                        modifier = Modifier.testTag("home_tools_hub_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1A1E24)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = "Open all emergency tools",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Emergency Tools Hub",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusPillBadge(
                                        text = if (incidentEventCount > 0) "$incidentEventCount logged" else "7 tools",
                                        containerColor = if (incidentEventCount > 0) extended.warningSurface else extended.sageSurface,
                                        contentColor = if (incidentEventCount > 0) extended.warningText else extended.sageText
                                    )
                                }
                                Text(
                                    text = "SOS Beacon • Medical ID • Incident Log • GPS SOS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open Emergency Tools Hub",
                                tint = extended.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 72-Hour Household Kit Progress Card
                EditorialCard(
                    onClick = onOpenChecklist,
                    modifier = Modifier.testTag("home_kit_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "72-hour household kit",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$progressPercent%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.sageText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$checkedItems of $totalItems essentials checked",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "VIEW KIT",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.emergencyCardBg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Continue Learning Section + Offline Library Shortcut
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Continue learning",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Offline library ($savedGuidesCount)",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.sageText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenOfflineLibrary)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("home_offline_library_link")
                        )
                    }

                    EditorialCard(
                        onClick = { onOpenGuideDetail(continueGuide.id) },
                        modifier = Modifier.testTag("home_continue_learning_card")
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
                                    text = continueGuide.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Offline reference • Reviewed ${continueGuide.reviewDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open ${continueGuide.title} guide",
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

@Composable
private fun HomeQuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeEmergencyToolTile(
    title: String,
    subtitle: String,
    badge: String,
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = extended.emergencyCardOnBg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Screen 02 — Confirm 911 Call (Figma 49:120)
 */
@Composable
fun Confirm911CallScreen(
    onBack: () -> Unit,
    onConfirmOpenDialer: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Confirm emergency call",
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Open phone dialer",
                    onClick = onConfirmOpenDialer,
                    icon = Icons.Filled.Call,
                    modifier = Modifier.testTag("confirm_911_open_dialer_button")
                )
                SecondaryOutlinedButton(
                    text = "Cancel",
                    onClick = onBack,
                    modifier = Modifier.testTag("confirm_911_cancel_button")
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
                EditorialCard(
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    SectionEyebrow(
                        text = "NATIONAL EMERGENCY HOTLINE",
                        color = extended.warningText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "911",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        color = extended.warningText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You are about to open your phone dialer with the emergency hotline number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                WarningCalloutCard(
                    title = "Immediate danger priority",
                    body = "If someone is in immediate danger, contact emergency services now. Do not delay urgent help to use the AI assistant."
                )

                EditorialCard {
                    Text(
                        text = "Before you call",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BulletPointLine("If possible, move to a safer location and follow dispatcher instructions.")
                    BulletPointLine("The Android dialer opens with 911 pre-filled — the app never places a call automatically.")
                    BulletPointLine("Be ready to share your location, landmark, and the nature of the emergency.")
                }
            }
        }
    }
}

/**
 * Screen 11 — Confirm PRC 143 Call (Figma 49:704)
 */
@Composable
fun ConfirmPrc143CallScreen(
    onBack: () -> Unit,
    onConfirmOpenDialer: () -> Unit
) {
    val extended = LocalFirstAidColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Confirm hotline call",
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Open phone dialer",
                    onClick = onConfirmOpenDialer,
                    icon = Icons.Filled.Call,
                    modifier = Modifier.testTag("confirm_143_open_dialer_button")
                )
                SecondaryOutlinedButton(
                    text = "Cancel",
                    onClick = onBack,
                    modifier = Modifier.testTag("confirm_143_cancel_button")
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
                EditorialCard(
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    SectionEyebrow(
                        text = "PHILIPPINE RED CROSS",
                        color = extended.warningText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "143",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        color = extended.warningText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You are about to open your phone dialer with the Philippine Red Cross hotline number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                EditorialCard {
                    Text(
                        text = "Service confirmation",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BulletPointLine("Confirm current service availability and coverage in your area. The app will not place a call automatically.")
                    BulletPointLine("Use this contact when you need relevant Red Cross humanitarian, blood, or ambulance assistance.")
                    BulletPointLine("For immediate life-threatening emergencies, use 911 or the appropriate local emergency service.")
                }
            }
        }
    }
}

/**
 * Screen 16 — Native Dialer Handoff (Figma 52:428)
 */
@Composable
fun NativeDialerHandoffScreen(
    hotlineLabel: String,
    phoneNumber: String,
    onReturnToApp: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current

    fun launchNativeDialer() {
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phoneNumber")
        }
        runCatching {
            context.startActivity(dialIntent)
        }.onFailure {
            Toast.makeText(
                context,
                "No phone dialer app found. Dial $phoneNumber manually.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Dialer handoff",
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Launch Phone App ($phoneNumber)",
                    onClick = { launchNativeDialer() },
                    icon = Icons.Filled.PhoneInTalk,
                    modifier = Modifier.testTag("dialer_handoff_launch_button")
                )
                SecondaryOutlinedButton(
                    text = "Return to AidLine",
                    onClick = onReturnToApp,
                    modifier = Modifier.testTag("dialer_handoff_return_button")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(extended.sageSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneInTalk,
                            contentDescription = null,
                            tint = extended.sageText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SectionEyebrow(
                        text = "READY FOR PHONE DIALER",
                        color = extended.sageText
                    )
                }

                Text(
                    text = "Confirm the call in your phone app.",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "In the Android app, AidLine opens the native phone dialer with the selected hotline number. The call is not placed automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = extended.cardBorder,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    SectionEyebrow(text = "SELECTED HOTLINE")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = hotlineLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = phoneNumber,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = extended.emergencyCardBg
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "The number is pre-filled. Review it and confirm the call in the dialer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                WarningCalloutCard(
                    title = "Life-threatening emergency",
                    body = "If the situation is immediately life-threatening, contact emergency services without delay. Do not wait for the app."
                )
            }
        }
    }
}

@Composable
internal fun BulletPointLine(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = LocalFirstAidColors.current.emergencyCardBg
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
