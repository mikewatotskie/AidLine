package com.example

import com.example.ai.ChecklistJsonParser
import com.example.ai.GeminiFirstAidService
import com.example.ai.MedicineScanParser
import com.example.ai.VisualFirstAidParser
import com.example.ai.VisualKeys
import com.example.data.model.FirstAidCatalog
import com.example.data.repository.FirstAidRepository
import com.example.ui.components.AiTextFormatter
import com.example.ui.components.FirstAidVisuals
import com.example.ui.components.FormattedBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirstAidUnitTest {

    @Test
    fun catalogContainsAllTenRequiredFirstAidTopics() {
        val guides = FirstAidCatalog.guides
        assertEquals(10, guides.size)
        val expectedIds = setOf(
            "severe_bleeding",
            "burns",
            "choking",
            "cpr_cardiac",
            "sprains_strains",
            "nosebleeds",
            "fainting",
            "seizures",
            "heat_illness",
            "suspected_fractures"
        )
        assertEquals(expectedIds, guides.map { it.id }.toSet())
        guides.forEach { guide ->
            assertTrue("Guide ${guide.id} must have steps", guide.steps.size >= 3)
            assertTrue("Guide ${guide.id} must have escalation signs", guide.escalateSigns.isNotEmpty())
            assertTrue("Guide ${guide.id} must have source metadata", guide.sourceOrganization.isNotBlank())
            assertTrue("Guide ${guide.id} must have review date", guide.reviewDate.isNotBlank())
        }
    }

    @Test
    fun defaultChecklistContainsEighteenItems() {
        val items = FirstAidRepository.defaultEighteenChecklistItems()
        assertEquals(18, items.size)
        assertEquals(12, items.count { it.isCompleted })
    }

    @Test
    fun checklistJsonParserValidatesStructuredGeminiPayload() {
        val validJson = """
            {
              "householdSummary": "4-person household preparing for flooding and earthquake.",
              "items": [
                {
                  "title": "Drinking water",
                  "category": "Water",
                  "subtitle": "36L for 4 people (72 hours)",
                  "quantity": "36 liters sealed water",
                  "storageLocation": "Ground floor shelf",
                  "guidanceNote": "Store 3L per person per day and rotate every 6 months."
                },
                {
                  "title": "Emergency whistle",
                  "category": "UnknownCategory",
                  "subtitle": "Signal responders",
                  "quantity": "4 whistles",
                  "storageLocation": "Go-Bag front pocket",
                  "guidanceNote": "Keep one whistle per household member."
                }
              ]
            }
        """.trimIndent()

        val result = ChecklistJsonParser.parseAndValidate(validJson)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals(2, payload.items.size)
        assertEquals("Water", payload.items[0].category)
        assertEquals("Safety", payload.items[1].category) // unknown category safely normalized
    }

    @Test
    fun checklistJsonParserRejectsMalformedOrEmptyPayloads() {
        assertTrue(ChecklistJsonParser.parseAndValidate("").isFailure)
        assertTrue(ChecklistJsonParser.parseAndValidate("{not-json}").isFailure)
        assertTrue(ChecklistJsonParser.parseAndValidate("""{"householdSummary":"x","items":[]}""").isFailure)
    }

    @Test
    fun structuredAiAnswerParserExtractsAllThreeSafetySections() {
        val sample = """
            GENERAL REFERENCE:
            - Hold the burned area under cool running water for 20 minutes.
            - Cover loosely with clean non-stick gauze.

            WHEN TO SEEK HELP:
            Call 911 if the burn is deep, larger than the palm, or affects the face or airway.

            SOURCE NOTE:
            Educational overview aligned with Red Cross first-aid principles. Verify with official guidelines.
        """.trimIndent()

        val parsed = GeminiFirstAidService.parseStructuredAnswer(sample)
        assertTrue(parsed.generalReference.contains("20 minutes"))
        assertTrue(parsed.whenToSeekHelp.contains("Call 911"))
        assertTrue(parsed.referenceNote.contains("Red Cross"))
    }

    @Test
    fun aiTextFormatterStripsAllRawMarkdownAsterisksCleanly() {
        val rawMarkdown = """
            * Medical adhesive tape
            * **Tools & Protective Gear:**
            * Disposable non-latex gloves
            * A written list of emergency phone numbers (including **911**, local barangay)
        """.trimIndent()

        val blocks = AiTextFormatter.parseBlocks(rawMarkdown)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is FormattedBlock.Bullet)
        assertTrue(blocks[1] is FormattedBlock.Heading)
        assertEquals("Tools & Protective Gear", (blocks[1] as FormattedBlock.Heading).text)

        val inline = AiTextFormatter.toStyledInlineText((blocks[3] as FormattedBlock.Bullet).text)
        assertFalse("Styled inline text must not contain asterisks", inline.text.contains("*"))
        assertTrue(inline.text.contains("911"))

        val preview = AiTextFormatter.sanitizePlainPreview(rawMarkdown)
        assertFalse("Plain preview must not contain asterisks", preview.contains("*"))
    }

    @Test
    fun medicineScanParserValidatesFeverMedicineAndUnclearScans() {
        val validScanJson = """
            {
              "isMedicineDetected": true,
              "medicineName": "Paracetamol 500 mg",
              "medicineCategory": "Fever reducer & pain reliever (Antipyretic / Analgesic)",
              "readabilityConfidence": "Clear",
              "activeIngredients": ["Paracetamol 500 mg"],
              "commonUses": ["Relief of fever", "Relief of mild-to-moderate headache and body aches"],
              "feverAndSymptomNote": "Commonly used as an over-the-counter fever reducer, including for high fever alongside medical evaluation.",
              "generalSafetyPrecautions": ["Check expiry date on the blister pack", "Avoid taking multiple products containing paracetamol at once"],
              "whenToSeekEmergencyCare": "Call 911 if fever is accompanied by confusion, seizure, stiff neck, or trouble breathing.",
              "medicalDisclaimer": "Educational reference only; verify with a doctor or pharmacist."
            }
        """.trimIndent()

        val parsed = MedicineScanParser.parseAndValidate(validScanJson).getOrThrow()
        assertTrue(parsed.isMedicineDetected)
        assertEquals("Paracetamol 500 mg", parsed.medicineName)
        assertEquals("Clear", parsed.readabilityConfidence)
        assertEquals(1, parsed.activeIngredients.size)
        assertTrue(parsed.feverAndSymptomNote.contains("fever"))

        assertTrue(MedicineScanParser.parseAndValidate("").isFailure)
        assertTrue(MedicineScanParser.parseAndValidate("{bad-json").isFailure)
    }

    @Test
    fun visualFirstAidParserHandlesCompoundTraumaAndStrokeStepsWithoutAsterisks() {
        val traumaJson = """
            {
              "emergencyPriority": true,
              "summaryText": "A bleeding and misaligned leg indicates possible open or severe fracture. Call **911** immediately and control bleeding gently without moving the bone.",
              "steps": [
                {
                  "stepNumber": "01",
                  "title": "Check scene safety and call 911",
                  "supportingText": "Ensure traffic or hazards are clear, then put **911** on speakerphone right away.",
                  "doNotWarning": "",
                  "visualKey": "SCENE_SAFETY_911"
                },
                {
                  "stepNumber": "02",
                  "title": "Control bleeding with clean gauze",
                  "supportingText": "Place sterile gauze over the wound and press gently around any protruding bone.",
                  "doNotWarning": "Do not press directly on exposed bone or remove soaked dressings.",
                  "visualKey": "BLEEDING_PRESSURE"
                },
                {
                  "stepNumber": "03",
                  "title": "Immobilize the leg as found",
                  "supportingText": "Place folded towels on both sides of the leg so it stays still until responders arrive.",
                  "doNotWarning": "Do not straighten, twist, or push the misaligned leg back into place.",
                  "visualKey": "FRACTURE_IMMOBILIZE"
                }
              ],
              "whenToSeekHelp": "Call 911 immediately for any misaligned limb, heavy bleeding, pale clammy skin, or shock.",
              "referenceNote": "Educational reference aligned with Red Cross / IFRC first-aid principles.",
              "customDiagramPrompt": "Clean Red Cross flat diagram showing gentle gauze pressure and towel padding around an injured lower leg without straightening."
            }
        """.trimIndent()

        val parsed = VisualFirstAidParser.parseAndValidate(traumaJson).getOrThrow()
        assertTrue(parsed.emergencyPriority)
        assertFalse("Summary must not contain raw markdown asterisks", parsed.summaryText.contains("*"))
        assertEquals(3, parsed.steps.size)
        assertEquals(VisualKeys.SCENE_SAFETY_911, parsed.steps[0].visualKey)
        assertEquals(VisualKeys.BLEEDING_PRESSURE, parsed.steps[1].visualKey)
        assertEquals(VisualKeys.FRACTURE_IMMOBILIZE, parsed.steps[2].visualKey)
        assertTrue(parsed.steps[2].doNotWarning.contains("straighten"))

        // Round-trip Room JSON serialization
        val serialized = VisualFirstAidParser.serializeSteps(parsed.steps)
        val deserialized = VisualFirstAidParser.deserializeSteps(serialized)
        assertEquals(parsed.steps, deserialized)

        // Reject malformed inputs
        assertTrue(VisualFirstAidParser.parseAndValidate("").isFailure)
        assertTrue(VisualFirstAidParser.parseAndValidate("{broken").isFailure)
    }

    @Test
    fun firstAidVisualsResolveAllTenVisualKeysAndCatalogGuides() {
        VisualKeys.allKeys.forEach { key ->
            val asset = FirstAidVisuals.assetForKey(key)
            assertEquals(key, asset.key)
            assertNotEquals(0, asset.drawableRes)
            assertTrue(asset.badgeLabel.isNotBlank())
            assertTrue(asset.contentDescription.isNotBlank())
            assertTrue("Visual $key should define animated GIF-style motion phases", asset.motionPhases.size >= 3)
            asset.motionPhases.forEach { phase ->
                assertTrue("Motion phase must not be blank", phase.isNotBlank())
            }
        }

        FirstAidCatalog.guides.forEach { guide ->
            val guideAsset = FirstAidVisuals.assetForGuideId(guide.id)
            assertNotEquals(0, guideAsset.drawableRes)
            assertTrue(guideAsset.contentDescription.isNotBlank())
            assertTrue(guideAsset.motionPhases.size >= 3)
        }

        assertNotEquals(0, R.drawable.img_item_flashlight)
    }

    @Test
    fun checklistItemVisualsResolveUniqueImagesForAllEighteenDefaultItems() {
        val defaultItems = FirstAidRepository.defaultEighteenChecklistItems()
        val resolvedDrawables = defaultItems.map { item ->
            val spec = com.example.ui.components.ChecklistItemVisuals.resolve(item.title, item.category)
            assertNotEquals("Item ${item.title} must resolve to a real drawable", 0, spec.drawableRes)
            assertTrue(spec.caption.isNotBlank())
            assertTrue(spec.contentDescription.isNotBlank())
            spec.drawableRes
        }
        assertEquals(
            "All 18 default emergency kit items must each have their own distinct real image",
            18,
            resolvedDrawables.toSet().size
        )

        // Custom user-added items must also resolve to real category images
        val customSpec = com.example.ui.components.ChecklistItemVisuals.resolve("Emergency blanket", "Safety")
        assertNotEquals(0, customSpec.drawableRes)
    }

    @Test
    fun medicineScanSummaryFormatsCleanlyForSavedHistory() {
        val sample = com.example.ai.MedicineScanResult(
            isMedicineDetected = true,
            medicineName = "Paracetamol 500 mg",
            medicineCategory = "Fever reducer & pain reliever",
            readabilityConfidence = "Clear",
            activeIngredients = listOf("Paracetamol 500 mg"),
            commonUses = listOf("Fever relief", "Mild headache relief"),
            feverAndSymptomNote = "Commonly used as an over-the-counter fever reducer.",
            generalSafetyPrecautions = listOf("Check expiry date", "Consult a doctor for persistent fever"),
            whenToSeekEmergencyCare = "Call 911 for trouble breathing or seizures.",
            medicalDisclaimer = "Educational reference only."
        )
        val summary = GeminiFirstAidService.formatMedicineScanSummary(sample)
        assertTrue(summary.contains("Paracetamol 500 mg"))
        assertTrue(summary.contains("Active ingredients: Paracetamol 500 mg"))
        assertTrue(summary.contains("Common uses:"))
        assertTrue(summary.contains("Safety precautions:"))
        assertFalse("Saved scan summary must not contain raw markdown asterisks", summary.contains("*"))
    }

    @Test
    fun cprCadenceMathComputesAccurateIntervalsCyclesAndTimers() {
        assertEquals(600L, com.example.audio.CprCadenceMath.beatIntervalMs(100))
        assertEquals(545L, com.example.audio.CprCadenceMath.beatIntervalMs(110))
        assertEquals(500L, com.example.audio.CprCadenceMath.beatIntervalMs(120))
        // Clamped safely to clinical 100–120 BPM band
        assertEquals(600L, com.example.audio.CprCadenceMath.beatIntervalMs(70))
        assertEquals(500L, com.example.audio.CprCadenceMath.beatIntervalMs(160))

        // Hands-Only continuous mode never pauses for breaths
        val handsOnly30 = com.example.audio.CprCadenceMath.advanceCompression(
            totalCompressions = 29,
            compressionsInCycle = 29,
            completedCycles = 0,
            mode = com.example.audio.CprMode.HANDS_ONLY
        )
        assertEquals(30, handsOnly30.totalCompressions)
        assertEquals(1, handsOnly30.completedCycles)
        assertFalse(handsOnly30.enterBreathPause)

        // 30:2 Trained mode triggers breath pause on compression 30
        val trained29 = com.example.audio.CprCadenceMath.advanceCompression(
            totalCompressions = 28,
            compressionsInCycle = 28,
            completedCycles = 0,
            mode = com.example.audio.CprMode.CYCLE_30_2
        )
        assertFalse(trained29.enterBreathPause)
        assertEquals(29, trained29.compressionsInCycle)

        val trained30 = com.example.audio.CprCadenceMath.advanceCompression(
            totalCompressions = 29,
            compressionsInCycle = 29,
            completedCycles = 0,
            mode = com.example.audio.CprMode.CYCLE_30_2
        )
        assertTrue(trained30.enterBreathPause)
        assertEquals(30, trained30.totalCompressions)
        assertEquals(1, trained30.completedCycles)

        // 2-minute rescuer switch alerts
        assertFalse(com.example.audio.CprCadenceMath.shouldTriggerRescuerSwitch(0))
        assertFalse(com.example.audio.CprCadenceMath.shouldTriggerRescuerSwitch(60))
        assertTrue(com.example.audio.CprCadenceMath.shouldTriggerRescuerSwitch(120))
        assertTrue(com.example.audio.CprCadenceMath.shouldTriggerRescuerSwitch(240))

        // Elapsed formatting
        assertEquals("00:00", com.example.audio.CprCadenceMath.formatElapsed(0))
        assertEquals("02:05", com.example.audio.CprCadenceMath.formatElapsed(125))
    }

    @Test
    fun spokenStepBuildsCleanOfflineNarrationWithSafetyWarnings() {
        val step = com.example.audio.SpokenStep(
            stepNumber = "02",
            title = "Apply firm direct pressure",
            body = "- Place **clean gauze** over the wound and press firmly.",
            warning = "Do not remove soaked dressings."
        )
        val narration = step.buildNarrationText()
        assertTrue(narration.startsWith("Step 2."))
        assertTrue(narration.contains("Apply firm direct pressure."))
        assertTrue(narration.contains("Place clean gauze over the wound and press firmly."))
        assertTrue(narration.contains("Important safety warning: Do not remove soaked dressings."))
        assertFalse("Spoken narration must never contain raw markdown asterisks", narration.contains("*"))
    }

    @Test
    fun rapidTriageGraphHasValidTransitionsAndCatalogGuideLinks() {
        val allNodeIds = com.example.triage.RapidTriageGraph.allNodes.map { it.id }.toSet()
        assertTrue(com.example.triage.RapidTriageGraph.ROOT_NODE_ID in allNodeIds)

        // Verify every question option points to a valid existing node
        com.example.triage.RapidTriageGraph.allNodes
            .filterIsInstance<com.example.triage.TriageNode.Question>()
            .forEach { q ->
                assertTrue("Question ${q.id} must have at least 2 options", q.options.size >= 2)
                q.options.forEach { opt ->
                    assertTrue(
                        "Option ${opt.id} points to missing node ${opt.nextNodeId}",
                        opt.nextNodeId in allNodeIds
                    )
                }
            }

        // Verify every outcome resolves to a real verified FirstAidCatalog guide
        val catalogIds = FirstAidCatalog.guides.map { it.id }.toSet()
        val outcomes = com.example.triage.RapidTriageGraph.allOutcomes
        assertTrue("Expected rich clinical triage outcomes", outcomes.size >= 12)
        outcomes.forEach { outcome ->
            assertTrue(
                "Outcome ${outcome.id} references unknown guide ${outcome.primaryGuideId}",
                outcome.primaryGuideId in catalogIds
            )
            assertTrue("Outcome ${outcome.id} must have immediate steps", outcome.immediateSteps.size >= 3)
            assertTrue("Outcome ${outcome.id} must have SOS reason preset", outcome.sosReasonPreset.isNotBlank())
        }

        // Spot-check critical unresponsive + not breathing -> CPR RED outcome
        val cprOutcome = com.example.triage.RapidTriageGraph.nodeById("out_cardiac_cpr")
            as com.example.triage.TriageNode.Outcome
        assertEquals(com.example.triage.TriagePriority.RED, cprOutcome.priority)
        assertTrue(cprOutcome.recommendCpr)
        assertTrue(cprOutcome.recommendCall911)
    }

    @Test
    fun sosPayloadFormatterHandlesLiveGpsAndOfflineManualFallback() {
        // Live Manila coordinates
        val coords = com.example.location.SosPayloadFormatter.formatDecimalCoordinates(14.5995, 120.9842)
        assertEquals("14.59950° N, 120.98420° E", coords)

        val southernWest = com.example.location.SosPayloadFormatter.formatDecimalCoordinates(-33.8688, -70.6693)
        assertEquals("33.86880° S, 70.66930° W", southernWest)

        val mapsUrl = com.example.location.SosPayloadFormatter.buildGoogleMapsUrl(14.5995, 120.9842)
        assertEquals("https://maps.google.com/?q=14.59950,120.98420", mapsUrl)

        val fullSms = com.example.location.SosPayloadFormatter.buildSosMessage(
            emergencyNote = "Medical emergency — need ambulance",
            latitude = 14.5995,
            longitude = 120.9842,
            accuracyMeters = 12.4f,
            resolvedAddress = "Ermita, Manila",
            manualLandmark = "Near Rizal Park main gate"
        )
        assertTrue(fullSms.contains("SOS EMERGENCY: Medical emergency — need ambulance"))
        assertTrue(fullSms.contains("14.59950° N, 120.98420° E (±12m)"))
        assertTrue(fullSms.contains("https://maps.google.com/?q=14.59950,120.98420"))
        assertTrue(fullSms.contains("Area: Ermita, Manila"))
        assertTrue(fullSms.contains("Landmark: Near Rizal Park main gate"))

        // Offline / permission-denied manual landmark fallback
        val manualOnlySms = com.example.location.SosPayloadFormatter.buildSosMessage(
            emergencyNote = "Typhoon flood / trapped",
            latitude = null,
            longitude = null,
            accuracyMeters = null,
            resolvedAddress = null,
            manualLandmark = "2nd floor Brgy San Isidro"
        )
        assertTrue(manualOnlySms.contains("Landmark: 2nd floor Brgy San Isidro"))
        assertFalse(manualOnlySms.contains("GPS signal pending"))
    }

    @Test
    fun responderHandoffFormatterBuildsChronologicalMedicalIdAndIncidentReport() {
        val emptyProfile = com.example.data.local.MedicalIdEntity()
        assertFalse("Blank Medical ID should not report as configured", emptyProfile.isConfigured)

        val profile = com.example.data.local.MedicalIdEntity(
            fullName = "Juan Dela Cruz",
            ageOrBirthYear = "34",
            bloodType = "O+",
            allergies = "Penicillin, Shellfish",
            medicalConditions = "Asthma",
            medications = "Salbutamol inhaler",
            emergencyNotes = "Nearest hospital: PGH",
            iceContactName = "Maria Dela Cruz",
            iceContactRelation = "Spouse",
            iceContactPhone = "09171234567"
        )
        assertTrue(profile.isConfigured)

        val utc = java.util.TimeZone.getTimeZone("UTC")
        val baseTime = 1_700_000_000_000L // deterministic epoch ms
        // Intentionally pass newest-first to verify chronological sorting in ER handoff
        val events = listOf(
            com.example.data.local.IncidentEventEntity(
                id = 2L,
                eventType = "INTERVENTION",
                title = "Medication Given",
                detailNote = "2 puffs Salbutamol",
                timestampMillis = baseTime + 135_000L // +2m 15s
            ),
            com.example.data.local.IncidentEventEntity(
                id = 1L,
                eventType = "CRITICAL",
                title = "911 Called",
                detailNote = "Ambulance dispatched",
                timestampMillis = baseTime
            )
        )

        assertEquals("T+0m", com.example.responder.ResponderHandoffFormatter.formatRelativeDelta(baseTime, baseTime))
        assertEquals("+2m 15s", com.example.responder.ResponderHandoffFormatter.formatRelativeDelta(baseTime, baseTime + 135_000L))
        assertEquals("+1h 05m", com.example.responder.ResponderHandoffFormatter.formatRelativeDelta(baseTime, baseTime + 3_900_000L))

        val report = com.example.responder.ResponderHandoffFormatter.buildErHandoffReport(
            profile = profile,
            events = events,
            timeZone = utc
        )
        assertTrue(report.contains("Juan Dela Cruz"))
        assertTrue(report.contains("Blood Type: O+"))
        assertTrue(report.contains("Allergies: Penicillin, Shellfish"))
        assertTrue(report.contains("Maria Dela Cruz (Spouse) — 09171234567"))
        assertTrue(report.contains("INCIDENT TIMELINE (2 EVENTS)"))

        val firstIdx = report.indexOf("911 Called")
        val secondIdx = report.indexOf("Medication Given")
        assertTrue("Timeline events in ER handoff must appear oldest-to-newest", firstIdx in 0 until secondIdx)
        assertTrue(report.contains("+2m 15s"))
    }

    @Test
    fun disasterBeaconMorseTimelineAndWhistleSynthAreAccurate() {
        val activeSymbols = com.example.beacon.MorseSosTimeline.activeSymbolSteps()
        assertEquals("International SOS must have exactly 9 active symbols", 9, activeSymbols.size)
        // S (0..2) dots, O (3..5) dashes, S (6..8) dots
        assertFalse(activeSymbols[0].isDash)
        assertFalse(activeSymbols[1].isDash)
        assertFalse(activeSymbols[2].isDash)
        assertTrue(activeSymbols[3].isDash)
        assertTrue(activeSymbols[4].isDash)
        assertTrue(activeSymbols[5].isDash)
        assertFalse(activeSymbols[6].isDash)
        assertFalse(activeSymbols[7].isDash)
        assertFalse(activeSymbols[8].isDash)

        // Dashes must be 3x dot duration
        assertEquals(activeSymbols[0].durationMs * 3L, activeSymbols[3].durationMs)
        assertTrue(com.example.beacon.MorseSosTimeline.totalCycleDurationMs() >= 4000L)

        // Verify 3.2 kHz rescue whistle PCM buffer is generated and non-silent
        val pcm = com.example.beacon.RescueWhistleSynth.synthesizeWhistleBlastPcm(280)
        assertEquals((44100 * 280) / 1000, pcm.size)
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("Whistle PCM should have strong acoustic amplitude", peak > 20_000)
    }
}
