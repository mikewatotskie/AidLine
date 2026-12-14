package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.ai.VisualKeys

enum class VisualMotionStyle {
    CPR_RHYTHM,
    DIRECT_PRESSURE,
    STABILIZE_BRACE,
    STROKE_FAST_SEQUENCE,
    COOL_WATER_FLOW,
    CHOKING_CADENCE,
    RECOVERY_AIRWAY,
    HEAT_BREEZE_COOLING,
    EMERGENCY_SIGNAL,
    GENTLE_ZOOM
}

data class FirstAidVisualAsset(
    val key: String,
    @DrawableRes val drawableRes: Int,
    val badgeLabel: String,
    val contentDescription: String,
    val motionStyle: VisualMotionStyle,
    val motionPhases: List<String>,
    val cropToFill: Boolean = false
)

/**
 * Maps all 10 verified VisualKeys and offline guide IDs to real high-resolution
 * Red Cross–style medical illustrations paired with looping GIF-style motion cues.
 */
object FirstAidVisuals {

    private val assetsByKey: Map<String, FirstAidVisualAsset> = mapOf(
        VisualKeys.BLEEDING_PRESSURE to FirstAidVisualAsset(
            key = VisualKeys.BLEEDING_PRESSURE,
            drawableRes = R.drawable.img_step_bleeding_pressure,
            badgeLabel = "Direct Pressure",
            contentDescription = "Medical illustration showing gloved hands pressing sterile gauze firmly onto a bleeding leg wound",
            motionStyle = VisualMotionStyle.DIRECT_PRESSURE,
            motionPhases = listOf(
                "Place clean gauze directly on wound",
                "Press firmly and hold steady pressure",
                "If soaked, add another pad on top"
            ),
            cropToFill = false
        ),
        VisualKeys.FRACTURE_IMMOBILIZE to FirstAidVisualAsset(
            key = VisualKeys.FRACTURE_IMMOBILIZE,
            drawableRes = R.drawable.img_step_fracture_immobilize,
            badgeLabel = "Immobilize • Do Not Straighten",
            contentDescription = "Medical illustration showing how to cushion and immobilize an injured leg with folded towels without straightening the bone",
            motionStyle = VisualMotionStyle.STABILIZE_BRACE,
            motionPhases = listOf(
                "Keep injured limb completely still",
                "Cushion both sides with folded towels",
                "Do NOT straighten or push bone back"
            ),
            cropToFill = false
        ),
        VisualKeys.STROKE_FAST to FirstAidVisualAsset(
            key = VisualKeys.STROKE_FAST,
            drawableRes = R.drawable.img_visual_stroke_fast_1796804677764,
            badgeLabel = "Stroke F.A.S.T. Check",
            contentDescription = "4-panel stroke F.A.S.T. medical illustration showing Face droop, Arm weakness, Speech check, and Time to call 911",
            motionStyle = VisualMotionStyle.STROKE_FAST_SEQUENCE,
            motionPhases = listOf(
                "F — Check if one side of face droops",
                "A — Check if one arm drifts downward",
                "S — Check for slurred or strange speech",
                "T — Note exact time & call 911 now"
            ),
            cropToFill = false
        ),
        VisualKeys.CPR_COMPRESSIONS to FirstAidVisualAsset(
            key = VisualKeys.CPR_COMPRESSIONS,
            drawableRes = R.drawable.img_visual_airway_cpr_1796804677465,
            badgeLabel = "CPR Chest Compressions",
            contentDescription = "Medical illustration showing kneeling straight-arm hand placement on the center of the chest for CPR compressions",
            motionStyle = VisualMotionStyle.CPR_RHYTHM,
            motionPhases = listOf(
                "Lock elbows • Heel of hand on center chest",
                "Push hard & fast (100–120 beats/min)",
                "Allow full chest recoil after every push"
            ),
            cropToFill = false
        ),
        VisualKeys.CHOKING_AID to FirstAidVisualAsset(
            key = VisualKeys.CHOKING_AID,
            drawableRes = R.drawable.img_step_choking_aid,
            badgeLabel = "Choking First Aid",
            contentDescription = "Medical illustration showing a responder leaning a choking person forward and giving firm open-palm back blows between the shoulder blades",
            motionStyle = VisualMotionStyle.CHOKING_CADENCE,
            motionPhases = listOf(
                "Lean person forward & support chest",
                "Give 5 firm back blows between blades",
                "Alternate with 5 inward-upward thrusts"
            ),
            cropToFill = false
        ),
        VisualKeys.RECOVERY_POSITION to FirstAidVisualAsset(
            key = VisualKeys.RECOVERY_POSITION,
            drawableRes = R.drawable.img_step_recovery_position,
            badgeLabel = "Recovery Side Position",
            contentDescription = "Medical illustration showing a breathing person placed safely on their side with bent upper knee and head supported to keep the airway open",
            motionStyle = VisualMotionStyle.RECOVERY_AIRWAY,
            motionPhases = listOf(
                "Gently roll breathing person onto side",
                "Bend top knee forward to keep stable",
                "Rest cheek on hand to keep airway clear"
            ),
            cropToFill = false
        ),
        VisualKeys.BURN_COOLING to FirstAidVisualAsset(
            key = VisualKeys.BURN_COOLING,
            drawableRes = R.drawable.img_step_burn_cooling,
            badgeLabel = "Cool Running Water (20 min)",
            contentDescription = "Medical illustration showing a burned forearm held gently under cool running tap water in a sink",
            motionStyle = VisualMotionStyle.COOL_WATER_FLOW,
            motionPhases = listOf(
                "Hold burn under gentle cool tap water",
                "Cool continuously for at least 20 minutes",
                "Never apply ice, butter, or toothpaste"
            ),
            cropToFill = false
        ),
        VisualKeys.HEAT_COOLING to FirstAidVisualAsset(
            key = VisualKeys.HEAT_COOLING,
            drawableRes = R.drawable.img_step_heat_cooling,
            badgeLabel = "Shade & Active Cooling",
            contentDescription = "Medical illustration showing a person resting in shade while a helper applies a cool damp cloth and fans them",
            motionStyle = VisualMotionStyle.HEAT_BREEZE_COOLING,
            motionPhases = listOf(
                "Move out of heat into cool shade",
                "Place cool damp cloths on neck & head",
                "Fan continuously • Sip water if alert"
            ),
            cropToFill = false
        ),
        VisualKeys.SCENE_SAFETY_911 to FirstAidVisualAsset(
            key = VisualKeys.SCENE_SAFETY_911,
            drawableRes = R.drawable.img_step_scene_safety_911,
            badgeLabel = "Scene Safety & Call 911",
            contentDescription = "Medical illustration showing a responder kneeling safely beside an injured person while calling 911 on speakerphone",
            motionStyle = VisualMotionStyle.EMERGENCY_SIGNAL,
            motionPhases = listOf(
                "Check surroundings for hazards first",
                "Call 911 immediately on speakerphone",
                "Stay with the person & monitor breathing"
            ),
            cropToFill = false
        ),
        VisualKeys.FIRST_AID_KIT to FirstAidVisualAsset(
            key = VisualKeys.FIRST_AID_KIT,
            drawableRes = R.drawable.img_emergency_kit_1796559767063,
            badgeLabel = "First-Aid Supplies",
            contentDescription = "Prepared household first-aid kit and emergency readiness supplies",
            motionStyle = VisualMotionStyle.GENTLE_ZOOM,
            motionPhases = listOf(
                "Keep sterile gauze, gloves & tape ready",
                "Check expiry dates every 6 months",
                "Store kit in a dry, easy-to-reach spot"
            ),
            cropToFill = true
        )
    )

    fun assetForKey(visualKey: String): FirstAidVisualAsset {
        val normalized = VisualKeys.normalize(visualKey)
        return assetsByKey[normalized] ?: assetsByKey.getValue(VisualKeys.SCENE_SAFETY_911)
    }

    fun assetForGuideId(guideId: String): FirstAidVisualAsset {
        val key = when (guideId) {
            "severe_bleeding" -> VisualKeys.BLEEDING_PRESSURE
            "burns" -> VisualKeys.BURN_COOLING
            "choking" -> VisualKeys.CHOKING_AID
            "cpr_cardiac" -> VisualKeys.CPR_COMPRESSIONS
            "sprains_strains", "suspected_fractures" -> VisualKeys.FRACTURE_IMMOBILIZE
            "fainting", "seizures" -> VisualKeys.RECOVERY_POSITION
            "heat_illness" -> VisualKeys.HEAT_COOLING
            "nosebleeds" -> VisualKeys.SCENE_SAFETY_911
            else -> VisualKeys.FIRST_AID_KIT
        }
        return assetForKey(key)
    }
}
