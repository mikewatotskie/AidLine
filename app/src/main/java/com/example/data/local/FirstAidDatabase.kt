package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HouseholdProfileEntity::class,
        ChecklistItemEntity::class,
        SavedGuideSnapshotEntity::class,
        LocalContactEntity::class,
        AiMessageEntity::class,
        MedicalIdEntity::class,
        IncidentEventEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FirstAidDatabase : RoomDatabase() {
    abstract fun householdDao(): HouseholdDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun savedGuideDao(): SavedGuideDao
    abstract fun localContactDao(): LocalContactDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun medicalIdDao(): MedicalIdDao
    abstract fun incidentEventDao(): IncidentEventDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE ai_messages ADD COLUMN emergencyPriority INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE ai_messages ADD COLUMN visualStepsJson TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE ai_messages ADD COLUMN customDiagramPrompt TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `medical_id_profile` (
                        `id` INTEGER NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `ageOrBirthYear` TEXT NOT NULL,
                        `bloodType` TEXT NOT NULL,
                        `allergies` TEXT NOT NULL,
                        `medicalConditions` TEXT NOT NULL,
                        `medications` TEXT NOT NULL,
                        `emergencyNotes` TEXT NOT NULL,
                        `iceContactName` TEXT NOT NULL,
                        `iceContactRelation` TEXT NOT NULL,
                        `iceContactPhone` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `incident_log_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `eventType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detailNote` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: FirstAidDatabase? = null

        fun getInstance(context: Context): FirstAidDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FirstAidDatabase::class.java,
                    "firstaid_companion.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
