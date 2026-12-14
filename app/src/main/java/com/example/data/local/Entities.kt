package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "household_profile")
data class HouseholdProfileEntity(
    @PrimaryKey val id: Int = 1,
    val adults: Int = 2,
    val children: Int = 1,
    val olderAdults: Int = 1,
    val pets: Int = 0,
    val hazardsCsv: String = "Flooding,Strong winds,Earthquake",
    val specialNotes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalPeople: Int get() = adults + children + olderAdults
    val hazards: List<String>
        get() = hazardsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "checklist_items")
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // "Water", "Food", "Power", "First Aid", "Documents", "Safety"
    val subtitle: String,
    val quantity: String,
    val storageLocation: String,
    val guidanceNote: String,
    val isCompleted: Boolean = false,
    val isAiGenerated: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "saved_guide_snapshots")
data class SavedGuideSnapshotEntity(
    @PrimaryKey val guideId: String,
    val title: String,
    val category: String,
    val shortSummary: String,
    val sourceOrganization: String,
    val sourceTitle: String,
    val reviewDate: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_contacts")
data class LocalContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // "HOSPITAL" or "BARANGAY_CAMPUS"
    val addressLandmark: String,
    val phoneNumber: String,
    val sourceChecked: String,
    val isVerified: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val answerText: String,
    val whenToSeekHelp: String,
    val referenceNote: String,
    val isSaved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val emergencyPriority: Boolean = false,
    val visualStepsJson: String = "",
    val customDiagramPrompt: String = ""
)

@Entity(tableName = "medical_id_profile")
data class MedicalIdEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val ageOrBirthYear: String = "",
    val bloodType: String = "Unknown",
    val allergies: String = "",
    val medicalConditions: String = "",
    val medications: String = "",
    val emergencyNotes: String = "",
    val iceContactName: String = "",
    val iceContactRelation: String = "",
    val iceContactPhone: String = "",
    val updatedAtMillis: Long = 0L
) {
    val isConfigured: Boolean
        get() = fullName.isNotBlank() ||
            (bloodType.isNotBlank() && bloodType != "Unknown") ||
            allergies.isNotBlank() ||
            medicalConditions.isNotBlank() ||
            medications.isNotBlank() ||
            iceContactName.isNotBlank() ||
            iceContactPhone.isNotBlank()
}

@Entity(tableName = "incident_log_events")
data class IncidentEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String, // "CRITICAL", "INTERVENTION", "OBSERVATION"
    val title: String,
    val detailNote: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)
