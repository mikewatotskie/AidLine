package com.example.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * A single illustrated first-aid action step paired with concise supporting guidance.
 */
data class VisualActionStep(
    val stepNumber: String,
    val title: String,
    val supportingText: String,
    val doNotWarning: String = "",
    val visualKey: String = VisualKeys.SCENE_SAFETY_911
)

/**
 * Structured response from FirstAid AI containing verified visual step cards,
 * emergency escalation priority, and a bespoke image-generation prompt.
 */
data class VisualFirstAidResponse(
    val emergencyPriority: Boolean,
    val summaryText: String,
    val steps: List<VisualActionStep>,
    val whenToSeekHelp: String,
    val referenceNote: String,
    val customDiagramPrompt: String
)

object VisualKeys {
    const val BLEEDING_PRESSURE = "BLEEDING_PRESSURE"
    const val FRACTURE_IMMOBILIZE = "FRACTURE_IMMOBILIZE"
    const val STROKE_FAST = "STROKE_FAST"
    const val CPR_COMPRESSIONS = "CPR_COMPRESSIONS"
    const val CHOKING_AID = "CHOKING_AID"
    const val RECOVERY_POSITION = "RECOVERY_POSITION"
    const val BURN_COOLING = "BURN_COOLING"
    const val HEAT_COOLING = "HEAT_COOLING"
    const val SCENE_SAFETY_911 = "SCENE_SAFETY_911"
    const val FIRST_AID_KIT = "FIRST_AID_KIT"

    val allKeys: List<String> = listOf(
        BLEEDING_PRESSURE,
        FRACTURE_IMMOBILIZE,
        STROKE_FAST,
        CPR_COMPRESSIONS,
        CHOKING_AID,
        RECOVERY_POSITION,
        BURN_COOLING,
        HEAT_COOLING,
        SCENE_SAFETY_911,
        FIRST_AID_KIT
    )

    fun normalize(raw: String?): String {
        val candidate = raw.orEmpty().trim().uppercase().replace('-', '_').replace(' ', '_')
        if (candidate in allKeys) return candidate
        return when {
            "BLEED" in candidate || "PRESSURE" in candidate || "WOUND" in candidate -> BLEEDING_PRESSURE
            "FRACTURE" in candidate || "SPLINT" in candidate || "IMMOBIL" in candidate || "BONE" in candidate || "SPRAIN" in candidate -> FRACTURE_IMMOBILIZE
            "STROKE" in candidate || "FAST" in candidate -> STROKE_FAST
            "CPR" in candidate || "COMPRESS" in candidate || "CARDIAC" in candidate || "AED" in candidate -> CPR_COMPRESSIONS
            "CHOK" in candidate || "HEIMLICH" in candidate || "AIRWAY" in candidate -> CHOKING_AID
            "RECOVER" in candidate || "FAINT" in candidate || "SEIZURE" in candidate || "SIDE" in candidate -> RECOVERY_POSITION
            "BURN" in candidate || "SCALD" in candidate -> BURN_COOLING
            "HEAT" in candidate || "FEVER" in candidate || "DEHYDRAT" in candidate -> HEAT_COOLING
            "KIT" in candidate || "SUPPL" in candidate || "BAG" in candidate -> FIRST_AID_KIT
            else -> SCENE_SAFETY_911
        }
    }
}

object VisualFirstAidParser {

    fun parseAndValidate(rawJson: String): Result<VisualFirstAidResponse> = runCatching {
        val trimmed = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = trimmed.indexOf('{')
        val endIdx = trimmed.lastIndexOf('}')
        require(startIdx >= 0 && endIdx > startIdx) {
            "Response did not contain a valid JSON object."
        }
        val cleanJson = trimmed.substring(startIdx, endIdx + 1)
        val root = JSONObject(cleanJson)

        val emergencyPriority = root.optBoolean("emergencyPriority", false)
        val summaryText = stripMarkdownStars(root.optString("summaryText", "")).trim()
        val whenToSeekHelp = stripMarkdownStars(root.optString("whenToSeekHelp", "")).trim()
            .ifEmpty {
                "If there is severe bleeding, a suspected fracture, stroke signs, breathing trouble, or unresponsiveness, call 911 immediately."
            }
        val referenceNote = stripMarkdownStars(root.optString("referenceNote", "")).trim()
            .ifEmpty {
                "Educational reference aligned with recognized Red Cross / IFRC first-aid principles. Verify critical actions with emergency responders or certified training."
            }
        val customDiagramPrompt = stripMarkdownStars(root.optString("customDiagramPrompt", "")).trim()

        val stepsArray = root.optJSONArray("steps")
        val steps = mutableListOf<VisualActionStep>()
        if (stepsArray != null) {
            for (i in 0 until stepsArray.length()) {
                val obj = stepsArray.optJSONObject(i) ?: continue
                val title = stripMarkdownStars(obj.optString("title", "")).trim()
                val supportingText = stripMarkdownStars(obj.optString("supportingText", "")).trim()
                if (title.isEmpty() && supportingText.isEmpty()) continue

                val stepNumberRaw = stripMarkdownStars(obj.optString("stepNumber", "")).trim()
                val stepNumber = stepNumberRaw.ifEmpty { String.format("%02d", steps.size + 1) }
                val doNotWarning = stripMarkdownStars(obj.optString("doNotWarning", "")).trim()
                val visualKey = VisualKeys.normalize(obj.optString("visualKey", ""))

                steps.add(
                    VisualActionStep(
                        stepNumber = stepNumber,
                        title = title.ifEmpty { "Step ${steps.size + 1}" },
                        supportingText = supportingText,
                        doNotWarning = doNotWarning,
                        visualKey = visualKey
                    )
                )
            }
        }

        require(summaryText.isNotEmpty() || steps.isNotEmpty()) {
            "FirstAid AI returned no summary or action steps."
        }

        val effectiveSummary = summaryText.ifEmpty {
            steps.firstOrNull()?.supportingText.orEmpty()
        }

        val effectiveDiagramPrompt = customDiagramPrompt.ifEmpty {
            "Clean Red Cross style flat vector first-aid educational diagram illustrating: " +
                steps.take(3).joinToString("; ") { it.title }.ifEmpty { effectiveSummary.take(120) }
        }

        VisualFirstAidResponse(
            emergencyPriority = emergencyPriority,
            summaryText = effectiveSummary,
            steps = steps,
            whenToSeekHelp = whenToSeekHelp,
            referenceNote = referenceNote,
            customDiagramPrompt = effectiveDiagramPrompt
        )
    }

    fun serializeSteps(steps: List<VisualActionStep>): String {
        if (steps.isEmpty()) return ""
        val array = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject()
                .put("stepNumber", step.stepNumber)
                .put("title", step.title)
                .put("supportingText", step.supportingText)
                .put("doNotWarning", step.doNotWarning)
                .put("visualKey", VisualKeys.normalize(step.visualKey))
            array.put(obj)
        }
        return array.toString()
    }

    fun deserializeSteps(stepsJson: String): List<VisualActionStep> {
        val trimmed = stepsJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val array = JSONArray(trimmed)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val title = stripMarkdownStars(obj.optString("title", "")).trim()
                    val supportingText = stripMarkdownStars(obj.optString("supportingText", "")).trim()
                    if (title.isEmpty() && supportingText.isEmpty()) continue
                    add(
                        VisualActionStep(
                            stepNumber = obj.optString("stepNumber", String.format("%02d", size + 1)),
                            title = title,
                            supportingText = supportingText,
                            doNotWarning = stripMarkdownStars(obj.optString("doNotWarning", "")).trim(),
                            visualKey = VisualKeys.normalize(obj.optString("visualKey", ""))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun stripMarkdownStars(input: String): String {
        if (input.isEmpty()) return input
        return input
            .replace("\r\n", "\n")
            .replace(Regex("(^|\\n)\\s*#{1,6}\\s+"), "$1")
            .replace(Regex("(^|\\n)\\s*\\*\\s+"), "$1- ")
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace("`", "")
            .trim()
    }
}
