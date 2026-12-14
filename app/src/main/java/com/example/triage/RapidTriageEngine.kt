package com.example.triage

enum class TriagePriority(val label: String, val shortBadge: String) {
    RED(label = "IMMEDIATE EMERGENCY", shortBadge = "PRIORITY RED • CALL 911"),
    AMBER(label = "URGENT CARE NEEDED", shortBadge = "PRIORITY AMBER • URGENT"),
    GREEN(label = "FIRST-AID SELF-CARE", shortBadge = "PRIORITY GREEN • MONITOR")
}

enum class TriageOptionTone {
    CRITICAL,
    URGENT,
    STANDARD
}

data class TriageOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val nextNodeId: String,
    val tone: TriageOptionTone = TriageOptionTone.STANDARD
)

sealed class TriageNode {
    abstract val id: String

    data class Question(
        override val id: String,
        val stepBadge: String,
        val categoryTag: String,
        val prompt: String,
        val helperText: String,
        val options: List<TriageOption>
    ) : TriageNode()

    data class Outcome(
        override val id: String,
        val priority: TriagePriority,
        val headline: String,
        val summary: String,
        val immediateSteps: List<String>,
        val primaryGuideId: String,
        val primaryGuideLabel: String,
        val recommendCpr: Boolean = false,
        val recommendCall911: Boolean = false,
        val sosReasonPreset: String
    ) : TriageNode()
}

/**
 * 100% offline deterministic Rapid Triage Decision Tree.
 * Guides bystanders in 2–3 taps from initial responsiveness check to a clinically prioritized
 * action card (RED / AMBER / GREEN) linked directly to 911, CPR Pacer, GPS SOS, or offline guides.
 */
object RapidTriageGraph {
    const val ROOT_NODE_ID = "q_responsive"

    private val nodesMap: Map<String, TriageNode> = listOf(
        // Step 1 — Root Responsiveness Check
        TriageNode.Question(
            id = ROOT_NODE_ID,
            stepBadge = "CHECK 1 OF 3",
            categoryTag = "PRIMARY ASSESSMENT",
            prompt = "Is the person awake and responding to you?",
            helperText = "Tap their shoulders firmly and shout: \"Are you okay?\" Make sure the scene is safe first.",
            options = listOf(
                TriageOption(
                    id = "opt_unresponsive",
                    label = "No — Unresponsive or unconscious",
                    subtitle = "Does not wake up, speak, or move when tapped",
                    nextNodeId = "q_breathing",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_responsive",
                    label = "Yes — Awake and responding",
                    subtitle = "Can open eyes, speak, cough, or react to pain",
                    nextNodeId = "q_primary_issue",
                    tone = TriageOptionTone.STANDARD
                )
            )
        ),

        // Branch A — Unresponsive -> Breathing Check
        TriageNode.Question(
            id = "q_breathing",
            stepBadge = "CHECK 2 OF 2",
            categoryTag = "AIRWAY & BREATHING",
            prompt = "Are they breathing normally?",
            helperText = "Look at the chest for 5–10 seconds. Occasional noisy gasps are NOT normal breathing.",
            options = listOf(
                TriageOption(
                    id = "opt_not_breathing",
                    label = "No — Not breathing or only gasping",
                    subtitle = "Chest is not rising steadily every few seconds",
                    nextNodeId = "out_cardiac_cpr",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_breathing_ok",
                    label = "Yes — Breathing steadily",
                    subtitle = "Regular chest rise and fall, but still unconscious",
                    nextNodeId = "out_unresponsive_breathing",
                    tone = TriageOptionTone.URGENT
                )
            )
        ),

        // Branch B — Responsive -> Main Symptom Category
        TriageNode.Question(
            id = "q_primary_issue",
            stepBadge = "CHECK 2 OF 3",
            categoryTag = "SYMPTOM TRIAGE",
            prompt = "What is the most urgent problem right now?",
            helperText = "Pick the single biggest threat first. You can re-run triage for secondary injuries afterward.",
            options = listOf(
                TriageOption(
                    id = "opt_bleeding",
                    label = "Bleeding or nosebleed",
                    subtitle = "Cut, deep wound, trauma bleeding, or nosebleed",
                    nextNodeId = "q_bleeding_severity",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_choking",
                    label = "Choking or blocked airway",
                    subtitle = "Grabbing throat, gagging, or struggling to breathe",
                    nextNodeId = "q_choking_severity",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_neuro_cardiac",
                    label = "Chest pain, stroke signs, or seizure",
                    subtitle = "Crushing chest pain, face droop, slurred speech, convulsions",
                    nextNodeId = "q_neuro_cardiac",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_burn",
                    label = "Burn or hot liquid scald",
                    subtitle = "Fire, boiling water, steam, chemical, or electric burn",
                    nextNodeId = "q_burn_severity",
                    tone = TriageOptionTone.URGENT
                ),
                TriageOption(
                    id = "opt_limb",
                    label = "Fall, broken bone, or sprain",
                    subtitle = "Swollen joint, unable to walk, or misaligned limb",
                    nextNodeId = "q_limb_severity",
                    tone = TriageOptionTone.URGENT
                ),
                TriageOption(
                    id = "opt_heat_faint",
                    label = "Heat illness, dizziness, or fainting",
                    subtitle = "Overheated, pale/sweaty, weak, or briefly passed out",
                    nextNodeId = "q_heat_faint",
                    tone = TriageOptionTone.STANDARD
                )
            )
        ),

        // Follow-up: Bleeding
        TriageNode.Question(
            id = "q_bleeding_severity",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "BLEEDING CHECK",
            prompt = "How severe is the bleeding?",
            helperText = "Check whether blood is spurting, pooling rapidly, or soaking through cloths.",
            options = listOf(
                TriageOption(
                    id = "opt_bleed_severe",
                    label = "Heavy, spurting, or won't stop",
                    subtitle = "Soaking dressings, deep wound, or person feels faint",
                    nextNodeId = "out_bleeding_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_bleed_nose",
                    label = "Active nosebleed",
                    subtitle = "Bleeding from one or both nostrils without head trauma",
                    nextNodeId = "out_nosebleed_green",
                    tone = TriageOptionTone.STANDARD
                ),
                TriageOption(
                    id = "opt_bleed_moderate",
                    label = "Moderate cut — slows with pressure",
                    subtitle = "Steady oozing that may still need stitches or cleaning",
                    nextNodeId = "out_bleeding_amber",
                    tone = TriageOptionTone.URGENT
                )
            )
        ),

        // Follow-up: Choking
        TriageNode.Question(
            id = "q_choking_severity",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "AIRWAY CHECK",
            prompt = "Can the person cough forcefully or speak?",
            helperText = "Silent choking or weak wheezing means the airway is completely blocked.",
            options = listOf(
                TriageOption(
                    id = "opt_choke_severe",
                    label = "No — Silent, weak cough, or turning blue",
                    subtitle = "Cannot speak, breathe, or clear the object",
                    nextNodeId = "out_choking_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_choke_mild",
                    label = "Yes — Coughing forcefully and breathing",
                    subtitle = "Air is still moving past the obstruction",
                    nextNodeId = "out_choking_amber",
                    tone = TriageOptionTone.URGENT
                )
            )
        ),

        // Follow-up: Chest Pain / Stroke / Seizure
        TriageNode.Question(
            id = "q_neuro_cardiac",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "HEART & BRAIN CHECK",
            prompt = "Which warning signs are happening?",
            helperText = "All three conditions are time-critical — early 911 dispatch saves lives.",
            options = listOf(
                TriageOption(
                    id = "opt_chest_pain",
                    label = "Chest pressure, pain, or shortness of breath",
                    subtitle = "May spread to arm, jaw, neck, or back with cold sweat",
                    nextNodeId = "out_chest_pain_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_stroke",
                    label = "Face drooping, arm weakness, or slurred speech",
                    subtitle = "Sudden FAST stroke signs or severe confusion",
                    nextNodeId = "out_stroke_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_seizure",
                    label = "Active seizure or recovering from shaking",
                    subtitle = "Stiffening, jerking movements, or post-seizure drowsiness",
                    nextNodeId = "out_seizure_red",
                    tone = TriageOptionTone.CRITICAL
                )
            )
        ),

        // Follow-up: Burns
        TriageNode.Question(
            id = "q_burn_severity",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "BURN CHECK",
            prompt = "Does the burn have any high-risk danger signs?",
            helperText = "Check size (larger than the person's palm), depth, location, and cause.",
            options = listOf(
                TriageOption(
                    id = "opt_burn_major",
                    label = "Yes — Large, deep, face/hands, chemical, or electrical",
                    subtitle = "Blistered over large area, white/charred skin, or inhaled smoke",
                    nextNodeId = "out_burn_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_burn_minor",
                    label = "No — Small red or minor kitchen scald",
                    subtitle = "Smaller than a palm on arm or leg, intact or minor blister",
                    nextNodeId = "out_burn_green",
                    tone = TriageOptionTone.STANDARD
                )
            )
        ),

        // Follow-up: Broken Bone / Sprain
        TriageNode.Question(
            id = "q_limb_severity",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "MUSCULOSKELETAL CHECK",
            prompt = "Is the limb misaligned, or was the head/neck/back hit?",
            helperText = "Never try to push or straighten a bent limb back into place.",
            options = listOf(
                TriageOption(
                    id = "opt_limb_fracture",
                    label = "Yes — Deformed limb, open wound, or head/spine hit",
                    subtitle = "Severe pain, inability to move, numbness, or heavy fall",
                    nextNodeId = "out_fracture_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_limb_sprain",
                    label = "No — Swollen ankle or wrist after a twist",
                    subtitle = "No visible deformity, skin intact, mild-to-moderate pain",
                    nextNodeId = "out_sprain_green",
                    tone = TriageOptionTone.STANDARD
                )
            )
        ),

        // Follow-up: Heat / Fainting
        TriageNode.Question(
            id = "q_heat_faint",
            stepBadge = "CHECK 3 OF 3",
            categoryTag = "HEAT & CIRCULATION",
            prompt = "Are they confused, vomiting, or hot with stopped sweating?",
            helperText = "Confusion or collapse in high heat signals life-threatening heat stroke.",
            options = listOf(
                TriageOption(
                    id = "opt_heat_stroke",
                    label = "Yes — Confused, very hot, or fainted repeatedly",
                    subtitle = "Slurred speech, hot flushed skin, or won't stay alert",
                    nextNodeId = "out_heat_stroke_red",
                    tone = TriageOptionTone.CRITICAL
                ),
                TriageOption(
                    id = "opt_heat_exhaustion",
                    label = "No — Dizzy, sweating heavily, or brief faint recovered",
                    subtitle = "Alert now, pale/clammy, thirsty or nauseous",
                    nextNodeId = "out_heat_amber",
                    tone = TriageOptionTone.URGENT
                )
            )
        ),

        // ================= OUTCOME CARDS =================

        TriageNode.Outcome(
            id = "out_cardiac_cpr",
            priority = TriagePriority.RED,
            headline = "Start CPR Immediately & Call 911",
            summary = "Unresponsive with no normal breathing indicates possible cardiac arrest. Every second counts — start chest compressions right now.",
            immediateSteps = listOf(
                "Put 911 on speakerphone and send someone to fetch an AED if nearby.",
                "Place the heel of one hand on the center of the chest, interlock the other hand, and push hard and fast (100–120 BPM, 5–6 cm deep).",
                "Allow full chest recoil between pushes and continue until emergency responders take over."
            ),
            primaryGuideId = "cpr_cardiac",
            primaryGuideLabel = "Open CPR & Cardiac Guide",
            recommendCpr = true,
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — person unresponsive, starting CPR now"
        ),

        TriageNode.Outcome(
            id = "out_unresponsive_breathing",
            priority = TriagePriority.RED,
            headline = "Call 911 & Place in Recovery Position",
            summary = "An unconscious person who is still breathing needs immediate ambulance evaluation and airway protection.",
            immediateSteps = listOf(
                "Call 911 right away and share your GPS location with dispatchers.",
                "If no neck/spine injury is suspected, gently roll them onto their side (recovery position) with head tilted slightly back to keep the airway clear.",
                "Watch breathing continuously — if breathing stops, roll flat and start CPR immediately."
            ),
            primaryGuideId = "fainting",
            primaryGuideLabel = "Open Fainting & Recovery Guide",
            recommendCpr = false,
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — person unconscious but breathing"
        ),

        TriageNode.Outcome(
            id = "out_bleeding_red",
            priority = TriagePriority.RED,
            headline = "Control Severe Bleeding & Call 911",
            summary = "Heavy or uncontrolled bleeding can quickly cause shock. Apply continuous firm direct pressure immediately.",
            immediateSteps = listOf(
                "Press clean cloth or sterile gauze firmly and continuously onto the wound using both hands.",
                "Do NOT remove soaked dressings — stack fresh gauze on top and keep pressing hard.",
                "Call 911, keep the person lying flat and warm, and watch for pale, clammy skin."
            ),
            primaryGuideId = "severe_bleeding",
            primaryGuideLabel = "Open Severe Bleeding Guide",
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — severe bleeding, ambulance needed"
        ),

        TriageNode.Outcome(
            id = "out_bleeding_amber",
            priority = TriagePriority.AMBER,
            headline = "Apply Direct Pressure & Arrange Clinic Care",
            summary = "Bleeding is slowing, but deep or dirty cuts still require professional wound cleaning and possible stitches.",
            immediateSteps = listOf(
                "Hold firm direct pressure with clean gauze for 10 full minutes without peeking.",
                "Once slowed, gently rinse around the wound with clean running water and cover with a sterile bandage.",
                "Visit an urgent care clinic or ER if edges gape open, numbness occurs, or tetanus booster is overdue."
            ),
            primaryGuideId = "severe_bleeding",
            primaryGuideLabel = "Open Bleeding Care Guide",
            recommendCall911 = false,
            sosReasonPreset = "Urgent injury — cut needs clinic care"
        ),

        TriageNode.Outcome(
            id = "out_nosebleed_green",
            priority = TriagePriority.GREEN,
            headline = "Lean Forward & Pinch Soft Nose",
            summary = "Most nosebleeds stop safely within 10–15 minutes with proper forward posture and steady pinching.",
            immediateSteps = listOf(
                "Sit upright and lean slightly forward so blood drains out rather than down the throat.",
                "Pinch the soft lower part of the nose continuously for 10–15 minutes while breathing through the mouth.",
                "Seek urgent care if bleeding continues past 20 minutes or followed a head injury."
            ),
            primaryGuideId = "nosebleeds",
            primaryGuideLabel = "Open Nosebleed Guide",
            recommendCall911 = false,
            sosReasonPreset = "First-aid note — managing persistent nosebleed"
        ),

        TriageNode.Outcome(
            id = "out_choking_red",
            priority = TriagePriority.RED,
            headline = "Act Now — Severe Choking Emergency",
            summary = "A silent or blocked airway is immediately life-threatening. Deliver back blows and abdominal thrusts right away.",
            immediateSteps = listOf(
                "Have someone call 911 while you stand behind and slightly to the side of the choking person.",
                "Give 5 sharp back blows between the shoulder blades, followed by 5 inward-and-upward abdominal thrusts (Heimlich).",
                "Repeat 5-and-5 cycles until the object clears; if they collapse unresponsive, begin CPR immediately."
            ),
            primaryGuideId = "choking",
            primaryGuideLabel = "Open Choking Relief Guide",
            recommendCpr = true,
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — severe choking / blocked airway"
        ),

        TriageNode.Outcome(
            id = "out_choking_amber",
            priority = TriagePriority.AMBER,
            headline = "Encourage Coughing & Stay Ready",
            summary = "A forceful cough is the most effective way to clear a partial blockage. Do not interrupt an effective cough.",
            immediateSteps = listOf(
                "Stay beside the person and encourage them to keep coughing strongly.",
                "Do NOT slap their back or give water while they are actively coughing.",
                "If coughing weakens, becomes silent, or breathing gets harder, switch immediately to 5 back blows & 5 abdominal thrusts and call 911."
            ),
            primaryGuideId = "choking",
            primaryGuideLabel = "Open Choking Guide",
            recommendCall911 = false,
            sosReasonPreset = "Urgent medical alert — monitoring choking incident"
        ),

        TriageNode.Outcome(
            id = "out_chest_pain_red",
            priority = TriagePriority.RED,
            headline = "Call 911 — Possible Cardiac Emergency",
            summary = "Chest pressure, radiating pain, or shortness of breath requires immediate emergency ambulance evaluation.",
            immediateSteps = listOf(
                "Call 911 immediately — do NOT let the person drive themselves to the hospital.",
                "Have them sit upright and rest calmly; loosen tight collars or belts.",
                "Stay beside them — if they collapse and stop breathing normally, launch the CPR Metronome right away."
            ),
            primaryGuideId = "cpr_cardiac",
            primaryGuideLabel = "Open Cardiac Emergency Guide",
            recommendCpr = true,
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — severe chest pain, need ambulance"
        ),

        TriageNode.Outcome(
            id = "out_stroke_red",
            priority = TriagePriority.RED,
            headline = "Call 911 Immediately — Suspected Stroke",
            summary = "Sudden facial droop, arm weakness, or slurred speech are F.A.S.T. stroke signs. Rapid hospital treatment protects brain tissue.",
            immediateSteps = listOf(
                "Call 911 now and note the exact time the person was last seen completely normal.",
                "Keep the person comfortable and slightly elevated on their side if drowsy or nauseous.",
                "Do NOT give food, water, or medicine by mouth in case swallowing is impaired."
            ),
            primaryGuideId = "fainting",
            primaryGuideLabel = "Open Fainting & Airway Guide",
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — suspected stroke signs (FAST), need ambulance"
        ),

        TriageNode.Outcome(
            id = "out_seizure_red",
            priority = TriagePriority.RED,
            headline = "Protect Head, Time Seizure & Call 911",
            summary = "Keep the person safe from surrounding hazards without restraining them, and time how long the seizure lasts.",
            immediateSteps = listOf(
                "Clear nearby sharp or hard objects and cushion their head with a folded jacket or towel.",
                "Do NOT restrain their limbs or put anything inside their mouth.",
                "Call 911 if the seizure lasts over 5 minutes, repeats, causes injury, or is their first seizure; roll onto their side once shaking stops."
            ),
            primaryGuideId = "seizures",
            primaryGuideLabel = "Open Seizure Safety Guide",
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — seizure in progress, need ambulance"
        ),

        TriageNode.Outcome(
            id = "out_burn_red",
            priority = TriagePriority.RED,
            headline = "Major Burn — Cool Gently & Call 911",
            summary = "Large, deep, facial, chemical, or electrical burns require emergency hospital burn care.",
            immediateSteps = listOf(
                "Call 911 immediately. For electrical burns, ensure power is shut off before touching the person.",
                "Cool thermal burns gently with cool (not icy) running water for up to 20 minutes while keeping the rest of the body warm.",
                "Cover loosely with clean cling film or sterile non-stick gauze — NEVER apply ice, butter, toothpaste, or pop blisters."
            ),
            primaryGuideId = "burns",
            primaryGuideLabel = "Open Burns & Scalds Guide",
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — major burn injury, ambulance needed"
        ),

        TriageNode.Outcome(
            id = "out_burn_green",
            priority = TriagePriority.GREEN,
            headline = "Cool Minor Burn Under Running Water",
            summary = "Prompt 20-minute cooling limits tissue damage and eases pain for small, superficial burns.",
            immediateSteps = listOf(
                "Hold the burned area under cool running tap water for a full 20 minutes.",
                "Remove rings or tight watches near the burn before swelling starts.",
                "Cover loosely with clean non-stick sterile gauze; avoid toothpaste, oil, butter, or ice."
            ),
            primaryGuideId = "burns",
            primaryGuideLabel = "Open Burns Care Guide",
            recommendCall911 = false,
            sosReasonPreset = "First-aid update — treating minor burn"
        ),

        TriageNode.Outcome(
            id = "out_fracture_red",
            priority = TriagePriority.RED,
            headline = "Immobilize As Found & Call 911",
            summary = "A deformed limb, open fracture, or head/neck/spine impact needs professional immobilization and ambulance transport.",
            immediateSteps = listOf(
                "Keep the person completely still — do NOT straighten a bent limb or move someone with suspected neck/back injury.",
                "Support the injured limb gently with folded towels or pillows on both sides to prevent movement.",
                "Control any bleeding around the injury gently without pressing directly on exposed bone, and call 911."
            ),
            primaryGuideId = "suspected_fractures",
            primaryGuideLabel = "Open Suspected Fractures Guide",
            recommendCall911 = true,
            sosReasonPreset = "Road accident / trauma — suspected fracture, ambulance needed"
        ),

        TriageNode.Outcome(
            id = "out_sprain_green",
            priority = TriagePriority.GREEN,
            headline = "Rest, Ice & Support the Injured Joint",
            summary = "Mild twists without deformity respond well to protective rest and cold compresses while watching for fracture signs.",
            immediateSteps = listOf(
                "Rest the joint and avoid putting weight on it.",
                "Apply a cloth-wrapped cold pack for 15–20 minutes every few hours to reduce swelling.",
                "Seek clinic X-ray if pain worsens, bruising spreads rapidly, or you still cannot bear weight."
            ),
            primaryGuideId = "sprains_strains",
            primaryGuideLabel = "Open Sprains & Strains Guide",
            recommendCall911 = false,
            sosReasonPreset = "Urgent pickup needed — ankle/wrist sprain"
        ),

        TriageNode.Outcome(
            id = "out_heat_stroke_red",
            priority = TriagePriority.RED,
            headline = "Heat Stroke Emergency — Rapid Cooling & 911",
            summary = "Confusion or collapse in extreme heat is a life-threatening emergency requiring immediate aggressive cooling.",
            immediateSteps = listOf(
                "Call 911 immediately and move the person into shade or air conditioning.",
                "Cool them rapidly with cold wet cloths, cool water dousing, and fanning — place cold packs at neck, armpits, and groin.",
                "Do NOT force fluids if they are confused, vomiting, or drowsy."
            ),
            primaryGuideId = "heat_illness",
            primaryGuideLabel = "Open Heat Illness Guide",
            recommendCall911 = true,
            sosReasonPreset = "Medical emergency — suspected heat stroke, need ambulance"
        ),

        TriageNode.Outcome(
            id = "out_heat_amber",
            priority = TriagePriority.AMBER,
            headline = "Move to Shade, Cool Down & Hydrate",
            summary = "Heat exhaustion and brief fainting recover quickly with cooling and rest, but must be watched closely for worsening.",
            immediateSteps = listOf(
                "Move to a cool shaded spot, loosen heavy clothing, and have them lie down with legs slightly elevated.",
                "Give small sips of cool water or oral rehydration solution if fully alert and not vomiting.",
                "Call 911 immediately if confusion, vomiting, chest pain, or repeated fainting appears."
            ),
            primaryGuideId = "heat_illness",
            primaryGuideLabel = "Open Heat Illness Guide",
            recommendCall911 = false,
            sosReasonPreset = "Urgent help needed — heat exhaustion / fainting"
        )
    ).associateBy { it.id }

    val allNodes: Collection<TriageNode> get() = nodesMap.values
    val allOutcomes: List<TriageNode.Outcome> get() = nodesMap.values.filterIsInstance<TriageNode.Outcome>()

    fun nodeById(id: String): TriageNode = nodesMap[id] ?: nodesMap.getValue(ROOT_NODE_ID)
}
