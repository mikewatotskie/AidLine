package com.example.ai

import org.json.JSONArray
import org.json.JSONObject

data class MedicineScanResult(
    val isMedicineDetected: Boolean,
    val medicineName: String,
    val medicineCategory: String,
    val readabilityConfidence: String, // "Clear", "Partially readable", "Unclear"
    val activeIngredients: List<String>,
    val commonUses: List<String>,
    val feverAndSymptomNote: String,
    val generalSafetyPrecautions: List<String>,
    val whenToSeekEmergencyCare: String,
    val medicalDisclaimer: String
)

object MedicineScanParser {
    private val allowedConfidence = setOf("Clear", "Partially readable", "Unclear")

    fun parseAndValidate(rawJson: String): Result<MedicineScanResult> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Model returned empty scan result."))
        }
        return runCatching {
            val root = JSONObject(rawJson)
            val isDetected = root.optBoolean("isMedicineDetected", false)
            val name = cleanField(root.optString("medicineName", ""))
                .ifEmpty { if (isDetected) "Unidentified medicine package" else "No medicine label detected" }
            val category = cleanField(root.optString("medicineCategory", ""))
                .ifEmpty { if (isDetected) "Over-the-counter / Medication" else "Unrecognized item" }
            val rawConfidence = cleanField(root.optString("readabilityConfidence", "Partially readable"))
            val confidence = allowedConfidence.firstOrNull {
                it.equals(rawConfidence, ignoreCase = true)
            } ?: if (isDetected) "Partially readable" else "Unclear"

            val ingredients = parseStringArray(root.optJSONArray("activeIngredients"))
            val uses = parseStringArray(root.optJSONArray("commonUses"))
            val feverNote = cleanField(root.optString("feverAndSymptomNote", "")).ifEmpty {
                if (isDetected) {
                    "Check the printed package leaflet and verify with a pharmacist whether this medicine fits your specific symptom."
                } else {
                    "Could not read a medicine or drug label clearly in this photo. Retake in bright lighting with the printed label centered."
                }
            }
            val precautions = parseStringArray(root.optJSONArray("generalSafetyPrecautions")).ifEmpty {
                listOf(
                    "Verify the exact name, strength, and expiry date printed on the physical packaging.",
                    "Consult a licensed pharmacist or doctor before giving any medication, especially to children, older adults, or pregnant individuals."
                )
            }
            val emergency = cleanField(root.optString("whenToSeekEmergencyCare", "")).ifEmpty {
                "Call 911 or seek urgent medical care for very high persistent fever, breathing difficulty, facial swelling/rash, confusion, seizure, or suspected accidental overdose."
            }
            val disclaimer = cleanField(root.optString("medicalDisclaimer", "")).ifEmpty {
                "Educational label overview only. AI image recognition can misread blurry or partial labels and never replaces a licensed doctor, pharmacist, or official package insert."
            }

            MedicineScanResult(
                isMedicineDetected = isDetected,
                medicineName = name,
                medicineCategory = category,
                readabilityConfidence = confidence,
                activeIngredients = ingredients,
                commonUses = uses,
                feverAndSymptomNote = feverNote,
                generalSafetyPrecautions = precautions,
                whenToSeekEmergencyCare = emergency,
                medicalDisclaimer = disclaimer
            )
        }
    }

    private fun parseStringArray(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = cleanField(array.optString(i, ""))
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun cleanField(text: String): String {
        return text
            .replace("**", "")
            .replace("*", "")
            .replace("`", "")
            .trim()
    }
}
