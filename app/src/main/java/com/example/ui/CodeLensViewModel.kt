package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.extractFriendlyFirestoreMessage
import com.example.data.Analysis
import com.example.data.AnalysisResultPayload
import com.example.data.CodeLensAiService
import com.example.data.CodeLensRepository
import com.example.data.Conversation
import com.example.data.ConversationMessage
import com.example.data.DebugResultPayload
import com.example.data.DebugSession
import com.example.data.Flowchart
import com.example.data.FlowchartResultPayload
import com.example.data.PracticeSession
import com.example.data.Project
import com.example.data.UiState
import com.example.data.UsageCategory
import com.example.data.UsageRecord
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CodeLensVM"

class CodeLensViewModel(
    private val repository: CodeLensRepository,
    private val aiService: CodeLensAiService
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error(extractFriendlyFirestoreMessage(fsError ?: error)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile().toUiStateFlow()
    val projectsState: StateFlow<UiState<List<Project>>> = repository.observeProjects().toUiStateFlow()
    val analysesState: StateFlow<UiState<List<Analysis>>> = repository.observeAnalyses().toUiStateFlow()
    val debugSessionsState: StateFlow<UiState<List<DebugSession>>> = repository.observeDebugSessions().toUiStateFlow()
    val flowchartsState: StateFlow<UiState<List<Flowchart>>> = repository.observeFlowcharts().toUiStateFlow()
    val practiceSessionsState: StateFlow<UiState<List<PracticeSession>>> = repository.observePracticeSessions().toUiStateFlow()
    val conversationsState: StateFlow<UiState<List<Conversation>>> = repository.observeConversations().toUiStateFlow()
    val usageState: StateFlow<UiState<UsageRecord?>> = repository.observeTodayUsage().toUiStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ConversationMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    private val _analysisResult = MutableStateFlow<UiState<AnalysisResultPayload>>(UiState.Idle)
    val analysisResult: StateFlow<UiState<AnalysisResultPayload>> = _analysisResult.asStateFlow()

    private val _debugResult = MutableStateFlow<UiState<DebugResultPayload>>(UiState.Idle)
    val debugResult: StateFlow<UiState<DebugResultPayload>> = _debugResult.asStateFlow()

    private val _flowchartResult = MutableStateFlow<UiState<FlowchartResultPayload>>(UiState.Idle)
    val flowchartResult: StateFlow<UiState<FlowchartResultPayload>> = _flowchartResult.asStateFlow()

    private val _tutorState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val tutorState: StateFlow<UiState<String>> = _tutorState.asStateFlow()

    private val _practiceBusy = MutableStateFlow(false)
    val practiceBusy: StateFlow<Boolean> = _practiceBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Active code passed from Projects -> Studio / Debug / Flowchart
    private val _activeCodeDraft = MutableStateFlow("")
    val activeCodeDraft: StateFlow<String> = _activeCodeDraft.asStateFlow()

    private val _activeLanguage = MutableStateFlow("Kotlin")
    val activeLanguage: StateFlow<String> = _activeLanguage.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    // Pre-filled prompt passed when handing off from Analysis / Debug / Flowchart / Practice -> Tutor
    private val _pendingTutorPrompt = MutableStateFlow<String?>(null)
    val pendingTutorPrompt: StateFlow<String?> = _pendingTutorPrompt.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile()
            res.onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun loadProjectIntoWorkspace(project: Project) {
        _activeCodeDraft.value = project.codeSnippet
        _activeLanguage.value = project.language
        _activeProjectId.value = project.id
        _toastMessage.value = "Loaded \"${project.title}\""
    }

    fun handoffCode(code: String, language: String) {
        if (code.isNotBlank()) {
            _activeCodeDraft.value = code
        }
        if (language.isNotBlank()) {
            _activeLanguage.value = language
        }
    }

    fun queueTutorPrompt(prompt: String) {
        _selectedConversationId.value = null
        _pendingTutorPrompt.value = prompt
    }

    fun consumeTutorPrompt() {
        _pendingTutorPrompt.value = null
    }

    fun updateActiveCode(code: String) {
        _activeCodeDraft.value = code
    }

    fun updateActiveLanguage(lang: String) {
        _activeLanguage.value = lang
    }

    private fun currentDailyLimit(): Long =
        (profileState.value as? UiState.Success)?.data?.dailyQuotaLimit ?: 50L

    private fun formatAiError(e: Exception): String = when (e) {
        is TimeoutCancellationException -> "AI request timed out after failover. Please retry."
        else -> e.localizedMessage?.ifBlank { "AI request failed." } ?: "AI request failed."
    }

    // ---- Studio: Analyze / Explain / Convert / Screenshot ----

    fun runCodeAnalysis(
        mode: String,
        sourceLanguage: String,
        targetLanguage: String?,
        code: String
    ) {
        if (code.isBlank()) {
            _analysisResult.value = UiState.Error("Paste code before running analysis.")
            return
        }
        viewModelScope.launch {
            _analysisResult.value = UiState.Loading
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.ANALYSIS, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _analysisResult.value = UiState.Error(
                        quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached."
                    )
                    return@launch
                }
                val result = aiService.analyzeCode(
                    mode = mode,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    code = code,
                    onPartial = { _analysisResult.value = UiState.Streaming(it) }
                )
                _analysisResult.value = UiState.Success(result)
                repository.saveAnalysis(
                    projectId = _activeProjectId.value,
                    mode = mode,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    inputCode = code,
                    result = result
                ).onFailure { _toastMessage.value = "Result shown; sync pending: ${extractFriendlyFirestoreMessage(it)}" }
                    .onSuccess { _toastMessage.value = "Saved to synced history" }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analysis timed out", e)
                _analysisResult.value = UiState.Error(formatAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                _analysisResult.value = UiState.Error(formatAiError(e))
            }
        }
    }

    fun runScreenshotLens(
        sourceLanguage: String,
        bitmap: Bitmap,
        notes: String
    ) {
        viewModelScope.launch {
            _analysisResult.value = UiState.Loading
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.SCREENSHOT, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _analysisResult.value = UiState.Error(
                        quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached."
                    )
                    return@launch
                }
                val result = aiService.analyzeScreenshot(
                    sourceLanguage = sourceLanguage,
                    bitmap = bitmap,
                    notes = notes,
                    onPartial = { _analysisResult.value = UiState.Streaming(it) }
                )
                _analysisResult.value = UiState.Success(result)
                if (result.extractedCode.isNotBlank()) {
                    _activeCodeDraft.value = result.extractedCode
                }
                repository.saveAnalysis(
                    projectId = _activeProjectId.value,
                    mode = "screenshot",
                    sourceLanguage = sourceLanguage,
                    targetLanguage = null,
                    inputCode = result.extractedCode.ifBlank { notes.ifBlank { "Screenshot Lens input" } },
                    result = result
                ).onSuccess { _toastMessage.value = "Screenshot analysis synced" }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Screenshot Lens timed out", e)
                _analysisResult.value = UiState.Error(formatAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Screenshot Lens failed", e)
                _analysisResult.value = UiState.Error(formatAiError(e))
            }
        }
    }

    // ---- Debug Lab ----

    fun runDebugSession(language: String, code: String, errorMessage: String) {
        if (code.isBlank()) {
            _debugResult.value = UiState.Error("Enter code to debug.")
            return
        }
        viewModelScope.launch {
            _debugResult.value = UiState.Loading
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.DEBUG, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _debugResult.value = UiState.Error(quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached.")
                    return@launch
                }
                val result = aiService.debugCode(language, code, errorMessage)
                _debugResult.value = UiState.Success(result)
                repository.saveDebugSession(_activeProjectId.value, language, code, errorMessage, result)
                    .onSuccess { _toastMessage.value = "Debug session saved" }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Debug timed out", e)
                _debugResult.value = UiState.Error(formatAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Debug failed", e)
                _debugResult.value = UiState.Error(formatAiError(e))
            }
        }
    }

    fun resolveDebugSession(sessionId: String) {
        viewModelScope.launch {
            repository.resolveDebugSession(sessionId)
                .onSuccess { _toastMessage.value = "Session marked resolved" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    // ---- Flowchart Studio ----

    fun runFlowchart(language: String, code: String) {
        if (code.isBlank()) {
            _flowchartResult.value = UiState.Error("Enter code to visualize.")
            return
        }
        viewModelScope.launch {
            _flowchartResult.value = UiState.Loading
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.FLOWCHART, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _flowchartResult.value = UiState.Error(quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached.")
                    return@launch
                }
                val result = aiService.generateFlowchart(language, code)
                _flowchartResult.value = UiState.Success(result)
                repository.saveFlowchart(_activeProjectId.value, language, code, result)
                    .onSuccess { _toastMessage.value = "Flowchart saved & synced" }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Flowchart timed out", e)
                _flowchartResult.value = UiState.Error(formatAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flowchart failed", e)
                _flowchartResult.value = UiState.Error(formatAiError(e))
            }
        }
    }

    // ---- AI Tutor ----

    fun startNewConversation(topic: String) {
        viewModelScope.launch {
            val cleanTopic = topic.trim().ifBlank { "General Coding" }
            repository.createConversation(title = cleanTopic, topic = cleanTopic, projectId = _activeProjectId.value)
                .onSuccess { id ->
                    _selectedConversationId.value = id
                    _toastMessage.value = "Started tutor thread"
                }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun sendTutorPrompt(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _tutorState.value = UiState.Loading
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.TUTOR, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _tutorState.value = UiState.Error(quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached.")
                    return@launch
                }
                val convId = _selectedConversationId.value ?: repository.createConversation(
                    title = clean.take(48),
                    topic = _activeLanguage.value,
                    projectId = _activeProjectId.value
                ).getOrThrow().also { _selectedConversationId.value = it }

                val currentMessages = (messagesState.value as? UiState.Success)?.data ?: emptyList()
                val afterUserCount = (currentMessages.size + 1).toLong()
                repository.appendMessage(convId, "user", clean, nextMessageCount = afterUserCount).getOrThrow()

                val (reply, modelName) = aiService.sendTutorMessage(
                    history = currentMessages,
                    userMessage = clean,
                    onPartial = { _tutorState.value = UiState.Streaming(it) }
                )
                repository.appendMessage(
                    convId,
                    "model",
                    reply,
                    modelUsed = modelName,
                    nextMessageCount = afterUserCount + 1L
                ).onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
                _tutorState.value = UiState.Success(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor timed out", e)
                _tutorState.value = UiState.Error(formatAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor failed", e)
                _tutorState.value = UiState.Error(formatAiError(e))
            }
        }
    }

    // ---- Practice Arena ----

    fun startPracticeChallenge(topic: String, language: String, difficulty: String) {
        viewModelScope.launch {
            _practiceBusy.value = true
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.ANALYSIS, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _toastMessage.value = quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached."
                    return@launch
                }
                val (prompt, _) = aiService.generatePracticePrompt(topic.ifBlank { "Algorithms" }, language, difficulty)
                repository.createPracticeSession(topic.ifBlank { "Algorithms" }, language, difficulty, prompt)
                    .onSuccess { _toastMessage.value = "New challenge created" }
                    .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = formatAiError(e)
            } finally {
                _practiceBusy.value = false
            }
        }
    }

    fun submitPracticeSolution(session: PracticeSession, solution: String) {
        if (solution.isBlank()) {
            _toastMessage.value = "Write your solution before submitting."
            return
        }
        viewModelScope.launch {
            _practiceBusy.value = true
            try {
                val quotaCheck = repository.incrementUsage(UsageCategory.ANALYSIS, currentDailyLimit())
                if (quotaCheck.isFailure) {
                    _toastMessage.value = quotaCheck.exceptionOrNull()?.message ?: "Daily quota reached."
                    return@launch
                }
                val eval = aiService.evaluatePracticeSolution(session.language, session.prompt, solution)
                repository.completePracticeSession(session.id, solution, eval)
                    .onSuccess { _toastMessage.value = "Scored ${eval.score}/100" }
                    .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = formatAiError(e)
            } finally {
                _practiceBusy.value = false
            }
        }
    }

    // ---- Projects & Profile ----

    fun saveProject(
        existingId: String?,
        title: String,
        description: String,
        language: String,
        codeSnippet: String,
        tagsRaw: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            repository.saveProject(existingId, title, description, language, codeSnippet, tags)
                .onSuccess {
                    _toastMessage.value = "Project saved & synced"
                    onDone()
                }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onSuccess { _toastMessage.value = "Project deleted" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteAnalysis(analysisId: String) {
        viewModelScope.launch {
            repository.deleteAnalysis(analysisId)
                .onSuccess { _toastMessage.value = "Analysis deleted" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteDebugSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteDebugSession(sessionId)
                .onSuccess { _toastMessage.value = "Debug session deleted" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteFlowchart(flowchartId: String) {
        viewModelScope.launch {
            repository.deleteFlowchart(flowchartId)
                .onSuccess { _toastMessage.value = "Flowchart deleted" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    fun deletePracticeSession(sessionId: String) {
        viewModelScope.launch {
            repository.deletePracticeSession(sessionId)
                .onSuccess { _toastMessage.value = "Practice session deleted" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }

    suspend fun wipeUserDataForDeletion(uid: String): Result<Unit> =
        repository.deleteAllUserData(uid)

    fun updateProfile(
        displayName: String,
        preferredLanguage: String,
        skillLevel: String,
        themeMode: String
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, preferredLanguage, skillLevel, themeMode)
                .onSuccess { _toastMessage.value = "Profile synced across devices" }
                .onFailure { _toastMessage.value = extractFriendlyFirestoreMessage(it) }
        }
    }
}
