package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseholdDao {
    @Query("SELECT * FROM household_profile WHERE id = 1")
    fun observeProfile(): Flow<HouseholdProfileEntity?>

    @Query("SELECT * FROM household_profile WHERE id = 1")
    suspend fun getProfileOnce(): HouseholdProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: HouseholdProfileEntity)
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE id = :id")
    fun observeById(id: Long): Flow<ChecklistItemEntity?>

    @Query("SELECT COUNT(*) FROM checklist_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChecklistItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ChecklistItemEntity): Long

    @Update
    suspend fun update(item: ChecklistItemEntity)

    @Query("UPDATE checklist_items SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM checklist_items")
    suspend fun clearAll()
}

@Dao
interface SavedGuideDao {
    @Query("SELECT * FROM saved_guide_snapshots ORDER BY savedAtMillis DESC")
    fun observeAll(): Flow<List<SavedGuideSnapshotEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_guide_snapshots WHERE guideId = :guideId)")
    fun observeIsSaved(guideId: String): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM saved_guide_snapshots")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: SavedGuideSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(snapshots: List<SavedGuideSnapshotEntity>)

    @Query("DELETE FROM saved_guide_snapshots WHERE guideId = :guideId")
    suspend fun deleteById(guideId: String)
}

@Dao
interface LocalContactDao {
    @Query("SELECT * FROM local_contacts ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<LocalContactEntity>>

    @Query("SELECT * FROM local_contacts WHERE id = :id")
    suspend fun getById(id: Long): LocalContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: LocalContactEntity): Long

    @Query("DELETE FROM local_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages ORDER BY createdAtMillis ASC")
    suspend fun getAllChronological(): List<AiMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity): Long

    @Query("UPDATE ai_messages SET isSaved = :saved WHERE id = :id")
    suspend fun setSaved(id: Long, saved: Boolean)

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

@Dao
interface MedicalIdDao {
    @Query("SELECT * FROM medical_id_profile WHERE id = 1")
    fun observeProfile(): Flow<MedicalIdEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: MedicalIdEntity)
}

@Dao
interface IncidentEventDao {
    @Query("SELECT * FROM incident_log_events ORDER BY timestampMillis DESC, id DESC")
    fun observeAllNewestFirst(): Flow<List<IncidentEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: IncidentEventEntity): Long

    @Query("DELETE FROM incident_log_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM incident_log_events")
    suspend fun clearAll()
}
