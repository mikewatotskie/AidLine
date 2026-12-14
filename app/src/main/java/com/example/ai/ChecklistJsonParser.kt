package com.example.ai

import org.json.JSONObject

data class GeneratedChecklistItem(
    val title: String,
    val category: String,
    val subtitle: String,
    val quantity: String,
    val storageLocation: String,
    val guidanceNote: String
)

data class GeneratedChecklistPayload(
    val householdSummary: String,
    val items: List<GeneratedChecklistItem>
)

object ChecklistJsonParser {
    private val allowedCategories = setOf(
        "Water", "Food", "Power", "First Aid", "Documents", "Safety"
    )

    fun parseAndValidate(rawJson: String): Result<GeneratedChecklistPayload> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Model returned empty JSON."))
        }
        return runCatching {
            val root = JSONObject(rawJson)
            val summary = root.optString("householdSummary", "").trim()
            val itemsArray = root.getJSONArray("items")
            if (itemsArray.length() == 0) {
                throw IllegalArgumentException("Checklist JSON contained zero items.")
            }

            val parsed = mutableListOf<GeneratedChecklistItem>()
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.getJSONObject(i)
                val title = obj.getString("title").trim()
                val rawCategory = obj.optString("category", "Safety").trim()
                val normalizedCategory = allowedCategories.firstOrNull {
                    it.equals(rawCategory, ignoreCase = true)
                } ?: "Safety"
                val subtitle = obj.optString("subtitle", "Tailored for 72-hour readiness").trim()
                val quantity = obj.getString("quantity").trim()
                val storage = obj.optString("storageLocation", "Emergency kit shelf").trim()
                val note = obj.optString(
                    "guidanceNote",
                    "Review stored supplies regularly and replace items before expiry."
                ).trim()

                require(title.isNotEmpty()) { "Checklist item at index $i is missing a title." }
                require(quantity.isNotEmpty()) { "Checklist item '$title' is missing a quantity." }

                parsed.add(
                    GeneratedChecklistItem(
                        title = title,
                        category = normalizedCategory,
                        subtitle = subtitle.ifEmpty { quantity },
                        quantity = quantity,
                        storageLocation = storage.ifEmpty { "Emergency kit shelf" },
                        guidanceNote = note.ifEmpty {
                            "Review stored supplies regularly and replace items before expiry."
                        }
                    )
                )
            }

            GeneratedChecklistPayload(
                householdSummary = summary.ifEmpty {
                    "Personalized 72-hour household preparedness checklist."
                },
                items = parsed
            )
        }
    }
}
