package com.example.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.FirstAidCatalog
import com.example.ui.FirstAidViewModel
import com.example.ui.screens.AccessibilitySettingsScreen
import com.example.ui.screens.ChecklistItemDetailScreen
import com.example.ui.screens.Confirm911CallScreen
import com.example.ui.screens.ConfirmPrc143CallScreen
import com.example.ui.screens.CprMetronomeScreen
import com.example.ui.screens.DisasterBeaconScreen
import com.example.ui.screens.EmergencyContactsScreen
import com.example.ui.screens.EmergencyHomeScreen
import com.example.ui.screens.EmergencyToolsHubScreen
import com.example.ui.screens.FirstAidAiAssistantScreen
import com.example.ui.screens.FirstAidAiResponseScreen
import com.example.ui.screens.FirstAidGuidesScreen
import com.example.ui.screens.GpsSosLocatorScreen
import com.example.ui.screens.GuideDetailScreen
import com.example.ui.screens.HouseholdSetupScreen
import com.example.ui.screens.IncidentLogScreen
import com.example.ui.screens.LocalHospitalDirectoryScreen
import com.example.ui.screens.MedicalIdScreen
import com.example.ui.screens.MedicineScannerScreen
import com.example.ui.screens.NativeDialerHandoffScreen
import com.example.ui.screens.OfflineAiAssistantScreen
import com.example.ui.screens.OfflineSavedGuidesScreen
import com.example.ui.screens.RapidTriageScreen
import com.example.ui.screens.SeventyTwoHourChecklistScreen

@Composable
fun FirstAidNavHost(viewModel: FirstAidViewModel) {
    val navController = rememberNavController()

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val accessibilitySettings by viewModel.accessibilitySettings.collectAsStateWithLifecycle()
    val householdProfile by viewModel.householdProfile.collectAsStateWithLifecycle()
    val checklistItems by viewModel.checklistItems.collectAsStateWithLifecycle()
    val savedGuides by viewModel.savedGuides.collectAsStateWithLifecycle()
    val localContacts by viewModel.localContacts.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val liveDiagramState by viewModel.liveDiagramState.collectAsStateWithLifecycle()
    val checklistGenState by viewModel.checklistGenState.collectAsStateWithLifecycle()
    val medicineScanState by viewModel.medicineScanState.collectAsStateWithLifecycle()
    val medicalIdProfile by viewModel.medicalIdProfile.collectAsStateWithLifecycle()
    val incidentEvents by viewModel.incidentEvents.collectAsStateWithLifecycle()
    val lastOpenedGuideId by viewModel.lastOpenedGuideId.collectAsStateWithLifecycle()

    val savedGuideIds = remember(savedGuides) { savedGuides.map { it.guideId }.toSet() }
    val continueGuide = remember(lastOpenedGuideId) {
        FirstAidCatalog.findById(lastOpenedGuideId) ?: FirstAidCatalog.guides.first()
    }

    fun navigateTopTab(route: String) {
        if (route == FirstAidRoutes.HOME) {
            if (!navController.popBackStack(FirstAidRoutes.HOME, inclusive = false)) {
                navController.navigate(FirstAidRoutes.HOME) {
                    launchSingleTop = true
                }
            }
            return
        }
        navController.navigate(route) {
            popUpTo(FirstAidRoutes.HOME) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun openAiEntry() {
        navController.navigate(FirstAidRoutes.AI_ASSISTANT)
    }

    NavHost(
        navController = navController,
        startDestination = FirstAidRoutes.HOME
    ) {
        // Screen 01 — Emergency Home
        composable(FirstAidRoutes.HOME) {
            EmergencyHomeScreen(
                isOnline = isOnline,
                checklistItems = checklistItems,
                savedGuidesCount = savedGuides.size,
                incidentEventCount = incidentEvents.size,
                continueGuide = continueGuide,
                onCall911Click = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenGuides = { navigateTopTab(FirstAidRoutes.GUIDES) },
                onOpenAiAssistant = { openAiEntry() },
                onOpenChecklist = { navigateTopTab(FirstAidRoutes.CHECKLIST) },
                onOpenContacts = { navigateTopTab(FirstAidRoutes.CONTACTS) },
                onOpenOfflineLibrary = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) },
                onOpenAccessibility = { navController.navigate(FirstAidRoutes.ACCESSIBILITY) },
                onOpenGuideDetail = { guideId ->
                    viewModel.markGuideOpened(guideId)
                    navController.navigate(FirstAidRoutes.guideDetail(guideId))
                },
                onOpenCprMetronome = {
                    navController.navigate(FirstAidRoutes.CPR_METRONOME)
                },
                onOpenRapidTriage = {
                    navController.navigate(FirstAidRoutes.RAPID_TRIAGE)
                },
                onOpenToolsHub = {
                    navController.navigate(FirstAidRoutes.TOOLS_HUB)
                },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 02 — Confirm 911 Call
        composable(FirstAidRoutes.CONFIRM_911) {
            Confirm911CallScreen(
                onBack = { navController.popBackStack() },
                onConfirmOpenDialer = {
                    navController.navigate(
                        FirstAidRoutes.dialerHandoff("National Emergency Hotline", "911")
                    )
                }
            )
        }

        // Screen 03 — First Aid Guides
        composable(FirstAidRoutes.GUIDES) {
            FirstAidGuidesScreen(
                savedGuideIds = savedGuideIds,
                onBack = { navController.popBackStack() },
                onOpenGuideDetail = { guideId ->
                    viewModel.markGuideOpened(guideId)
                    navController.navigate(FirstAidRoutes.guideDetail(guideId))
                },
                onOpenOfflineLibrary = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 04 — Guide Detail
        composable(
            route = FirstAidRoutes.GUIDE_DETAIL,
            arguments = listOf(navArgument("guideId") { type = NavType.StringType })
        ) { backStackEntry ->
            val guideId = backStackEntry.arguments?.getString("guideId").orEmpty()
            val guide = FirstAidCatalog.findById(guideId) ?: FirstAidCatalog.guides.first()
            val isSaved by viewModel.observeIsGuideSaved(guide.id)
                .collectAsStateWithLifecycle(initialValue = guide.id in savedGuideIds)

            GuideDetailScreen(
                guide = guide,
                isSavedOffline = isSaved,
                onBack = { navController.popBackStack() },
                onSaveOfflineSnapshot = { viewModel.saveGuideOffline(guide) },
                onOpenOfflineLibrary = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) },
                onOpenCprMetronome = { navController.navigate(FirstAidRoutes.CPR_METRONOME) },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // Screen 05 — FirstAid AI Assistant
        composable(FirstAidRoutes.AI_ASSISTANT) {
            FirstAidAiAssistantScreen(
                isOnline = isOnline,
                history = aiHistory,
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onSubmitQuestion = { question ->
                    viewModel.askFirstAidQuestion(question)
                    navController.navigate(FirstAidRoutes.AI_RESPONSE)
                },
                onOpenHistoryMessage = { message ->
                    viewModel.openPastAiMessage(message)
                    navController.navigate(FirstAidRoutes.AI_RESPONSE)
                },
                onOpenOfflineAi = { navController.navigate(FirstAidRoutes.OFFLINE_AI) },
                onOpenMedicineScanner = {
                    navController.navigate(FirstAidRoutes.MEDICINE_SCANNER)
                }
            )
        }

        // Screen 06 — FirstAid AI Response
        composable(FirstAidRoutes.AI_RESPONSE) {
            FirstAidAiResponseScreen(
                isOnline = isOnline,
                uiState = aiUiState,
                liveDiagramState = liveDiagramState,
                onBack = { navController.popBackStack() },
                onAskAnotherQuestion = {
                    viewModel.resetAiStateForNewQuestion()
                    if (!navController.popBackStack(FirstAidRoutes.AI_ASSISTANT, inclusive = false)) {
                        navController.navigate(FirstAidRoutes.AI_ASSISTANT)
                    }
                },
                onSubmitFollowUp = { followUp ->
                    viewModel.askFollowUpOnCurrentTopic(followUp)
                },
                onRetryQuestion = { question ->
                    viewModel.askFirstAidQuestion(question)
                },
                onToggleSaveAnswer = { msg -> viewModel.toggleSaveCurrentAiAnswer(msg) },
                onGenerateCustomDiagram = { prompt ->
                    viewModel.generateCustomVisualDiagram(prompt)
                },
                onOpenOfflineGuides = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // Screen 07 — Household Setup
        composable(FirstAidRoutes.HOUSEHOLD_SETUP) {
            HouseholdSetupScreen(
                profile = householdProfile,
                genState = checklistGenState,
                onBack = { navController.popBackStack() },
                onGenerateChecklist = { updatedProfile ->
                    viewModel.generatePersonalizedChecklist(updatedProfile) {
                        navController.navigate(FirstAidRoutes.CHECKLIST) {
                            popUpTo(FirstAidRoutes.HOUSEHOLD_SETUP) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onOpenSavedChecklist = {
                    navController.navigate(FirstAidRoutes.CHECKLIST) {
                        popUpTo(FirstAidRoutes.HOUSEHOLD_SETUP) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onResetGenState = { viewModel.resetChecklistGenState() }
            )
        }

        // Screen 08 — 72-Hour Checklist
        composable(FirstAidRoutes.CHECKLIST) {
            SeventyTwoHourChecklistScreen(
                items = checklistItems,
                profile = householdProfile,
                onBack = { navController.popBackStack() },
                onOpenHouseholdSetup = {
                    viewModel.resetChecklistGenState()
                    navController.navigate(FirstAidRoutes.HOUSEHOLD_SETUP)
                },
                onToggleItem = { id, checked -> viewModel.toggleChecklistItem(id, checked) },
                onOpenItemDetail = { id ->
                    navController.navigate(FirstAidRoutes.checklistItemDetail(id))
                },
                onAddItem = { title, category, quantity, storage ->
                    viewModel.addChecklistItem(
                        title = title,
                        category = category,
                        quantity = quantity,
                        storageLocation = storage,
                        guidanceNote = ""
                    )
                },
                onDeleteItem = { id -> viewModel.deleteChecklistItem(id) },
                onRestoreDefaults = { viewModel.restoreDefaultChecklist() },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 09 — Checklist Item Detail
        composable(
            route = FirstAidRoutes.CHECKLIST_ITEM_DETAIL,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getLong("itemId") ?: -1L
            val item by viewModel.observeChecklistItem(itemId)
                .collectAsStateWithLifecycle(initialValue = checklistItems.firstOrNull { it.id == itemId })

            ChecklistItemDetailScreen(
                item = item,
                onBack = { navController.popBackStack() },
                onSaveAndToggleComplete = { updated -> viewModel.saveChecklistItemEdits(updated) },
                onSaveOnly = { updated -> viewModel.saveChecklistItemEdits(updated) },
                onDeleteItem = { id -> viewModel.deleteChecklistItem(id) }
            )
        }

        // Screen 10 — Emergency Contacts
        composable(FirstAidRoutes.CONTACTS) {
            EmergencyContactsScreen(
                localContacts = localContacts,
                onBack = { navController.popBackStack() },
                onOpenConfirm911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenConfirmPrc143 = { navController.navigate(FirstAidRoutes.CONFIRM_PRC_143) },
                onOpenLocalHospitals = { navController.navigate(FirstAidRoutes.LOCAL_HOSPITALS) },
                onOpenAccessibility = { navController.navigate(FirstAidRoutes.ACCESSIBILITY) },
                onDialLocalContact = { name, number ->
                    navController.navigate(FirstAidRoutes.dialerHandoff(name, number))
                },
                onSaveLocalContact = { viewModel.saveLocalContact(it) },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 11 — Confirm PRC 143 Call
        composable(FirstAidRoutes.CONFIRM_PRC_143) {
            ConfirmPrc143CallScreen(
                onBack = { navController.popBackStack() },
                onConfirmOpenDialer = {
                    navController.navigate(
                        FirstAidRoutes.dialerHandoff("Philippine Red Cross", "143")
                    )
                }
            )
        }

        // Screen 12 — Local Hospital Directory
        composable(FirstAidRoutes.LOCAL_HOSPITALS) {
            LocalHospitalDirectoryScreen(
                contacts = localContacts,
                onBack = { navController.popBackStack() },
                onSaveContact = { viewModel.saveLocalContact(it) },
                onDeleteContact = { viewModel.deleteLocalContact(it) },
                onDialContact = { name, number ->
                    navController.navigate(FirstAidRoutes.dialerHandoff(name, number))
                }
            )
        }

        // Screen 13 — Offline Saved Guides
        composable(FirstAidRoutes.OFFLINE_LIBRARY) {
            OfflineSavedGuidesScreen(
                savedGuides = savedGuides,
                onBack = { navController.popBackStack() },
                onOpenGuideDetail = { guideId ->
                    viewModel.markGuideOpened(guideId)
                    navController.navigate(FirstAidRoutes.guideDetail(guideId))
                },
                onRemoveSavedGuide = { guideId -> viewModel.removeSavedGuide(guideId) },
                onRestoreAllGuides = { viewModel.saveAllGuidesOffline() },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 14 — Accessibility Settings
        composable(FirstAidRoutes.ACCESSIBILITY) {
            AccessibilitySettingsScreen(
                settings = accessibilitySettings,
                onBack = { navController.popBackStack() },
                onSelectTextScale = { viewModel.setTextScalePercent(it) },
                onSelectThemeMode = { viewModel.setThemeMode(it) },
                onToggleHighContrast = { viewModel.setHighContrast(it) },
                onNavigateTab = { navigateTopTab(it) }
            )
        }

        // Screen 15 — Offline AI Assistant
        composable(FirstAidRoutes.OFFLINE_AI) {
            OfflineAiAssistantScreen(
                savedAnswers = aiHistory.filter { it.isSaved },
                onBack = { navController.popBackStack() },
                onOpenSavedGuides = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) },
                onOpenChecklist = { navigateTopTab(FirstAidRoutes.CHECKLIST) },
                onOpenContacts = { navigateTopTab(FirstAidRoutes.CONTACTS) },
                onOpenSavedAnswer = { msg ->
                    viewModel.openPastAiMessage(msg)
                    navController.navigate(FirstAidRoutes.AI_RESPONSE)
                },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // Screen 16 — Native Dialer Handoff
        composable(
            route = FirstAidRoutes.DIALER_HANDOFF,
            arguments = listOf(
                navArgument("hotlineLabel") { type = NavType.StringType },
                navArgument("phoneNumber") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val hotlineLabel = Uri.decode(backStackEntry.arguments?.getString("hotlineLabel").orEmpty())
            val phoneNumber = Uri.decode(backStackEntry.arguments?.getString("phoneNumber").orEmpty())

            NativeDialerHandoffScreen(
                hotlineLabel = hotlineLabel.ifBlank { "Emergency Hotline" },
                phoneNumber = phoneNumber.ifBlank { "911" },
                onReturnToApp = {
                    navController.popBackStack(FirstAidRoutes.HOME, inclusive = false)
                },
                onBack = { navController.popBackStack() }
            )
        }

        // Multimodal Medicine Label Scanner
        composable(FirstAidRoutes.MEDICINE_SCANNER) {
            MedicineScannerScreen(
                isOnline = isOnline,
                scanState = medicineScanState,
                onBack = { navController.popBackStack() },
                onAnalyzeUri = { uri, question ->
                    viewModel.scanMedicineUri(uri, question)
                },
                onRetryLastScan = { question ->
                    viewModel.retryLastMedicineScan(question)
                },
                onResetScan = { viewModel.resetMedicineScan() },
                onAskMedicineFollowUp = { followUpQuestion ->
                    viewModel.askMedicineFollowUp(followUpQuestion)
                },
                onToggleSaveScan = { viewModel.toggleSaveScannedMedicine() },
                onOpenSavedHistory = {
                    navController.navigate(FirstAidRoutes.AI_ASSISTANT) {
                        launchSingleTop = true
                    }
                },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenOfflineGuides = { navController.navigate(FirstAidRoutes.OFFLINE_LIBRARY) }
            )
        }

        // 100% Offline Hands-Free CPR Metronome Console
        composable(FirstAidRoutes.CPR_METRONOME) {
            CprMetronomeScreen(
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // 100% Offline Rapid Triage Decision Tree Console
        composable(FirstAidRoutes.RAPID_TRIAGE) {
            RapidTriageScreen(
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenCprMetronome = { navController.navigate(FirstAidRoutes.CPR_METRONOME) },
                onOpenGuideDetail = { guideId ->
                    viewModel.markGuideOpened(guideId)
                    navController.navigate(FirstAidRoutes.guideDetail(guideId))
                },
                onOpenGpsSos = { preset ->
                    navController.navigate(FirstAidRoutes.gpsSos(preset))
                },
                onOpenAiAssistant = { openAiEntry() }
            )
        }

        // Live GPS SOS Locator & Dispatcher Coordinate Console
        composable(
            route = FirstAidRoutes.GPS_SOS,
            arguments = listOf(
                navArgument("reason") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val reasonPreset = Uri.decode(backStackEntry.arguments?.getString("reason").orEmpty())
            GpsSosLocatorScreen(
                isOnline = isOnline,
                initialReasonPreset = reasonPreset,
                localContacts = localContacts,
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenContactsDirectory = { navController.navigate(FirstAidRoutes.LOCAL_HOSPITALS) }
            )
        }

        // Unified Emergency Tools Hub (all 6 field & clinical handoff tools)
        composable(FirstAidRoutes.TOOLS_HUB) {
            EmergencyToolsHubScreen(
                isOnline = isOnline,
                medicalIdProfile = medicalIdProfile,
                incidentEventCount = incidentEvents.size,
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) },
                onOpenRapidTriage = { navController.navigate(FirstAidRoutes.RAPID_TRIAGE) },
                onOpenCprMetronome = { navController.navigate(FirstAidRoutes.CPR_METRONOME) },
                onOpenGpsSos = { navController.navigate(FirstAidRoutes.gpsSos()) },
                onOpenDisasterBeacon = { navController.navigate(FirstAidRoutes.DISASTER_BEACON) },
                onOpenMedicalId = { navController.navigate(FirstAidRoutes.MEDICAL_ID) },
                onOpenIncidentLog = { navController.navigate(FirstAidRoutes.INCIDENT_LOG) },
                onOpenMedicineScanner = { navController.navigate(FirstAidRoutes.MEDICINE_SCANNER) }
            )
        }

        // Offline Personal Medical ID (ICE Responder Card)
        composable(FirstAidRoutes.MEDICAL_ID) {
            MedicalIdScreen(
                profile = medicalIdProfile,
                onBack = { navController.popBackStack() },
                onSaveProfile = { updated -> viewModel.saveMedicalId(updated) },
                onCallIceContact = { name, number ->
                    navController.navigate(FirstAidRoutes.dialerHandoff(name, number))
                },
                onOpenIncidentLog = { navController.navigate(FirstAidRoutes.INCIDENT_LOG) },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // Offline Responder Incident Timeline Logger
        composable(FirstAidRoutes.INCIDENT_LOG) {
            IncidentLogScreen(
                medicalIdProfile = medicalIdProfile,
                events = incidentEvents,
                onBack = { navController.popBackStack() },
                onLogEvent = { type, title, detail ->
                    viewModel.logIncidentEvent(type, title, detail)
                },
                onDeleteEvent = { id -> viewModel.deleteIncidentEvent(id) },
                onClearAllEvents = { viewModel.clearIncidentLog() },
                onOpenMedicalId = { navController.navigate(FirstAidRoutes.MEDICAL_ID) },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }

        // 100% Offline Disaster SOS Beacon (Torch Morse + 3.2 kHz Whistle + Screen Lantern)
        composable(FirstAidRoutes.DISASTER_BEACON) {
            DisasterBeaconScreen(
                onBack = { navController.popBackStack() },
                onCall911 = { navController.navigate(FirstAidRoutes.CONFIRM_911) }
            )
        }
    }
}
