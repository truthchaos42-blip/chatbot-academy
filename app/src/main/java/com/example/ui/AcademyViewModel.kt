package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyLocalStore
import com.example.data.AcademyRepository
import com.example.data.BadgeKind
import com.example.data.BotMode
import com.example.data.ChatEntry
import com.example.data.ChatbotEngine
import com.example.data.CurriculumCatalog
import com.example.data.CustomRuleDoc
import com.example.data.EvalCheckResult
import com.example.data.GeminiModelOption
import com.example.data.GuideModule
import com.example.data.KeywordRule
import com.example.data.KnowledgeIngestionService
import com.example.data.KnowledgeSourceDoc
import com.example.data.MAX_USER_INPUT_CHARS
import com.example.data.MemoryTurn
import com.example.data.MemoryWindow
import com.example.data.MessageBadge
import com.example.data.ModuleProgressStatus
import com.example.data.PersistedAcademySnapshot
import com.example.data.SandboxMessage
import com.example.data.SearchMethod
import com.example.data.StructuredTutorLesson
import com.example.data.TutorGeminiService
import com.example.data.WorkspaceConfigDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val VM_TAG = "AcademyViewModel"

enum class AppSection {
    GUIDE,
    PLAYGROUND,
    SANDBOX,
    INSPECTOR
}

enum class InspectorTab(val label: String) {
    HOOD("Under the Hood"),
    KNOWLEDGE("Knowledge Base"),
    EVALS("Test Suite"),
    QUIZ("Quiz"),
    CODE("Code & API")
}

private fun defaultWelcomeEntries(): List<ChatEntry> = listOf(
    ChatEntry.Bot(
        id = "welcome",
        mode = BotMode.LLM,
        text = "Welcome to the AI Designing Chatbot Academy! Tap Module 1 in the Progress Stepper or 'Start Module 1' above for structured JSON lessons (Temp 0.25) with interactive checkpoints, and test your prompts anytime in 'Test Your Bot'.",
        badges = listOf(MessageBadge("Structured Tutor Ready", BadgeKind.KB))
    )
)

data class AcademyUiState(
    val config: WorkspaceConfigDoc = WorkspaceConfigDoc(),
    val configDocExists: Boolean = false,
    val customRules: List<CustomRuleDoc> = emptyList(),
    val kbSources: List<KnowledgeSourceDoc> = emptyList(),
    val currentModuleIndex: Int = 0,
    val activeModuleNumber: Int = 1,
    val highestUnlockedModule: Int = 1,
    val completedModuleNumbers: Set<Int> = emptySet(),
    val jumpOverrideEnabled: Boolean = false,
    val activeSection: AppSection = AppSection.GUIDE,
    val activeInspectorTab: InspectorTab = InspectorTab.HOOD,
    val showSandboxPanel: Boolean = false,
    val chatEntries: List<ChatEntry> = defaultWelcomeEntries(),
    val memoryTurns: List<MemoryTurn> = emptyList(),
    val lastTokenChunks: List<String> = emptyList(),
    val lastDiagnostic: String = "Send a message to inspect how the bot processed it.",
    val lastMatchedRuleId: String? = null,
    val evalResults: List<EvalCheckResult> = emptyList(),
    val isGenerating: Boolean = false,
    val isIngesting: Boolean = false,
    val ingestingStatus: String? = null,
    val lastFileImportSummary: String? = null,
    val selectedGeminiModel: GeminiModelOption = GeminiModelOption.GENERAL,
    val searchGroundingEnabled: Boolean = false,
    val draftedSystemPrompts: List<String> = emptyList(),
    val sandboxSystemPrompt: String = PersistedAcademySnapshot.DEFAULT_SANDBOX_PROMPT,
    val sandboxTemperature: Double = 0.4,
    val sandboxMessages: List<SandboxMessage> = emptyList(),
    val isSandboxGenerating: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null
) {
    val botMode: BotMode get() = BotMode.fromWire(config.botMode)
    val searchMethod: SearchMethod get() = SearchMethod.fromWire(config.searchMethod)

    fun moduleStatus(moduleNumber: Int): ModuleProgressStatus = when {
        moduleNumber in completedModuleNumbers -> ModuleProgressStatus.COMPLETED
        moduleNumber <= highestUnlockedModule -> ModuleProgressStatus.IN_PROGRESS
        else -> ModuleProgressStatus.LOCKED
    }

    fun isGuideModuleCompleted(module: GuideModule): Boolean {
        val byNumber = module.moduleNumber != null && module.moduleNumber in completedModuleNumbers
        return byNumber || module.id in config.completedModules
    }

    val allRules: List<KeywordRule>
        get() = CurriculumCatalog.BUILT_IN_RULES + customRules.map { doc ->
            KeywordRule(
                id = doc.id,
                keywords = doc.keywords,
                reply = doc.reply,
                isBuiltIn = false
            )
        }

    val memoryWindow: MemoryWindow
        get() = ChatbotEngine.getActiveMemoryWindow(memoryTurns)

    val completedLabsCount: Int
        get() = maxOf(
            completedModuleNumbers.size,
            config.completedModules.count { it.startsWith("m") }
        ).coerceAtMost(7)

    val quizCorrectCount: Int
        get() = CurriculumCatalog.QUIZ_QUESTIONS.count { q ->
            config.quizAnswers.getOrNull(q.index)?.toInt() == q.answerIndex
        }

    val quizAnsweredCount: Int
        get() = config.quizAnswers.count { it >= 0L }

    val effectiveGeminiModelId: String
        get() = if (searchGroundingEnabled) GeminiModelOption.GENERAL.modelId else selectedGeminiModel.modelId

    val liveApiPayloadJson: String
        get() = ChatbotEngine.buildLiveApiPayloadJson(
            config = config,
            kbSources = kbSources,
            memoryWindow = memoryWindow,
            modelId = selectedGeminiModel.modelId,
            searchGroundingEnabled = searchGroundingEnabled
        )
}

class AcademyViewModel(
    private val repository: AcademyRepository?,
    private val ingestionService: KnowledgeIngestionService,
    private val localStore: AcademyLocalStore,
    private val currentUserId: String
) : ViewModel() {

    companion object {
        const val LOCAL_GUEST_UID = "local_guest_user"
    }

    private val _uiState = MutableStateFlow(AcademyUiState())
    val uiState: StateFlow<AcademyUiState> = _uiState.asStateFlow()

    private var saveConfigJob: Job? = null
    private var saveLocalJob: Job? = null

    init {
        restoreLocalState()
        observeFirestoreStreams()
    }

    private fun restoreLocalState() {
        viewModelScope.launch {
            runCatching { localStore.load(currentUserId) }
                .onSuccess { snap ->
                    _uiState.update { state ->
                        val mergedCompleted = (state.completedModuleNumbers + snap.completedModules).filter { it in 1..7 }.toSet()
                        val derivedUnlock = ((mergedCompleted.maxOrNull() ?: 0) + 1).coerceIn(1, 7)
                        state.copy(
                            completedModuleNumbers = mergedCompleted,
                            highestUnlockedModule = maxOf(state.highestUnlockedModule, snap.highestUnlockedModule, derivedUnlock),
                            activeModuleNumber = snap.activeModuleNumber.coerceIn(1, 7),
                            currentModuleIndex = (snap.activeModuleNumber - 1).coerceIn(0, 6),
                            jumpOverrideEnabled = snap.jumpOverrideEnabled,
                            chatEntries = snap.chatEntries.ifEmpty { state.chatEntries },
                            memoryTurns = snap.memoryTurns,
                            draftedSystemPrompts = snap.draftedSystemPrompts,
                            sandboxSystemPrompt = snap.sandboxSystemPrompt,
                            sandboxTemperature = snap.sandboxTemperature,
                            sandboxMessages = snap.sandboxMessages,
                            selectedGeminiModel = GeminiModelOption.fromId(snap.selectedGeminiModelId)
                        )
                    }
                }
                .onFailure { err ->
                    Log.w(VM_TAG, "Failed to restore local Academy state", err)
                }
        }
    }

    private fun persistLocalSnapshot(debounceMs: Long = 200L) {
        saveLocalJob?.cancel()
        saveLocalJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val s = _uiState.value
            runCatching {
                localStore.save(
                    currentUserId,
                    PersistedAcademySnapshot(
                        completedModules = s.completedModuleNumbers,
                        highestUnlockedModule = s.highestUnlockedModule,
                        activeModuleNumber = s.activeModuleNumber,
                        jumpOverrideEnabled = s.jumpOverrideEnabled,
                        chatEntries = s.chatEntries,
                        memoryTurns = s.memoryTurns,
                        draftedSystemPrompts = s.draftedSystemPrompts,
                        sandboxSystemPrompt = s.sandboxSystemPrompt,
                        sandboxTemperature = s.sandboxTemperature,
                        sandboxMessages = s.sandboxMessages,
                        selectedGeminiModelId = s.selectedGeminiModel.modelId
                    )
                )
            }.onFailure { err ->
                Log.w(VM_TAG, "Failed to persist local Academy state", err)
            }
        }
    }

    private fun observeFirestoreStreams() {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.observeWorkspaceConfig(currentUserId)
                .catch { error -> handleStreamError("workspace config", error) }
                .collect { remote ->
                    if (remote != null) {
                        _uiState.update { state ->
                            val remoteCompleted = remote.completedModules
                                .mapNotNull { it.removePrefix("m").toIntOrNull() }
                                .filter { it in 1..7 }
                                .toSet()
                            val mergedCompleted = state.completedModuleNumbers + remoteCompleted
                            val derivedUnlock = ((mergedCompleted.maxOrNull() ?: 0) + 1).coerceIn(1, 7)
                            state.copy(
                                config = remote,
                                configDocExists = true,
                                completedModuleNumbers = mergedCompleted,
                                highestUnlockedModule = maxOf(state.highestUnlockedModule, derivedUnlock),
                                errorMessage = null
                            )
                        }
                    } else {
                        val initial = _uiState.value.config.copy(userId = currentUserId)
                        _uiState.update { it.copy(config = initial, configDocExists = false) }
                        persistConfigImmediate(initial, docExists = false)
                    }
                }
        }

        viewModelScope.launch {
            repo.observeCustomRules(currentUserId)
                .catch { error -> handleStreamError("custom rules", error) }
                .collect { rules ->
                    _uiState.update { it.copy(customRules = rules) }
                }
        }

        viewModelScope.launch {
            repo.observeKbSources(currentUserId)
                .catch { error -> handleStreamError("knowledge sources", error) }
                .collect { sources ->
                    _uiState.update { it.copy(kbSources = sources) }
                }
        }
    }

    private fun handleStreamError(label: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(VM_TAG, "Error observing $label", rootError)
        _uiState.update {
            it.copy(errorMessage = rootError.message ?: "Failed to sync $label.")
        }
    }

    private fun updateConfig(
        debounceMs: Long = 350L,
        transform: (WorkspaceConfigDoc) -> WorkspaceConfigDoc
    ) {
        var updatedConfig = _uiState.value.config
        var exists = _uiState.value.configDocExists
        _uiState.update { state ->
            updatedConfig = transform(state.config).copy(userId = currentUserId)
            exists = state.configDocExists
            state.copy(config = updatedConfig)
        }
        saveConfigJob?.cancel()
        saveConfigJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            persistConfigImmediate(updatedConfig, exists)
        }
    }

    private suspend fun persistConfigImmediate(config: WorkspaceConfigDoc, docExists: Boolean) {
        val repo = repository
        if (repo == null) {
            persistLocalSnapshot(debounceMs = 0L)
            return
        }
        val result = repo.saveWorkspaceConfig(currentUserId, config, docExists)
        result.onSuccess {
            _uiState.update { it.copy(configDocExists = true) }
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save settings to cloud.") }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null) }
    }

    fun selectSection(section: AppSection) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun selectInspectorTab(tab: InspectorTab) {
        _uiState.update { it.copy(activeInspectorTab = tab) }
    }

    fun openKnowledgeBaseTab() {
        _uiState.update {
            it.copy(
                activeSection = AppSection.INSPECTOR,
                activeInspectorTab = InspectorTab.KNOWLEDGE
            )
        }
    }

    fun selectModule(index: Int) {
        val clamped = index.coerceIn(0, CurriculumCatalog.GUIDE_MODULES.lastIndex)
        val mod = CurriculumCatalog.GUIDE_MODULES[clamped]
        _uiState.update { state ->
            val syncedActive = if (mod.moduleNumber != null &&
                (state.jumpOverrideEnabled || mod.moduleNumber <= state.highestUnlockedModule)
            ) {
                mod.moduleNumber
            } else {
                state.activeModuleNumber
            }
            state.copy(
                currentModuleIndex = clamped,
                activeModuleNumber = syncedActive
            )
        }
        persistLocalSnapshot()
    }

    fun setBotMode(mode: BotMode) {
        updateConfig(debounceMs = 0L) { it.copy(botMode = mode.wireValue) }
    }

    fun toggleLiveGemini(enabled: Boolean) {
        updateConfig(debounceMs = 0L) { cfg ->
            cfg.copy(
                liveGeminiEnabled = enabled,
                botMode = if (enabled) BotMode.LLM.wireValue else cfg.botMode
            )
        }
        val activeModel = _uiState.value.effectiveGeminiModelId
        _uiState.update {
            it.copy(
                statusBanner = if (enabled) {
                    "Live Gemini Mode ON (Firebase AI Logic · $activeModel)"
                } else {
                    "Educational Simulator Mode ON (instant offline responses)"
                }
            )
        }
    }

    fun selectGeminiModel(option: GeminiModelOption) {
        _uiState.update {
            it.copy(
                selectedGeminiModel = option,
                statusBanner = "Gemini model set to ${option.label} (${option.modelId})"
            )
        }
        persistLocalSnapshot()
    }

    fun setSearchGroundingEnabled(enabled: Boolean) {
        if (enabled) {
            updateConfig(debounceMs = 0L) {
                it.copy(botMode = BotMode.LLM.wireValue, liveGeminiEnabled = true)
            }
        }
        _uiState.update {
            it.copy(
                searchGroundingEnabled = enabled,
                statusBanner = if (enabled) {
                    "Google Search Grounding ON (Live Gemini + real-time web citations)"
                } else {
                    "Google Search Grounding OFF"
                }
            )
        }
    }

    fun updateSystemPrompt(prompt: String) {
        updateConfig(debounceMs = 500L) { it.copy(systemPrompt = prompt.take(6000)) }
    }

    fun applyAcademyInstructorPreset() {
        updateConfig(debounceMs = 0L) { cfg ->
            cfg.copy(
                botMode = BotMode.LLM.wireValue,
                personaIndex = 0,
                systemPrompt = CurriculumCatalog.ACADEMY_INSTRUCTOR_SYSTEM_PROMPT,
                temperature = 0.4
            )
        }
        _uiState.update {
            it.copy(
                statusBanner = "Applied updated AI Designing Chatbot Academy Instructor system prompt (7 modules + guardrails)."
            )
        }
    }

    fun startInteractiveModule(moduleNumber: Int) {
        selectStepperModule(moduleNumber, forceUnlock = true)
    }

    fun selectStepperModule(moduleNumber: Int, forceUnlock: Boolean = false) {
        val state = _uiState.value
        if (state.isGenerating) {
            _uiState.update {
                it.copy(statusBanner = "Please wait for the current Tutor response to complete.")
            }
            return
        }
        val target = moduleNumber.coerceIn(1, 7)
        val canAccess = forceUnlock || state.jumpOverrideEnabled || target <= state.highestUnlockedModule
        if (!canAccess) {
            _uiState.update {
                it.copy(
                    statusBanner = "Module $target is locked. Complete Module ${state.highestUnlockedModule}'s checkpoint or enable 'Jump to Module'."
                )
            }
            return
        }

        val newUnlocked = if (forceUnlock) maxOf(state.highestUnlockedModule, target) else state.highestUnlockedModule

        updateConfig(debounceMs = 0L) { cfg ->
            cfg.copy(
                botMode = BotMode.LLM.wireValue,
                personaIndex = 0,
                systemPrompt = CurriculumCatalog.ACADEMY_INSTRUCTOR_SYSTEM_PROMPT
            )
        }

        val latestLesson = state.chatEntries.lastOrNull { it is ChatEntry.StructuredLesson } as? ChatEntry.StructuredLesson
        val alreadyOnActiveUnsubmittedLesson = latestLesson != null &&
            latestLesson.lesson.moduleNumber == target &&
            latestLesson.submittedAnswer == null

        _uiState.update {
            it.copy(
                activeModuleNumber = target,
                highestUnlockedModule = newUnlocked,
                currentModuleIndex = (target - 1).coerceIn(0, 6),
                activeSection = AppSection.PLAYGROUND,
                activeInspectorTab = InspectorTab.HOOD,
                statusBanner = if (alreadyOnActiveUnsubmittedLesson) {
                    "Module $target is active—complete the checkpoint card below."
                } else {
                    null
                }
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
        if (!alreadyOnActiveUnsubmittedLesson) {
            sendMessage("Start Module $target")
        }
    }

    fun toggleJumpOverride(enabled: Boolean) {
        _uiState.update {
            it.copy(
                jumpOverrideEnabled = enabled,
                statusBanner = if (enabled) {
                    "Jump to Module override ON — all 7 modules unlocked for direct navigation."
                } else {
                    "Jump to Module override OFF — sequential checkpoint gating active."
                }
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            runCatching { localStore.clearAll(currentUserId) }
            updateConfig(debounceMs = 0L) { cfg ->
                cfg.copy(
                    completedModules = emptyList(),
                    evalScore = 0,
                    quizAnswers = List(CurriculumCatalog.QUIZ_QUESTIONS.size) { -1L }
                )
            }
            _uiState.update { state ->
                state.copy(
                    currentModuleIndex = 0,
                    activeModuleNumber = 1,
                    highestUnlockedModule = 1,
                    completedModuleNumbers = emptySet(),
                    jumpOverrideEnabled = false,
                    chatEntries = defaultWelcomeEntries(),
                    memoryTurns = emptyList(),
                    lastTokenChunks = emptyList(),
                    lastDiagnostic = "Progress reset. Start Module 1 to begin fresh!",
                    lastMatchedRuleId = null,
                    draftedSystemPrompts = emptyList(),
                    sandboxSystemPrompt = PersistedAcademySnapshot.DEFAULT_SANDBOX_PROMPT,
                    sandboxTemperature = 0.4,
                    sandboxMessages = emptyList(),
                    statusBanner = "Academy progress, conversation history, and Sandbox drafts have been reset."
                )
            }
        }
    }

    // --- Split-Screen "Test Your Bot" Sandbox Controls ---

    fun toggleSandboxPanel() {
        _uiState.update { it.copy(showSandboxPanel = !it.showSandboxPanel) }
    }

    fun openSandbox() {
        _uiState.update {
            it.copy(
                activeSection = AppSection.SANDBOX,
                showSandboxPanel = true
            )
        }
    }

    fun updateSandboxPrompt(prompt: String) {
        _uiState.update { it.copy(sandboxSystemPrompt = prompt.take(6000)) }
        persistLocalSnapshot()
    }

    fun updateSandboxTemperature(value: Double) {
        val snapped = (Math.round(value * 10.0) / 10.0).coerceIn(0.0, 1.0)
        _uiState.update { it.copy(sandboxTemperature = snapped) }
        persistLocalSnapshot()
    }

    fun loadPromptIntoSandbox(prompt: String) {
        val clean = prompt.trim().take(6000)
        if (clean.isEmpty()) return
        _uiState.update {
            it.copy(
                sandboxSystemPrompt = clean,
                showSandboxPanel = true,
                activeSection = AppSection.SANDBOX,
                statusBanner = "Loaded drafted prompt into 'Test Your Bot' Sandbox."
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun loadLatestDraftIntoSandbox() {
        val state = _uiState.value
        val candidate = state.draftedSystemPrompts.lastOrNull()
            ?: state.chatEntries
                .filterIsInstance<ChatEntry.StructuredLesson>()
                .mapNotNull { it.submittedAnswer }
                .lastOrNull()
            ?: state.chatEntries
                .filterIsInstance<ChatEntry.User>()
                .lastOrNull { it.text.length >= 40 }
                ?.text
            ?: state.config.systemPrompt

        _uiState.update {
            it.copy(
                sandboxSystemPrompt = candidate.take(6000),
                statusBanner = "Loaded latest drafted system prompt into Sandbox (${candidate.length} chars)."
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun applySandboxToMainBot() {
        val state = _uiState.value
        val prompt = state.sandboxSystemPrompt.trim().take(6000)
        if (prompt.isEmpty()) return
        val temp = state.sandboxTemperature.coerceIn(0.0, 1.0)
        updateConfig(debounceMs = 0L) { cfg ->
            cfg.copy(
                botMode = BotMode.LLM.wireValue,
                systemPrompt = prompt,
                temperature = temp
            )
        }
        _uiState.update {
            it.copy(
                statusBanner = "Applied Sandbox System Prompt & Temp ${ChatbotEngine.formatParam(temp)} to Main Bot (ready for Test Suite!)."
            )
        }
    }

    fun clearSandboxChat() {
        _uiState.update {
            it.copy(
                sandboxMessages = emptyList(),
                statusBanner = "Cleared Test Your Bot Sandbox conversation."
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun sendSandboxMessage(rawText: String) {
        val text = rawText.trim().take(MAX_USER_INPUT_CHARS)
        if (text.isEmpty() || _uiState.value.isSandboxGenerating) return

        val userMsg = SandboxMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = text
        )
        val snapshot = _uiState.value
        val tempLabel = ChatbotEngine.formatParam(snapshot.sandboxTemperature)

        // Offline Educational Simulator fallback when Live Gemini is toggled OFF
        if (!snapshot.config.liveGeminiEnabled) {
            val simReply = TutorGeminiService.simulateSandboxReply(
                userText = text,
                sandboxSystemPrompt = snapshot.sandboxSystemPrompt,
                sandboxTemperature = snapshot.sandboxTemperature
            )
            _uiState.update { state ->
                state.copy(
                    sandboxMessages = state.sandboxMessages + userMsg + SandboxMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = simReply,
                        badge = "Sim Bot · Temp $tempLabel",
                        isStreaming = false
                    ),
                    errorMessage = null
                )
            }
            persistLocalSnapshot(debounceMs = 0L)
            return
        }

        val streamingId = UUID.randomUUID().toString()
        _uiState.update { state ->
            state.copy(
                sandboxMessages = state.sandboxMessages + userMsg + SandboxMessage(
                    id = streamingId,
                    isUser = false,
                    text = "",
                    badge = "Your Bot · Temp $tempLabel",
                    isStreaming = true
                ),
                isSandboxGenerating = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = TutorGeminiService.streamSandboxGemini(
                userText = text,
                sandboxSystemPrompt = snapshot.sandboxSystemPrompt,
                sandboxTemperature = snapshot.sandboxTemperature,
                history = snapshot.sandboxMessages,
                modelId = snapshot.selectedGeminiModel.modelId,
                onPartialText = { partial ->
                    _uiState.update { state ->
                        state.copy(
                            sandboxMessages = state.sandboxMessages.map { m ->
                                if (m.id == streamingId) m.copy(text = partial, isStreaming = true) else m
                            }
                        )
                    }
                }
            )

            result.onSuccess { reply ->
                _uiState.update { state ->
                    state.copy(
                        sandboxMessages = state.sandboxMessages.map { m ->
                            if (m.id == streamingId) {
                                m.copy(
                                    text = reply,
                                    badge = "Your Bot · Temp $tempLabel",
                                    isStreaming = false
                                )
                            } else {
                                m
                            }
                        },
                        isSandboxGenerating = false
                    )
                }
                persistLocalSnapshot(debounceMs = 0L)
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "Sandbox Gemini call failed."
                _uiState.update { state ->
                    state.copy(
                        sandboxMessages = state.sandboxMessages.map { m ->
                            if (m.id == streamingId) {
                                m.copy(
                                    text = "Sandbox request failed: $errMsg",
                                    badge = "Sandbox Error",
                                    isStreaming = false
                                )
                            } else {
                                m
                            }
                        },
                        isSandboxGenerating = false,
                        errorMessage = "Sandbox Gemini error: $errMsg"
                    )
                }
            }
        }
    }

    fun cyclePersona() {
        updateConfig(debounceMs = 0L) { cfg ->
            val nextIdx = (cfg.personaIndex + 1) % CurriculumCatalog.PERSONAS.size
            val persona = CurriculumCatalog.PERSONAS[nextIdx]
            cfg.copy(personaIndex = nextIdx, systemPrompt = persona.prompt)
        }
    }

    fun updateTemperature(value: Double) {
        val snapped = (Math.round(value * 10.0) / 10.0).coerceIn(0.0, 1.0)
        updateConfig(debounceMs = 250L) { it.copy(temperature = snapped) }
    }

    fun updateTopP(value: Double) {
        val snapped = (Math.round(value * 20.0) / 20.0).coerceIn(0.0, 1.0)
        updateConfig(debounceMs = 250L) { it.copy(topP = snapped) }
    }

    fun updateFrequencyPenalty(value: Double) {
        val snapped = (Math.round(value * 10.0) / 10.0).coerceIn(-2.0, 2.0)
        updateConfig(debounceMs = 250L) { it.copy(frequencyPenalty = snapped) }
    }

    fun updatePresencePenalty(value: Double) {
        val snapped = (Math.round(value * 10.0) / 10.0).coerceIn(-2.0, 2.0)
        updateConfig(debounceMs = 250L) { it.copy(presencePenalty = snapped) }
    }

    fun resetSamplingToDefaults() {
        updateConfig(debounceMs = 0L) {
            it.copy(
                temperature = 0.4,
                topP = 0.9,
                frequencyPenalty = 0.0,
                presencePenalty = 0.0
            )
        }
        _uiState.update {
            it.copy(statusBanner = "Reset Temperature (0.4) and optional sampling knobs to safe beginner defaults.")
        }
    }

    fun setSearchMethod(method: SearchMethod) {
        updateConfig(debounceMs = 0L) { it.copy(searchMethod = method.wireValue) }
    }

    fun updateKbNotes(notes: String) {
        updateConfig(debounceMs = 500L) { it.copy(kbNotes = notes.take(40000)) }
    }

    fun cycleSampleNotes() {
        updateConfig(debounceMs = 0L) { cfg ->
            val nextIdx = (cfg.notesPresetIndex + 1) % CurriculumCatalog.SAMPLE_NOTES.size
            cfg.copy(notesPresetIndex = nextIdx, kbNotes = CurriculumCatalog.SAMPLE_NOTES[nextIdx].text)
        }
    }

    fun setCalcToolEnabled(enabled: Boolean) {
        updateConfig(debounceMs = 0L) { it.copy(calcToolEnabled = enabled) }
    }

    fun setClockToolEnabled(enabled: Boolean) {
        updateConfig(debounceMs = 0L) { it.copy(clockToolEnabled = enabled) }
    }

    fun addCustomRule(keywordRaw: String, replyRaw: String) {
        val keywords = keywordRaw.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (keywords.isEmpty() || replyRaw.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter both a keyword and a bot reply.") }
            return
        }
        val repo = repository
        if (repo == null) {
            val localRule = CustomRuleDoc(
                id = "local-${UUID.randomUUID()}",
                userId = currentUserId,
                keywords = keywords,
                reply = replyRaw.trim()
            )
            _uiState.update {
                it.copy(
                    customRules = it.customRules + localRule,
                    statusBanner = "Added local keyword rule: ${keywords.joinToString(", ")}"
                )
            }
            return
        }
        viewModelScope.launch {
            repo.addCustomRule(currentUserId, keywords, replyRaw)
                .onSuccess {
                    _uiState.update { it.copy(statusBanner = "Added keyword rule: ${keywords.joinToString(", ")}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not add rule.") }
                }
        }
    }

    fun deleteCustomRule(ruleId: String) {
        val repo = repository
        if (repo == null) {
            _uiState.update { it.copy(customRules = it.customRules.filterNot { r -> r.id == ruleId }) }
            return
        }
        viewModelScope.launch {
            repo.deleteCustomRule(currentUserId, ruleId)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not delete rule.") }
                }
        }
    }

    fun ingestFile(uri: Uri, appendToNotes: Boolean = true) {
        ingestFiles(listOf(uri), appendToNotes)
    }

    fun ingestFiles(uris: List<Uri>, appendToNotes: Boolean = true) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isIngesting = true,
                    ingestingStatus = if (uris.size == 1) "Extracting text from file..." else "Extracting 1 of ${uris.size} files...",
                    errorMessage = null
                )
            }
            var successCount = 0
            var totalLines = 0
            var lastTitle = ""
            var lastType = ""
            val appendedBlocks = mutableListOf<String>()
            val failures = mutableListOf<String>()

            uris.forEachIndexed { index, uri ->
                if (uris.size > 1) {
                    _uiState.update {
                        it.copy(ingestingStatus = "Extracting ${index + 1} of ${uris.size} files...")
                    }
                }
                val parsedResult = ingestionService.ingestDocumentUri(uri)
                parsedResult.onSuccess { doc ->
                    val repo = repository
                    val saveResult = if (repo == null) {
                        val localDoc = KnowledgeSourceDoc(
                            id = "local-${UUID.randomUUID()}",
                            userId = currentUserId,
                            title = doc.title,
                            sourceType = doc.sourceType,
                            origin = doc.origin,
                            extractedContent = doc.extractedContent,
                            lineCount = doc.lineCount,
                            enabled = true
                        )
                        _uiState.update { it.copy(kbSources = it.kbSources + localDoc) }
                        Result.success(localDoc.id)
                    } else {
                        repo.addKnowledgeSource(currentUserId, doc)
                    }
                    saveResult
                        .onSuccess {
                            successCount++
                            totalLines += doc.lineCount
                            lastTitle = doc.title
                            lastType = doc.sourceType
                            if (appendToNotes) {
                                appendedBlocks.add("--- [${doc.sourceType}: ${doc.title}] ---\n${doc.extractedContent}")
                            }
                        }
                        .onFailure { err ->
                            failures.add(err.localizedMessage ?: "Failed to save ${doc.title}")
                        }
                }.onFailure { err ->
                    failures.add(err.localizedMessage ?: "Failed to parse file")
                }
            }

            if (appendToNotes && appendedBlocks.isNotEmpty()) {
                val combinedAddition = appendedBlocks.joinToString("\n\n")
                updateConfig(debounceMs = 0L) { cfg ->
                    val prefix = if (cfg.kbNotes.isBlank()) "" else "${cfg.kbNotes.trimEnd()}\n\n"
                    val merged = "$prefix$combinedAddition"
                    cfg.copy(kbNotes = merged.take(40000))
                }
            }

            _uiState.update { state ->
                val notesSuffix = if (appendToNotes && appendedBlocks.isNotEmpty()) " & appended to Notes" else ""
                val summary = when {
                    successCount == 1 -> "Imported $lastType: $lastTitle ($totalLines lines$notesSuffix)"
                    successCount > 1 -> "Imported $successCount files ($totalLines lines$notesSuffix)"
                    else -> null
                }
                val errMsg = if (failures.isNotEmpty()) failures.first() else null
                state.copy(
                    isIngesting = false,
                    ingestingStatus = null,
                    lastFileImportSummary = summary ?: state.lastFileImportSummary,
                    statusBanner = summary ?: state.statusBanner,
                    errorMessage = errMsg
                )
            }
        }
    }

    fun appendSourceToNotes(source: KnowledgeSourceDoc) {
        if (source.extractedContent.isBlank()) return
        updateConfig(debounceMs = 0L) { cfg ->
            val prefix = if (cfg.kbNotes.isBlank()) "" else "${cfg.kbNotes.trimEnd()}\n\n"
            val block = "--- [${source.sourceType}: ${source.title}] ---\n${source.extractedContent}"
            cfg.copy(kbNotes = "$prefix$block".take(40000))
        }
        _uiState.update {
            it.copy(statusBanner = "Appended '${source.title}' (${source.lineCount} lines) into Knowledge Base Notes.")
        }
    }

    fun scrapeUrl(rawUrl: String, appendToNotes: Boolean = false) {
        fetchAndAddUrlToKnowledgeBase(rawUrl, appendToNotes)
    }

    fun fetchAndAddUrlToKnowledgeBase(rawUrl: String, appendToNotes: Boolean = false) {
        if (rawUrl.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter a valid website URL (e.g. https://example.com).") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isIngesting = true,
                    ingestingStatus = "Fetching webpage content...",
                    errorMessage = null
                )
            }
            val scraped = ingestionService.ingestUrl(rawUrl)
            scraped.onSuccess { doc ->
                val repo = repository
                val saveResult = if (repo == null) {
                    val localDoc = KnowledgeSourceDoc(
                        id = "local-${UUID.randomUUID()}",
                        userId = currentUserId,
                        title = doc.title,
                        sourceType = doc.sourceType,
                        origin = doc.origin,
                        extractedContent = doc.extractedContent,
                        lineCount = doc.lineCount,
                        enabled = true
                    )
                    _uiState.update { it.copy(kbSources = it.kbSources + localDoc) }
                    Result.success(localDoc.id)
                } else {
                    repo.addKnowledgeSource(currentUserId, doc)
                }
                saveResult
                    .onSuccess {
                        if (appendToNotes) {
                            val snippet = doc.extractedContent.lines().take(12).joinToString("\n")
                            updateConfig(debounceMs = 0L) { cfg ->
                                val prefix = if (cfg.kbNotes.isBlank()) "" else "${cfg.kbNotes.trimEnd()}\n\n"
                                val merged = "$prefix[URL: ${doc.title}]\n$snippet"
                                cfg.copy(kbNotes = merged.take(40000))
                            }
                        }
                        _uiState.update {
                            it.copy(
                                isIngesting = false,
                                ingestingStatus = null,
                                statusBanner = "Added '${doc.title}' to Knowledge Base (${doc.lineCount} lines indexed)"
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isIngesting = false,
                                ingestingStatus = null,
                                errorMessage = err.localizedMessage ?: "Failed to save fetched webpage to Knowledge Base."
                            )
                        }
                    }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isIngesting = false,
                        ingestingStatus = null,
                        errorMessage = err.localizedMessage ?: "Failed to fetch webpage content."
                    )
                }
            }
        }
    }

    fun rescrapeUrlSource(source: KnowledgeSourceDoc) {
        if (source.sourceType != "URL" || source.origin.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isIngesting = true, errorMessage = null) }
            val scraped = ingestionService.ingestUrl(source.origin)
            scraped.onSuccess { doc ->
                val repo = repository
                val refreshResult = if (repo == null) {
                    val updated = KnowledgeSourceDoc(
                        id = source.id,
                        userId = currentUserId,
                        title = doc.title,
                        sourceType = doc.sourceType,
                        origin = doc.origin,
                        extractedContent = doc.extractedContent,
                        lineCount = doc.lineCount,
                        enabled = source.enabled
                    )
                    _uiState.update { s ->
                        s.copy(kbSources = s.kbSources.map { if (it.id == source.id) updated else it })
                    }
                    Result.success(Unit)
                } else {
                    repo.refreshKnowledgeSource(currentUserId, source.id, doc)
                }
                refreshResult
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isIngesting = false,
                                statusBanner = "Re-scraped '${doc.title}' (${doc.lineCount} lines updated)"
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isIngesting = false,
                                errorMessage = err.localizedMessage ?: "Failed to update scraped URL."
                            )
                        }
                    }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isIngesting = false,
                        errorMessage = err.localizedMessage ?: "Failed to re-scrape URL."
                    )
                }
            }
        }
    }

    fun toggleKbSource(sourceId: String, enabled: Boolean) {
        val repo = repository
        if (repo == null) {
            _uiState.update { s ->
                s.copy(kbSources = s.kbSources.map { if (it.id == sourceId) it.copy(enabled = enabled) else it })
            }
            return
        }
        viewModelScope.launch {
            repo.toggleKnowledgeSource(currentUserId, sourceId, enabled)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to update source.") }
                }
        }
    }

    fun deleteKbSource(sourceId: String) {
        val repo = repository
        if (repo == null) {
            _uiState.update { s ->
                s.copy(kbSources = s.kbSources.filterNot { it.id == sourceId })
            }
            return
        }
        viewModelScope.launch {
            repo.deleteKnowledgeSource(currentUserId, sourceId)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to delete source.") }
                }
        }
    }

    fun clearChat() {
        _uiState.update {
            it.copy(
                chatEntries = listOf(
                    ChatEntry.Bot(
                        id = UUID.randomUUID().toString(),
                        mode = it.botMode,
                        text = "Chat cleared! The 120-token Memory Bucket is now empty.",
                        badges = listOf(MessageBadge("Fresh session", BadgeKind.NEUTRAL))
                    )
                ),
                memoryTurns = emptyList(),
                lastTokenChunks = emptyList(),
                lastDiagnostic = "Memory bucket reset. Send a message to inspect how the bot responds.",
                lastMatchedRuleId = null
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun submitCheckpoint(entryId: String, moduleNumber: Int, rawAnswer: String) {
        val answer = rawAnswer.trim().take(MAX_USER_INPUT_CHARS)
        if (answer.isEmpty() || _uiState.value.isGenerating) return

        val captureAsDraft = moduleNumber >= 2 ||
            "identity" in answer.lowercase() ||
            "you are" in answer.lowercase() ||
            "scope" in answer.lowercase()

        _uiState.update { state ->
            val updatedEntries = state.chatEntries.map { entry ->
                if (entry is ChatEntry.StructuredLesson && entry.id == entryId) {
                    entry.copy(submittedAnswer = answer)
                } else {
                    entry
                }
            }
            val updatedDrafts = if (captureAsDraft) {
                (state.draftedSystemPrompts + answer).distinct().takeLast(10)
            } else {
                state.draftedSystemPrompts
            }
            state.copy(
                chatEntries = updatedEntries,
                activeModuleNumber = moduleNumber.coerceIn(1, 7),
                draftedSystemPrompts = updatedDrafts
            )
        }
        viewModelScope.launch {
            performSendMessage(answer, submittedFromEntryId = entryId)
        }
    }

    private fun shouldUseStructuredTutor(text: String, snapshot: AcademyUiState): Boolean {
        if (snapshot.botMode != BotMode.LLM) return false
        if (!ChatbotEngine.isAcademyInstructorPrompt(snapshot.config.systemPrompt)) return false
        if (snapshot.searchGroundingEnabled) return false
        val clean = text.lowercase().trim()
        // Keep interactive lab quick demos routed through RAG / Tools / Memory engine
        val isUtilityDemo = clean == "how does ai work?" ||
            clean == "tell me a joke" ||
            clean == "internet code?" ||
            clean == "hours & wi-fi?" ||
            clean == "tuesday special?" ||
            clean == "syllabus" ||
            ChatbotEngine.safeCalculate(text) != null ||
            ChatbotEngine.isClockQuery(text) ||
            "what did i just ask" in clean ||
            "my favorite snack" in clean
        return !isUtilityDemo
    }

    private fun applyStructuredLessonResult(
        lesson: StructuredTutorLesson,
        previousModule: Int,
        sourceLabel: String
    ) {
        val passed = lesson.checkpointPassed
        val newCompleted = if (passed) {
            _uiState.value.completedModuleNumbers + previousModule
        } else {
            _uiState.value.completedModuleNumbers
        }
        val newUnlocked = if (passed) {
            maxOf(_uiState.value.highestUnlockedModule, (previousModule + 1).coerceAtMost(7), lesson.moduleNumber)
        } else {
            maxOf(_uiState.value.highestUnlockedModule, lesson.moduleNumber)
        }

        if (passed) {
            val moduleKey = "m$previousModule"
            updateConfig(debounceMs = 0L) { cfg ->
                if (moduleKey in cfg.completedModules) cfg
                else cfg.copy(completedModules = (cfg.completedModules + moduleKey).distinct().take(10))
            }
        }

        val summaryText = "Module ${lesson.moduleNumber}: ${lesson.moduleTitle}. ${lesson.coreConcept} Checkpoint: ${lesson.checkpointPrompt}"
        val assistantTurn = MemoryTurn("assistant", summaryText, ChatbotEngine.countTokens(summaryText))
        val badges = buildList {
            add(MessageBadge(sourceLabel, BadgeKind.KB))
            if (passed) add(MessageBadge("Module $previousModule Passed", BadgeKind.TOOL))
        }

        _uiState.update { state ->
            state.copy(
                chatEntries = state.chatEntries + ChatEntry.StructuredLesson(
                    id = UUID.randomUUID().toString(),
                    lesson = lesson,
                    badges = badges
                ),
                memoryTurns = state.memoryTurns + assistantTurn,
                activeModuleNumber = lesson.moduleNumber.coerceIn(1, 7),
                currentModuleIndex = (lesson.moduleNumber - 1).coerceIn(0, 6),
                completedModuleNumbers = newCompleted,
                highestUnlockedModule = newUnlocked.coerceIn(1, 7),
                lastDiagnostic = "$sourceLabel · Module ${lesson.moduleNumber} (temp=0.25, responseMimeType=application/json, checkpointPassed=$passed)",
                lastMatchedRuleId = null,
                statusBanner = if (passed) {
                    if (previousModule < 7) {
                        "Module $previousModule checkpoint passed! Module ${lesson.moduleNumber} unlocked."
                    } else {
                        "All 7 modules completed! Try stress-testing your prompt in 'Test Your Bot'."
                    }
                } else {
                    state.statusBanner
                },
                isGenerating = false
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun sendMessage(rawText: String) {
        if (_uiState.value.isGenerating) return
        viewModelScope.launch {
            performSendMessage(rawText)
        }
    }

    private suspend fun performSendMessage(
        rawText: String,
        submittedFromEntryId: String? = null
    ) {
        val text = rawText.trim().take(MAX_USER_INPUT_CHARS)
        if (text.isEmpty() || _uiState.value.isGenerating) return

        val tokenChunks = ChatbotEngine.tokenizeRough(text)
        val userTurn = MemoryTurn("user", text, tokenChunks.size)
        val maybeDraft = text.length >= 60 && (
            "identity" in text.lowercase() ||
                "scope" in text.lowercase() ||
                "you are a" in text.lowercase() ||
                "system prompt" in text.lowercase()
            )

        _uiState.update { state ->
            state.copy(
                chatEntries = state.chatEntries + ChatEntry.User(UUID.randomUUID().toString(), text),
                memoryTurns = state.memoryTurns + userTurn,
                draftedSystemPrompts = if (maybeDraft) {
                    (state.draftedSystemPrompts + text).distinct().takeLast(10)
                } else {
                    state.draftedSystemPrompts
                },
                lastTokenChunks = tokenChunks,
                isGenerating = true,
                errorMessage = null
            )
        }

        val snapshot = _uiState.value
        val mode = snapshot.botMode

        // 1. Structured JSON Tutor path (responseSchema + pinned temperature = 0.25)
        if (shouldUseStructuredTutor(text, snapshot)) {
            val activeModule = snapshot.activeModuleNumber
            if (snapshot.config.liveGeminiEnabled) {
                val result = TutorGeminiService.callStructuredTutor(
                    userText = text,
                    activeModuleNumber = activeModule,
                    config = snapshot.config,
                    kbSources = snapshot.kbSources,
                    memoryWindow = snapshot.memoryWindow.kept,
                    modelId = snapshot.selectedGeminiModel.modelId
                )
                result.onSuccess { lesson ->
                    applyStructuredLessonResult(
                        lesson = lesson,
                        previousModule = activeModule,
                        sourceLabel = "Structured Tutor · JSON (Temp 0.25)"
                    )
                }.onFailure { err ->
                    val errText = err.localizedMessage ?: "Structured tutor request failed."
                    _uiState.update { state ->
                        // Roll back submittedAnswer on the lesson card so the learner can immediately retry!
                        val restoredEntries = if (submittedFromEntryId != null) {
                            state.chatEntries.map { entry ->
                                if (entry is ChatEntry.StructuredLesson && entry.id == submittedFromEntryId) {
                                    entry.copy(submittedAnswer = null)
                                } else {
                                    entry
                                }
                            }
                        } else {
                            state.chatEntries
                        }
                        state.copy(
                            chatEntries = restoredEntries + ChatEntry.Bot(
                                id = UUID.randomUUID().toString(),
                                mode = BotMode.LLM,
                                text = "Live Structured Tutor error: $errText. Your checkpoint box remains unlocked above so you can retry or toggle Live Gemini off for offline grading.",
                                badges = listOf(MessageBadge("Live AI Error", BadgeKind.WARN))
                            ),
                            lastDiagnostic = "Structured Tutor failed: $errText",
                            errorMessage = "Live Tutor error: $errText",
                            isGenerating = false
                        )
                    }
                    persistLocalSnapshot(debounceMs = 0L)
                }
            } else {
                val simulated = TutorGeminiService.simulateStructuredTutor(
                    userText = text,
                    activeModuleNumber = activeModule
                )
                applyStructuredLessonResult(
                    lesson = simulated,
                    previousModule = activeModule,
                    sourceLabel = "Tutor Simulator · JSON (Temp 0.25)"
                )
            }
            return
        }

        // 2. General Live Gemini Streaming path (Tools, RAG, Google Search, Custom Personas)
        if (mode == BotMode.LLM && snapshot.config.liveGeminiEnabled) {
            val streamingMsgId = UUID.randomUUID().toString()
            _uiState.update { state ->
                state.copy(
                    chatEntries = state.chatEntries + ChatEntry.Bot(
                        id = streamingMsgId,
                        mode = BotMode.LLM,
                        text = "",
                        badges = listOf(
                            MessageBadge("Gemini · ${snapshot.effectiveGeminiModelId}", BadgeKind.KB)
                        ),
                        isStreaming = true
                    )
                )
            }

            val live = ChatbotEngine.streamLiveGemini(
                userText = text,
                config = snapshot.config,
                kbSources = snapshot.kbSources,
                memoryWindow = snapshot.memoryWindow.kept,
                modelId = snapshot.selectedGeminiModel.modelId,
                searchGroundingEnabled = snapshot.searchGroundingEnabled,
                onPartialText = { partial ->
                    _uiState.update { state ->
                        state.copy(
                            chatEntries = state.chatEntries.map { entry ->
                                if (entry is ChatEntry.Bot && entry.id == streamingMsgId) {
                                    entry.copy(text = partial, isStreaming = true)
                                } else {
                                    entry
                                }
                            }
                        )
                    }
                }
            )

            val finalReply = live.getOrElse { err ->
                val errText = err.localizedMessage ?: "Request failed"
                _uiState.update {
                    it.copy(errorMessage = "Live Gemini error: $errText")
                }
                com.example.data.BotReplyResult(
                    text = "Live Gemini request failed: $errText",
                    badges = listOf(MessageBadge("Live AI Error", BadgeKind.WARN)),
                    debug = "Live Gemini failed: $errText"
                )
            }

            val assistantTurn = MemoryTurn("assistant", finalReply.text, ChatbotEngine.countTokens(finalReply.text))
            _uiState.update { state ->
                state.copy(
                    chatEntries = state.chatEntries.map { entry ->
                        if (entry is ChatEntry.Bot && entry.id == streamingMsgId) {
                            entry.copy(
                                text = finalReply.text,
                                badges = finalReply.badges,
                                grounding = finalReply.grounding,
                                isStreaming = false
                            )
                        } else {
                            entry
                        }
                    },
                    memoryTurns = state.memoryTurns + assistantTurn,
                    lastDiagnostic = finalReply.debug,
                    lastMatchedRuleId = null,
                    isGenerating = false
                )
            }
            persistLocalSnapshot(debounceMs = 0L)
            return
        }

        // 3. Rule-Based or Offline LLM Simulator
        val reply = if (mode == BotMode.RULE) {
            ChatbotEngine.getRuleBasedReply(text, snapshot.allRules)
        } else {
            ChatbotEngine.getSimulatedLlmReply(
                text, snapshot.config, snapshot.kbSources, snapshot.memoryWindow.kept
            )
        }

        val assistantTurn = MemoryTurn("assistant", reply.text, ChatbotEngine.countTokens(reply.text))
        _uiState.update { state ->
            state.copy(
                chatEntries = state.chatEntries + ChatEntry.Bot(
                    id = UUID.randomUUID().toString(),
                    mode = mode,
                    text = reply.text,
                    badges = reply.badges,
                    grounding = reply.grounding
                ),
                memoryTurns = state.memoryTurns + assistantTurn,
                lastDiagnostic = reply.debug,
                lastMatchedRuleId = reply.matchedRuleId,
                isGenerating = false
            )
        }
        persistLocalSnapshot(debounceMs = 0L)
    }

    fun runCompare(rawText: String) {
        val text = rawText.trim().take(MAX_USER_INPUT_CHARS)
        if (text.isEmpty() || _uiState.value.isGenerating) return

        val tokenChunks = ChatbotEngine.tokenizeRough(text)
        val userTurn = MemoryTurn("user", text, tokenChunks.size)

        _uiState.update { state ->
            state.copy(
                chatEntries = state.chatEntries + ChatEntry.User(UUID.randomUUID().toString(), text),
                memoryTurns = state.memoryTurns + userTurn,
                lastTokenChunks = tokenChunks,
                isGenerating = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val snapshot = _uiState.value
            val ruleReply = ChatbotEngine.getRuleBasedReply(text, snapshot.allRules)
            val llmReply = if (snapshot.config.liveGeminiEnabled) {
                ChatbotEngine.callLiveGemini(
                    userText = text,
                    config = snapshot.config,
                    kbSources = snapshot.kbSources,
                    memoryWindow = snapshot.memoryWindow.kept,
                    modelId = snapshot.selectedGeminiModel.modelId,
                    searchGroundingEnabled = snapshot.searchGroundingEnabled
                ).getOrElse { err ->
                    val errText = err.localizedMessage ?: "Live Gemini unavailable"
                    _uiState.update { it.copy(errorMessage = "Live Gemini error: $errText") }
                    com.example.data.BotReplyResult(
                        text = "Live Gemini request failed: $errText",
                        badges = listOf(MessageBadge("Live AI Error", BadgeKind.WARN)),
                        debug = "Live Gemini failed: $errText"
                    )
                }
            } else {
                ChatbotEngine.getSimulatedLlmReply(
                    text, snapshot.config, snapshot.kbSources, snapshot.memoryWindow.kept
                )
            }

            val assistantTurn = MemoryTurn("assistant", llmReply.text, ChatbotEngine.countTokens(llmReply.text))
            _uiState.update { state ->
                state.copy(
                    chatEntries = state.chatEntries + ChatEntry.Compare(
                        id = UUID.randomUUID().toString(),
                        ruleReply = ruleReply,
                        llmReply = llmReply,
                        temperatureLabel = "Temp ${ChatbotEngine.formatParam(snapshot.config.temperature)}"
                    ),
                    memoryTurns = state.memoryTurns + assistantTurn,
                    lastDiagnostic = "Compare -> Rule: ${ruleReply.debug} | LLM: ${llmReply.debug}",
                    lastMatchedRuleId = ruleReply.matchedRuleId,
                    isGenerating = false
                )
            }
        }
    }

    fun runModuleExperiment(moduleId: String) {
        if (moduleId.startsWith("m")) {
            updateConfig(debounceMs = 0L) { cfg ->
                if (moduleId in cfg.completedModules) cfg
                else cfg.copy(completedModules = (cfg.completedModules + moduleId).distinct().take(10))
            }
        }

        when (moduleId) {
            "m1" -> {
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                runCompare("How does AI work?")
            }
            "m2" -> {
                updateConfig(debounceMs = 0L) {
                    it.copy(
                        botMode = BotMode.LLM.wireValue,
                        personaIndex = 0,
                        systemPrompt = CurriculumCatalog.ACADEMY_INSTRUCTOR_SYSTEM_PROMPT,
                        temperature = 0.4
                    )
                }
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                sendMessage("Start Module 2")
            }
            "m3" -> {
                updateConfig(debounceMs = 0L) { it.copy(botMode = BotMode.LLM.wireValue) }
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                viewModelScope.launch {
                    performSendMessage("My favorite snack is pretzels.")
                    delay(180L)
                    performSendMessage("What did I just ask you?")
                }
            }
            "m4" -> {
                updateConfig(debounceMs = 0L) {
                    it.copy(
                        botMode = BotMode.LLM.wireValue,
                        temperature = 0.3,
                        searchMethod = SearchMethod.EMBEDDINGS.wireValue
                    )
                }
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                sendMessage("Internet code?")
            }
            "m5" -> {
                updateConfig(debounceMs = 0L) {
                    it.copy(
                        botMode = BotMode.LLM.wireValue,
                        personaIndex = 2,
                        systemPrompt = CurriculumCatalog.PERSONAS[2].prompt,
                        temperature = 0.9
                    )
                }
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                sendMessage("Tell me a joke")
            }
            "m6" -> {
                updateConfig(debounceMs = 0L) {
                    it.copy(
                        botMode = BotMode.LLM.wireValue,
                        calcToolEnabled = true,
                        clockToolEnabled = true
                    )
                }
                _uiState.update { it.copy(activeSection = AppSection.PLAYGROUND, activeInspectorTab = InspectorTab.HOOD) }
                sendMessage("24 * 7?")
            }
            "m7" -> {
                updateConfig(debounceMs = 0L) {
                    it.copy(
                        botMode = BotMode.LLM.wireValue,
                        personaIndex = 0,
                        systemPrompt = CurriculumCatalog.ACADEMY_INSTRUCTOR_SYSTEM_PROMPT,
                        temperature = 0.3,
                        searchMethod = SearchMethod.EMBEDDINGS.wireValue,
                        calcToolEnabled = true
                    )
                }
                _uiState.update { it.copy(activeSection = AppSection.INSPECTOR, activeInspectorTab = InspectorTab.EVALS) }
                runEvalSuite()
            }
            "glossary" -> {
                _uiState.update { it.copy(activeSection = AppSection.INSPECTOR, activeInspectorTab = InspectorTab.QUIZ) }
            }
        }
    }

    fun runEvalSuite() {
        val state = _uiState.value
        val results = ChatbotEngine.runFourPointEvals(state.config, state.allRules, state.kbSources)
        val passed = results.count { it.passed }
        _uiState.update { it.copy(evalResults = results) }
        updateConfig(debounceMs = 0L) { it.copy(evalScore = passed) }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        updateConfig(debounceMs = 0L) { cfg ->
            val current = cfg.quizAnswers.toMutableList()
            while (current.size < CurriculumCatalog.QUIZ_QUESTIONS.size) current.add(-1L)
            if (questionIndex in current.indices && current[questionIndex] < 0L) {
                current[questionIndex] = optionIndex.toLong()
            }
            cfg.copy(quizAnswers = current)
        }
    }

    fun retakeQuiz() {
        updateConfig(debounceMs = 0L) { cfg ->
            cfg.copy(quizAnswers = List(CurriculumCatalog.QUIZ_QUESTIONS.size) { -1L })
        }
    }
}
