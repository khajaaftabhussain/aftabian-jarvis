package com.example.ui.chat

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.provider.OpenableColumns
import com.example.core.AttachmentHelper
import com.example.core.CallMode
import com.example.core.CommandRouter
import com.example.core.MarkdownExporter
import com.example.core.PdfTextExtractor
import com.example.core.SlidePdfExporter
import com.example.core.VoiceChatCommand
import com.example.core.WeatherService
import com.example.data.ai.GeminiChatService
import com.example.data.ai.StreamEvent
import com.example.data.ai.ToolsAiHelper
import com.example.data.local.CalendarEventStore
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppTab
import com.example.data.model.CalendarEvent
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ContactChoice
import com.example.data.model.GeminiModelOption
import com.example.data.model.MessageActionCard
import com.example.data.model.MessageRole
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
import com.example.data.model.PdfDocumentState
import com.example.data.model.PersonaId
import com.example.data.model.SidebarTab
import com.example.data.model.SlideDeck
import com.example.data.model.ThinkingBudget
import com.example.data.model.TravelMode
import com.example.data.model.TuningSettings
import com.example.data.model.VoiceGender
import com.example.data.remote.FirestoreChatRepository
import com.example.data.remote.WorkspaceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "ChatViewModel"
private const val STREAM_PERSIST_DEBOUNCE_MS = 650L

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val appContext: Context,
    private val userId: String,
    private val firestoreRepo: FirestoreChatRepository,
    private val workspaceRepo: WorkspaceRepository,
    private val settingsStore: SettingsDataStore
) : ViewModel() {

    private val aiService = GeminiChatService()
    private val calendarStore = CalendarEventStore(appContext.applicationContext)

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val activeSessionIdFlow = MutableStateFlow<String?>(null)
    private var streamingJob: Job? = null
    private var persistDebounceJob: Job? = null
    private var calendarPersistJob: Job? = null
    private var toastClearJob: Job? = null

    // Keep rich local attachment info (like local image file paths) for active session sends/retries.
    private val localAttachmentsByMessageId = mutableMapOf<String, List<ChatAttachment>>()

    init {
        observeLocalSettings()
        observeCloudPreferences()
        observeSessions()
        observeActiveMessages()
        observeNotes()
        observeContacts()
        seedSampleContactsIfNeeded()
        loadCalendarEvents()
    }

    private fun observeLocalSettings() {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { localSettings ->
                _uiState.update { it.copy(settings = localSettings) }
            }
        }
    }

    private fun observeCloudPreferences() {
        viewModelScope.launch {
            firestoreRepo.observePreferences(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Preferences listener error: ${(firestoreError ?: error).message}")
                }
                .collect { cloudSettings ->
                    if (cloudSettings != null) {
                        _uiState.update { state ->
                            state.copy(
                                settings = cloudSettings.copy(
                                    voiceGender = state.settings.voiceGender,
                                    selectedLanguage = state.settings.selectedLanguage,
                                    replyInSelectedLanguage = state.settings.replyInSelectedLanguage,
                                    weatherEffectsEnabled = state.settings.weatherEffectsEnabled
                                )
                            )
                        }
                        settingsStore.setDarkMode(cloudSettings.isDarkMode)
                        settingsStore.setModel(cloudSettings.selectedModel)
                        settingsStore.setTemperature(cloudSettings.temperature)
                        settingsStore.setMaxOutputTokens(cloudSettings.maxOutputTokens)
                        settingsStore.setPersona(cloudSettings.selectedPersonaId)
                        settingsStore.setCustomInstruction(cloudSettings.customSystemInstruction)
                    }
                }
        }
    }

    private fun observeSessions() {
        viewModelScope.launch {
            firestoreRepo.observeSessions(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    showToast(root.message ?: "Failed to sync chats.", ToastTone.ERROR)
                }
                .collect { sessions ->
                    _uiState.update { state ->
                        val currentId = state.activeSessionId
                        val validCurrent = if (currentId != null && sessions.any { it.id == currentId }) {
                            currentId
                        } else if (state.isStreaming && currentId != null) {
                            currentId
                        } else {
                            null
                        }
                        if (validCurrent != activeSessionIdFlow.value) {
                            activeSessionIdFlow.value = validCurrent
                        }
                        state.copy(
                            sessions = sessions,
                            activeSessionId = validCurrent
                        )
                    }
                }
        }
    }

    private fun observeActiveMessages() {
        viewModelScope.launch {
            activeSessionIdFlow
                .flatMapLatest { sessionId ->
                    if (sessionId == null) flowOf(emptyList())
                    else firestoreRepo.observeMessages(userId, sessionId)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            showToast(root.message ?: "Failed to load messages.", ToastTone.ERROR)
                            emit(emptyList())
                        }
                }
                .collect { cloudMessages ->
                    val enriched = cloudMessages.map { msg ->
                        val localAtts = localAttachmentsByMessageId[msg.id]
                        if (localAtts != null) msg.copy(attachments = localAtts) else msg
                    }
                    _uiState.update { state ->
                        val activeStreamId = state.streamingMessageId
                        val merged = if (state.isStreaming && activeStreamId != null) {
                            val localStreaming = state.messages.firstOrNull { it.id == activeStreamId }
                            if (localStreaming != null) {
                                enriched.filterNot { it.id == activeStreamId } + localStreaming
                            } else {
                                enriched
                            }
                        } else {
                            enriched
                        }
                        state.copy(messages = merged)
                    }
                }
        }
    }

    private fun observeNotes() {
        viewModelScope.launch {
            workspaceRepo.observeNotes(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Notes listener error: ${(firestoreError ?: error).message}")
                }
                .collect { notes ->
                    _uiState.update { it.copy(notes = notes) }
                }
        }
    }

    private fun observeContacts() {
        viewModelScope.launch {
            workspaceRepo.observeContacts(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Contacts listener error: ${(firestoreError ?: error).message}")
                }
                .collect { contacts ->
                    _uiState.update { it.copy(contacts = contacts) }
                }
        }
    }

    private fun seedSampleContactsIfNeeded() {
        viewModelScope.launch {
            if (!settingsStore.isContactsSeeded(userId)) {
                workspaceRepo.seedSampleContactsIfEmpty()
                    .onSuccess { settingsStore.markContactsSeeded(userId) }
            }
        }
    }

    fun setSidebarTab(tab: SidebarTab) {
        _uiState.update { it.copy(activeSidebarTab = tab) }
    }

    fun openSaveMissingContact(name: String) {
        _uiState.update {
            it.copy(
                activeSidebarTab = SidebarTab.CONTACTS,
                prefillContactName = name.trim()
            )
        }
    }

    fun clearPrefillContactName() {
        _uiState.update { it.copy(prefillContactName = null) }
    }

    fun saveMessageToNotes(message: ChatMessage) {
        val raw = message.content.trim()
        if (raw.isEmpty()) return
        val firstLine = raw.lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("^#+\\s*"), "")
            ?.trim()
            .orEmpty()
        val title = when {
            firstLine.isNotEmpty() -> if (firstLine.length > 60) firstLine.take(60).trimEnd() + "…" else firstLine
            else -> "Saved from Aftabian Jarvis"
        }
        val body = if (raw.length > 60 || raw.contains('\n')) raw else ""
        createNote(NoteKind.NOTE, title, body, successToast = "Saved to Notes")
    }

    fun createNote(
        kind: NoteKind,
        title: String,
        body: String,
        successToast: String = if (kind == NoteKind.TODO) "To-do added" else "Note saved"
    ) {
        viewModelScope.launch {
            workspaceRepo.createNote(kind, title, body)
                .onSuccess { showToast(successToast, ToastTone.SUCCESS) }
                .onFailure { showToast(it.message ?: "Could not save item.", ToastTone.ERROR) }
        }
    }

    fun updateNote(noteId: String, kind: NoteKind, title: String, body: String) {
        viewModelScope.launch {
            workspaceRepo.updateNote(noteId, kind, title, body)
                .onSuccess { showToast("Updated", ToastTone.SUCCESS) }
                .onFailure { showToast(it.message ?: "Could not update item.", ToastTone.ERROR) }
        }
    }

    fun toggleNoteCompleted(item: NoteItem) {
        viewModelScope.launch {
            workspaceRepo.toggleNoteCompleted(item.id, !item.isCompleted)
                .onFailure { showToast(it.message ?: "Could not update task.", ToastTone.ERROR) }
        }
    }

    fun toggleNotePinned(item: NoteItem) {
        viewModelScope.launch {
            workspaceRepo.toggleNotePinned(item.id, !item.isPinned)
                .onFailure { showToast(it.message ?: "Could not update pin.", ToastTone.ERROR) }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            workspaceRepo.deleteNote(noteId)
                .onSuccess { showToast("Deleted", ToastTone.INFO) }
                .onFailure { showToast(it.message ?: "Could not delete item.", ToastTone.ERROR) }
        }
    }

    fun clearCompletedTodos() {
        val completedIds = _uiState.value.notes
            .filter { it.kind == NoteKind.TODO && it.isCompleted }
            .map { it.id }
        if (completedIds.isEmpty()) return
        viewModelScope.launch {
            workspaceRepo.clearCompletedTodos(completedIds)
                .onSuccess { showToast("Cleared ${completedIds.size} completed", ToastTone.INFO) }
                .onFailure { showToast(it.message ?: "Could not clear completed.", ToastTone.ERROR) }
        }
    }

    fun addContact(name: String, nickname: String, phone: String) {
        viewModelScope.launch {
            workspaceRepo.createContact(name, nickname, phone)
                .onSuccess { showToast("Contact saved", ToastTone.SUCCESS) }
                .onFailure { showToast(it.message ?: "Could not save contact.", ToastTone.ERROR) }
        }
    }

    fun updateContact(contactId: String, name: String, nickname: String, phone: String) {
        viewModelScope.launch {
            workspaceRepo.updateContact(contactId, name, nickname, phone)
                .onSuccess { showToast("Contact updated", ToastTone.SUCCESS) }
                .onFailure { showToast(it.message ?: "Could not update contact.", ToastTone.ERROR) }
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            workspaceRepo.deleteContact(contactId)
                .onSuccess { showToast("Contact removed", ToastTone.INFO) }
                .onFailure { showToast(it.message ?: "Could not delete contact.", ToastTone.ERROR) }
        }
    }

    fun importContactsFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = appContext.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }.orEmpty()
                    val text = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader().use { it.readText() }
                    }.orEmpty()
                    CommandRouter.parseImportedContacts(fileName, text)
                }
            }
            parsed.onSuccess { rows ->
                if (rows.isEmpty()) {
                    showToast("No valid contacts found in file.", ToastTone.INFO)
                    return@onSuccess
                }
                var saved = 0
                rows.take(100).forEach { (name, nickname, phone) ->
                    workspaceRepo.createContact(name, nickname, phone)
                        .onSuccess { saved += 1 }
                }
                showToast("Imported $saved contact${if (saved == 1) "" else "s"}", ToastTone.SUCCESS)
            }.onFailure { err ->
                showToast(err.message ?: "Could not read contact file.", ToastTone.ERROR)
            }
        }
    }

    fun handleContactChoiceSelected(choice: ContactChoice) {
        val result = CommandRouter.initiateCall(appContext, choice.phone)
        if (!result.launched) {
            showToast("Could not start phone call.", ToastTone.ERROR)
        }
        val sessionId = _uiState.value.activeSessionId ?: return
        val card = MessageActionCard.CallingCard(
            name = choice.name,
            nickname = choice.nickname,
            phone = result.cleanedNumber.ifEmpty { choice.phone },
            callMode = result.mode.wireValue
        )
        val statusText = if (result.mode == CallMode.DIRECT) {
            "Calling **${choice.name}**…"
        } else {
            "Opening dialer for **${choice.name}**…"
        }
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = statusText,
            createdAt = System.currentTimeMillis(),
            actionCard = card
        )
        _uiState.update { it.copy(messages = it.messages + msg) }
        viewModelScope.launch {
            firestoreRepo.createMessage(msg)
            firestoreRepo.touchSession(sessionId)
        }
    }

    fun handleWhatsAppChoiceSelected(choice: ContactChoice, messageText: String) {
        val sessionId = _uiState.value.activeSessionId ?: return
        val card = MessageActionCard.WhatsAppDraftCard(
            name = choice.name,
            nickname = choice.nickname,
            phone = choice.phone,
            messageText = messageText
        )
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = "Prepared a WhatsApp draft for **${choice.name}**. Review or edit below, then tap **Send on WhatsApp**.",
            createdAt = System.currentTimeMillis(),
            actionCard = card
        )
        _uiState.update { it.copy(messages = it.messages + msg) }
        viewModelScope.launch {
            firestoreRepo.createMessage(msg)
            firestoreRepo.touchSession(sessionId)
        }
    }

    fun handleDictatedText(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isEmpty()) return
        if (CommandRouter.parseCommand(cleaned) != null) {
            sendMessage(overrideText = cleaned, overrideAttachments = emptyList())
        } else {
            appendDictatedText(cleaned)
        }
    }

    fun startNewChat() {
        stopGenerating()
        activeSessionIdFlow.value = null
        _uiState.update {
            it.copy(
                activeSessionId = null,
                messages = emptyList(),
                composerText = "",
                pendingAttachments = emptyList(),
                editingMessageId = null,
                isStreaming = false,
                streamingMessageId = null
            )
        }
    }

    fun selectSession(sessionId: String) {
        if (sessionId == _uiState.value.activeSessionId) return
        stopGenerating()
        activeSessionIdFlow.value = sessionId
        _uiState.update {
            it.copy(
                activeSessionId = sessionId,
                editingMessageId = null,
                pendingAttachments = emptyList()
            )
        }
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId }
        val personaId = PersonaId.entries.firstOrNull { it.id == session?.personaId }
        if (personaId != null && personaId != _uiState.value.settings.selectedPersonaId) {
            updateAndSyncSettings { it.copy(selectedPersonaId = personaId) }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
    }

    fun appendDictatedText(text: String, replaceTail: Boolean = false) {
        if (text.isBlank()) return
        _uiState.update { state ->
            val current = state.composerText
            val updated = when {
                replaceTail -> text
                current.isBlank() -> text
                current.endsWith(" ") || current.endsWith("\n") -> current + text
                else -> "$current $text"
            }
            state.copy(composerText = updated)
        }
    }

    fun renameSession(sessionId: String, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            firestoreRepo.renameSession(sessionId, cleaned)
                .onSuccess { showToast("Chat renamed", ToastTone.SUCCESS) }
                .onFailure { showToast(it.message ?: "Failed to rename chat.", ToastTone.ERROR) }
        }
    }

    fun togglePinSession(session: ChatSession) {
        viewModelScope.launch {
            firestoreRepo.setSessionPinned(session.id, !session.isPinned)
                .onFailure { showToast(it.message ?: "Failed to update pin.", ToastTone.ERROR) }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            if (sessionId == _uiState.value.activeSessionId) {
                stopGenerating()
                activeSessionIdFlow.value = null
                _uiState.update {
                    it.copy(activeSessionId = null, messages = emptyList())
                }
            }
            firestoreRepo.deleteSession(sessionId)
                .onSuccess { showToast("Chat deleted", ToastTone.INFO) }
                .onFailure { showToast(it.message ?: "Failed to delete chat.", ToastTone.ERROR) }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            stopGenerating()
            activeSessionIdFlow.value = null
            _uiState.update {
                it.copy(
                    activeSessionId = null,
                    messages = emptyList(),
                    isSettingsOpen = false
                )
            }
            firestoreRepo.deleteAllSessions()
                .onSuccess { showToast("All chats cleared", ToastTone.INFO) }
                .onFailure { showToast(it.message ?: "Failed to clear chats.", ToastTone.ERROR) }
        }
    }

    fun toggleTheme() {
        updateAndSyncSettings { it.copy(isDarkMode = !it.isDarkMode) }
    }

    fun selectModel(model: GeminiModelOption) {
        updateAndSyncSettings { it.copy(selectedModel = model) }
    }

    fun setTemperature(temp: Float) {
        updateAndSyncSettings { it.copy(temperature = temp.coerceIn(0f, 2f)) }
    }

    fun setMaxOutputTokens(tokens: Int) {
        updateAndSyncSettings { it.copy(maxOutputTokens = tokens.coerceIn(512, 8192)) }
    }

    fun selectPersona(personaId: PersonaId) {
        updateAndSyncSettings { it.copy(selectedPersonaId = personaId) }
        _uiState.value.activeSessionId?.let { sessionId ->
            viewModelScope.launch { firestoreRepo.updateSessionPersona(sessionId, personaId.id) }
        }
        if (personaId == PersonaId.CUSTOM) {
            _uiState.update { it.copy(isCustomPersonaDialogOpen = true) }
        }
    }

    fun saveCustomInstruction(instruction: String) {
        updateAndSyncSettings {
            it.copy(
                selectedPersonaId = PersonaId.CUSTOM,
                customSystemInstruction = instruction.trim()
            )
        }
        _uiState.update { it.copy(isCustomPersonaDialogOpen = false) }
        showToast("Custom persona saved", ToastTone.SUCCESS)
    }

    private fun updateAndSyncSettings(transform: (TuningSettings) -> TuningSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch {
            settingsStore.setDarkMode(next.isDarkMode)
            settingsStore.setModel(next.selectedModel)
            settingsStore.setTemperature(next.temperature)
            settingsStore.setMaxOutputTokens(next.maxOutputTokens)
            settingsStore.setPersona(next.selectedPersonaId)
            settingsStore.setCustomInstruction(next.customSystemInstruction)
            firestoreRepo.savePreferences(next)
        }
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun setCustomPersonaDialogOpen(open: Boolean) {
        _uiState.update { it.copy(isCustomPersonaDialogOpen = open) }
    }

    fun setEditingMessageId(messageId: String?) {
        _uiState.update { it.copy(editingMessageId = messageId) }
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            AttachmentHelper.importImage(appContext, uri)
                .onSuccess { attachment ->
                    _uiState.update {
                        it.copy(pendingAttachments = it.pendingAttachments + attachment)
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Failed to attach image.", ToastTone.ERROR)
                }
        }
    }

    fun attachDocument(uri: Uri) {
        viewModelScope.launch {
            AttachmentHelper.importDocument(appContext, uri)
                .onSuccess { attachment ->
                    _uiState.update {
                        it.copy(pendingAttachments = it.pendingAttachments + attachment)
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Failed to attach file.", ToastTone.ERROR)
                }
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        _uiState.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun sendStarterPrompt(prompt: String) {
        sendMessage(overrideText = prompt, overrideAttachments = emptyList())
    }

    fun sendMessage(
        overrideText: String? = null,
        overrideAttachments: List<ChatAttachment>? = null
    ) {
        val state = _uiState.value
        val text = (overrideText ?: state.composerText).trim()
        val attachments = overrideAttachments ?: state.pendingAttachments
        if (text.isEmpty() && attachments.isEmpty()) return
        if (state.isStreaming) {
            stopGenerating()
        }

        val now = System.currentTimeMillis()
        val isNewSession = state.activeSessionId == null
        val sessionId = state.activeSessionId ?: UUID.randomUUID().toString()
        val settings = state.settings

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = MessageRole.USER,
            content = text,
            attachments = attachments,
            createdAt = now
        )
        if (attachments.isNotEmpty()) {
            localAttachmentsByMessageId[userMessage.id] = attachments
        }

        val historyBefore = if (isNewSession) emptyList() else state.messages

        if (overrideText == null) {
            _uiState.update {
                it.copy(
                    composerText = "",
                    pendingAttachments = emptyList(),
                    editingMessageId = null
                )
            }
        }

        val command = if (attachments.isEmpty()) CommandRouter.parseCommand(text) else null
        if (command != null) {
            handleVoiceOrChatCommand(
                command = command,
                userMessage = userMessage,
                isNewSession = isNewSession,
                sessionId = sessionId,
                settings = settings,
                clearComposer = overrideText == null
            )
            return
        }

        viewModelScope.launch {
            if (isNewSession) {
                val autoTitle = deriveSessionTitle(text, attachments)
                val newSession = ChatSession(
                    id = sessionId,
                    title = autoTitle,
                    personaId = settings.selectedPersonaId.id,
                    createdAt = now,
                    updatedAt = now
                )
                activeSessionIdFlow.value = sessionId
                _uiState.update { it.copy(activeSessionId = sessionId, messages = listOf(userMessage)) }
                firestoreRepo.createSession(newSession)
                    .onFailure { showToast(it.message ?: "Could not create cloud chat.", ToastTone.ERROR) }
            } else {
                _uiState.update { it.copy(messages = it.messages + userMessage) }
                firestoreRepo.touchSession(sessionId)
            }
            firestoreRepo.createMessage(userMessage)
            streamAssistantReply(
                sessionId = sessionId,
                historyBeforeUser = historyBefore,
                userMessage = userMessage,
                settings = settings
            )
        }
    }

    private fun handleVoiceOrChatCommand(
        command: VoiceChatCommand,
        userMessage: ChatMessage,
        isNewSession: Boolean,
        sessionId: String,
        settings: TuningSettings,
        clearComposer: Boolean
    ) {
        if (clearComposer) {
            _uiState.update {
                it.copy(
                    composerText = "",
                    pendingAttachments = emptyList(),
                    editingMessageId = null
                )
            }
        }

        val now = userMessage.createdAt
        viewModelScope.launch {
            if (isNewSession) {
                val autoTitle = deriveSessionTitle(userMessage.content, emptyList())
                val newSession = ChatSession(
                    id = sessionId,
                    title = autoTitle,
                    personaId = settings.selectedPersonaId.id,
                    createdAt = now,
                    updatedAt = now
                )
                activeSessionIdFlow.value = sessionId
                _uiState.update { it.copy(activeSessionId = sessionId, messages = listOf(userMessage)) }
                firestoreRepo.createSession(newSession)
                    .onFailure { showToast(it.message ?: "Could not create cloud chat.", ToastTone.ERROR) }
            } else {
                _uiState.update { it.copy(messages = it.messages + userMessage) }
                firestoreRepo.touchSession(sessionId)
            }
            firestoreRepo.createMessage(userMessage)

            val (replyText, card) = when (command) {
                is VoiceChatCommand.AddTodo -> {
                    val result = workspaceRepo.createNote(NoteKind.TODO, title = command.task)
                    if (result.isSuccess) {
                        showToast("To-do added", ToastTone.SUCCESS)
                        "Added to-do: **${command.task}** — check your **Notes** tab." to null
                    } else {
                        "Couldn't save that to-do: ${result.exceptionOrNull()?.message ?: "unknown error"}." to null
                    }
                }
                is VoiceChatCommand.TakeNote -> {
                    val trimmed = command.text.trim()
                    val firstLine = trimmed.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
                    val title = if (firstLine.length > 60) firstLine.take(60).trimEnd() + "…" else firstLine
                    val body = if (trimmed.length > 60 || trimmed.contains('\n')) trimmed else ""
                    val result = workspaceRepo.createNote(NoteKind.NOTE, title = title, body = body)
                    if (result.isSuccess) {
                        showToast("Note saved", ToastTone.SUCCESS)
                        "Saved note: **${title}** — check your **Notes** tab." to null
                    } else {
                        "Couldn't save that note: ${result.exceptionOrNull()?.message ?: "unknown error"}." to null
                    }
                }
                is VoiceChatCommand.CallContact -> {
                    val matches = CommandRouter.matchContacts(command.targetName, _uiState.value.contacts)
                    when {
                        matches.size == 1 -> {
                            val contact = matches.first()
                            val result = CommandRouter.initiateCall(appContext, contact.phone)
                            if (!result.launched) {
                                showToast("Could not start phone call.", ToastTone.ERROR)
                            }
                            val callingCard = MessageActionCard.CallingCard(
                                name = contact.name,
                                nickname = contact.nickname,
                                phone = result.cleanedNumber.ifEmpty { contact.phone },
                                callMode = result.mode.wireValue
                            )
                            val reply = if (result.mode == CallMode.DIRECT) {
                                "Calling **${contact.name}**…"
                            } else {
                                "Opening dialer for **${contact.name}**…"
                            }
                            reply to callingCard
                        }
                        matches.size > 1 -> {
                            val choicesCard = MessageActionCard.ContactChoices(
                                query = command.targetName,
                                matches = matches.map {
                                    ContactChoice(
                                        id = it.id,
                                        name = it.name,
                                        nickname = it.nickname,
                                        phone = it.phone
                                    )
                                }
                            )
                            "I found multiple contacts matching **${command.targetName}**. Choose who to call:" to choicesCard
                        }
                        else -> {
                            val suggested = command.targetName.replaceFirstChar { it.uppercase() }
                            val saveCard = MessageActionCard.SaveContactPrompt(suggestedName = suggested)
                            "I couldn't find **${command.targetName}** in your saved contacts. Want to save them now?" to saveCard
                        }
                    }
                }
                is VoiceChatCommand.WhatsAppDraft -> {
                    val (resolvedName, resolvedText, matches) = CommandRouter.resolveWhatsAppMatches(
                        rawTargetName = command.targetName,
                        rawMessageText = command.messageText,
                        contacts = _uiState.value.contacts
                    )
                    when {
                        matches.size == 1 -> {
                            val contact = matches.first()
                            val draftCard = MessageActionCard.WhatsAppDraftCard(
                                name = contact.name,
                                nickname = contact.nickname,
                                phone = contact.phone,
                                messageText = resolvedText
                            )
                            "Prepared a WhatsApp draft for **${contact.name}**. Edit if needed, then tap **Send on WhatsApp**." to draftCard
                        }
                        matches.size > 1 -> {
                            val choicesCard = MessageActionCard.WhatsAppContactChoices(
                                query = resolvedName,
                                messageText = resolvedText,
                                matches = matches.map {
                                    ContactChoice(
                                        id = it.id,
                                        name = it.name,
                                        nickname = it.nickname,
                                        phone = it.phone
                                    )
                                }
                            )
                            "I found multiple contacts matching **${resolvedName}**. Choose who to message on WhatsApp:" to choicesCard
                        }
                        else -> {
                            val suggested = resolvedName.replaceFirstChar { it.uppercase() }
                            val saveCard = MessageActionCard.SaveContactPrompt(suggestedName = suggested)
                            "I couldn't find **${resolvedName}** in your saved contacts. Save them first to send on WhatsApp:" to saveCard
                        }
                    }
                }
                is VoiceChatCommand.Directions -> {
                    val origin = command.origin.ifBlank { _uiState.value.directionsOrigin }
                    _uiState.update {
                        it.copy(
                            activeAppTab = AppTab.MAPS,
                            directionsOrigin = origin,
                            directionsDestination = command.destination
                        )
                    }
                    if (origin.isNotBlank()) {
                        fetchDirections(origin, command.destination, _uiState.value.directionsTravelMode)
                        "Opening **Maps** with directions from **$origin** to **${command.destination}**." to null
                    } else {
                        "Opening **Maps** with destination **${command.destination}**. Add your starting point or tap **Use precise location**." to null
                    }
                }
                is VoiceChatCommand.WeatherQuery -> {
                    val result = if (command.useCurrentLocation) {
                        val coords = WeatherService.getLastKnownCoordinates(appContext)
                        if (coords != null) {
                            WeatherService.fetchWeatherByCoordinates(coords.first, coords.second, cityLabel = "Current Location")
                        } else {
                            WeatherService.fetchWeatherByCity("Hyderabad")
                        }
                    } else {
                        WeatherService.fetchWeatherByCity(command.city)
                    }
                    result.fold(
                        onSuccess = { report ->
                            _uiState.update { it.copy(toolsWeatherReport = report, weatherError = null) }
                            val tempRound = kotlin.math.round(report.temperatureC).toInt()
                            val summary = if (command.useCurrentLocation && WeatherService.getLastKnownCoordinates(appContext) == null) {
                                "Location access unavailable — showing live weather for **${report.city}** (**${tempRound}°C**, ${report.conditionLabel})."
                            } else {
                                "Live weather for **${report.city}**: **${tempRound}°C** • ${report.conditionLabel} (feels like ${kotlin.math.round(report.feelsLikeC).toInt()}°C, humidity ${report.humidityPercent}%)."
                            }
                            summary to MessageActionCard.WeatherCard(report)
                        },
                        onFailure = { err ->
                            val msg = err.localizedMessage ?: "Unable to fetch weather right now."
                            showToast(
                                text = msg,
                                tone = ToastTone.ERROR,
                                actionLabel = "Retry",
                                onAction = { sendMessage(overrideText = userMessage.content, overrideAttachments = emptyList()) }
                            )
                            "I couldn't fetch weather right now: $msg" to null
                        }
                    )
                }
            }

            val assistantMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = MessageRole.ASSISTANT,
                content = replyText,
                createdAt = now + 1L,
                actionCard = card
            )
            _uiState.update { it.copy(messages = it.messages + assistantMsg) }
            firestoreRepo.createMessage(assistantMsg)
            firestoreRepo.touchSession(sessionId)
        }
    }

    fun editAndResubmit(messageId: String, newText: String) {
        val cleaned = newText.trim()
        val state = _uiState.value
        val targetIdx = state.messages.indexOfFirst { it.id == messageId }
        if (targetIdx < 0) return
        val target = state.messages[targetIdx]
        if (cleaned.isEmpty() && target.attachments.isEmpty()) return

        stopGenerating()
        val sessionId = target.sessionId
        val historyBefore = if (targetIdx > 0) state.messages.take(targetIdx) else emptyList()
        val idsToDelete = state.messages.subList(targetIdx, state.messages.size).map { it.id }

        val updatedUserMessage = target.copy(
            id = UUID.randomUUID().toString(),
            content = cleaned,
            createdAt = System.currentTimeMillis()
        )
        if (updatedUserMessage.attachments.isNotEmpty()) {
            localAttachmentsByMessageId[updatedUserMessage.id] = updatedUserMessage.attachments
        }

        _uiState.update {
            it.copy(
                editingMessageId = null,
                messages = historyBefore + updatedUserMessage
            )
        }

        viewModelScope.launch {
            firestoreRepo.deleteMessages(sessionId, idsToDelete)
            firestoreRepo.createMessage(updatedUserMessage)
            firestoreRepo.touchSession(sessionId)
            streamAssistantReply(
                sessionId = sessionId,
                historyBeforeUser = historyBefore,
                userMessage = updatedUserMessage,
                settings = state.settings
            )
        }
    }

    fun regenerateMessage(assistantMessageId: String) {
        val state = _uiState.value
        val idx = state.messages.indexOfFirst { it.id == assistantMessageId }
        if (idx <= 0) return

        val previousUserIdx = (idx - 1 downTo 0).firstOrNull {
            state.messages[it].role == MessageRole.USER
        } ?: return

        val userMessage = state.messages[previousUserIdx]
        val historyBeforeUser = state.messages.take(previousUserIdx)
        val idsToDelete = state.messages.subList(idx, state.messages.size).map { it.id }

        stopGenerating()
        _uiState.update { it.copy(messages = state.messages.take(idx)) }

        viewModelScope.launch {
            firestoreRepo.deleteMessages(userMessage.sessionId, idsToDelete)
            streamAssistantReply(
                sessionId = userMessage.sessionId,
                historyBeforeUser = historyBeforeUser,
                userMessage = userMessage,
                settings = state.settings
            )
        }
    }

    private fun streamAssistantReply(
        sessionId: String,
        historyBeforeUser: List<ChatMessage>,
        userMessage: ChatMessage,
        settings: TuningSettings
    ) {
        val assistantId = UUID.randomUUID().toString()
        val createdAt = userMessage.createdAt + 1L
        val placeholder = ChatMessage(
            id = assistantId,
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = "",
            createdAt = createdAt,
            isStreaming = true,
            modelUsed = settings.selectedModel.modelName
        )

        _uiState.update { state ->
            val currentWithout = state.messages.filterNot { it.id == assistantId }
            state.copy(
                messages = currentWithout + placeholder,
                isStreaming = true,
                streamingMessageId = assistantId
            )
        }

        streamingJob = viewModelScope.launch {
            firestoreRepo.createMessage(placeholder.copy(isStreaming = false))
            val buffer = StringBuilder()
            var lastModelUsed = settings.selectedModel.modelName

            try {
                aiService.streamReply(
                    historyMessages = historyBeforeUser,
                    latestUserMessage = userMessage,
                    settings = settings
                ).collect { event ->
                    when (event) {
                        is StreamEvent.Chunk -> {
                            buffer.append(event.delta)
                            lastModelUsed = event.modelUsed
                            val snapshot = buffer.toString()
                            updateStreamingMessageInState(
                                messageId = assistantId,
                                content = snapshot,
                                isStreaming = true,
                                errorMessage = null,
                                modelUsed = lastModelUsed
                            )
                            scheduleDebouncedPersist(sessionId, assistantId, snapshot, lastModelUsed)
                        }

                        is StreamEvent.Completed -> {
                            persistDebounceJob?.cancel()
                            val finalContent = event.fullText
                            lastModelUsed = event.modelUsed
                            firestoreRepo.updateMessageContent(
                                sessionId = sessionId,
                                messageId = assistantId,
                                content = finalContent,
                                errorMessage = null,
                                modelUsed = lastModelUsed
                            )
                            firestoreRepo.touchSession(sessionId)
                            finishStreamingState(
                                messageId = assistantId,
                                content = finalContent,
                                errorMessage = null,
                                modelUsed = lastModelUsed
                            )
                        }

                        is StreamEvent.Failed -> {
                            persistDebounceJob?.cancel()
                            firestoreRepo.updateMessageContent(
                                sessionId = sessionId,
                                messageId = assistantId,
                                content = event.partialText,
                                errorMessage = event.message,
                                modelUsed = lastModelUsed
                            )
                            finishStreamingState(
                                messageId = assistantId,
                                content = event.partialText,
                                errorMessage = event.message,
                                modelUsed = lastModelUsed
                            )
                            showToast(event.message, ToastTone.ERROR)
                        }
                    }
                }
            } catch (e: CancellationException) {
                persistDebounceJob?.cancel()
                val partial = buffer.toString()
                launch(NonCancellable) {
                    if (partial.isNotBlank()) {
                        firestoreRepo.updateMessageContent(
                            sessionId = sessionId,
                            messageId = assistantId,
                            content = partial,
                            errorMessage = null,
                            modelUsed = lastModelUsed
                        )
                    } else {
                        firestoreRepo.deleteMessages(sessionId, listOf(assistantId))
                    }
                }
                finishStreamingState(
                    messageId = assistantId,
                    content = partial,
                    errorMessage = null,
                    modelUsed = lastModelUsed,
                    removeIfEmpty = true
                )
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected stream error", e)
                val msg = e.localizedMessage ?: "Failed to generate response."
                persistDebounceJob?.cancel()
                firestoreRepo.updateMessageContent(
                    sessionId = sessionId,
                    messageId = assistantId,
                    content = buffer.toString(),
                    errorMessage = msg,
                    modelUsed = lastModelUsed
                )
                finishStreamingState(
                    messageId = assistantId,
                    content = buffer.toString(),
                    errorMessage = msg,
                    modelUsed = lastModelUsed
                )
                showToast(msg, ToastTone.ERROR)
            }
        }
    }

    fun stopGenerating() {
        streamingJob?.cancel()
        streamingJob = null
        persistDebounceJob?.cancel()
        persistDebounceJob = null
    }

    private fun scheduleDebouncedPersist(
        sessionId: String,
        messageId: String,
        content: String,
        modelUsed: String
    ) {
        if (persistDebounceJob?.isActive == true) return
        persistDebounceJob = viewModelScope.launch {
            delay(STREAM_PERSIST_DEBOUNCE_MS)
            firestoreRepo.updateMessageContent(
                sessionId = sessionId,
                messageId = messageId,
                content = content,
                errorMessage = null,
                modelUsed = modelUsed
            )
        }
    }

    private fun updateStreamingMessageInState(
        messageId: String,
        content: String,
        isStreaming: Boolean,
        errorMessage: String?,
        modelUsed: String?
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            content = content,
                            isStreaming = isStreaming,
                            errorMessage = errorMessage,
                            modelUsed = modelUsed
                        )
                    } else {
                        msg
                    }
                }
            )
        }
    }

    private fun finishStreamingState(
        messageId: String,
        content: String,
        errorMessage: String?,
        modelUsed: String?,
        removeIfEmpty: Boolean = false
    ) {
        _uiState.update { state ->
            val updatedMessages = if (removeIfEmpty && content.isBlank() && errorMessage == null) {
                state.messages.filterNot { it.id == messageId }
            } else {
                state.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            content = content,
                            isStreaming = false,
                            errorMessage = errorMessage,
                            modelUsed = modelUsed
                        )
                    } else {
                        msg
                    }
                }
            }
            state.copy(
                messages = updatedMessages,
                isStreaming = false,
                streamingMessageId = null
            )
        }
    }

    fun exportActiveChatMarkdown(): Pair<String, String>? {
        val state = _uiState.value
        val session = state.activeSession ?: return null
        if (state.messages.isEmpty()) return null
        return MarkdownExporter.suggestedFileName(session) to
            MarkdownExporter.buildMarkdown(session, state.messages)
    }

    fun showToast(
        text: String,
        tone: ToastTone = ToastTone.INFO,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        toastClearJob?.cancel()
        val id = System.nanoTime()
        _uiState.update { it.copy(toast = ToastMessage(id, text, tone, actionLabel, onAction)) }
        toastClearJob = viewModelScope.launch {
            delay(if (actionLabel != null) 5500L else 3200L)
            _uiState.update { state ->
                if (state.toast?.id == id) state.copy(toast = null) else state
            }
        }
    }

    fun dismissToast() {
        toastClearJob?.cancel()
        _uiState.update { it.copy(toast = null) }
    }

    // ---- 5-Tab Navigation & Tools Hub ----
    fun setAppTab(tab: AppTab) {
        _uiState.update { it.copy(activeAppTab = tab) }
    }

    fun setDeepThinkingEnabled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(deepThinkingEnabled = enabled)) }
        viewModelScope.launch { settingsStore.setDeepThinkingEnabled(enabled) }
        showToast(
            if (enabled) "Deep Thinking enabled" else "Switched to fast mode",
            ToastTone.INFO
        )
    }

    fun setThinkingBudget(budget: ThinkingBudget) {
        _uiState.update {
            it.copy(settings = it.settings.copy(deepThinkingEnabled = true, thinkingBudget = budget))
        }
        viewModelScope.launch {
            settingsStore.setDeepThinkingEnabled(true)
            settingsStore.setThinkingBudget(budget)
        }
    }

    fun setVoiceGender(gender: VoiceGender) {
        _uiState.update { it.copy(settings = it.settings.copy(voiceGender = gender)) }
        viewModelScope.launch {
            settingsStore.setVoiceGender(gender)
        }
    }

    fun setSelectedLanguage(language: AppLanguage) {
        _uiState.update { it.copy(settings = it.settings.copy(selectedLanguage = language)) }
        viewModelScope.launch {
            settingsStore.setSelectedLanguage(language)
        }
    }

    fun setReplyInSelectedLanguage(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(replyInSelectedLanguage = enabled)) }
        viewModelScope.launch {
            settingsStore.setReplyInSelectedLanguage(enabled)
        }
    }

    fun setWeatherEffectsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(weatherEffectsEnabled = enabled)) }
        viewModelScope.launch {
            settingsStore.setWeatherEffectsEnabled(enabled)
        }
    }

    fun setWeatherModalOpen(open: Boolean) {
        _uiState.update { it.copy(isWeatherModalOpen = open) }
    }

    fun fetchWeatherForTools(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            showToast("Enter a city name first.", ToastTone.INFO)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            WeatherService.fetchWeatherByCity(clean)
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            toolsWeatherReport = report,
                            weatherError = null
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to load weather."
                    _uiState.update { it.copy(isLoadingWeather = false, weatherError = msg) }
                    showToast(
                        text = msg,
                        tone = ToastTone.ERROR,
                        actionLabel = "Retry",
                        onAction = { fetchWeatherForTools(clean) }
                    )
                }
        }
    }

    fun fetchWeatherForCurrentLocation() {
        val coords = WeatherService.getLastKnownCoordinates(appContext)
        if (coords == null) {
            showToast("Location unavailable — showing Kochi, Kerala.", ToastTone.INFO)
            fetchWeatherForTools("Kochi, Kerala")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            WeatherService.fetchWeatherByCoordinates(coords.first, coords.second, cityLabel = "My Location")
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            toolsWeatherReport = report,
                            weatherError = null
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to load local weather."
                    _uiState.update { it.copy(isLoadingWeather = false, weatherError = msg) }
                    showToast(
                        text = msg,
                        tone = ToastTone.ERROR,
                        actionLabel = "Retry",
                        onAction = { fetchWeatherForCurrentLocation() }
                    )
                }
        }
    }

    fun setNotesModalOpen(open: Boolean) {
        _uiState.update { it.copy(isNotesModalOpen = open) }
    }

    fun openScannerModal(title: String = "Scan Any App") {
        _uiState.update { it.copy(isScannerModalOpen = true, scannerModeTitle = title) }
    }

    fun closeScannerModal() {
        _uiState.update { it.copy(isScannerModalOpen = false) }
    }

    fun setPdfModalOpen(open: Boolean) {
        _uiState.update { it.copy(isPdfModalOpen = open) }
    }

    fun importPdfForExpert(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPdfModalOpen = true) }
            PdfTextExtractor.importAndExtract(appContext, uri)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            pdfState = PdfDocumentState(
                                fileName = res.fileName,
                                localPath = res.localPath,
                                pageCount = res.pageCount,
                                extractedText = res.extractedText
                            )
                        )
                    }
                    showToast("PDF indexed (${res.pageCount} pages)", ToastTone.SUCCESS)
                }
                .onFailure { err ->
                    showToast(err.message ?: "Failed to import PDF", ToastTone.ERROR)
                }
        }
    }

    fun runPdfAction(promptPrefix: String, recordAsQa: Boolean = false, questionLabel: String = "") {
        val current = _uiState.value.pdfState ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(pdfState = current.copy(isProcessing = true)) }
            val pageBmp = if (current.extractedText.isBlank()) {
                PdfTextExtractor.renderPageBitmap(current.localPath, pageIndex = 0, maxWidth = 1024)
            } else {
                null
            }
            val fullPrompt = if (current.extractedText.isNotBlank()) {
                "$promptPrefix\n\nDocument (${current.fileName}):\n${current.extractedText.take(24_000)}"
            } else {
                "$promptPrefix\n\n(No embedded text found; analyze the attached rendered page image of ${current.fileName}.)"
            }
            aiService.generateOneShot(
                prompt = fullPrompt,
                settings = _uiState.value.settings,
                imageBitmap = pageBmp
            ).onSuccess { reply ->
                _uiState.update { state ->
                    val p = state.pdfState ?: return@update state
                    state.copy(
                        pdfState = if (recordAsQa) {
                            p.copy(
                                isProcessing = false,
                                qaMessages = p.qaMessages + (questionLabel to reply)
                            )
                        } else {
                            p.copy(isProcessing = false, summary = reply)
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(pdfState = state.pdfState?.copy(isProcessing = false))
                }
                showToast(
                    err.message ?: "PDF analysis failed",
                    ToastTone.ERROR,
                    actionLabel = "Retry",
                    onAction = { runPdfAction(promptPrefix, recordAsQa, questionLabel) }
                )
            }
        }
    }

    fun setSlidesModalOpen(open: Boolean) {
        _uiState.update { it.copy(isSlidesModalOpen = open) }
    }

    fun generateSlideDeck(topic: String, slideCount: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingSlides = true) }
            aiService.generateOneShot(
                prompt = ToolsAiHelper.buildSlideDeckPrompt(topic, slideCount),
                settings = _uiState.value.settings
            ).onSuccess { raw ->
                val deck = ToolsAiHelper.parseSlideDeck(topic, raw)
                _uiState.update { it.copy(isGeneratingSlides = false, slideDeck = deck) }
                showToast("Slide deck ready (${deck.slides.size} slides)", ToastTone.SUCCESS)
            }.onFailure { err ->
                _uiState.update { it.copy(isGeneratingSlides = false) }
                showToast(
                    err.message ?: "Could not generate slides",
                    ToastTone.ERROR,
                    actionLabel = "Retry",
                    onAction = { generateSlideDeck(topic, slideCount) }
                )
            }
        }
    }

    fun exportSlideDeckPdf(deck: SlideDeck) {
        viewModelScope.launch {
            SlidePdfExporter.exportAndShare(appContext, deck)
                .onSuccess { showToast("PDF presentation ready to share", ToastTone.SUCCESS) }
                .onFailure { err -> showToast(err.message ?: "PDF export failed", ToastTone.ERROR) }
        }
    }

    fun searchMapPlaces(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingMaps = true, mapLastQuery = clean) }
            aiService.generateOneShot(
                prompt = ToolsAiHelper.buildMapsPrompt(clean),
                settings = _uiState.value.settings
            ).onSuccess { raw ->
                val parsed = ToolsAiHelper.parseMapPlaces(raw, "AI-suggested • Verify")
                _uiState.update {
                    it.copy(
                        isSearchingMaps = false,
                        mapPlaces = parsed.ifEmpty { ToolsAiHelper.defaultFallbackPlaces(clean) }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearchingMaps = false,
                        mapPlaces = ToolsAiHelper.defaultFallbackPlaces(clean)
                    )
                }
                showToast(
                    err.message ?: "Using offline fallback places",
                    ToastTone.ERROR,
                    actionLabel = "Retry",
                    onAction = { searchMapPlaces(clean) }
                )
            }
        }
    }

    fun setVoiceModalOpen(open: Boolean) {
        _uiState.update { it.copy(isVoiceModalOpen = open) }
    }

    fun askVoiceAssistant(transcript: String, onSpeakReply: (String) -> Unit) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        val cmd = CommandRouter.parseCommand(clean)
        if (cmd != null) {
            handleDictatedText(clean)
            _uiState.update {
                it.copy(
                    voiceLastTranscript = clean,
                    voiceLastReply = "Done — executed command: $clean"
                )
            }
            onSpeakReply("Done.")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(voiceModalThinking = true, voiceLastTranscript = clean)
            }
            aiService.generateOneShot(
                prompt = clean,
                settings = _uiState.value.settings,
                systemInstruction = "You are Aftabian Jarvis in live voice mode. Respond warmly, clearly, and concisely in 1-3 short spoken sentences with no markdown formatting."
            ).onSuccess { reply ->
                _uiState.update {
                    it.copy(voiceModalThinking = false, voiceLastReply = reply)
                }
                onSpeakReply(reply)
            }.onFailure { err ->
                _uiState.update { it.copy(voiceModalThinking = false) }
                showToast(
                    err.message ?: "Voice response failed",
                    ToastTone.ERROR,
                    actionLabel = "Retry",
                    onAction = { askVoiceAssistant(clean, onSpeakReply) }
                )
            }
        }
    }

    fun stopVoiceModalThinking() {
        _uiState.update { it.copy(voiceModalThinking = false) }
    }

    // ---- Google Maps–style Directions Planner ----
    fun updateDirectionsOrigin(value: String) {
        _uiState.update { it.copy(directionsOrigin = value) }
    }

    fun updateDirectionsDestination(value: String) {
        _uiState.update { it.copy(directionsDestination = value) }
    }

    fun swapDirectionsEndpoints() {
        _uiState.update {
            it.copy(
                directionsOrigin = it.directionsDestination,
                directionsDestination = it.directionsOrigin
            )
        }
    }

    fun setDirectionsTravelMode(mode: TravelMode) {
        val state = _uiState.value
        _uiState.update { it.copy(directionsTravelMode = mode) }
        if (state.directionsOrigin.isNotBlank() && state.directionsDestination.isNotBlank() && state.directionsResult != null) {
            fetchDirections(state.directionsOrigin, state.directionsDestination, mode)
        }
    }

    fun applyDirectionsPreset(origin: String, destination: String) {
        _uiState.update {
            it.copy(
                directionsOrigin = origin,
                directionsDestination = destination
            )
        }
        fetchDirections(origin, destination, _uiState.value.directionsTravelMode)
    }

    fun fetchDirections(
        origin: String = _uiState.value.directionsOrigin,
        destination: String = _uiState.value.directionsDestination,
        mode: TravelMode = _uiState.value.directionsTravelMode
    ) {
        val cleanOrigin = origin.trim()
        val cleanDest = destination.trim()
        if (cleanDest.isEmpty()) {
            showToast("Enter a destination first.", ToastTone.INFO)
            return
        }
        if (cleanOrigin.isEmpty()) {
            showToast("Enter a starting point or tap Use precise location.", ToastTone.INFO)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDirections = true,
                    directionsOrigin = cleanOrigin,
                    directionsDestination = cleanDest,
                    directionsTravelMode = mode
                )
            }
            aiService.generateOneShot(
                prompt = ToolsAiHelper.buildDirectionsPrompt(cleanOrigin, cleanDest, mode),
                settings = _uiState.value.settings
            ).onSuccess { raw ->
                val result = ToolsAiHelper.parseDirectionsResult(cleanOrigin, cleanDest, mode, raw)
                _uiState.update { it.copy(isLoadingDirections = false, directionsResult = result) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingDirections = false,
                        directionsResult = ToolsAiHelper.defaultDirectionsFallback(cleanOrigin, cleanDest, mode)
                    )
                }
                showToast(
                    err.message ?: "Showing offline route preview",
                    ToastTone.ERROR,
                    actionLabel = "Retry",
                    onAction = { fetchDirections(cleanOrigin, cleanDest, mode) }
                )
            }
        }
    }

    private fun deriveSessionTitle(text: String, attachments: List<ChatAttachment>): String {
        val base = text
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
        return when {
            base.isNotEmpty() -> if (base.length > 42) base.take(42).trimEnd() + "…" else base
            attachments.isNotEmpty() -> attachments.first().name
            else -> "New Chat"
        }
    }

    private fun loadCalendarEvents() {
        viewModelScope.launch {
            runCatching { calendarStore.loadOrSeedEvents(userId) }
                .onSuccess { events ->
                    _uiState.update { it.copy(calendarEvents = events) }
                }
                .onFailure { err ->
                    Log.w(TAG, "Calendar load failed: ${err.message}")
                    showToast("Unable to load saved calendar events.", ToastTone.ERROR)
                }
        }
    }

    private fun schedulePersistCalendarEvents(events: List<CalendarEvent>) {
        calendarPersistJob?.cancel()
        calendarPersistJob = viewModelScope.launch {
            delay(250L)
            runCatching { calendarStore.saveEvents(userId, events) }
                .onFailure { err ->
                    showToast(
                        err.message ?: "Could not save calendar event.",
                        ToastTone.ERROR,
                        actionLabel = "Retry",
                        onAction = { schedulePersistCalendarEvents(events) }
                    )
                }
        }
    }

    fun saveCalendarEvent(event: CalendarEvent) {
        var updatedList: List<CalendarEvent> = emptyList()
        _uiState.update { state ->
            val exists = state.calendarEvents.any { it.id == event.id }
            val next = if (exists) {
                state.calendarEvents.map { if (it.id == event.id) event else it }
            } else {
                state.calendarEvents + event
            }
            updatedList = next
            state.copy(calendarEvents = next)
        }
        schedulePersistCalendarEvents(updatedList)
        showToast("Event saved", ToastTone.SUCCESS)
    }

    fun toggleCalendarEventCompleted(eventId: String) {
        var updatedList: List<CalendarEvent> = emptyList()
        _uiState.update { state ->
            val next = state.calendarEvents.map { ev ->
                if (ev.id == eventId) ev.copy(isCompleted = !ev.isCompleted, updatedAt = System.currentTimeMillis())
                else ev
            }
            updatedList = next
            state.copy(calendarEvents = next)
        }
        schedulePersistCalendarEvents(updatedList)
    }

    fun deleteCalendarEvent(eventId: String) {
        var updatedList: List<CalendarEvent> = emptyList()
        _uiState.update { state ->
            val next = state.calendarEvents.filterNot { it.id == eventId }
            updatedList = next
            state.copy(calendarEvents = next)
        }
        schedulePersistCalendarEvents(updatedList)
        showToast("Event deleted", ToastTone.INFO)
    }

    override fun onCleared() {
        super.onCleared()
        stopGenerating()
    }
}
