package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.components.FirstAidBottomBar
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.navigation.FirstAidRoutes
import com.example.ui.theme.CrimsonLight
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalFirstAidColors
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SageSuccessDark
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WarmCanvasDark
import com.example.ui.theme.WarmCanvasLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Precision Instrument Console Tones (paired cleanly with app Crimson & Sage tokens)
private val ConsoleObsidian = Color(0xFF161413)
private val ConsoleSurfaceElevated = Color(0xFF221F1D)
private val ConsoleHairline = Color(0xFF332E2A)
private val ConsoleInkPrimary = Color(0xFFF8F4EE)
private val ConsoleInkMuted = Color(0xFFA79F96)

/**
 * Screen 14 — Accessibility & Optics Console Dashboard
 * A bespoke precision-instrument Bento dashboard featuring:
 * - Obsidian Optics Calibration Stage with engraved grid, live scaled Aa sculpture,
 *   180° semi-circular legibility meter, and real-time emergency teleprompter strip
 * - Asymmetrical 2-column Bento grid with a rotating 180° optical contrast aperture dial
 *   paired with one-tap Night Calm & Max Clarity studio modes
 * - Analog-inspired millimeter detent ruler for Typography Scale (100% / 125% / 150%)
 * - Diagonal split-canvas Display Surface console (Auto / Daylight / Obsidian)
 * - Swiss instrument spec strip
 */
@Composable
fun AccessibilitySettingsScreen(
    settings: AccessibilitySettings,
    onBack: () -> Unit,
    onSelectTextScale: (Int) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    val isCustomized = settings.textScalePercent != 100 ||
        settings.themeMode != ThemeMode.FOLLOW_SYSTEM ||
        settings.highContrast

    val legibilityScore = when {
        settings.highContrast && settings.textScalePercent >= 150 -> 1.0f
        settings.highContrast && settings.textScalePercent >= 125 -> 0.94f
        settings.highContrast -> 0.88f
        settings.textScalePercent >= 150 -> 0.90f
        settings.textScalePercent >= 125 -> 0.84f
        else -> 0.78f
    }

    val isNightCalmActive = settings.textScalePercent == 125 &&
        settings.themeMode == ThemeMode.DARK &&
        !settings.highContrast
    val isMaxClarityActive = settings.textScalePercent == 150 &&
        settings.themeMode == ThemeMode.LIGHT &&
        settings.highContrast

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Optics & Accessibility",
                onBack = onBack,
                trailingAction = {
                    AnimatedVisibility(visible = isCustomized) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extended.softSand,
                            border = BorderStroke(1.dp, extended.cardBorder),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    onSelectTextScale(100)
                                    onSelectThemeMode(ThemeMode.FOLLOW_SYSTEM)
                                    onToggleHighContrast(false)
                                }
                                .testTag("accessibility_reset_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "Reset accessibility defaults",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "RESET",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            FirstAidBottomBar(
                currentRoute = FirstAidRoutes.ACCESSIBILITY,
                onNavigateTab = onNavigateTab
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
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Dark Obsidian Precision Calibration Stage (Hero Instrument)
                ObsidianCalibrationStage(
                    settings = settings,
                    score = legibilityScore
                )

                // 2. Analog Precision Ruler — Typography Scale Detents (100% / 125% / 150%)
                TypographyDetentRulerCard(
                    selectedPercent = settings.textScalePercent,
                    onSelectPercent = onSelectTextScale
                )

                // 3. Asymmetrical 2-Column Bento Grid: Optical Contrast Aperture + Studio Profiles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Tall Bento: Rotating Split-Aperture High Contrast Dial
                    OpticalContrastBentoCard(
                        highContrast = settings.highContrast,
                        onToggle = { onToggleHighContrast(!settings.highContrast) },
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                    )

                    // Right Stacked Bento Pair: Instant Clinical Studio Profiles
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioModeBentoTile(
                            eyebrow = "LOW GLARE",
                            title = "Night Calm",
                            spec = "125% • Dark",
                            icon = Icons.Filled.NightlightRound,
                            active = isNightCalmActive,
                            accentColor = extended.sageText,
                            onClick = {
                                onSelectTextScale(125)
                                onSelectThemeMode(ThemeMode.DARK)
                                onToggleHighContrast(false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("accessibility_preset_night_calm")
                        )

                        StudioModeBentoTile(
                            eyebrow = "OUTDOOR AAA",
                            title = "Max Clarity",
                            spec = "150% • Crisp",
                            icon = Icons.Filled.Visibility,
                            active = isMaxClarityActive,
                            accentColor = extended.emergencyCardBg,
                            onClick = {
                                onSelectTextScale(150)
                                onSelectThemeMode(ThemeMode.LIGHT)
                                onToggleHighContrast(true)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("accessibility_preset_max_visibility")
                        )
                    }
                }

                // 4. Unified Diagonal Split-Canvas Surface Deck (System / Light / Dark)
                SurfaceThemeConsoleDeck(
                    selectedMode = settings.themeMode,
                    onSelectMode = onSelectThemeMode
                )

                // 5. Swiss Engraved Specification Plate
                InstrumentSpecPlate(
                    highContrast = settings.highContrast
                )
            }
        }
    }
}

@Composable
private fun ObsidianCalibrationStage(
    settings: AccessibilitySettings,
    score: Float
) {
    val extended = LocalFirstAidColors.current
    val animatedSweep by animateFloatAsState(
        targetValue = score * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "calibration_arc"
    )
    val animatedGlyphSp by animateFloatAsState(
        targetValue = when (settings.textScalePercent) {
            150 -> 50f
            125 -> 43f
            else -> 36f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sculpture_glyph_size"
    )
    val scoreInt = (score * 100).toInt()
    val borderStroke = if (settings.highContrast) BorderStroke(1.5.dp, Color.White) else BorderStroke(1.dp, ConsoleHairline)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ConsoleObsidian,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accessibility_studio_hero")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Subtle engraved technical micro-grid
                    val step = 22.dp.toPx()
                    val gridColor = Color.White.copy(alpha = 0.035f)
                    var x = step
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                    // Warm crimson studio glow in top-right corner
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CrimsonPrimary.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.width * 0.55f
                        ),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.88f, size.height * 0.14f)
                    )
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (settings.highContrast) CrimsonLight else SageSuccessDark)
                    )
                    Text(
                        text = "OPTICS CONSOLE // LIVE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = ConsoleInkMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ConsoleSurfaceElevated,
                    border = BorderStroke(1.dp, ConsoleHairline)
                ) {
                    Text(
                        text = if (settings.highContrast) "WCAG AAA" else "WCAG AA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = if (settings.highContrast) CrimsonLight else SageSuccessDark,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Center Asymmetrical Instrument Row: Live Kinetic Aa Sculpture + 180° Precision Dial
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier.height(62.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = "Aa",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = animatedGlyphSp.sp,
                            lineHeight = (animatedGlyphSp + 4f).sp,
                            color = ConsoleInkPrimary
                        )
                    }
                    Text(
                        text = "${String.format("%.2f", settings.textScalePercent / 100f)}× SCALE • ${
                            when (settings.themeMode) {
                                ThemeMode.FOLLOW_SYSTEM -> "AUTO"
                                ThemeMode.LIGHT -> "DAYLIGHT"
                                ThemeMode.DARK -> "OBSIDIAN"
                            }
                        }",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = ConsoleInkMuted
                    )
                }

                // 180° Precision Semi-Circular Legibility Meter
                Box(
                    modifier = Modifier.size(width = 124.dp, height = 74.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 7.dp.toPx()
                        val radius = (size.width - strokePx * 2f) / 2f
                        val center = Offset(size.width / 2f, size.height - 6.dp.toPx())
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)

                        // Engraved tick marks along the outer perimeter
                        for (i in 0..12) {
                            val deg = 180.0 + (i * 15.0)
                            val rad = deg * PI / 180.0
                            val innerR = radius - 11.dp.toPx()
                            val outerR = radius - (if (i % 3 == 0) 6.dp.toPx() else 8.dp.toPx())
                            drawLine(
                                color = Color.White.copy(alpha = if (i % 3 == 0) 0.35f else 0.14f),
                                start = Offset(
                                    center.x + (innerR * cos(rad)).toFloat(),
                                    center.y + (innerR * sin(rad)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (outerR * cos(rad)).toFloat(),
                                    center.y + (outerR * sin(rad)).toFloat()
                                ),
                                strokeWidth = if (i % 3 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Background track
                        drawArc(
                            color = ConsoleHairline,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active swept arc
                        drawArc(
                            brush = Brush.horizontalGradient(
                                colors = listOf(SageSuccessDark, CrimsonLight)
                            ),
                            startAngle = 180f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Text(
                            text = "$scoreInt",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = ConsoleInkPrimary
                        )
                        Text(
                            text = "CLARITY",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            color = ConsoleInkMuted
                        )
                    }
                }
            }

            // Integrated Live Emergency Teleprompter Strip (Real WYSIWYG Specimen)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (settings.highContrast) 1.5.dp else 1.dp,
                    color = if (settings.highContrast) extended.emergencyCardBg else extended.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessibility_live_specimen_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(width = 4.dp, height = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(extended.emergencyCardBg)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "LIVE SPECIMEN • STEP 01",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = extended.warningText
                        )
                        Text(
                            text = "Press sterile gauze firmly onto the bleeding wound and call 911.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypographyDetentRulerCard(
    selectedPercent: Int,
    onSelectPercent: (Int) -> Unit
) {
    val extended = LocalFirstAidColors.current
    val stops = listOf(
        Triple(100, "100%", "Default"),
        Triple(125, "125%", "Comfort"),
        Triple(150, "150%", "Large")
    )
    val targetFraction = when (selectedPercent) {
        150 -> 1f
        125 -> 0.5f
        else -> 0f
    }
    val needleFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ruler_needle_pos"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(extended.borderWidth, extended.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TYPE SCALE RULER",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.3.sp,
                        color = extended.mutedText
                    )
                    Text(
                        text = "Precision text magnification",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$selectedPercent%",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = extended.emergencyCardBg
                )
            }

            // Custom Analog Precision Tick Ruler with Animated Gliding Crimson Needle
            val tickColor = extended.cardBorder
            val majorTickColor = extended.mutedText
            val accentColor = extended.emergencyCardBg

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            ) {
                val padX = 28.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val baseY = size.height - 4.dp.toPx()

                // Horizontal rail
                drawLine(
                    color = tickColor,
                    start = Offset(padX, baseY),
                    end = Offset(padX + usableW, baseY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Active filled rail up to needle
                val needleX = padX + usableW * needleFraction
                drawLine(
                    color = accentColor,
                    start = Offset(padX, baseY),
                    end = Offset(needleX, baseY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // 20 millimeter ticks with major stops at 0, 10, 20
                val totalTicks = 20
                for (i in 0..totalTicks) {
                    val x = padX + (usableW * i / totalTicks)
                    val isMajor = i == 0 || i == 10 || i == 20
                    val h = if (isMajor) 14.dp.toPx() else 7.dp.toPx()
                    drawLine(
                        color = if (isMajor) majorTickColor else tickColor,
                        start = Offset(x, baseY - h),
                        end = Offset(x, baseY - 2.dp.toPx()),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Glowing crimson indicator needle + diamond pip
                drawLine(
                    color = accentColor,
                    start = Offset(needleX, 2.dp.toPx()),
                    end = Offset(needleX, baseY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accentColor,
                    radius = 5.5.dp.toPx(),
                    center = Offset(needleX, baseY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = Offset(needleX, baseY)
                )
            }

            // Interactive 48dp+ Detent Stop Buttons aligned directly beneath ruler stops
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stops.forEach { (pct, label, sub) ->
                    val selected = selectedPercent == pct
                    val bg by animateColorAsState(
                        targetValue = if (selected) extended.emergencyCardBg else extended.softSand,
                        label = "detent_bg_$pct"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface,
                        label = "detent_fg_$pct"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(
                                width = if (selected) 1.5.dp else extended.borderWidth,
                                color = if (selected) extended.emergencyCardBg else extended.cardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectPercent(pct) }
                            .padding(vertical = 10.dp)
                            .testTag("accessibility_text_scale_$pct"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = fg
                        )
                        Text(
                            text = sub,
                            fontSize = 10.sp,
                            color = if (selected) fg.copy(alpha = 0.85f) else extended.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpticalContrastBentoCard(
    highContrast: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    val rotation by animateFloatAsState(
        targetValue = if (highContrast) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aperture_rotation"
    )
    val bgColor by animateColorAsState(
        targetValue = if (highContrast) extended.emergencyCardBg else MaterialTheme.colorScheme.surface,
        label = "contrast_bento_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (highContrast) extended.emergencyCardOnBg else MaterialTheme.colorScheme.onSurface,
        label = "contrast_bento_fg"
    )
    val subColor by animateColorAsState(
        targetValue = if (highContrast) extended.emergencyCardOnBg.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "contrast_bento_sub"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (highContrast) 1.5.dp else extended.borderWidth,
            color = if (highContrast) extended.emergencyCardBg else extended.cardBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .semantics {
                contentDescription = if (highContrast) "High contrast optics enabled, tap to disable"
                else "High contrast optics disabled, tap to enable"
            }
            .clickable(role = Role.Switch, onClick = onToggle)
            .testTag("accessibility_high_contrast_switch")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OPTICS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = subColor
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (highContrast) Color.White.copy(alpha = 0.2f) else extended.softSand
                ) {
                    Text(
                        text = if (highContrast) "ON • AAA" else "OFF • AA",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Custom Rotating Split-Aperture Contrast Lens
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .size(60.dp)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                val ringColor = fgColor
                val darkHalf = if (highContrast) Color.White else MaterialTheme.colorScheme.onSurface
                val lightHalf = if (highContrast) Color.Black.copy(alpha = 0.35f) else extended.softSand
                Canvas(modifier = Modifier.fillMaxSize()) {
                    rotate(degrees = rotation) {
                        val r = size.minDimension / 2f - 3.dp.toPx()
                        val topLeft = Offset(center.x - r, center.y - r)
                        val ovalSize = Size(r * 2f, r * 2f)
                        drawArc(
                            color = darkHalf,
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = ovalSize
                        )
                        drawArc(
                            color = lightHalf,
                            startAngle = 90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = ovalSize
                        )
                        drawCircle(
                            color = ringColor,
                            radius = r,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "High Contrast",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                Text(
                    text = if (highContrast) "1.5dp borders & razor ink" else "Tap lens to boost clarity",
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StudioModeBentoTile(
    eyebrow: String,
    title: String,
    spec: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    val borderColor by animateColorAsState(
        targetValue = if (active) accentColor else extended.cardBorder,
        label = "studio_tile_border_$title"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        label = "studio_tile_bg_$title"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (active) 1.5.dp else extended.borderWidth, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = if (active) accentColor else extended.mutedText
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (active) accentColor else extended.softSand),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (active) Icons.Filled.Check else icon,
                        contentDescription = null,
                        tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec,
                    fontSize = 11.sp,
                    color = if (active) accentColor else extended.mutedText,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SurfaceThemeConsoleDeck(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit
) {
    val extended = LocalFirstAidColors.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(extended.borderWidth, extended.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SURFACE ENVIRONMENT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.3.sp,
                        color = extended.mutedText
                    )
                    Text(
                        text = "Lighting & night-readiness theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DiagonalThemeOption(
                    mode = ThemeMode.FOLLOW_SYSTEM,
                    title = "Auto",
                    selected = selectedMode == ThemeMode.FOLLOW_SYSTEM,
                    onClick = { onSelectMode(ThemeMode.FOLLOW_SYSTEM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accessibility_theme_follow_system")
                )
                DiagonalThemeOption(
                    mode = ThemeMode.LIGHT,
                    title = "Daylight",
                    selected = selectedMode == ThemeMode.LIGHT,
                    onClick = { onSelectMode(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accessibility_theme_light")
                )
                DiagonalThemeOption(
                    mode = ThemeMode.DARK,
                    title = "Obsidian",
                    selected = selectedMode == ThemeMode.DARK,
                    onClick = { onSelectMode(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accessibility_theme_dark")
                )
            }
        }
    }
}

@Composable
private fun DiagonalThemeOption(
    mode: ThemeMode,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFirstAidColors.current
    val activeBarWidth by animateDpAsState(
        targetValue = if (selected) 28.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "theme_bar_${mode.name}"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) extended.softSand else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else extended.borderWidth,
                color = if (selected) extended.emergencyCardBg else extended.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Architectural Diagonal Split Art Swatch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, extended.cardBorder, RoundedCornerShape(10.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (mode) {
                    ThemeMode.LIGHT -> {
                        drawRect(color = WarmCanvasLight)
                        drawCircle(
                            color = CrimsonPrimary.copy(alpha = 0.85f),
                            radius = 10.dp.toPx(),
                            center = Offset(size.width * 0.30f, size.height * 0.45f)
                        )
                        drawLine(
                            color = SageSuccess,
                            start = Offset(size.width * 0.55f, size.height * 0.36f),
                            end = Offset(size.width * 0.84f, size.height * 0.36f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFD6CCC0),
                            start = Offset(size.width * 0.55f, size.height * 0.58f),
                            end = Offset(size.width * 0.78f, size.height * 0.58f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    ThemeMode.DARK -> {
                        drawRect(color = WarmCanvasDark)
                        drawCircle(
                            color = CrimsonLight,
                            radius = 10.dp.toPx(),
                            center = Offset(size.width * 0.30f, size.height * 0.45f)
                        )
                        drawCircle(
                            color = WarmCanvasDark,
                            radius = 8.dp.toPx(),
                            center = Offset(size.width * 0.36f, size.height * 0.38f)
                        )
                        drawLine(
                            color = SageSuccessDark,
                            start = Offset(size.width * 0.55f, size.height * 0.36f),
                            end = Offset(size.width * 0.84f, size.height * 0.36f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF47413C),
                            start = Offset(size.width * 0.55f, size.height * 0.58f),
                            end = Offset(size.width * 0.78f, size.height * 0.58f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    ThemeMode.FOLLOW_SYSTEM -> {
                        // True diagonal slash: Warm Paper top-left, Deep Obsidian bottom-right
                        drawRect(color = WarmCanvasLight)
                        val darkTriangle = Path().apply {
                            moveTo(size.width, 0f)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(path = darkTriangle, color = WarmCanvasDark)
                        drawLine(
                            color = CrimsonPrimary,
                            start = Offset(size.width, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) extended.warningText else MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .width(activeBarWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(extended.emergencyCardBg)
            )
        }
    }
}

@Composable
private fun InstrumentSpecPlate(highContrast: Boolean) {
    val extended = LocalFirstAidColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extended.softSand,
        border = BorderStroke(extended.borderWidth, extended.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SpecPlateItem(label = "TARGETS", value = "≥ 48DP")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(extended.cardBorder)
            )
            SpecPlateItem(label = "CONTRAST", value = if (highContrast) "AAA 1.5DP" else "AA 1.0DP")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(extended.cardBorder)
            )
            SpecPlateItem(label = "STORAGE", value = "DATASTORE")
        }
    }
}

@Composable
private fun SpecPlateItem(label: String, value: String) {
    val extended = LocalFirstAidColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = extended.mutedText
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
