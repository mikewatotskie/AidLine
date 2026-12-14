package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AiMessageEntity
import com.example.data.local.FirstAidDatabase
import com.example.data.local.HouseholdProfileEntity
import com.example.data.local.LocalContactEntity
import com.example.data.repository.FirstAidRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: FirstAidDatabase
    private lateinit var repository: FirstAidRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, FirstAidDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FirstAidRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun appNameMatchesAidLine() {
        assertEquals("AidLine", context.getString(R.string.app_name))
    }

    @Test
    fun repositorySeedsOfflineGuidesAndChecklistAndPersistsMutations() = runBlocking {
        repository.ensureSeeded()

        val guides = repository.savedGuides.first()
        assertEquals(10, guides.size)

        val checklist = repository.checklistItems.first()
        assertEquals(18, checklist.size)

        // Toggle an unchecked item and verify persistence
        val waterItem = checklist.first { it.title == "Drinking water" }
        repository.toggleChecklistCompleted(waterItem.id, true)
        val updatedWater = repository.observeChecklistItem(waterItem.id).first()
        assertTrue(updatedWater?.isCompleted == true)

        // Save household profile changes
        repository.saveHouseholdProfile(
            HouseholdProfileEntity(adults = 3, children = 2, olderAdults = 1, pets = 1, hazardsCsv = "Flooding,Earthquake")
        )
        val profile = repository.householdProfile.first()
        assertEquals(6, profile.totalPeople)
        assertEquals(1, profile.pets)

        // Add & verify user-maintained local emergency contact
        val contactId = repository.saveLocalContact(
            LocalContactEntity(
                name = "City Emergency Hospital",
                category = "HOSPITAL",
                addressLandmark = "Main Highway near City Hall",
                phoneNumber = "(082) 555-0199",
                sourceChecked = "Official LGU Directory",
                isVerified = true
            )
        )
        val contacts = repository.localContacts.first()
        assertEquals(1, contacts.size)
        assertEquals("City Emergency Hospital", contacts.first().name)
        assertTrue(contacts.first().isVerified)

        // Delete contact
        repository.deleteLocalContact(contactId)
        assertTrue(repository.localContacts.first().isEmpty())

        // Record & save visual AI conversation turn (Room v2 columns)
        val sampleSteps = listOf(
            com.example.ai.VisualActionStep(
                stepNumber = "01",
                title = "Check F.A.S.T. stroke signs",
                supportingText = "Check Face droop, Arm weakness, Speech difficulty, and note exact Time.",
                doNotWarning = "Do not give food, water, or medicine by mouth.",
                visualKey = com.example.ai.VisualKeys.STROKE_FAST
            )
        )
        val msgId = repository.recordAiMessage(
            AiMessageEntity(
                question = "Person showing sudden stroke signs",
                answerText = "Recognize stroke signs immediately and call 911.",
                whenToSeekHelp = "Call 911 immediately.",
                referenceNote = "Educational reference only.",
                emergencyPriority = true,
                visualStepsJson = com.example.ai.VisualFirstAidParser.serializeSteps(sampleSteps),
                customDiagramPrompt = "Stroke FAST diagram"
            )
        )
        repository.toggleAiMessageSaved(msgId, true)
        val history = repository.aiHistory.first()
        assertEquals(1, history.size)
        assertTrue(history.first().isSaved)
        assertTrue(history.first().emergencyPriority)
        val restoredSteps = com.example.ai.VisualFirstAidParser.deserializeSteps(history.first().visualStepsJson)
        assertEquals(1, restoredSteps.size)
        assertEquals(com.example.ai.VisualKeys.STROKE_FAST, restoredSteps.first().visualKey)

        // Add custom checklist item, delete it, and restore defaults
        val customId = repository.addChecklistItem(
            com.example.data.local.ChecklistItemEntity(
                title = "Solar crank lantern",
                category = "Power & Light",
                subtitle = "1 waterproof lantern",
                quantity = "1 waterproof lantern",
                storageLocation = "Hallway emergency shelf",
                guidanceNote = "Keep charged for extended typhoon outages.",
                isCompleted = false
            )
        )
        val afterAdd = repository.checklistItems.first()
        assertEquals(19, afterAdd.size)
        assertTrue(afterAdd.any { it.id == customId && it.title == "Solar crank lantern" })

        repository.deleteChecklistItem(customId)
        val afterDelete = repository.checklistItems.first()
        assertEquals(18, afterDelete.size)
        assertTrue(afterDelete.none { it.id == customId })

        val flashlight = afterDelete.first { it.title.contains("Flashlight", ignoreCase = true) }
        repository.deleteChecklistItem(flashlight.id)
        assertEquals(17, repository.checklistItems.first().size)

        repository.restoreDefaultChecklist()
        assertEquals(18, repository.checklistItems.first().size)
    }
}
