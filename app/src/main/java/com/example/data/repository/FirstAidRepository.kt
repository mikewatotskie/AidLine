package com.example.data.repository

import com.example.ai.GeneratedChecklistPayload
import com.example.data.local.AiMessageEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.FirstAidDatabase
import com.example.data.local.HouseholdProfileEntity
import com.example.data.local.IncidentEventEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.MedicalIdEntity
import com.example.data.local.SavedGuideSnapshotEntity
import com.example.data.model.FirstAidCatalog
import com.example.data.model.FirstAidGuide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FirstAidRepository(private val db: FirstAidDatabase) {

    val householdProfile: Flow<HouseholdProfileEntity> = db.householdDao()
        .observeProfile()
        .map { it ?: HouseholdProfileEntity() }

    val checklistItems: Flow<List<ChecklistItemEntity>> = db.checklistDao().observeAll()

    val savedGuides: Flow<List<SavedGuideSnapshotEntity>> = db.savedGuideDao().observeAll()

    val localContacts: Flow<List<LocalContactEntity>> = db.localContactDao().observeAll()

    val aiHistory: Flow<List<AiMessageEntity>> = db.aiMessageDao().observeAll()

    val medicalIdProfile: Flow<MedicalIdEntity> = db.medicalIdDao()
        .observeProfile()
        .map { it ?: MedicalIdEntity() }

    val incidentEvents: Flow<List<IncidentEventEntity>> = db.incidentEventDao().observeAllNewestFirst()

    fun observeChecklistItem(id: Long): Flow<ChecklistItemEntity?> =
        db.checklistDao().observeById(id)

    fun observeIsGuideSaved(guideId: String): Flow<Boolean> =
        db.savedGuideDao().observeIsSaved(guideId)

    suspend fun ensureSeeded() {
        if (db.householdDao().getProfileOnce() == null) {
            db.householdDao().upsertProfile(HouseholdProfileEntity())
        }
        if (db.checklistDao().count() == 0) {
            db.checklistDao().insertAll(defaultEighteenChecklistItems())
        }
        if (db.savedGuideDao().count() == 0) {
            val initialSnapshots = FirstAidCatalog.guides.mapIndexed { idx, guide ->
                SavedGuideSnapshotEntity(
                    guideId = guide.id,
                    title = guide.title,
                    category = guide.category,
                    shortSummary = guide.shortSummary,
                    sourceOrganization = guide.sourceOrganization,
                    sourceTitle = guide.sourceTitle,
                    reviewDate = guide.reviewDate,
                    savedAtMillis = System.currentTimeMillis() - (idx * 1000L)
                )
            }
            db.savedGuideDao().upsertAll(initialSnapshots)
        }
    }

    suspend fun saveHouseholdProfile(profile: HouseholdProfileEntity) {
        db.householdDao().upsertProfile(profile.copy(id = 1, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun replaceChecklistWithAiResult(payload: GeneratedChecklistPayload) {
        val entities = payload.items.mapIndexed { index, item ->
            ChecklistItemEntity(
                title = item.title,
                category = item.category,
                subtitle = item.subtitle,
                quantity = item.quantity,
                storageLocation = item.storageLocation,
                guidanceNote = item.guidanceNote,
                isCompleted = false,
                isAiGenerated = true,
                sortOrder = index
            )
        }
        db.checklistDao().clearAll()
        db.checklistDao().insertAll(entities)
    }

    suspend fun toggleChecklistCompleted(id: Long, completed: Boolean) {
        db.checklistDao().setCompleted(id, completed)
    }

    suspend fun updateChecklistItem(item: ChecklistItemEntity) {
        db.checklistDao().update(item)
    }

    suspend fun addChecklistItem(item: ChecklistItemEntity): Long {
        return db.checklistDao().insertItem(item)
    }

    suspend fun deleteChecklistItem(id: Long) {
        db.checklistDao().deleteById(id)
    }

    suspend fun restoreDefaultChecklist() {
        db.checklistDao().clearAll()
        db.checklistDao().insertAll(defaultEighteenChecklistItems())
    }

    suspend fun saveGuideOffline(guide: FirstAidGuide) {
        db.savedGuideDao().upsert(
            SavedGuideSnapshotEntity(
                guideId = guide.id,
                title = guide.title,
                category = guide.category,
                shortSummary = guide.shortSummary,
                sourceOrganization = guide.sourceOrganization,
                sourceTitle = guide.sourceTitle,
                reviewDate = guide.reviewDate,
                savedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeSavedGuide(guideId: String) {
        db.savedGuideDao().deleteById(guideId)
    }

    suspend fun saveAllGuidesOffline() {
        val now = System.currentTimeMillis()
        val snapshots = FirstAidCatalog.guides.mapIndexed { idx, guide ->
            SavedGuideSnapshotEntity(
                guideId = guide.id,
                title = guide.title,
                category = guide.category,
                shortSummary = guide.shortSummary,
                sourceOrganization = guide.sourceOrganization,
                sourceTitle = guide.sourceTitle,
                reviewDate = guide.reviewDate,
                savedAtMillis = now - (idx * 500L)
            )
        }
        db.savedGuideDao().upsertAll(snapshots)
    }

    suspend fun saveLocalContact(contact: LocalContactEntity): Long {
        return db.localContactDao().upsert(contact.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteLocalContact(id: Long) {
        db.localContactDao().deleteById(id)
    }

    suspend fun getAiHistoryChronological(): List<AiMessageEntity> =
        db.aiMessageDao().getAllChronological()

    suspend fun recordAiMessage(message: AiMessageEntity): Long =
        db.aiMessageDao().insert(message)

    suspend fun toggleAiMessageSaved(id: Long, saved: Boolean) {
        db.aiMessageDao().setSaved(id, saved)
    }

    suspend fun clearAiHistory() {
        db.aiMessageDao().clearAll()
    }

    suspend fun saveMedicalId(profile: MedicalIdEntity) {
        db.medicalIdDao().upsert(profile.copy(id = 1, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun logIncidentEvent(
        eventType: String,
        title: String,
        detailNote: String = ""
    ): Long {
        return db.incidentEventDao().insert(
            IncidentEventEntity(
                eventType = eventType,
                title = title.trim(),
                detailNote = detailNote.trim(),
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteIncidentEvent(id: Long) {
        db.incidentEventDao().deleteById(id)
    }

    suspend fun clearIncidentLog() {
        db.incidentEventDao().clearAll()
    }

    companion object {
        fun defaultEighteenChecklistItems(): List<ChecklistItemEntity> = listOf(
            ChecklistItemEntity(
                title = "Flashlight",
                category = "Power",
                subtitle = "1 per household",
                quantity = "2 LED flashlights",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Keep one near the bedside and one in the Go-Bag. Test batteries every 6 months.",
                isCompleted = true,
                sortOrder = 0
            ),
            ChecklistItemEntity(
                title = "Power bank",
                category = "Power",
                subtitle = "1 per household",
                quantity = "20,000 mAh power bank",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Keep charged above 80% before typhoon warnings so phones stay reachable.",
                isCompleted = true,
                sortOrder = 1
            ),
            ChecklistItemEntity(
                title = "Drinking water",
                category = "Water",
                subtitle = "Customize for 72 hours",
                quantity = "36 liters sealed water (3L/person/day)",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Set the amount for your household using current official preparedness guidance. Rotate sealed water every 6 months.",
                isCompleted = false,
                sortOrder = 2
            ),
            ChecklistItemEntity(
                title = "Ready-to-eat food",
                category = "Food",
                subtitle = "Customize for household",
                quantity = "3-day supply for 4 people",
                storageLocation = "Kitchen dry pantry",
                guidanceNote = "Choose easy-open canned goods, biscuits, and energy bars that require no cooking. Include a manual can opener.",
                isCompleted = false,
                sortOrder = 3
            ),
            ChecklistItemEntity(
                title = "First-aid supplies",
                category = "First Aid",
                subtitle = "Review household needs",
                quantity = "1 complete household first-aid kit",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Include sterile gauze, adhesive bandages, medical tape, nitrile gloves, antiseptic wipes, scissors, and digital thermometer.",
                isCompleted = true,
                sortOrder = 4
            ),
            ChecklistItemEntity(
                title = "Important documents",
                category = "Documents",
                subtitle = "Waterproof storage",
                quantity = "1 sealed waterproof pouch",
                storageLocation = "Go-Bag inner pocket",
                guidanceNote = "Store photocopies of IDs, birth certificates, health cards, and property/insurance records in a waterproof zip pouch.",
                isCompleted = true,
                sortOrder = 5
            ),
            ChecklistItemEntity(
                title = "Whistle and radio",
                category = "Safety",
                subtitle = "As appropriate",
                quantity = "1 whistle per person",
                storageLocation = "Go-Bag front pocket",
                guidanceNote = "Use whistles to signal responders if trapped or separated during earthquakes or floods.",
                isCompleted = true,
                sortOrder = 6
            ),
            ChecklistItemEntity(
                title = "Spare batteries",
                category = "Power",
                subtitle = "Match device requirements",
                quantity = "8 AA and 4 AAA alkaline batteries",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Store spare batteries inside a sealed dry pouch to prevent corrosion.",
                isCompleted = true,
                sortOrder = 7
            ),
            ChecklistItemEntity(
                title = "Battery-powered radio",
                category = "Power",
                subtitle = "Keep charged or stocked",
                quantity = "1 AM/FM emergency radio",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Essential for receiving PAGASA, PHIVOLCS, and NDRRMC advisories when mobile networks fail.",
                isCompleted = true,
                sortOrder = 8
            ),
            ChecklistItemEntity(
                title = "Portable charging cable",
                category = "Power",
                subtitle = "Compatible with devices",
                quantity = "2 USB-C / device cables",
                storageLocation = "Power bank pouch",
                guidanceNote = "Pack durable cables matching every household member's phone.",
                isCompleted = true,
                sortOrder = 9
            ),
            ChecklistItemEntity(
                title = "Basic hygiene supplies",
                category = "Safety",
                subtitle = "Household-sized supply",
                quantity = "Soap, alcohol, toothbrushes, towels",
                storageLocation = "Go-Bag side pocket",
                guidanceNote = "Include 70% isopropyl alcohol, wet wipes, face masks, and personal hygiene items.",
                isCompleted = true,
                sortOrder = 10
            ),
            ChecklistItemEntity(
                title = "Sanitation supplies",
                category = "Safety",
                subtitle = "Household-sized supply",
                quantity = "Trash bags, tissue rolls, sanitizer",
                storageLocation = "Emergency kit shelf",
                guidanceNote = "Heavy-duty plastic bags and ties help maintain hygiene during water outages.",
                isCompleted = false,
                sortOrder = 11
            ),
            ChecklistItemEntity(
                title = "Extra clothing",
                category = "Safety",
                subtitle = "Per household member",
                quantity = "1 dry outfit + rain poncho per person",
                storageLocation = "Go-Bag main compartment",
                guidanceNote = "Pack lightweight quick-dry clothes, sturdy slip-resistant footwear, and rain gear for typhoons.",
                isCompleted = false,
                sortOrder = 12
            ),
            ChecklistItemEntity(
                title = "Emergency cash",
                category = "Documents",
                subtitle = "Small denominations",
                quantity = "Small PHP bills and coins",
                storageLocation = "Waterproof document pouch",
                guidanceNote = "ATMs and digital wallets may be offline after severe storms or earthquakes.",
                isCompleted = true,
                sortOrder = 13
            ),
            ChecklistItemEntity(
                title = "Personal medications",
                category = "First Aid",
                subtitle = "As prescribed; check expiry",
                quantity = "7-day maintenance supply + prescriptions",
                storageLocation = "Labeled waterproof medicine pouch",
                guidanceNote = "Include maintenance medicines for older adults or children, plus a written list of dosages and allergies.",
                isCompleted = false,
                sortOrder = 14
            ),
            ChecklistItemEntity(
                title = "Copies of important IDs",
                category = "Documents",
                subtitle = "Waterproof storage",
                quantity = "Printed copies for all 4 members",
                storageLocation = "Waterproof document pouch",
                guidanceNote = "Keep laminated or sealed copies of government IDs, PhilHealth, and school IDs.",
                isCompleted = true,
                sortOrder = 15
            ),
            ChecklistItemEntity(
                title = "Household contact list",
                category = "Documents",
                subtitle = "Include out-of-area contact",
                quantity = "1 printed laminated contact card",
                storageLocation = "Go-Bag front pocket",
                guidanceNote = "Write down local barangay, verified hospital, and an out-of-region relative's phone number.",
                isCompleted = true,
                sortOrder = 16
            ),
            ChecklistItemEntity(
                title = "Pet supplies",
                category = "Food",
                subtitle = "Only if needed by household",
                quantity = "Optional (adjust in Household Setup)",
                storageLocation = "Near pet carrier",
                guidanceNote = "If you care for pets, pack 3 days of pet food, water bowl, leash, and vaccination records.",
                isCompleted = false,
                sortOrder = 17
            )
        )
    }
}
