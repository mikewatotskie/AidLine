package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AiMessageEntity
import com.example.data.local.HouseholdProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiFirstAidService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val LIVE_DIAGRAM_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ParsedAiAnswer(
    val generalReference: String,
    val whenToSeekHelp: String,
    val referenceNote: String
)

class GeminiFirstAidService {

    private val checklistSchema = Schema.obj(
        properties = mapOf(
            "householdSummary" to Schema.string(
                description = "Brief one-sentence summary of the household composition and selected hazards."
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short item name, e.g. Drinking water"),
                        "category" to Schema.enumeration(
                            values = listOf("Water", "Food", "Power", "First Aid", "Documents", "Safety"),
                            description = "Preparedness category"
                        ),
                        "subtitle" to Schema.string(description = "Concise household-scaled summary, e.g. 36 liters (3L per person/day)"),
                        "quantity" to Schema.string(description = "Recommended concrete quantity and unit tailored to the household size"),
                        "storageLocation" to Schema.string(description = "Suggested accessible home storage location"),
                        "guidanceNote" to Schema.string(description = "Practical 1-2 sentence safety, rotation, or hazard-specific guidance")
                    )
                ),
                description = "14 to 18 essential 72-hour household emergency preparedness items tailored for Philippine hazards."
            )
        )
    )

    private val visualFirstAidSchema = Schema.obj(
        properties = mapOf(
            "emergencyPriority" to Schema.boolean(
                description = "True if the described situation involves immediate life-threatening danger or major trauma (e.g., severe bleeding, misaligned/broken limb, stroke signs, unresponsiveness, choking, chest pain, severe burns, heat stroke, poisoning, seizures >5 min) requiring immediate 911 escalation."
            ),
            "summaryText" to Schema.string(
                description = "Calm 1-2 sentence plain-text overview of the immediate first-aid priorities for this situation. No Markdown asterisks."
            ),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stepNumber" to Schema.string(description = "Two-digit step number such as 01, 02, 03, 04"),
                        "title" to Schema.string(description = "Clear, concise action headline (4 to 9 words), plain text with no asterisks"),
                        "supportingText" to Schema.string(description = "2 to 3 concise, calm plain-text sentences explaining exactly how to perform this step safely. No Markdown asterisks."),
                        "doNotWarning" to Schema.string(description = "Optional critical safety warning stating what NOT to do (e.g., 'Do not straighten or push a misaligned bone back into place', or 'Do not give food, water, or medicine by mouth'). Empty string if no special contraindication."),
                        "visualKey" to Schema.enumeration(
                            values = VisualKeys.allKeys,
                            description = "Verified Red Cross visual diagram key that best illustrates this specific action step."
                        )
                    )
                ),
                description = "3 to 5 sequential visual action steps, each paired with the best matching visualKey diagram."
            ),
            "whenToSeekHelp" to Schema.string(
                description = "Clear warning signs and when to call 911 or seek urgent hospital care. Plain text with no asterisks."
            ),
            "referenceNote" to Schema.string(
                description = "Honest educational reference note mentioning recognized Red Cross / IFRC first-aid principles and reminding users not to delay 911."
            ),
            "customDiagramPrompt" to Schema.string(
                description = "A clean, medically safe, non-graphic Red Cross flat vector educational diagram prompt tailored to this exact scenario (e.g., illustrating safe bleeding pressure and cushioned immobilization for a suspected leg fracture, or stroke F.A.S.T. recognition and supported side rest)."
            )
        )
    )

    private val medicineScanSchema = Schema.obj(
        properties = mapOf(
            "isMedicineDetected" to Schema.boolean(
                description = "True if the photo clearly shows a medicine box, blister pack, bottle, tablet strip, syrup, or pharmaceutical label; false otherwise."
            ),
            "medicineName" to Schema.string(
                description = "Visible brand and/or generic medicine name and strength from the label (e.g., Paracetamol (Biogesic) 500 mg), or a clear statement if unreadable."
            ),
            "medicineCategory" to Schema.string(
                description = "Drug class or type, e.g., Fever reducer & pain reliever (Analgesic / Antipyretic), Antihistamine, Oral Rehydration Salts, Antibiotic (Prescription)."
            ),
            "readabilityConfidence" to Schema.enumeration(
                values = listOf("Clear", "Partially readable", "Unclear"),
                description = "How clearly the printed text on the packaging could be read."
            ),
            "activeIngredients" to Schema.array(
                items = Schema.string(),
                description = "List of active pharmaceutical ingredients and strengths visible on the label."
            ),
            "commonUses" to Schema.array(
                items = Schema.string(),
                description = "Concise plain-text educational points on what this medication is commonly used for (e.g., reducing fever, relieving headache, mild allergic symptoms)."
            ),
            "feverAndSymptomNote" to Schema.string(
                description = "Direct, plain-language answer explaining whether this medicine is commonly used for high fever or the user's stated concern, or clearly warning if it is NOT meant for fever or requires a prescription."
            ),
            "generalSafetyPrecautions" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 essential safety checks (checking expiry date, avoiding duplicate active ingredients, prescription requirement if antibiotic/Rx, checking with a doctor/pharmacist especially for children or chronic conditions). Never prescribe personalized dosages."
            ),
            "whenToSeekEmergencyCare" to Schema.string(
                description = "Clear warning signs requiring 911 or urgent medical care (e.g., persistent high fever, trouble breathing, severe rash/swelling, seizures, dehydration, or suspected overdose)."
            ),
            "medicalDisclaimer" to Schema.string(
                description = "Short honest reminder that AI label scanning is educational only and cannot replace a licensed physician, pharmacist, or the printed package leaflet."
            )
        )
    )

    private val checklistSystemInstruction: Content = content {
        text(
            """
            You are a Philippine household emergency preparedness planner assisting AidLine.
            Generate practical, realistic 72-hour Go-Bag and home emergency kit checklists grounded in
            recognized preparedness principles (such as NDRRMC and Red Cross 72-hour household supply planning).
            Scale water (~3 to 4 liters per person per day for 3 days), ready-to-eat non-perishable food,
            hygiene, clothing, medications, and hazard-specific items accurately to the household counts
            (adults, children, older adults, pets) and selected Philippine hazards (flooding, strong winds/typhoon,
            earthquake, power outage, volcanic ashfall, extreme heat).
            Never fabricate fake medical claims or fake local hotline numbers.
            Keep item titles concise and immediately scannable without Markdown asterisks.
            """.trimIndent()
        )
    }

    private val visualAssistantSystemInstruction: Content = content {
        text(
            """
            You are FirstAid AI, a bounded educational visual first-aid assistant for households in the Philippines.
            Users rely on you during stressful accidents and emergencies to see CLEAR VISUAL ACTION STEPS paired with concise supporting text — never walls of dense text.

            STRICT SAFETY RULES:
            1. Provide general educational first-aid and household preparedness guidance ONLY.
            2. NEVER diagnose medical conditions, prescribe medications or personalized dosages, or replace 911 emergency responders, doctors, or certified Red Cross training.
            3. Set emergencyPriority = true whenever the scenario involves immediate danger or major injury (e.g., struck/hit person, severe bleeding, misaligned/deformed limb or suspected fracture, stroke signs, unresponsiveness, choking, chest pain, severe burns, heat stroke, seizures, poisoning).
            4. Compound trauma guidance (e.g., someone hit with a bleeding and misaligned leg):
               - Step 01: SCENE_SAFETY_911 — Check scene safety and call 911 immediately on speakerphone.
               - Step 02: BLEEDING_PRESSURE — Control bleeding with clean sterile gauze or cloth; warn NOT to press directly on protruding bone or remove soaked dressings (add layers on top).
               - Step 03: FRACTURE_IMMOBILIZE — Keep the limb still and cushion in the exact position found with folded towels/cloths; set doNotWarning explicitly to NOT straighten, move, or push a misaligned limb or bone back in.
               - Step 04: SCENE_SAFETY_911 or RECOVERY_POSITION — Keep the person warm, calm, and monitor breathing and shock signs until EMS arrives.
            5. Suspected stroke guidance:
               - Step 01: STROKE_FAST — Check F.A.S.T. signs (Face droop, Arm weakness, Speech slurring) and note the exact Time symptoms began.
               - Step 02: SCENE_SAFETY_911 — Call 911 immediately; rapid hospital stroke care is critical.
               - Step 03: RECOVERY_POSITION — Help the person rest safely with head/shoulders supported (or on their side if drowsy/vomiting); set doNotWarning to NOT give food, water, aspirin, or any medication by mouth.
            6. Pick the most accurate visualKey for EVERY step from:
               BLEEDING_PRESSURE, FRACTURE_IMMOBILIZE, STROKE_FAST, CPR_COMPRESSIONS, CHOKING_AID,
               RECOVERY_POSITION, BURN_COOLING, HEAT_COOLING, SCENE_SAFETY_911, FIRST_AID_KIT.
            7. If the user asks something completely unrelated to first aid, health emergencies, or preparedness (e.g., coding, trivia), set emergencyPriority = false, return 1 helpful redirection step with visualKey = FIRST_AID_KIT, and guide them back to first-aid topics.
            8. FORMATTING RULES: NEVER use asterisks (*), markdown bold (**), or hashtags (#) in any field. Write crisp, calm plain English.
            """.trimIndent()
        )
    }

    private val medicineScannerSystemInstruction: Content = content {
        text(
            """
            You are a clinical-safety medicine label reader for AidLine in the Philippines.
            Examine the supplied photo of a medicine box, blister pack, bottle, syrup, or tablet label.
            STRICT SAFETY RULES:
            1. Read ONLY what is actually visible on the package/label. Never guess a blurred or cut-off medication name — if you cannot read it reliably, set isMedicineDetected to false or readabilityConfidence to "Unclear" and explain what was unreadable.
            2. Recognize common Philippine OTC and prescription medicines when clearly printed (e.g., Paracetamol/Biogesic/Tempra, Ibuprofen/Advil/Medicol, Mefenamic Acid, Cetirizine, Loratadine, Loperamide, Oral Rehydration Salts, Carbocisteine, Phenylephrine combinations, Amoxicillin, etc.).
            3. Clearly explain in feverAndSymptomNote whether the identified medicine is commonly used for fever (antipyretic), pain, colds, allergies, diarrhea, or infection — and explicitly flag prescription-only drugs (like antibiotics) that must NEVER be self-prescribed without a doctor's order.
            4. NEVER prescribe personalized dosages, NEVER diagnose the user's illness, and NEVER tell the user it is safe to take a medication without checking contraindications, allergies, expiry date, and a licensed pharmacist or doctor.
            5. Do NOT use Markdown asterisks (* or **) in any JSON string values. Write clean plain sentences.
            """.trimIndent()
        )
    }

    private val medicineFollowUpSystemInstruction: Content = content {
        text(
            """
            You are a clinical-safety medicine reference assistant for AidLine in the Philippines.
            The user has just scanned a medicine label and is asking follow-up questions about that SPECIFIC scanned medication.
            STRICT SAFETY RULES:
            1. Stay strictly focused on the scanned medicine's active ingredients, drug class, common educational uses, precautions, and warning signs.
            2. NEVER prescribe personalized dosages, NEVER diagnose the user's condition, and NEVER clear someone to take a prescription-only drug without a licensed doctor or pharmacist.
            3. Always remind the user to check the printed package leaflet, expiry date, allergies, and consult a doctor or pharmacist — especially for children, pregnancy, liver/kidney conditions, or persistent high fever.
            4. NEVER use Markdown asterisks (* or **), hashtags (#), or code blocks. Use plain sentences and simple hyphen (-) bullet points only.
            5. Structure your reply cleanly with these exact three section labels:
               GENERAL REFERENCE:
               WHEN TO SEEK HELP:
               SOURCE NOTE:
            """.trimIndent()
        )
    }

    private fun checklistConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = checklistSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun visualChatConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = visualFirstAidSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun medicineScanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = medicineScanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChecklistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = checklistConfig(ThinkingLevel.LOW),
            systemInstruction = checklistSystemInstruction
        )
    }

    private val fallbackChecklistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = checklistConfig(ThinkingLevel.MINIMAL),
            systemInstruction = checklistSystemInstruction
        )
    }

    private val primaryVisualChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = visualChatConfig(ThinkingLevel.LOW),
            systemInstruction = visualAssistantSystemInstruction
        )
    }

    private val fallbackVisualChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = visualChatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = visualAssistantSystemInstruction
        )
    }

    private val primaryMedicineModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = medicineScanConfig(ThinkingLevel.LOW),
            systemInstruction = medicineScannerSystemInstruction
        )
    }

    private val fallbackMedicineModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = medicineScanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = medicineScannerSystemInstruction
        )
    }

    private val primaryMedicineFollowUpModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = medicineFollowUpSystemInstruction
        )
    }

    private val fallbackMedicineFollowUpModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = medicineFollowUpSystemInstruction
        )
    }

    private val liveDiagramModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Track C: Structured JSON 72-hour household emergency checklist generation.
     */
    suspend fun generateHouseholdChecklist(
        profile: HouseholdProfileEntity
    ): GeneratedChecklistPayload {
        val hazardText = profile.hazards.ifEmpty { listOf("Flooding", "Strong winds", "Earthquake") }
            .joinToString(", ")
        val prompt = buildString {
            appendLine("Create a tailored 72-hour household emergency kit checklist for this Philippine household:")
            appendLine("- Total people: ${profile.totalPeople}")
            appendLine("- Adults: ${profile.adults}")
            appendLine("- Children: ${profile.children}")
            appendLine("- Older adults (seniors): ${profile.olderAdults}")
            appendLine("- Pets: ${profile.pets}")
            appendLine("- Primary hazard concerns: $hazardText")
            if (profile.specialNotes.isNotBlank()) {
                appendLine("- Additional household needs: ${profile.specialNotes.trim()}")
            }
            appendLine("Include 16 to 18 practical items covering Water, Food, Power, First Aid, Documents, and Safety.")
            if (profile.pets > 0) {
                appendLine("Include dedicated pet food, water, and carrier/leash supplies for ${profile.pets} pet(s).")
            }
            if (profile.children > 0) {
                appendLine("Include child-appropriate food, comfort, or infant/child care supplies.")
            }
            if (profile.olderAdults > 0) {
                appendLine("Include senior medication backups, mobility/vision spares, and medical summary sheet.")
            }
        }

        val rawJson = runWithFallback(
            primary = primaryChecklistModel,
            fallback = fallbackChecklistModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        return ChecklistJsonParser.parseAndValidate(rawJson).getOrThrow()
    }

    /**
     * Track A: Bounded, multi-turn visual First-Aid Reference Assistant returning
     * structured step-by-step Red Cross visual cards paired with concise supporting text.
     */
    suspend fun askFirstAidQuestion(
        question: String,
        priorHistory: List<AiMessageEntity>,
        onProgressNote: (String) -> Unit = {}
    ): VisualFirstAidResponse {
        val chatHistory = priorHistory.takeLast(6).flatMap { entry ->
            val priorStepsSummary = VisualFirstAidParser.deserializeSteps(entry.visualStepsJson)
                .joinToString(" | ") { "${it.stepNumber}. ${it.title}: ${it.supportingText}" }
            listOf(
                content("user") { text(entry.question) },
                content("model") {
                    text(
                        buildString {
                            appendLine(entry.answerText)
                            if (priorStepsSummary.isNotBlank()) {
                                appendLine("Steps: $priorStepsSummary")
                            }
                            appendLine("When to seek help: ${entry.whenToSeekHelp}")
                        }
                    )
                }
            )
        }

        val rawJson = runWithFallback(
            primary = primaryVisualChatModel,
            fallback = fallbackVisualChatModel
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            var chunkCount = 0
            chat.sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    chunkCount++
                    if (chunkCount == 1) {
                        onProgressNote("Selecting verified visual diagrams and step-by-step actions...")
                    } else if (chunkCount == 6) {
                        onProgressNote("Verifying emergency safety warnings and 911 escalation guidance...")
                    }
                }
            }
            accumulated.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("FirstAid AI returned an empty response.")
        }

        return VisualFirstAidParser.parseAndValidate(rawJson).getOrThrow()
    }

    /**
     * Optional on-demand live bespoke first-aid diagram generation via Gemini Nano Banana 2.1.
     * Surfaces real errors transparently without substituting fake drawings or static placeholders.
     */
    suspend fun generateCustomFirstAidDiagram(diagramPrompt: String): Bitmap {
        val styledPrompt = buildString {
            append("Clean Red Cross style flat vector medical first-aid educational diagram on a soft warm ivory (#FBF8F3) background. ")
            append("Crisp minimalist outlines in slate navy (#2D3748), clinical crimson (#A61C1C), and calm sage teal (#2F6F5B). ")
            append("Non-graphic, calm, easy to understand at a glance during an emergency. No messy paragraphs of text. ")
            append("Scene to illustrate: ")
            append(diagramPrompt.trim())
        }

        val response = withTimeout(LIVE_DIAGRAM_TIMEOUT_MS) {
            liveDiagramModel.generateContent(styledPrompt)
        }

        val generatedBitmap = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
            ?.image

        return generatedBitmap
            ?: throw IllegalStateException(
                "Gemini did not return an image for this scenario. Please verify the prompt or retry."
            )
    }

    /**
     * Multimodal Vision: Scans a photographed medicine box, blister pack, or bottle label.
     */
    suspend fun analyzeMedicineImage(
        bitmap: Bitmap,
        userQuestion: String
    ): MedicineScanResult {
        val focusQuestion = userQuestion.trim().ifEmpty {
            "Identify this medicine from the visible label, list its active ingredients, explain whether it is commonly used for high fever or other symptoms, and list key safety precautions."
        }

        val multimodalPrompt = content {
            image(bitmap)
            text(
                "Analyze this photographed medicine or drug label carefully. User question: $focusQuestion"
            )
        }

        val rawJson = runWithFallback(
            primary = primaryMedicineModel,
            fallback = fallbackMedicineModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        return MedicineScanParser.parseAndValidate(rawJson).getOrThrow()
    }

    /**
     * Multi-turn follow-up Q&A scoped strictly to a specific scanned medicine and prior conversation turns.
     */
    suspend fun askMedicineFollowUp(
        scannedMedicine: MedicineScanResult,
        priorTurns: List<Pair<String, String>>,
        followUpQuestion: String
    ): ParsedAiAnswer {
        val contextSummary = formatMedicineScanSummary(scannedMedicine)
        val chatHistory = mutableListOf(
            content("user") {
                text("I scanned this medicine label: ${scannedMedicine.medicineName} (${scannedMedicine.medicineCategory}).")
            },
            content("model") {
                text(contextSummary)
            }
        )
        priorTurns.takeLast(6).forEach { (q, a) ->
            chatHistory += content("user") { text(q) }
            chatHistory += content("model") { text(a) }
        }

        val rawAnswer = runWithFallback(
            primary = primaryMedicineFollowUpModel,
            fallback = fallbackMedicineFollowUpModel
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(followUpQuestion.trim()).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawAnswer.isBlank()) {
            throw IllegalStateException("FirstAid AI returned an empty follow-up response.")
        }

        val parsed = parseStructuredAnswer(rawAnswer)
        return ParsedAiAnswer(
            generalReference = stripMarkdownAsterisks(parsed.generalReference),
            whenToSeekHelp = stripMarkdownAsterisks(parsed.whenToSeekHelp),
            referenceNote = stripMarkdownAsterisks(parsed.referenceNote)
        )
    }

    companion object {
        private fun stripMarkdownAsterisks(raw: String): String =
            raw.replace("**", "").replace("__", "").replace("`", "").trim()

        fun formatMedicineScanSummary(result: MedicineScanResult): String = buildString {
            appendLine("${result.medicineName} (${result.medicineCategory})")
            if (result.activeIngredients.isNotEmpty()) {
                appendLine("Active ingredients: ${result.activeIngredients.joinToString(", ")}")
            }
            if (result.feverAndSymptomNote.isNotBlank()) {
                appendLine()
                appendLine(result.feverAndSymptomNote)
            }
            if (result.commonUses.isNotEmpty()) {
                appendLine()
                appendLine("Common uses:")
                result.commonUses.forEach { appendLine("- $it") }
            }
            if (result.generalSafetyPrecautions.isNotEmpty()) {
                appendLine()
                appendLine("Safety precautions:")
                result.generalSafetyPrecautions.forEach { appendLine("- $it") }
            }
        }.trim()

        fun parseStructuredAnswer(raw: String): ParsedAiAnswer {
            val normalized = raw.replace("\r\n", "\n").trim()
            val whenIndex = normalized.indexOf("WHEN TO SEEK HELP:", ignoreCase = true)
            val sourceIndex = normalized.indexOf("SOURCE NOTE:", ignoreCase = true)

            val generalPart = when {
                whenIndex >= 0 -> normalized.substring(0, whenIndex)
                sourceIndex >= 0 -> normalized.substring(0, sourceIndex)
                else -> normalized
            }.replace(Regex("^\\s*(?:\\*\\*)?GENERAL REFERENCE:(?:\\*\\*)?\\s*", RegexOption.IGNORE_CASE), "").trim()

            val whenPart = if (whenIndex >= 0) {
                val start = whenIndex + "WHEN TO SEEK HELP:".length
                val end = if (sourceIndex > whenIndex) sourceIndex else normalized.length
                normalized.substring(start, end).trim()
            } else {
                "For serious injury, severe symptoms, or immediate danger, call 911 or seek urgent professional medical care. Do not delay emergency help to ask AI."
            }

            val sourcePart = if (sourceIndex >= 0) {
                normalized.substring(sourceIndex + "SOURCE NOTE:".length).trim()
            } else {
                "Educational reference only. Verify critical first-aid instructions against official Red Cross / IFRC guidelines and certified training."
            }

            return ParsedAiAnswer(
                generalReference = generalPart.ifEmpty { normalized },
                whenToSeekHelp = whenPart.ifEmpty {
                    "For serious injury, severe symptoms, or immediate danger, call 911 or seek urgent professional care."
                },
                referenceNote = sourcePart.ifEmpty {
                    "Educational reference only. Verify against recognized first-aid sources."
                }
            )
        }
    }
}
