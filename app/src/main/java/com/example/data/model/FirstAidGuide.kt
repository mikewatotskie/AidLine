package com.example.data.model

data class GuideStep(
    val number: String,
    val title: String,
    val description: String
)

data class FirstAidGuide(
    val id: String,
    val title: String,
    val category: String, // "Injury" or "Medical"
    val shortSummary: String,
    val intro: String,
    val readTimeMinutes: Int,
    val safetyNoticeTitle: String,
    val safetyNoticeBody: String,
    val steps: List<GuideStep>,
    val escalateSigns: List<String>,
    val sourceOrganization: String,
    val sourceTitle: String,
    val reviewDate: String,
    val verificationNote: String
)

object FirstAidCatalog {
    val guides: List<FirstAidGuide> = listOf(
        FirstAidGuide(
            id = "severe_bleeding",
            title = "Severe bleeding",
            category = "Injury",
            shortSummary = "Recognition, immediate priorities, and emergency escalation.",
            intro = "A quick reference for recognizing serious bleeding and accessing urgent help.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Check scene safety first",
            safetyNoticeBody = "If bleeding is severe, spurting, or does not slow with firm pressure, call 911 or seek urgent medical help. Do not delay emergency care to read this guide.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Protect yourself and the injured person",
                    description = "Check that the area is safe. Put on disposable gloves or use a clean barrier when available to avoid direct contact with blood."
                ),
                GuideStep(
                    number = "02",
                    title = "Apply firm, direct pressure",
                    description = "Place a sterile gauze pad or clean cloth directly over the wound and press firmly with steady pressure. If blood soaks through, add another pad on top without removing the first."
                ),
                GuideStep(
                    number = "03",
                    title = "Call for emergency help early",
                    description = "Have someone call 911 or local emergency services immediately if bleeding is heavy, comes from a deep wound, or the person feels dizzy, pale, or faint."
                ),
                GuideStep(
                    number = "04",
                    title = "Monitor and keep the person still",
                    description = "Help the person lie down calmly, keep them warm, and continue firm pressure until professional emergency responders take over."
                )
            ),
            escalateSigns = listOf(
                "Bleeding does not stop after 10 minutes of continuous firm pressure",
                "Signs of shock such as pale clammy skin, confusion, or rapid shallow breathing",
                "Embedded object in the wound or suspected internal bleeding"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "International First Aid, Resuscitation, and Education Guidelines (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized Red Cross first-aid principles. Always follow local emergency dispatcher instructions and verify updates against official Philippine Red Cross training."
        ),
        FirstAidGuide(
            id = "burns",
            title = "Burns",
            category = "Injury",
            shortSummary = "Initial response, cooling protection, and warning signs.",
            intro = "Immediate first-aid steps to cool minor thermal burns and recognize when urgent hospital care is needed.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Stop the burning process safely",
            safetyNoticeBody = "Move away from heat, flames, chemicals, or electrical sources only when safe. Call 911 for deep, large, facial, airway, chemical, or electrical burns.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Cool the burn with cool running water",
                    description = "Hold the burned area under cool (not ice-cold) running water for at least 20 minutes as soon as possible. Never apply ice, toothpaste, butter, or oils."
                ),
                GuideStep(
                    number = "02",
                    title = "Remove tight items gently",
                    description = "Before swelling starts, carefully remove rings, watches, or loose clothing near the burn. Do not peel off fabric stuck to burned skin."
                ),
                GuideStep(
                    number = "03",
                    title = "Cover loosely with a clean non-stick dressing",
                    description = "Once cooled, cover the burn loosely with sterile non-stick gauze or clean plastic wrap to protect it from infection. Do not pop blisters."
                ),
                GuideStep(
                    number = "04",
                    title = "Monitor and seek medical evaluation",
                    description = "Seek urgent medical care if the burn is larger than the person's palm, affects the face, hands, feet, joints, or groin, or causes severe pain or breathing trouble."
                )
            ),
            escalateSigns = listOf(
                "Burns involving the face, airway, hands, feet, or major joints",
                "White, charred, or leathery skin indicating a deep burn",
                "Electrical or chemical burn exposure"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "International First Aid, Resuscitation, and Education Guidelines (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized Red Cross first-aid principles. Do not apply home remedies to burns; seek medical care for serious injuries."
        ),
        FirstAidGuide(
            id = "choking",
            title = "Choking",
            category = "Medical",
            shortSummary = "Airway emergency recognition and urgent escalation.",
            intro = "How to recognize mild versus severe airway obstruction and respond quickly while calling for emergency support.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Severe choking is a life-threatening emergency",
            safetyNoticeBody = "If the person cannot speak, cough forcefully, or breathe, call 911 immediately and begin recognized choking first aid without delay.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Assess whether the person can cough or speak",
                    description = "Ask 'Are you choking?' If the person can still cough forcefully, encourage them to keep coughing and stay close without hitting their back."
                ),
                GuideStep(
                    number = "02",
                    title = "Alert emergency services for severe obstruction",
                    description = "If the person is silent, clutching their throat, or unable to breathe, have someone call 911 immediately and put the dispatcher on speakerphone."
                ),
                GuideStep(
                    number = "03",
                    title = "Deliver back blows and abdominal thrusts if trained",
                    description = "For a responsive adult or child over 1 year, alternate 5 firm back blows between the shoulder blades and 5 inward-and-upward abdominal thrusts (chest thrusts for pregnant or larger individuals)."
                ),
                GuideStep(
                    number = "04",
                    title = "Prepare for CPR if the person becomes unresponsive",
                    description = "Lower the person safely to the floor, confirm 911 has been called, and follow dispatcher-guided CPR if they stop breathing normally."
                )
            ),
            escalateSigns = listOf(
                "Inability to breathe, speak, or make sound",
                "Blue or gray lips or fingernails",
                "Person becomes unresponsive or collapses"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "International First Aid, Resuscitation, and Education Guidelines (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference only. Infants under 1 year require specialized infant back blows and chest thrusts; certified hands-on training is strongly recommended."
        ),
        FirstAidGuide(
            id = "cpr_cardiac",
            title = "CPR and cardiac emergency",
            category = "Medical",
            shortSummary = "Emergency response overview and dispatcher guidance.",
            intro = "Essential immediate steps when someone collapses, is unresponsive, and is not breathing normally.",
            readTimeMinutes = 4,
            safetyNoticeTitle = "Call 911 immediately on speakerphone",
            safetyNoticeBody = "Every minute counts in cardiac arrest. Call 911, request an Automated External Defibrillator (AED) if available, and follow dispatcher instructions.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Ensure scene safety and check responsiveness",
                    description = "Tap the person's shoulders firmly and shout to check for a response. Look for normal breathing for no more than 10 seconds (occasional gasps are not normal breathing)."
                ),
                GuideStep(
                    number = "02",
                    title = "Call 911 and send for an AED",
                    description = "Have a bystander call 911 and retrieve the nearest AED immediately. If alone, call 911 on speakerphone right away."
                ),
                GuideStep(
                    number = "03",
                    title = "Start hard, fast chest compressions",
                    description = "Place the heel of one hand on the center of the chest with the other hand on top. Push hard (about 5 to 6 cm deep for adults) and fast (100 to 120 compressions per minute), letting the chest fully recoil."
                ),
                GuideStep(
                    number = "04",
                    title = "Use an AED as soon as it arrives",
                    description = "Turn on the AED, attach the pads to the bare dry chest as pictured, and follow its voice prompts. Continue CPR until EMS takes over or the person shows clear signs of life."
                )
            ),
            escalateSigns = listOf(
                "Person is unresponsive and not breathing normally",
                "Sudden chest pain, pressure, sweating, or shortness of breath",
                "Collapse during physical activity or rest"
            ),
            sourceOrganization = "IFRC / AHA Basic Life Support Principles",
            sourceTitle = "CPR and Cardiac Arrest Reference Overview (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "This overview supports recall only and does not replace certified Philippine Red Cross or AHA CPR/AED training."
        ),
        FirstAidGuide(
            id = "sprains_strains",
            title = "Sprains and strains",
            category = "Injury",
            shortSummary = "Supportive care overview and assessment signs.",
            intro = "Supportive care for minor joint twists or muscle pulls, and signs that suggest a fracture or serious injury.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Rule out severe trauma or fracture",
            safetyNoticeBody = "If the limb looks visibly deformed, the person cannot bear any weight, or there is numbness or severe swelling, seek prompt medical evaluation.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Rest and protect the injured area",
                    description = "Have the person stop activity immediately and avoid putting weight on or moving the injured joint or muscle."
                ),
                GuideStep(
                    number = "02",
                    title = "Apply a wrapped cold pack",
                    description = "Place a cold pack or ice wrapped in a clean cloth over the injury for 15 to 20 minutes at a time to reduce pain and swelling. Do not place ice directly on bare skin."
                ),
                GuideStep(
                    number = "03",
                    title = "Support gently without cutting off circulation",
                    description = "If comfortable, wrap gently with an elastic bandage from below the injury upward. Check regularly that fingers or toes stay warm and normal in color."
                ),
                GuideStep(
                    number = "04",
                    title = "Elevate and monitor symptoms",
                    description = "Prop the limb on pillows if painless. Seek medical assessment if pain worsens, bruising spreads rapidly, or mobility does not improve."
                )
            ),
            escalateSigns = listOf(
                "Visible deformity, grating sound, or open wound near the joint",
                "Cold, pale, blue, or numb toes or fingers below the injury",
                "Inability to take steps or move the joint after rest"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "Musculoskeletal First Aid Overview (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized first-aid guidelines. Only a clinician with imaging can confirm whether a bone is fractured."
        ),
        FirstAidGuide(
            id = "nosebleeds",
            title = "Nosebleeds",
            category = "Injury",
            shortSummary = "Basic response and when to seek medical care.",
            intro = "Safe positioning and steady pressure steps to stop a common nosebleed without causing blood to run down the throat.",
            readTimeMinutes = 2,
            safetyNoticeTitle = "Watch for head trauma or heavy blood loss",
            safetyNoticeBody = "Seek urgent medical help if the nosebleed followed a head injury, involves breathing difficulty, or continues longer than 20 minutes.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Sit upright and lean slightly forward",
                    description = "Have the person sit up and lean forward so blood drains out of the nose rather than down the back of the throat, which can cause gagging or vomiting."
                ),
                GuideStep(
                    number = "02",
                    title = "Pinch the soft part of the nose",
                    description = "Use thumb and index finger to pinch the soft lower nostrils firmly shut against the septum. Have the person breathe calmly through their mouth."
                ),
                GuideStep(
                    number = "03",
                    title = "Hold steady pressure for 10 to 15 minutes",
                    description = "Maintain continuous pressure without letting go to peek too early. If bleeding continues, repeat for another 10 minutes."
                ),
                GuideStep(
                    number = "04",
                    title = "Rest and avoid blowing the nose",
                    description = "After bleeding stops, rest quietly and avoid blowing, picking, or heavy lifting for several hours. Seek medical care if bleeding lasts over 20 minutes."
                )
            ),
            escalateSigns = listOf(
                "Bleeding continues after 20 minutes of firm direct pinching",
                "Nosebleed occurred after a fall, blow to the head, or facial fracture",
                "Dizziness, faintness, or heavy swallowing of blood"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "International First Aid Guidelines — Nosebleeds (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized Red Cross principles. Do not tilt the head backward during a nosebleed."
        ),
        FirstAidGuide(
            id = "fainting",
            title = "Fainting",
            category = "Medical",
            shortSummary = "Protect from injury and recognize emergency signs.",
            intro = "How to support someone who feels lightheaded or briefly loses consciousness, and when to treat it as an emergency.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Call 911 if the person does not wake quickly",
            safetyNoticeBody = "If the person stays unresponsive for more than a minute, has chest pain, trouble breathing, or was injured in the fall, call 911 immediately.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Help the person lie flat safely",
                    description = "If someone feels faint, assist them to lie flat on their back in a cool, ventilated space. Check that the area around them is clear of hazards."
                ),
                GuideStep(
                    number = "02",
                    title = "Check breathing and loosen tight clothing",
                    description = "Confirm normal breathing and loosen tight collars, belts, or scarves. If there is no suspected injury, gently elevate the legs about 30 cm."
                ),
                GuideStep(
                    number = "03",
                    title = "Place in recovery position if vomiting or drowsy",
                    description = "If the person is breathing normally but remains drowsy or feels nauseated, gently roll them onto their side to keep the airway clear."
                ),
                GuideStep(
                    number = "04",
                    title = "Recover slowly and evaluate warning signs",
                    description = "Once alert, let them rest for several minutes before sitting up slowly. Do not give food or drink until fully awake and able to swallow safely."
                )
            ),
            escalateSigns = listOf(
                "Unresponsive for more than 1 minute or not breathing normally",
                "Fainting during exercise, pregnancy, or accompanied by chest pain or palpitations",
                "Head injury sustained during the fall"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "International First Aid Guidelines — Syncope & Fainting (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized first-aid guidelines. Recurring fainting requires professional medical evaluation."
        ),
        FirstAidGuide(
            id = "seizures",
            title = "Seizures",
            category = "Medical",
            shortSummary = "Safety precautions and urgent help guidance.",
            intro = "Safe, calm steps to protect someone during a convulsive seizure and know exactly when to call emergency services.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Never restrain or put anything in the mouth",
            safetyNoticeBody = "Call 911 if the seizure lasts longer than 5 minutes, repeats without full recovery, occurs in water, involves injury, or is the person's first known seizure.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Stay calm and time the seizure",
                    description = "Note the exact start time. Clear hard, sharp, or hot objects away from the person so they do not strike anything."
                ),
                GuideStep(
                    number = "02",
                    title = "Cushion the head and protect privacy",
                    description = "Place a folded jacket, towel, or soft pillow beneath their head. Do not hold them down or force objects between their teeth."
                ),
                GuideStep(
                    number = "03",
                    title = "Turn onto their side once shaking stops",
                    description = "After movements stop, gently roll the person into the recovery position to help keep the airway clear and check that breathing returns to normal."
                ),
                GuideStep(
                    number = "04",
                    title = "Stay with them until fully alert",
                    description = "Speak calmly and reassure them as confusion fades. Call 911 immediately if breathing does not normalize or the seizure lasted over 5 minutes."
                )
            ),
            escalateSigns = listOf(
                "Seizure lasts longer than 5 minutes or a second seizure follows immediately",
                "Person has difficulty breathing after the seizure stops",
                "First-time seizure, pregnancy, diabetes, or injury during the event"
            ),
            sourceOrganization = "IFRC / WHO Epilepsy First Aid Principles",
            sourceTitle = "Seizure First Aid Reference Overview (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized international seizure first-aid guidance. Never put fingers, spoons, or cloth in a person's mouth."
        ),
        FirstAidGuide(
            id = "heat_illness",
            title = "Heat-related illness",
            category = "Medical",
            shortSummary = "Recognize heat illness and escalation signs.",
            intro = "Recognizing heat exhaustion versus life-threatening heat stroke — especially critical during humid Philippine heat waves.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Heat stroke is a medical emergency",
            safetyNoticeBody = "If the person has confusion, slurred speech, fainting, seizure, or very hot skin, call 911 immediately and begin rapid cooling right away.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Move to shade or air-conditioned shelter",
                    description = "Stop all physical activity immediately and move the person out of direct sun into the coolest nearby shaded or ventilated area."
                ),
                GuideStep(
                    number = "02",
                    title = "Cool the body actively",
                    description = "Loosen or remove excess outer clothing. Apply cool wet cloths or splash cool water over the skin, especially neck, armpits, and groin, and fan continuously."
                ),
                GuideStep(
                    number = "03",
                    title = "Offer small sips of cool water only if fully alert",
                    description = "If the person is completely awake, oriented, and not vomiting, give slow sips of cool water or oral rehydration solution. Never give fluids to someone confused or drowsy."
                ),
                GuideStep(
                    number = "04",
                    title = "Escalate rapidly if symptoms worsen",
                    description = "If symptoms do not improve within 30 minutes, vomiting begins, or mental status changes at all, call 911 or transport urgently to emergency care."
                )
            ),
            escalateSigns = listOf(
                "Confusion, agitation, slurred speech, or loss of consciousness",
                "Very high body temperature or hot flushed skin",
                "Persistent vomiting or inability to keep fluids down"
            ),
            sourceOrganization = "IFRC / Philippine DOH Heat Safety Principles",
            sourceTitle = "Heat Exhaustion & Heat Stroke First Aid Overview (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference tailored for tropical heat preparedness. Always escalate immediately if confusion or collapse occurs."
        ),
        FirstAidGuide(
            id = "suspected_fractures",
            title = "Suspected fractures",
            category = "Injury",
            shortSummary = "Support and avoid unnecessary movement.",
            intro = "How to keep a suspected broken bone steady, reduce pain, and avoid causing further injury while waiting for medical care.",
            readTimeMinutes = 3,
            safetyNoticeTitle = "Do not try to realign or push a bone back in",
            safetyNoticeBody = "Call 911 immediately for suspected neck, spine, hip, pelvis, or thigh fractures, or if bone is visible through the skin.",
            steps = listOf(
                GuideStep(
                    number = "01",
                    title = "Keep the person still and check safety",
                    description = "Encourage the injured person not to move the affected limb. If a neck or back injury is suspected, keep the head and neck completely still until EMS arrives."
                ),
                GuideStep(
                    number = "02",
                    title = "Control any bleeding gently",
                    description = "If there is an open wound, cover it with a clean sterile dressing and apply gentle pressure around — not directly onto — any protruding bone."
                ),
                GuideStep(
                    number = "03",
                    title = "Support the limb in the position found",
                    description = "Use folded blankets, pillows, or soft padding around the limb to prevent movement. Do not attempt to straighten a bent or deformed limb."
                ),
                GuideStep(
                    number = "04",
                    title = "Monitor circulation and seek urgent care",
                    description = "Apply a wrapped cold pack gently near the swelling if tolerated, keep the person warm to prevent shock, and arrange prompt emergency transport."
                )
            ),
            escalateSigns = listOf(
                "Open fracture with visible bone or heavy bleeding",
                "Suspected head, neck, spine, chest, or pelvis fracture",
                "Limb below the injury feels cold, numb, or turns pale or blue"
            ),
            sourceOrganization = "IFRC / Red Cross Reference Framework",
            sourceTitle = "Fracture Stabilization First Aid Overview (Educational Summary)",
            reviewDate = "2025-11",
            verificationNote = "Educational reference aligned with recognized Red Cross principles. Professional X-ray evaluation is required for suspected fractures."
        )
    )

    fun findById(id: String): FirstAidGuide? = guides.firstOrNull { it.id == id }
}
