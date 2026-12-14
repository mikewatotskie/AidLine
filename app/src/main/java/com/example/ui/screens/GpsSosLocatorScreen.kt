package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LocalContactEntity
import com.example.location.GpsLocationEngine
import com.example.location.GpsTelemetryState
import com.example.location.LocationPermissionState
import com.example.location.SosPayloadFormatter
import com.example.ui.components.EditorialCard
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.theme.LocalFirstAidColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val GpsObsidianVoid = Color(0xFF121417)
private val GpsObsidianCard = Color(0xFF1A1E24)
private val GpsObsidianBorder = Color(0xFF2D333D)
private val GpsObsidianInk = Color(0xFFF6F7F9)
private val GpsObsidianMuted = Color(0xFF98A2B3)
private val GpsEmerald = Color(0xFF22C55E)
private val GpsAmber = Color(0xFFF59E0B)
private val GpsCrimson = Color(0xFFE53935)

private val SosNotePresets = listOf(
    "Medical emergency — need ambulance",
    "Road accident / trauma injury",
    "Typhoon flood / trapped — need rescue",
    "Need urgent family pickup"
)

/**
 * Live GPS SOS Locator & Dispatcher Coordinate Console.
 * Uses native Android LocationManager (works offline for satellite GPS coordinates),
 * optional Geocoder enrichment when online, and Play-Policy-compliant smsto:/Share handoff.
 */
@Composable
fun GpsSosLocatorScreen(
    isOnline: Boolean,
    initialReasonPreset: String,
    localContacts: List<LocalContactEntity>,
    onBack: () -> Unit,
    onCall911: () -> Unit,
    onOpenContactsDirectory: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalFirstAidColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val gpsEngine = remember(context) { GpsLocationEngine(context) }
    val telemetry by gpsEngine.state.collectAsStateWithLifecycle()

    var selectedNote by rememberSaveable(initialReasonPreset) {
        mutableStateOf(
            initialReasonPreset.trim().ifBlank { SosNotePresets.first() }
        )
    }
    var manualLandmark by rememberSaveable { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        gpsEngine.refreshPermissionState(markDeniedIfMissing = !granted)
        if (granted) {
            gpsEngine.acquireLocationFix()
        }
    }

    // Automatically start reading GPS if permission is already granted
    LaunchedEffect(Unit) {
        val current = gpsEngine.refreshPermissionState(markDeniedIfMissing = false)
        if (current == LocationPermissionState.GRANTED_PRECISE ||
            current == LocationPermissionState.GRANTED_APPROXIMATE
        ) {
            gpsEngine.acquireLocationFix()
        }
    }

    DisposableEffect(gpsEngine) {
        onDispose {
            gpsEngine.release()
        }
    }

    val sosPayload = remember(
        selectedNote,
        telemetry.latitude,
        telemetry.longitude,
        telemetry.accuracyMeters,
        telemetry.resolvedAddress,
        manualLandmark
    ) {
        SosPayloadFormatter.buildSosMessage(
            emergencyNote = selectedNote,
            latitude = telemetry.latitude,
            longitude = telemetry.longitude,
            accuracyMeters = telemetry.accuracyMeters,
            resolvedAddress = telemetry.resolvedAddress,
            manualLandmark = manualLandmark
        )
    }

    fun requestLocationPermissions() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    fun copySosToClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val copyText = if (telemetry.hasCoordinates) {
            sosPayload
        } else {
            manualLandmark.trim().ifBlank { sosPayload }
        }
        clipboard?.setPrimaryClip(ClipData.newPlainText("FirstAid SOS Location", copyText))
        scope.launch {
            snackbarHostState.showSnackbar("SOS coordinates copied to clipboard.")
        }
    }

    fun shareSosViaChooser() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SOS Emergency Location")
            putExtra(Intent.EXTRA_TEXT, sosPayload)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share SOS location"))
        }.onFailure {
            Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSmsComposer(phoneNumber: String) {
        val sanitized = phoneNumber.trim()
        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(sanitized)}")).apply {
            putExtra("sms_body", sosPayload)
        }
        runCatching {
            context.startActivity(smsIntent)
        }.onFailure {
            shareSosViaChooser()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FirstAidSubTopBar(
                title = "GPS SOS Locator",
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
                            .testTag("gps_topbar_call_911")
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
        },
        bottomBar = {
            StickyBottomActionBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryCrimsonButton(
                        text = "Share SOS Location",
                        onClick = { shareSosViaChooser() },
                        icon = Icons.Filled.Share,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gps_share_sos_button")
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(extended.borderWidth, extended.cardBorder),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = { copySosToClipboard() })
                            .testTag("gps_copy_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy SOS coordinates",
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
                // Dark Obsidian Live GPS Radar & Dispatcher Coordinate Stage
                GpsObsidianTelemetryStage(
                    telemetry = telemetry,
                    isOnline = isOnline,
                    onRefreshFix = {
                        if (telemetry.permissionState == LocationPermissionState.GRANTED_PRECISE ||
                            telemetry.permissionState == LocationPermissionState.GRANTED_APPROXIMATE
                        ) {
                            gpsEngine.acquireLocationFix()
                        } else {
                            requestLocationPermissions()
                        }
                    }
                )

                // Permission Prompt / Recovery Card when location access hasn't been granted yet
                if (telemetry.permissionState == LocationPermissionState.NOT_REQUESTED ||
                    telemetry.permissionState == LocationPermissionState.DENIED
                ) {
                    EditorialCard(
                        containerColor = extended.amberSurface,
                        borderColor = extended.amberBorder,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (telemetry.permissionState == LocationPermissionState.DENIED) {
                                    Icons.Filled.LocationOff
                                } else {
                                    Icons.Filled.MyLocation
                                },
                                contentDescription = null,
                                tint = extended.amberText,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (telemetry.permissionState == LocationPermissionState.DENIED) {
                                    "Location access not enabled"
                                } else {
                                    "Enable live satellite GPS"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your coordinates stay strictly on your device until you tap Send SOS SMS or Share. Satellite GPS still locks outdoors even with no internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PrimaryCrimsonButton(
                            text = "Enable Live GPS",
                            onClick = { requestLocationPermissions() },
                            icon = Icons.Filled.GpsFixed,
                            modifier = Modifier.testTag("gps_enable_permission_button")
                        )
                    }
                }

                // Emergency Situation Preset Chips
                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    SectionEyebrow(text = "EMERGENCY MESSAGE PRESET")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allOptions = remember(initialReasonPreset) {
                            if (initialReasonPreset.isNotBlank() && initialReasonPreset !in SosNotePresets) {
                                listOf(initialReasonPreset) + SosNotePresets
                            } else {
                                SosNotePresets
                            }
                        }
                        allOptions.forEachIndexed { idx, preset ->
                            val selected = selectedNote == preset
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) extended.emergencyCardBg else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) extended.emergencyCardBg else extended.cardBorder
                                ),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedNote = preset }
                                    .testTag("gps_preset_chip_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionEyebrow(text = "LANDMARK, FLOOR OR BARANGAY (OPTIONAL)")
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = manualLandmark,
                        onValueChange = { manualLandmark = it },
                        placeholder = { Text("e.g., 3rd Floor Apt B, near Brgy Hall / blue gate") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedBorderColor = extended.emergencyCardBg,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gps_manual_landmark_input")
                    )
                }

                // 1-Tap SOS SMS Handoff to Saved Local Emergency Contacts
                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionEyebrow(text = "1-TAP SOS SMS TO SAVED CONTACTS")
                        Text(
                            text = "${localContacts.size} saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.sageText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (localContacts.isEmpty()) {
                        Text(
                            text = "No family or local emergency numbers saved yet. Add contacts once so you can text your GPS coordinates in 1 tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SecondaryOutlinedButton(
                            text = "Add Emergency Contacts",
                            onClick = onOpenContactsDirectory,
                            icon = Icons.Filled.PersonAdd,
                            modifier = Modifier.testTag("gps_add_contacts_button")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            localContacts.take(5).forEachIndexed { idx, contact ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, extended.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { openSmsComposer(contact.phoneNumber) }
                                        .testTag("gps_sms_contact_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(extended.warningSurface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Sms,
                                                contentDescription = "Send SOS SMS to ${contact.name}",
                                                tint = extended.warningText,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = contact.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${contact.category} • ${contact.phoneNumber}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Compose SOS SMS",
                                            tint = extended.emergencyCardBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Preview of Exact Outgoing SOS Text
                EditorialCard(
                    containerColor = extended.softSand,
                    borderColor = extended.cardBorder,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    SectionEyebrow(text = "OUTGOING SOS MESSAGE PREVIEW")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = sosPayload,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp,
                        modifier = Modifier.testTag("gps_sos_message_preview")
                    )
                }
            }
        }
    }
}

@Composable
private fun GpsObsidianTelemetryStage(
    telemetry: GpsTelemetryState,
    isOnline: Boolean,
    onRefreshFix: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gps_radar")
    val radarSweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_radar_angle"
    )

    val signalAccent = when {
        telemetry.hasCoordinates && !telemetry.isAcquiring -> GpsEmerald
        telemetry.isAcquiring -> GpsAmber
        telemetry.permissionState == LocationPermissionState.DENIED -> GpsCrimson
        else -> GpsAmber
    }

    val statusLabel = when {
        telemetry.isAcquiring && telemetry.hasCoordinates -> "REFINING FIX • LIVE"
        telemetry.isAcquiring -> "LOCKING SATELLITES..."
        telemetry.hasCoordinates -> "GPS LOCKED • READY"
        telemetry.permissionState == LocationPermissionState.DENIED -> "GPS DISABLED"
        else -> "STANDBY • TAP ENABLE"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GpsObsidianVoid,
        border = BorderStroke(1.dp, GpsObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(GpsObsidianCard, GpsObsidianVoid)))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Status + Refresh Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = signalAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, signalAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(signalAccent)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GpsObsidianInk,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                IconButton(
                    onClick = onRefreshFix,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("gps_refresh_fix_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh live GPS fix",
                        tint = GpsObsidianInk
                    )
                }
            }

            // Radar Reticle + Live Coordinates Hero Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(78.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val rOuter = size.minDimension * 0.45f
                        val rInner = size.minDimension * 0.25f

                        drawCircle(
                            color = GpsObsidianBorder,
                            radius = rOuter,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = GpsObsidianBorder.copy(alpha = 0.7f),
                            radius = rInner,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx())
                        )

                        if (telemetry.isAcquiring) {
                            drawArc(
                                color = signalAccent,
                                startAngle = radarSweepAngle,
                                sweepAngle = 80f,
                                useCenter = false,
                                topLeft = Offset(center.x - rOuter, center.y - rOuter),
                                size = Size(rOuter * 2f, rOuter * 2f),
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        } else if (telemetry.hasCoordinates) {
                            drawCircle(
                                color = signalAccent.copy(alpha = 0.25f),
                                radius = rOuter - 2.dp.toPx(),
                                center = center
                            )
                            drawCircle(
                                color = signalAccent,
                                radius = rOuter,
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = null,
                        tint = signalAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "READ ALOUD TO 911 DISPATCHER",
                        style = MaterialTheme.typography.labelSmall,
                        color = GpsObsidianMuted,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (telemetry.latitude != null && telemetry.longitude != null) {
                            SosPayloadFormatter.formatDecimalCoordinates(
                                telemetry.latitude,
                                telemetry.longitude
                            )
                        } else {
                            "Waiting for GPS fix..."
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GpsObsidianInk,
                        modifier = Modifier.testTag("gps_coordinates_readout")
                    )

                    val subLine = when {
                        !telemetry.resolvedAddress.isNullOrBlank() -> telemetry.resolvedAddress
                        telemetry.isResolvingAddress -> "Looking up nearest street / barangay..."
                        telemetry.hasCoordinates && !isOnline -> "Offline satellite lock • Coordinates ready to read or SMS"
                        !telemetry.errorMessage.isNullOrBlank() -> telemetry.errorMessage
                        else -> "Satellite GPS works outdoors without mobile data"
                    }
                    Text(
                        text = subLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!telemetry.resolvedAddress.isNullOrBlank()) GpsEmerald else GpsObsidianMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Telemetry Specs Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GpsObsidianCard)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GpsSpecChip(
                    label = "ACCURACY",
                    value = telemetry.accuracyMeters?.let { "±${it.roundToInt()} m" } ?: "—"
                )
                GpsSpecChip(
                    label = "SOURCE",
                    value = telemetry.providerLabel.ifBlank { "Offline GPS" }
                )
                GpsSpecChip(
                    label = "MODE",
                    value = when (telemetry.permissionState) {
                        LocationPermissionState.GRANTED_PRECISE -> "Precise"
                        LocationPermissionState.GRANTED_APPROXIMATE -> "Approx"
                        else -> "Manual"
                    }
                )
            }
        }
    }
}

@Composable
private fun GpsSpecChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = GpsObsidianInk
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GpsObsidianMuted,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp
        )
    }
}
