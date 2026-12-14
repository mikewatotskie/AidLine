package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BitmapUtils
import com.example.ai.GeminiFirstAidService
import com.example.ai.MedicineScanResult
import com.example.ai.NetworkStatusMonitor
import com.example.ai.VisualFirstAidParser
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
import com.example.data.preferences.AccessibilityPreferencesRepository
import com.example.data.preferences.AccessibilitySettings
import com.example.data.repository.FirstAidRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FirstAidViewModel"

sealed interface AiResponseUiState {
    data object Idle : AiResponseUiState
    data class Loading(
        val question: String,
        val statusNote: String = "Preparing visual first-aid steps and safety checks..."
    ) : AiResponseUiState
    data class Success(val message: AiMessageEntity) : AiResponseUiState
    data class Error(val question: String, val errorMessage: String, val isOfflineError: Boolean = false) : AiResponseUiState
}

sealed interface LiveDiagramUiState {
    data object Idle : LiveDiagramUiState
    data object Loading : LiveDiagramUiState
    data class Success(val bitmap: Bitmap) : LiveDiagramUiState
    data class Error(val message: String, val isOfflineError: Boolean = false) : LiveDiagramUiState
}

sealed interface ChecklistGenUiState {
    data object Idle : ChecklistGenUiState
    data object Loading : ChecklistGenUiState
    data class Success(val summary: String, val itemCount: Int) : ChecklistGenUiState
    data class Error(val message: String, val isOffline: Boolean = false) : ChecklistGenUiState
}

data class MedicineFollowUpTurn(
    val messageId: Long,
    val question: String,
    val answerText: String,
    val whenToSeekHelp: String,
    val referenceNote: String
)

sealed interface MedicineScanUiState {
    data object Idle : MedicineScanUiState
    data class Loading(val bitmap: Bitmap) : MedicineScanUiState
    data class Success(
        val bitmap: Bitmap,
        val result: MedicineScanResult,
        val savedMessageId: Long,
        val isSaved: Boolean = true,
        val followUpTurns: List<MedicineFollowUpTurn> = emptyList(),
        val isFollowUpLoading: Boolean = false,
        val followUpError: String? = null
    ) : MedicineScanUiState
    data class Error(
        val bitmap: Bitmap? = null,
        val message: String,
        val isOfflineError: Boolean = false
    ) : MedicineScanUiState
}

class FirstAidViewModel(application: Application) : AndroidViewModel(application) {

    private val database = FirstAidDatabase.getInstance(application)
    private val repository = FirstAidRepository(database)
    private val accessibilityRepo = AccessibilityPreferencesRepository(application)
    private val networkMonitor = NetworkStatusMonitor(application)
    private val geminiService = GeminiFirstAidService()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = networkMonitor.isCurrentlyOnline()
    )

    val accessibilitySettings: StateFlow<AccessibilitySettings> = accessibilityRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccessibilitySettings()
    )

    val householdProfile: StateFlow<HouseholdProfileEntity> = repository.householdProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HouseholdProfileEntity()
    )

    val checklistItems: StateFlow<List<ChecklistItemEntity>> = repository.checklistItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val savedGuides: StateFlow<List<SavedGuideSnapshotEntity>> = repository.savedGuides.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val localContacts: StateFlow<List<LocalContactEntity>> = repository.localContacts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val aiHistory: StateFlow<List<AiMessageEntity>> = repository.aiHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val medicalIdProfile: StateFlow<MedicalIdEntity> = repository.medicalIdProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MedicalIdEntity()
    )

    val incidentEvents: StateFlow<List<IncidentEventEntity>> = repository.incidentEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _aiUiState = MutableStateFlow<AiResponseUiState>(AiResponseUiState.Idle)
    val aiUiState: StateFlow<AiResponseUiState> = _aiUiState.asStateFlow()

    private val _liveDiagramState = MutableStateFlow<LiveDiagramUiState>(LiveDiagramUiState.Idle)
    val liveDiagramState: StateFlow<LiveDiagramUiState> = _liveDiagramState.asStateFlow()

    private val _checklistGenState = MutableStateFlow<ChecklistGenUiState>(ChecklistGenUiState.Idle)
    val checklistGenState: StateFlow<ChecklistGenUiState> = _checklistGenState.asStateFlow()

    private val _medicineScanState = MutableStateFlow<MedicineScanUiState>(MedicineScanUiState.Idle)
    val medicineScanState: StateFlow<MedicineScanUiState> = _medicineScanState.asStateFlow()

    private var lastScannedBitmap: Bitmap? = null

    private val _lastOpenedGuideId = MutableStateFlow("severe_bleeding")
    val lastOpenedGuideId: StateFlow<String> = _lastOpenedGuideId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun markGuideOpened(guideId: String) {
        _lastOpenedGuideId.value = guideId
    }

    fun observeChecklistItem(id: Long) = repository.observeChecklistItem(id)

    fun observeIsGuideSaved(guideId: String) = repository.observeIsGuideSaved(guideId)

    // --- Guides & Offline Snapshots ---
    fun saveGuideOffline(guide: FirstAidGuide) {
        viewModelScope.launch {
            repository.saveGuideOffline(guide)
        }
    }

    fun removeSavedGuide(guideId: String) {
        viewModelScope.launch {
            repository.removeSavedGuide(guideId)
        }
    }

    // --- Medical ID & Responder Incident Log ---
    fun saveMedicalId(profile: MedicalIdEntity) {
        viewModelScope.launch {
            repository.saveMedicalId(profile)
        }
    }

    fun logIncidentEvent(eventType: String, title: String, detailNote: String = "") {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        viewModelScope.launch {
            repository.logIncidentEvent(
                eventType = eventType,
                title = trimmedTitle,
                detailNote = detailNote
            )
        }
    }

    fun deleteIncidentEvent(id: Long) {
        viewModelScope.launch {
            repository.deleteIncidentEvent(id)
        }
    }

    fun clearIncidentLog() {
        viewModelScope.launch {
            repository.clearIncidentLog()
        }
    }

    fun saveAllGuidesOffline() {
        viewModelScope.launch {
            repository.saveAllGuidesOffline()
        }
    }

    // --- Household Setup & Track C Gemini Checklist Generation ---
    fun updateHouseholdProfile(profile: HouseholdProfileEntity) {
        viewModelScope.launch {
            repository.saveHouseholdProfile(profile)
        }
    }

    fun generatePersonalizedChecklist(profile: HouseholdProfileEntity, onCompleteNavigate: () -> Unit) {
        viewModelScope.launch {
            repository.saveHouseholdProfile(profile)

            _checklistGenState.value = ChecklistGenUiState.Loading
            try {
                val payload = geminiService.generateHouseholdChecklist(profile)
                repository.replaceChecklistWithAiResult(payload)
                _checklistGenState.value = ChecklistGenUiState.Success(
                    summary = payload.householdSummary,
                    itemCount = payload.items.size
                )
                onCompleteNavigate()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Checklist generation timed out", e)
                _checklistGenState.value = ChecklistGenUiState.Error(
                    message = "Checklist generation timed out. Check your connection and tap Retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Checklist generation failed", e)
                val looksOffline = !networkMonitor.isCurrentlyOnline() || isConnectivityError(e)
                _checklistGenState.value = ChecklistGenUiState.Error(
                    message = if (looksOffline) {
                        "No internet connection detected. Your saved 72-hour checklist remains available offline."
                    } else {
                        e.localizedMessage
                            ?: "Could not generate checklist right now. Please try again."
                    },
                    isOffline = looksOffline
                )
            }
        }
    }

    fun resetChecklistGenState() {
        _checklistGenState.value = ChecklistGenUiState.Idle
    }

    // --- Checklist Editing, Add/Remove & Progress ---
    fun toggleChecklistItem(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleChecklistCompleted(id, completed)
        }
    }

    fun saveChecklistItemEdits(item: ChecklistItemEntity) {
        viewModelScope.launch {
            repository.updateChecklistItem(item)
        }
    }

    fun addChecklistItem(
        title: String,
        category: String,
        quantity: String,
        storageLocation: String,
        guidanceNote: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanQuantity = quantity.trim().ifEmpty { "1 item" }
        val cleanStorage = storageLocation.trim().ifEmpty { "Emergency kit shelf" }
        val cleanNote = guidanceNote.trim().ifEmpty {
            "Personal household supply added to your 72-hour emergency kit. Check condition every 6 months."
        }
        viewModelScope.launch {
            repository.addChecklistItem(
                ChecklistItemEntity(
                    title = cleanTitle,
                    category = category.ifBlank { "Safety" },
                    subtitle = cleanQuantity,
                    quantity = cleanQuantity,
                    storageLocation = cleanStorage,
                    guidanceNote = cleanNote,
                    isCompleted = false,
                    isAiGenerated = false,
                    sortOrder = (checklistItems.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
                )
            )
        }
    }

    fun deleteChecklistItem(id: Long) {
        viewModelScope.launch {
            repository.deleteChecklistItem(id)
        }
    }

    fun restoreDefaultChecklist() {
        viewModelScope.launch {
            repository.restoreDefaultChecklist()
        }
    }

    // --- Track A Gemini Visual FirstAid Q&A ---
    fun askFirstAidQuestion(rawQuestion: String) {
        val trimmed = rawQuestion.trim()
        if (trimmed.isEmpty()) return

        _liveDiagramState.value = LiveDiagramUiState.Idle

        viewModelScope.launch {
            _aiUiState.value = AiResponseUiState.Loading(trimmed)
            try {
                val prior = repository.getAiHistoryChronological()
                val visualResponse = geminiService.askFirstAidQuestion(
                    question = trimmed,
                    priorHistory = prior,
                    onProgressNote = { status ->
                        _aiUiState.value = AiResponseUiState.Loading(trimmed, status)
                    }
                )
                val entity = AiMessageEntity(
                    question = trimmed,
                    answerText = visualResponse.summaryText,
                    whenToSeekHelp = visualResponse.whenToSeekHelp,
                    referenceNote = visualResponse.referenceNote,
                    isSaved = false,
                    createdAtMillis = System.currentTimeMillis(),
                    emergencyPriority = visualResponse.emergencyPriority,
                    visualStepsJson = VisualFirstAidParser.serializeSteps(visualResponse.steps),
                    customDiagramPrompt = visualResponse.customDiagramPrompt
                )
                val id = repository.recordAiMessage(entity)
                _aiUiState.value = AiResponseUiState.Success(entity.copy(id = id))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "FirstAid AI request timed out", e)
                _aiUiState.value = AiResponseUiState.Error(
                    question = trimmed,
                    errorMessage = "The AI response timed out. Please retry or check your offline first-aid guides."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "FirstAid AI request failed", e)
                val looksOffline = !networkMonitor.isCurrentlyOnline() || isConnectivityError(e)
                _aiUiState.value = AiResponseUiState.Error(
                    question = trimmed,
                    errorMessage = if (looksOffline) {
                        "No internet connection reached FirstAid AI. Your 10 illustrated offline first-aid guides remain ready below."
                    } else {
                        e.localizedMessage
                            ?: "Unable to reach FirstAid AI right now. Please try again."
                    },
                    isOfflineError = looksOffline
                )
            }
        }
    }

    fun generateCustomVisualDiagram(diagramPrompt: String) {
        val cleanPrompt = diagramPrompt.trim()
        if (cleanPrompt.isEmpty()) return

        viewModelScope.launch {
            _liveDiagramState.value = LiveDiagramUiState.Loading
            try {
                val bitmap = geminiService.generateCustomFirstAidDiagram(cleanPrompt)
                _liveDiagramState.value = LiveDiagramUiState.Success(bitmap)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Custom visual diagram generation timed out", e)
                _liveDiagramState.value = LiveDiagramUiState.Error(
                    message = "Custom visual diagram generation timed out (images can take up to 60s). Please tap Retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Custom visual diagram generation failed", e)
                val looksOffline = !networkMonitor.isCurrentlyOnline() || isConnectivityError(e)
                _liveDiagramState.value = LiveDiagramUiState.Error(
                    message = if (looksOffline) {
                        "Internet connection is unavailable. Verified animated Red Cross step visuals remain available above."
                    } else {
                        e.localizedMessage
                            ?: "Unable to generate a custom AI diagram right now. You can retry or rely on the verified Red Cross step visuals above."
                    },
                    isOfflineError = looksOffline
                )
            }
        }
    }

    fun openPastAiMessage(message: AiMessageEntity) {
        _liveDiagramState.value = LiveDiagramUiState.Idle
        _aiUiState.value = AiResponseUiState.Success(message)
    }

    fun toggleSaveCurrentAiAnswer(message: AiMessageEntity) {
        viewModelScope.launch {
            val updated = message.copy(isSaved = !message.isSaved)
            repository.toggleAiMessageSaved(updated.id, updated.isSaved)
            val current = _aiUiState.value
            if (current is AiResponseUiState.Success && current.message.id == updated.id) {
                _aiUiState.value = AiResponseUiState.Success(updated)
            }
        }
    }

    fun resetAiStateForNewQuestion() {
        _liveDiagramState.value = LiveDiagramUiState.Idle
        _aiUiState.value = AiResponseUiState.Idle
    }

    /**
     * Submits a follow-up question anchored to the currently displayed AI topic (including saved
     * medicine scans reopened from conversation history) and saves the new turn to Room history.
     */
    fun askFollowUpOnCurrentTopic(rawFollowUp: String) {
        val trimmed = rawFollowUp.trim()
        if (trimmed.isEmpty()) return
        val currentTopic = (_aiUiState.value as? AiResponseUiState.Success)?.message
        val contextualQuestion = if (currentTopic != null) {
            "Follow-up on \"${currentTopic.question.take(80)}\": $trimmed"
        } else {
            trimmed
        }
        askFirstAidQuestion(contextualQuestion)
    }

    // --- Multimodal Gemini Medicine Label Scanner ---
    fun scanMedicineUri(uri: Uri, userQuestion: String) {
        viewModelScope.launch {
            val bitmap = BitmapUtils.loadScaledBitmap(getApplication(), uri)
            if (bitmap == null) {
                _medicineScanState.value = MedicineScanUiState.Error(
                    bitmap = null,
                    message = "Could not load the selected photo. Please retake or pick another clear image."
                )
                return@launch
            }
            lastScannedBitmap = bitmap
            analyzeMedicineBitmap(bitmap, userQuestion)
        }
    }

    fun retryLastMedicineScan(userQuestion: String) {
        val bitmap = lastScannedBitmap
        if (bitmap == null) {
            _medicineScanState.value = MedicineScanUiState.Idle
            return
        }
        viewModelScope.launch {
            analyzeMedicineBitmap(bitmap, userQuestion)
        }
    }

    private suspend fun analyzeMedicineBitmap(bitmap: Bitmap, userQuestion: String) {
        _medicineScanState.value = MedicineScanUiState.Loading(bitmap)
        try {
            val result = geminiService.analyzeMedicineImage(bitmap, userQuestion)
            val questionSummary = buildString {
                append("Medicine Scan: ${result.medicineName}")
                val q = userQuestion.trim()
                if (q.isNotEmpty()) {
                    append(" — $q")
                }
            }
            val savedEntity = AiMessageEntity(
                question = questionSummary,
                answerText = GeminiFirstAidService.formatMedicineScanSummary(result),
                whenToSeekHelp = result.whenToSeekEmergencyCare,
                referenceNote = result.medicalDisclaimer,
                isSaved = true,
                createdAtMillis = System.currentTimeMillis(),
                emergencyPriority = false,
                visualStepsJson = "[]",
                customDiagramPrompt = ""
            )
            val savedId = repository.recordAiMessage(savedEntity)
            _medicineScanState.value = MedicineScanUiState.Success(
                bitmap = bitmap,
                result = result,
                savedMessageId = savedId,
                isSaved = true,
                followUpTurns = emptyList()
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Medicine label scan timed out", e)
            _medicineScanState.value = MedicineScanUiState.Error(
                bitmap = bitmap,
                message = "Label scan timed out. Check your connection and tap Retry."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Medicine label scan failed", e)
            val looksOffline = !networkMonitor.isCurrentlyOnline() || isConnectivityError(e)
            _medicineScanState.value = MedicineScanUiState.Error(
                bitmap = bitmap,
                message = if (looksOffline) {
                    "Internet connection is unavailable. Medicine label scanning requires an online connection."
                } else {
                    e.localizedMessage
                        ?: "Could not scan this medicine label right now. Please try again."
                },
                isOfflineError = looksOffline
            )
        }
    }

    /**
     * Multi-turn follow-up question scoped directly to the currently scanned medicine.
     * Every follow-up Q&A is saved permanently in Room conversation history.
     */
    fun askMedicineFollowUp(rawQuestion: String) {
        val trimmed = rawQuestion.trim()
        if (trimmed.isEmpty()) return
        val current = _medicineScanState.value as? MedicineScanUiState.Success ?: return
        if (current.isFollowUpLoading) return

        viewModelScope.launch {
            _medicineScanState.value = current.copy(
                isFollowUpLoading = true,
                followUpError = null
            )
            try {
                val priorPairs = current.followUpTurns.map { it.question to it.answerText }
                val answer = geminiService.askMedicineFollowUp(
                    scannedMedicine = current.result,
                    priorTurns = priorPairs,
                    followUpQuestion = trimmed
                )
                val historyQuestion = "${current.result.medicineName}: $trimmed"
                val entity = AiMessageEntity(
                    question = historyQuestion,
                    answerText = answer.generalReference,
                    whenToSeekHelp = answer.whenToSeekHelp,
                    referenceNote = answer.referenceNote,
                    isSaved = true,
                    createdAtMillis = System.currentTimeMillis(),
                    emergencyPriority = false,
                    visualStepsJson = "[]",
                    customDiagramPrompt = ""
                )
                val savedId = repository.recordAiMessage(entity)
                val newTurn = MedicineFollowUpTurn(
                    messageId = savedId,
                    question = trimmed,
                    answerText = answer.generalReference,
                    whenToSeekHelp = answer.whenToSeekHelp,
                    referenceNote = answer.referenceNote
                )
                val latest = _medicineScanState.value as? MedicineScanUiState.Success ?: current
                _medicineScanState.value = latest.copy(
                    followUpTurns = latest.followUpTurns + newTurn,
                    isFollowUpLoading = false,
                    followUpError = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Medicine follow-up timed out", e)
                val latest = _medicineScanState.value as? MedicineScanUiState.Success ?: return@launch
                _medicineScanState.value = latest.copy(
                    isFollowUpLoading = false,
                    followUpError = "Follow-up request timed out. Please try sending your question again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Medicine follow-up failed", e)
                val looksOffline = !networkMonitor.isCurrentlyOnline() || isConnectivityError(e)
                val latest = _medicineScanState.value as? MedicineScanUiState.Success ?: return@launch
                _medicineScanState.value = latest.copy(
                    isFollowUpLoading = false,
                    followUpError = if (looksOffline) {
                        "No internet connection reached FirstAid AI. Your scanned label summary above remains saved."
                    } else {
                        e.localizedMessage ?: "Could not answer that follow-up right now. Please try again."
                    }
                )
            }
        }
    }

    fun toggleSaveScannedMedicine() {
        val current = _medicineScanState.value as? MedicineScanUiState.Success ?: return
        val newSaved = !current.isSaved
        _medicineScanState.value = current.copy(isSaved = newSaved)
        viewModelScope.launch {
            repository.toggleAiMessageSaved(current.savedMessageId, newSaved)
        }
    }

    fun resetMedicineScan() {
        _medicineScanState.value = MedicineScanUiState.Idle
    }

    private fun isConnectivityError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            val name = current.javaClass.simpleName.lowercase()
            val msg = current.message.orEmpty().lowercase()
            if (name.contains("unknownhost") ||
                name.contains("connectexception") ||
                name.contains("nointernet") ||
                "unable to resolve host" in msg ||
                "network is unreachable" in msg ||
                "failed to connect" in msg
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    // --- Local Emergency Contacts ---
    fun saveLocalContact(contact: LocalContactEntity) {
        viewModelScope.launch {
            repository.saveLocalContact(contact)
        }
    }

    fun deleteLocalContact(id: Long) {
        viewModelScope.launch {
            repository.deleteLocalContact(id)
        }
    }

    // --- Accessibility Preferences (DataStore) ---
    fun setTextScalePercent(percent: Int) {
        viewModelScope.launch {
            accessibilityRepo.setTextScalePercent(percent)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            accessibilityRepo.setThemeMode(mode)
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            accessibilityRepo.setHighContrast(enabled)
        }
    }

    fun getAllCatalogGuides(): List<FirstAidGuide> = FirstAidCatalog.guides
}
