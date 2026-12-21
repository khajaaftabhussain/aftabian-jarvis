package com.example.feature.devmode.ui

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.devmode.data.DevModeAiRepository
import com.example.feature.devmode.data.DevModePreferences
import com.example.feature.devmode.data.DevStreamEvent
import com.example.feature.devmode.data.DsaProblemBank
import com.example.feature.devmode.editor.CodeSyntaxHighlighter
import com.example.feature.devmode.model.CodeLanguage
import com.example.feature.devmode.model.DevAiState
import com.example.feature.devmode.model.DevToolTab
import com.example.feature.devmode.model.DsaDifficulty
import com.example.feature.devmode.model.DsaProblem
import com.example.feature.devmode.model.DsaTopic
import com.example.feature.devmode.model.EditorPanelTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class DevModeUiState(
    val isDarkTheme: Boolean = true,
    val activeTool: DevToolTab = DevToolTab.ASSISTANT,
    val language: CodeLanguage = CodeLanguage.KOTLIN,
    val targetLanguage: CodeLanguage = CodeLanguage.PYTHON,
    val code: String = CodeLanguage.KOTLIN.starterTemplate,
    val stdin: String = "",
    val errorLog: String = "",
    val assistantPrompt: String = "",
    val researchQuery: String = "",
    val activePanelTab: EditorPanelTab = EditorPanelTab.OUTPUT,
    val aiState: DevAiState = DevAiState.Idle,
    val statusNotice: String? = null,
    // DSA state
    val dsaTopicFilter: DsaTopic? = null,
    val dsaDifficultyFilter: DsaDifficulty? = null,
    val selectedProblemId: String = DsaProblemBank.allProblems.first().id,
    val showHintsCount: Int = 0,
    val dsaSolutionLang: CodeLanguage = CodeLanguage.JAVA
) {
    val filteredProblems: List<DsaProblem>
        get() = DsaProblemBank.filter(dsaTopicFilter, dsaDifficultyFilter)

    val selectedProblem: DsaProblem
        get() = filteredProblems.firstOrNull { it.id == selectedProblemId }
            ?: filteredProblems.firstOrNull()
            ?: DsaProblemBank.allProblems.first()

    val isBusy: Boolean
        get() = aiState is DevAiState.Loading || aiState is DevAiState.Streaming
}

class DevModeViewModel(appContext: Context) : ViewModel() {

    private val prefs = DevModePreferences(appContext.applicationContext)
    private val aiRepo = DevModeAiRepository()

    private val _uiState = MutableStateFlow(DevModeUiState())
    val uiState: StateFlow<DevModeUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { saved ->
                _uiState.update { state ->
                    val shouldUpdateStarter = state.code == state.language.starterTemplate && state.language != saved.lastLanguage
                    state.copy(
                        isDarkTheme = saved.isDarkTheme,
                        language = saved.lastLanguage,
                        code = if (shouldUpdateStarter) saved.lastLanguage.starterTemplate else state.code
                    )
                }
            }
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = next) }
        viewModelScope.launch { prefs.setDarkTheme(next) }
    }

    fun selectTool(tool: DevToolTab) {
        _uiState.update { it.copy(activeTool = tool, statusNotice = null) }
    }

    fun selectLanguage(lang: CodeLanguage) {
        _uiState.update { state ->
            val replaceStarter = state.code.isBlank() || CodeLanguage.entries.any { it.starterTemplate == state.code }
            state.copy(
                language = lang,
                targetLanguage = if (state.targetLanguage == lang) {
                    CodeLanguage.entries.first { it != lang }
                } else state.targetLanguage,
                code = if (replaceStarter) lang.starterTemplate else state.code
            )
        }
        viewModelScope.launch { prefs.setLastLanguage(lang) }
    }

    fun selectTargetLanguage(lang: CodeLanguage) {
        _uiState.update { it.copy(targetLanguage = lang) }
    }

    fun updateCode(value: String) {
        _uiState.update { it.copy(code = value) }
    }

    fun updateStdin(value: String) {
        _uiState.update { it.copy(stdin = value) }
    }

    fun updateErrorLog(value: String) {
        _uiState.update { it.copy(errorLog = value) }
    }

    fun updateAssistantPrompt(value: String) {
        _uiState.update { it.copy(assistantPrompt = value) }
    }

    fun updateResearchQuery(value: String) {
        _uiState.update { it.copy(researchQuery = value) }
    }

    fun selectPanelTab(tab: EditorPanelTab) {
        _uiState.update { it.copy(activePanelTab = tab) }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun formatCode() {
        val state = _uiState.value
        if (state.code.isBlank()) return
        val formatted = CodeSyntaxHighlighter.formatCode(state.code, state.language)
        _uiState.update { it.copy(code = formatted, statusNotice = "Code formatted") }
    }

    fun clearCode() {
        _uiState.update { it.copy(code = "", statusNotice = "Editor cleared") }
    }

    fun stopGeneration() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { state ->
            if (state.aiState is DevAiState.Loading || state.aiState is DevAiState.Streaming) {
                state.copy(aiState = DevAiState.Idle, statusNotice = "Generation stopped")
            } else state
        }
    }

    fun runAssistant() {
        val s = _uiState.value
        val prompt = s.assistantPrompt.trim()
        if (prompt.isEmpty()) {
            showNotice("Enter a coding question or task first.")
            return
        }
        launchStream(
            aiRepo.buildCodeAssistantPrompt(s.language, prompt, s.code),
            streamingLabel = "Gemini is generating ${s.language.displayName} solution...",
            simulatedTrace = false
        )
    }

    fun runExplainer() {
        val s = _uiState.value
        if (s.code.isBlank()) {
            showNotice("Paste code in the editor to explain.")
            return
        }
        _uiState.update { it.copy(activeTool = DevToolTab.EXPLAINER, activePanelTab = EditorPanelTab.OUTPUT) }
        launchStream(
            aiRepo.buildExplainPrompt(s.language, s.code),
            streamingLabel = "Analyzing structure line-by-line...",
            simulatedTrace = false
        )
    }

    fun runDebugger() {
        val s = _uiState.value
        if (s.code.isBlank()) {
            showNotice("Paste code in the editor to debug.")
            return
        }
        _uiState.update { it.copy(activeTool = DevToolTab.DEBUGGER, activePanelTab = EditorPanelTab.OUTPUT) }
        launchStream(
            aiRepo.buildDebugPrompt(s.language, s.code, s.errorLog, s.stdin),
            streamingLabel = "Performing static bug inspection...",
            simulatedTrace = false
        )
    }

    fun runConverter() {
        val s = _uiState.value
        if (s.code.isBlank()) {
            showNotice("Paste source code to convert.")
            return
        }
        if (s.language == s.targetLanguage) {
            showNotice("Choose a different target language.")
            return
        }
        launchStream(
            aiRepo.buildConvertPrompt(s.language, s.targetLanguage, s.code),
            streamingLabel = "Converting ${s.language.displayName} -> ${s.targetLanguage.displayName}...",
            simulatedTrace = false
        )
    }

    fun runDryRunTrace() {
        val s = _uiState.value
        if (s.code.isBlank()) {
            showNotice("Write or paste code before running a dry-run trace.")
            return
        }
        _uiState.update { it.copy(activePanelTab = EditorPanelTab.OUTPUT) }
        launchStream(
            aiRepo.buildDryRunTracePrompt(s.language, s.code, s.stdin),
            streamingLabel = "Tracing logic (simulated, not executed)...",
            simulatedTrace = true
        )
    }

    fun runResearch() {
        val s = _uiState.value
        val q = s.researchQuery.trim()
        if (q.isEmpty()) {
            showNotice("Enter a technical topic to research.")
            return
        }
        launchStream(
            aiRepo.buildResearchPrompt(q),
            streamingLabel = "Researching technical fundamentals...",
            simulatedTrace = false
        )
    }

    private fun launchStream(
        fullPrompt: String,
        streamingLabel: String,
        simulatedTrace: Boolean
    ) {
        activeJob?.cancel()
        _uiState.update { it.copy(aiState = DevAiState.Loading, statusNotice = null) }
        activeJob = viewModelScope.launch {
            aiRepo.streamPrompt(fullPrompt).collect { event ->
                when (event) {
                    is DevStreamEvent.Chunk -> {
                        _uiState.update {
                            it.copy(aiState = DevAiState.Streaming(event.accumulated, streamingLabel))
                        }
                    }
                    is DevStreamEvent.Done -> {
                        _uiState.update {
                            it.copy(
                                aiState = DevAiState.Success(
                                    text = event.fullText,
                                    modelUsed = event.modelUsed,
                                    isSimulatedTrace = simulatedTrace
                                )
                            )
                        }
                    }
                    is DevStreamEvent.Failed -> {
                        _uiState.update { it.copy(aiState = DevAiState.Error(event.message)) }
                    }
                }
            }
        }
    }

    // DSA actions
    fun setDsaTopic(topic: DsaTopic?) {
        _uiState.update { state ->
            val nextList = DsaProblemBank.filter(topic, state.dsaDifficultyFilter)
            state.copy(
                dsaTopicFilter = topic,
                selectedProblemId = nextList.firstOrNull()?.id ?: state.selectedProblemId,
                showHintsCount = 0
            )
        }
    }

    fun setDsaDifficulty(diff: DsaDifficulty?) {
        _uiState.update { state ->
            val nextList = DsaProblemBank.filter(state.dsaTopicFilter, diff)
            state.copy(
                dsaDifficultyFilter = diff,
                selectedProblemId = nextList.firstOrNull()?.id ?: state.selectedProblemId,
                showHintsCount = 0
            )
        }
    }

    fun selectProblem(problemId: String) {
        _uiState.update { it.copy(selectedProblemId = problemId, showHintsCount = 0) }
    }

    fun revealNextHint() {
        _uiState.update { state ->
            val max = state.selectedProblem.hints.size
            state.copy(showHintsCount = (state.showHintsCount + 1).coerceAtMost(max))
        }
    }

    fun setDsaSolutionLanguage(lang: CodeLanguage) {
        if (lang == CodeLanguage.JAVA || lang == CodeLanguage.PYTHON) {
            _uiState.update { it.copy(dsaSolutionLang = lang) }
        }
    }

    fun loadProblemIntoEditor(problem: DsaProblem, lang: CodeLanguage) {
        val code = if (lang == CodeLanguage.PYTHON) problem.pythonSolution else problem.javaSolution
        _uiState.update {
            it.copy(
                activeTool = DevToolTab.EXPLAINER,
                language = lang,
                code = code,
                activePanelTab = EditorPanelTab.OUTPUT,
                statusNotice = "Loaded ${problem.title} (${lang.displayName})"
            )
        }
    }
}
