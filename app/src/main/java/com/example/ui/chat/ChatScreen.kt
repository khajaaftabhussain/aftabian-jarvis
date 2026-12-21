package com.example.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AttachmentHelper
import com.example.core.CameraCaptureHelper
import com.example.core.CommandRouter
import com.example.core.MarkdownExporter
import com.example.core.ReadAloudController
import com.example.core.SpeechResult
import com.example.core.SpeechStatus
import com.example.core.VoiceDictationController
import com.example.core.VoiceNoteRecorder
import com.example.data.model.AppLanguage
import com.example.data.model.AppTab
import com.example.data.model.NoteKind
import com.example.data.model.SidebarTab
import com.example.data.model.VoiceGender
import com.example.ui.components.BottomNavBar
import com.example.ui.components.CalendarTopBar
import com.example.ui.components.ChatInputDock
import com.example.ui.components.CustomPersonaDialog
import com.example.ui.components.EmptyWelcomeState
import com.example.ui.components.FullScreenVoiceModal
import com.example.ui.components.MessageItem
import com.example.ui.components.NotesWorkspaceModal
import com.example.ui.components.PdfExpertModal
import com.example.ui.components.PresentationMakerModal
import com.example.ui.components.QuickChipStrip
import com.example.ui.components.ScannerModal
import com.example.ui.components.SettingsPopoverDialog
import com.example.ui.components.SidebarContent
import com.example.ui.components.ToastBanner
import com.example.ui.components.TopHeaderBar
import com.example.ui.components.WeatherModal
import com.example.ui.components.WhatsAppVoiceNoteDialog
import com.example.feature.devmode.ui.DevModeScreen
import com.example.feature.worldmonitor.ui.WorldMonitorScreen
import com.example.ui.screens.CalendarTabScreen
import com.example.ui.screens.MapsTabScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.VeltrixInfoScreen
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.cabinLoungeAmbientBackground
import kotlinx.coroutines.launch

private const val HERO_GREETING_ID = "veltrix_hero_greeting"
private const val VOICE_REPLY_ID = "veltrix_voice_reply"
private const val VOICE_PERSONA_CONFIRM_ID = "veltrix_voice_persona_confirm"

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    userDisplayName: String?,
    userEmail: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var calendarJumpTodaySignal by remember { mutableIntStateOf(0) }
    var voiceNoteDialogOpen by remember { mutableStateOf(false) }
    var voiceNoteRecipientHint by remember { mutableStateOf<String?>(null) }
    var pendingVoiceNoteStart by remember { mutableStateOf(false) }
    var isDevModeOpen by rememberSaveable { mutableStateOf(false) }
    var isWorldMonitorOpen by rememberSaveable { mutableStateOf(false) }

    val voiceNoteRecorder = remember(context) { VoiceNoteRecorder(context) }
    val vnRecording by voiceNoteRecorder.isRecording.collectAsStateWithLifecycle()
    val vnElapsed by voiceNoteRecorder.elapsedSeconds.collectAsStateWithLifecycle()
    val vnAmplitude by voiceNoteRecorder.amplitudeLevel.collectAsStateWithLifecycle()
    val vnFile by voiceNoteRecorder.recordedFile.collectAsStateWithLifecycle()

    // Read Aloud (TextToSpeech)
    val ttsController = remember(context) { ReadAloudController(context) }
    val speakingMessageId by ttsController.speakingMessageId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        withFrameNanos { }
        ttsController.ensureInitialized()
    }

    LaunchedEffect(state.settings.voiceGender) {
        ttsController.setVoiceGender(state.settings.voiceGender)
    }

    LaunchedEffect(state.settings.selectedLanguage) {
        ttsController.setLanguage(state.settings.selectedLanguage)
    }

    fun handleSpeechOutcome(result: SpeechResult, retryAction: (() -> Unit)? = null) {
        when (result.status) {
            SpeechStatus.VOICE_UNAVAILABLE -> {
                viewModel.showToast(
                    result.message ?: "Voice pack unavailable on this device; showing text only",
                    ToastTone.INFO
                )
            }
            SpeechStatus.NOT_READY -> {
                viewModel.showToast(
                    result.message ?: "Text-to-speech is not ready yet.",
                    ToastTone.INFO,
                    actionLabel = if (retryAction != null) "Retry" else null,
                    onAction = retryAction
                )
            }
            SpeechStatus.ERROR -> {
                viewModel.showToast(
                    result.message ?: "Unable to play speech audio.",
                    ToastTone.ERROR,
                    actionLabel = if (retryAction != null) "Retry" else null,
                    onAction = retryAction
                )
            }
            SpeechStatus.STARTED, SpeechStatus.STOPPED, SpeechStatus.EMPTY -> Unit
        }
    }

    fun handleSelectVoiceGender(gender: VoiceGender) {
        try {
            viewModel.setVoiceGender(gender)
            val lang = state.settings.selectedLanguage
            val res = ttsController.speakInLanguage(
                messageId = VOICE_PERSONA_CONFIRM_ID,
                markdownText = lang.confirmationGreeting(gender),
                language = lang,
                gender = gender
            )
            handleSpeechOutcome(res, retryAction = { handleSelectVoiceGender(gender) })
        } catch (e: Exception) {
            viewModel.showToast(
                e.localizedMessage ?: "Failed to switch voice persona.",
                ToastTone.ERROR,
                actionLabel = "Retry",
                onAction = { handleSelectVoiceGender(gender) }
            )
        }
    }

    // Voice dictation (SpeechRecognizer) with live visualizer state
    val voiceController = remember(context) {
        VoiceDictationController(
            context = context,
            onFinalText = { spoken ->
                if (viewModel.uiState.value.isVoiceModalOpen) {
                    viewModel.askVoiceAssistant(spoken) { reply ->
                        val s = viewModel.uiState.value.settings
                        val res = ttsController.speakInLanguage(
                            VOICE_REPLY_ID,
                            reply,
                            s.selectedLanguage,
                            s.voiceGender
                        )
                        handleSpeechOutcome(res)
                    }
                } else {
                    viewModel.handleDictatedText(spoken)
                }
            },
            onError = { err -> viewModel.showToast(err, ToastTone.ERROR) }
        )
    }

    LaunchedEffect(state.settings.selectedLanguage) {
        voiceController.setLanguageTag(state.settings.selectedLanguage.locale)
    }

    fun handleSelectLanguage(language: AppLanguage) {
        try {
            viewModel.setSelectedLanguage(language)
            voiceController.setLanguageTag(language.locale)
            val gender = state.settings.voiceGender
            val res = ttsController.speakInLanguage(
                messageId = VOICE_PERSONA_CONFIRM_ID,
                markdownText = language.confirmationGreeting(gender),
                language = language,
                gender = gender
            )
            if (res.status == SpeechStatus.STARTED) {
                viewModel.showToast("Language switched to ${language.label}", ToastTone.SUCCESS)
            } else {
                handleSpeechOutcome(res, retryAction = { handleSelectLanguage(language) })
            }
        } catch (e: Exception) {
            viewModel.showToast(
                e.localizedMessage ?: "Could not switch language.",
                ToastTone.ERROR,
                actionLabel = "Retry",
                onAction = { handleSelectLanguage(language) }
            )
        }
    }
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val rmsLevel by voiceController.rmsLevel.collectAsStateWithLifecycle()
    val elapsedSeconds by voiceController.elapsedSeconds.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialTranscript.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose {
            voiceController.release()
            voiceNoteRecorder.release()
            ttsController.release()
        }
    }

    // Launchers
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImage(uri)
            viewModel.setAppTab(AppTab.CHAT)
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.attachImage(uri)
            viewModel.setAppTab(AppTab.CHAT)
            viewModel.showToast("Photo attached — tap Send to analyze", ToastTone.SUCCESS)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (_, uri) = CameraCaptureHelper.createCaptureUri(context)
                pendingCameraUri = uri
                cameraCaptureLauncher.launch(uri)
            }.onFailure {
                viewModel.showToast("Unable to open camera.", ToastTone.ERROR)
            }
        } else {
            viewModel.showToast("Camera permission denied. Use photo picker instead.", ToastTone.ERROR)
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching {
                val (_, uri) = CameraCaptureHelper.createCaptureUri(context)
                pendingCameraUri = uri
                cameraCaptureLauncher.launch(uri)
            }.onFailure {
                viewModel.showToast("No camera app available.", ToastTone.ERROR)
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachDocument(uri)
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importPdfForExpert(uri)
    }

    val contactImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importContactsFromUri(uri)
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            MarkdownExporter.writeToUri(context, uri, content)
                .onSuccess { viewModel.showToast("Chat exported as Markdown", ToastTone.SUCCESS) }
                .onFailure { viewModel.showToast(it.message ?: "Export failed", ToastTone.ERROR) }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingVoiceNoteStart) {
                pendingVoiceNoteStart = false
                voiceNoteRecorder.startRecording()
                    .onFailure { viewModel.showToast("Could not start audio recording.", ToastTone.ERROR) }
            } else {
                voiceController.startListening()
            }
        } else {
            pendingVoiceNoteStart = false
            viewModel.showToast("Microphone permission denied.", ToastTone.ERROR)
        }
    }

    fun startVoiceNoteRecordingWithPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceNoteRecorder.startRecording()
                .onFailure { viewModel.showToast("Could not start audio recording.", ToastTone.ERROR) }
        } else {
            pendingVoiceNoteStart = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val target = pendingCallNumber
        pendingCallNumber = null
        if (!target.isNullOrBlank()) {
            val result = CommandRouter.initiateCall(context, target)
            if (!result.launched) {
                viewModel.showToast("Could not place call.", ToastTone.ERROR)
            }
        }
    }

    fun handleCallPhone(rawPhone: String) {
        if (CommandRouter.hasDirectCallPermission(context)) {
            val result = CommandRouter.initiateCall(context, rawPhone)
            if (!result.launched) {
                viewModel.showToast("Could not place call.", ToastTone.ERROR)
            }
        } else {
            pendingCallNumber = rawPhone
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    fun handleMicClick() {
        if (isListening) {
            voiceController.finishAndCommit()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            try {
                voiceController.setLanguageTag(state.settings.selectedLanguage.locale)
                voiceController.startListening()
            } catch (e: Exception) {
                viewModel.showToast(e.localizedMessage ?: "Could not start voice dictation.", ToastTone.ERROR)
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back button returns from secondary tabs back to CHAT before exiting app
    BackHandler(enabled = state.activeAppTab != AppTab.CHAT) {
        viewModel.setAppTab(AppTab.CHAT)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.key == Key.K && (event.isCtrlPressed || event.isMetaPressed) -> {
                            viewModel.startNewChat()
                            viewModel.setAppTab(AppTab.CHAT)
                            true
                        }
                        event.key == Key.Escape -> {
                            when {
                                isDevModeOpen -> {
                                    isDevModeOpen = false
                                    true
                                }
                                isWorldMonitorOpen -> {
                                    isWorldMonitorOpen = false
                                    true
                                }
                                state.isVoiceModalOpen -> {
                                    viewModel.setVoiceModalOpen(false)
                                    true
                                }
                                state.isScannerModalOpen -> {
                                    viewModel.closeScannerModal()
                                    true
                                }
                                state.isPdfModalOpen -> {
                                    viewModel.setPdfModalOpen(false)
                                    true
                                }
                                state.isSlidesModalOpen -> {
                                    viewModel.setSlidesModalOpen(false)
                                    true
                                }
                                state.isWeatherModalOpen -> {
                                    viewModel.setWeatherModalOpen(false)
                                    true
                                }
                                state.isNotesModalOpen -> {
                                    viewModel.setNotesModalOpen(false)
                                    true
                                }
                                state.isCustomPersonaDialogOpen -> {
                                    viewModel.setCustomPersonaDialogOpen(false)
                                    true
                                }
                                state.isSettingsOpen -> {
                                    viewModel.setSettingsOpen(false)
                                    true
                                }
                                state.editingMessageId != null -> {
                                    viewModel.setEditingMessageId(null)
                                    true
                                }
                                else -> false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        val isExpanded = maxWidth >= 840.dp
        var desktopSidebarVisible by remember { mutableStateOf(true) }
        val drawerState = rememberDrawerState(DrawerValue.Closed)

        BackHandler(enabled = drawerState.isOpen && !isExpanded) {
            scope.launch { drawerState.close() }
        }

        val sidebarBlock: @Composable () -> Unit = {
            SidebarContent(
                activeTab = state.activeSidebarTab,
                onTabChange = viewModel::setSidebarTab,
                sessions = state.filteredSessions,
                activeSessionId = state.activeSessionId,
                searchQuery = state.searchQuery,
                onSearchChange = viewModel::updateSearchQuery,
                onNewChat = {
                    viewModel.startNewChat()
                    viewModel.setAppTab(AppTab.CHAT)
                    if (!isExpanded) scope.launch { drawerState.close() }
                },
                onSelectSession = { id ->
                    viewModel.selectSession(id)
                    viewModel.setAppTab(AppTab.CHAT)
                    if (!isExpanded) scope.launch { drawerState.close() }
                },
                onRenameSession = viewModel::renameSession,
                onTogglePin = viewModel::togglePinSession,
                onDeleteSession = viewModel::deleteSession,
                notes = state.notes,
                onCreateNote = viewModel::createNote,
                onUpdateNote = viewModel::updateNote,
                onToggleNoteCompleted = viewModel::toggleNoteCompleted,
                onToggleNotePinned = viewModel::toggleNotePinned,
                onDeleteNote = viewModel::deleteNote,
                onClearCompletedTodos = viewModel::clearCompletedTodos,
                contacts = state.contacts,
                prefillContactName = state.prefillContactName,
                onClearPrefillContact = viewModel::clearPrefillContactName,
                onAddContact = viewModel::addContact,
                onUpdateContact = viewModel::updateContact,
                onDeleteContact = viewModel::deleteContact,
                onImportContactsClick = {
                    contactImportLauncher.launch(
                        arrayOf("text/vcard", "text/x-vcard", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                    )
                },
                onCallPhone = ::handleCallPhone,
                onToast = { viewModel.showToast(it, ToastTone.ERROR) },
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onSignOut = {
                    if (!isExpanded) scope.launch { drawerState.close() }
                    onSignOut()
                }
            )
        }

        val mainPane: @Composable () -> Unit = {
            val auroraIntensity = when {
                state.activeAppTab == AppTab.CHAT && state.messages.isEmpty() -> 1.0f
                state.activeAppTab == AppTab.CHAT -> 0.25f
                else -> 0.30f
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .cabinLoungeAmbientBackground(auroraIntensity = auroraIntensity)
            ) {
                if (state.activeAppTab == AppTab.CALENDAR) {
                    CalendarTopBar(
                        onJumpToday = { calendarJumpTodaySignal++ }
                    )
                } else {
                    TopHeaderBar(
                        deepThinkingEnabled = state.settings.deepThinkingEnabled,
                        isDarkMode = state.settings.isDarkMode,
                        showMenuButton = true,
                        onMenuClick = {
                            if (isExpanded) {
                                desktopSidebarVisible = !desktopSidebarVisible
                            } else {
                                scope.launch {
                                    if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                }
                            }
                        },
                        onToggleDeepThinking = {
                            viewModel.setDeepThinkingEnabled(!state.settings.deepThinkingEnabled)
                        },
                        onOpenScanner = { viewModel.openScannerModal("Scan Any App") },
                        onOpenVoiceChat = {
                            viewModel.setVoiceModalOpen(true)
                        },
                        onToggleTheme = viewModel::toggleTheme,
                        onOpenSettings = { viewModel.setSettingsOpen(true) },
                        onNewChat = {
                            viewModel.startNewChat()
                            viewModel.setAppTab(AppTab.CHAT)
                        }
                    )

                    QuickChipStrip(
                        deepThinkingEnabled = state.settings.deepThinkingEnabled,
                        onToggleDeepThinking = {
                            viewModel.setDeepThinkingEnabled(!state.settings.deepThinkingEnabled)
                        },
                        onOpenTools = { viewModel.setAppTab(AppTab.TOOLS) },
                        onOpenNotes = { viewModel.setNotesModalOpen(true) },
                        onOpenCalendar = { viewModel.setAppTab(AppTab.CALENDAR) },
                        onOpenContacts = {
                            viewModel.setSidebarTab(SidebarTab.CONTACTS)
                            viewModel.setAppTab(AppTab.VELTRIX)
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (state.activeAppTab) {
                        AppTab.CHAT -> {
                            ChatConversationBody(
                                state = state,
                                speakingMessageId = speakingMessageId,
                                isListening = isListening,
                                rmsLevel = rmsLevel,
                                elapsedSeconds = elapsedSeconds,
                                partialTranscript = partialTranscript,
                                onSelectVoiceGender = ::handleSelectVoiceGender,
                                onSelectLanguage = ::handleSelectLanguage,
                                onToggleReplyInSelectedLanguage = viewModel::setReplyInSelectedLanguage,
                                onToggleWeatherEffects = viewModel::setWeatherEffectsEnabled,
                                onRefreshWeather = { city ->
                                    viewModel.setWeatherModalOpen(true)
                                    viewModel.fetchWeatherForTools(city)
                                },
                                onTapEmblemGreeting = { line ->
                                    val res = ttsController.toggleSpeak(
                                        HERO_GREETING_ID,
                                        line,
                                        state.settings.voiceGender,
                                        state.settings.selectedLanguage
                                    )
                                    handleSpeechOutcome(res)
                                },
                                onSpeakAction = {
                                    viewModel.setVoiceModalOpen(true)
                                    handleMicClick()
                                },
                                onSnapClarifyAction = { viewModel.openScannerModal("Snap & Clarify") },
                                onScanAnyAppAction = { viewModel.openScannerModal("Scan Any App") },
                                onDayCalendarAction = { viewModel.setAppTab(AppTab.CALENDAR) },
                                onMapsAction = { viewModel.setAppTab(AppTab.MAPS) },
                                onStarterPrompt = viewModel::sendStarterPrompt,
                                onComposerChange = viewModel::updateComposerText,
                                onSend = { viewModel.sendMessage() },
                                onStop = viewModel::stopGenerating,
                                onCameraClick = ::launchCameraCapture,
                                onAttachImage = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onAttachFile = {
                                    documentPickerLauncher.launch(AttachmentHelper.pickerMimeTypes)
                                },
                                onRecordVoiceNote = { recipient ->
                                    voiceNoteRecipientHint = recipient
                                    voiceNoteRecorder.discard()
                                    voiceNoteDialogOpen = true
                                },
                                onRemoveAttachment = viewModel::removePendingAttachment,
                                onMicClick = ::handleMicClick,
                                onVoiceCancel = { voiceController.cancelListening() },
                                onVoiceSend = { voiceController.finishAndCommit() },
                                onCopyToast = { viewModel.showToast("Copied to clipboard", ToastTone.SUCCESS) },
                                onSaveToNotes = viewModel::saveMessageToNotes,
                                onCallNow = ::handleCallPhone,
                                onSelectContactChoice = viewModel::handleContactChoiceSelected,
                                onSelectWhatsAppChoice = viewModel::handleWhatsAppChoiceSelected,
                                onSaveMissingContact = { suggestedName ->
                                    viewModel.openSaveMissingContact(suggestedName)
                                    viewModel.setAppTab(AppTab.VELTRIX)
                                },
                                onActionToast = { viewModel.showToast(it, ToastTone.ERROR) },
                                onRegenerate = viewModel::regenerateMessage,
                                onStartEdit = { viewModel.setEditingMessageId(it) },
                                onCancelEdit = { viewModel.setEditingMessageId(null) },
                                onSubmitEdit = viewModel::editAndResubmit,
                                onToggleReadAloud = { msg ->
                                    val res = ttsController.toggleSpeak(
                                        msg.id,
                                        msg.content,
                                        state.settings.voiceGender,
                                        state.settings.selectedLanguage
                                    )
                                    handleSpeechOutcome(res)
                                }
                            )
                        }

                        AppTab.TOOLS -> {
                            ToolsHubScreen(
                                activeModel = state.settings.selectedModel,
                                deepThinkingEnabled = state.settings.deepThinkingEnabled,
                                thinkingBudget = state.settings.thinkingBudget,
                                onToggleDeepThinking = viewModel::setDeepThinkingEnabled,
                                onSelectThinkingBudget = viewModel::setThinkingBudget,
                                onOpenVision = { viewModel.openScannerModal("Image Understanding") },
                                onOpenNotesAndPhotos = { viewModel.setNotesModalOpen(true) },
                                onOpenPdfExpert = { viewModel.setPdfModalOpen(true) },
                                onOpenPresentationMaker = { viewModel.setSlidesModalOpen(true) },
                                onOpenVoiceChat = { viewModel.setVoiceModalOpen(true) },
                                onOpenWeather = {
                                    viewModel.setWeatherModalOpen(true)
                                    if (state.toolsWeatherReport == null && !state.isLoadingWeather) {
                                        viewModel.fetchWeatherForTools("Kochi, Kerala")
                                    }
                                },
                                onOpenDevMode = { isDevModeOpen = true },
                                onOpenWorldMonitor = { isWorldMonitorOpen = true }
                            )
                        }

                        AppTab.CALENDAR -> {
                            CalendarTabScreen(
                                events = state.calendarEvents,
                                notes = state.notes,
                                jumpTodaySignal = calendarJumpTodaySignal,
                                onSaveEvent = viewModel::saveCalendarEvent,
                                onToggleEventCompleted = viewModel::toggleCalendarEventCompleted,
                                onDeleteEvent = viewModel::deleteCalendarEvent,
                                onCreateTodo = { title, timeSlot ->
                                    viewModel.createNote(NoteKind.TODO, title, timeSlot)
                                },
                                onToggleCompleted = viewModel::toggleNoteCompleted,
                                onDeleteNote = viewModel::deleteNote,
                                onClearCompleted = viewModel::clearCompletedTodos
                            )
                        }

                        AppTab.MAPS -> {
                            MapsTabScreen(
                                places = state.mapPlaces,
                                isSearching = state.isSearchingMaps,
                                lastQuery = state.mapLastQuery,
                                origin = state.directionsOrigin,
                                destination = state.directionsDestination,
                                travelMode = state.directionsTravelMode,
                                directionsResult = state.directionsResult,
                                isLoadingDirections = state.isLoadingDirections,
                                onOriginChange = viewModel::updateDirectionsOrigin,
                                onDestinationChange = viewModel::updateDirectionsDestination,
                                onSwapEndpoints = viewModel::swapDirectionsEndpoints,
                                onSelectTravelMode = viewModel::setDirectionsTravelMode,
                                onRequestDirections = { viewModel.fetchDirections() },
                                onApplyPresetRoute = viewModel::applyDirectionsPreset,
                                onSearchPlaces = viewModel::searchMapPlaces,
                                onError = { viewModel.showToast(it, ToastTone.ERROR) }
                            )
                        }

                        AppTab.VELTRIX -> {
                            VeltrixInfoScreen(
                                contacts = state.contacts,
                                prefillContactName = state.prefillContactName,
                                onClearPrefill = viewModel::clearPrefillContactName,
                                onAddContact = viewModel::addContact,
                                onUpdateContact = viewModel::updateContact,
                                onDeleteContact = viewModel::deleteContact,
                                onImportContactsClick = {
                                    contactImportLauncher.launch(
                                        arrayOf("text/vcard", "text/x-vcard", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                                    )
                                },
                                onCallPhone = ::handleCallPhone,
                                onRequestCallPermission = {
                                    callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                },
                                onToast = { viewModel.showToast(it, ToastTone.ERROR) }
                            )
                        }
                    }

                    ToastBanner(
                        toast = state.toast,
                        onDismiss = viewModel::dismissToast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    )
                }

                BottomNavBar(
                    activeTab = state.activeAppTab,
                    onSelectTab = viewModel::setAppTab
                )
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = desktopSidebarVisible) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        sidebarBlock()
                        VerticalDivider(thickness = 1.dp, color = colors.border)
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainPane()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = colors.background.copy(alpha = 0.65f),
                drawerContent = {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        sidebarBlock()
                        VerticalDivider(thickness = 1.dp, color = colors.borderStrong)
                    }
                },
                content = mainPane
            )
        }
    }

    // ---- Modals ----
    if (state.isScannerModalOpen) {
        ScannerModal(
            modeTitle = state.scannerModeTitle,
            onDismiss = viewModel::closeScannerModal,
            onCaptureCamera = {
                viewModel.closeScannerModal()
                launchCameraCapture()
            },
            onPickGallery = {
                viewModel.closeScannerModal()
                imagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    if (state.isNotesModalOpen) {
        NotesWorkspaceModal(
            notes = state.notes,
            onDismiss = { viewModel.setNotesModalOpen(false) },
            onCreateNote = viewModel::createNote,
            onUpdateNote = viewModel::updateNote,
            onToggleCompleted = viewModel::toggleNoteCompleted,
            onTogglePinned = viewModel::toggleNotePinned,
            onDeleteNote = viewModel::deleteNote,
            onClearCompleted = viewModel::clearCompletedTodos
        )
    }

    if (state.isPdfModalOpen) {
        PdfExpertModal(
            pdfState = state.pdfState,
            onDismiss = { viewModel.setPdfModalOpen(false) },
            onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
            onSummarize = {
                viewModel.runPdfAction("Provide a clear executive summary with key bullet takeaways.")
            },
            onSimplify = {
                viewModel.runPdfAction("Explain this document in simple, easy-to-read plain language with short bullet points.")
            },
            onAskQuestion = { q ->
                viewModel.runPdfAction(
                    promptPrefix = "Answer the user's question strictly based on this PDF:\nQuestion: $q",
                    recordAsQa = true,
                    questionLabel = q
                )
            }
        )
    }

    if (state.isSlidesModalOpen) {
        PresentationMakerModal(
            deck = state.slideDeck,
            isGenerating = state.isGeneratingSlides,
            onDismiss = { viewModel.setSlidesModalOpen(false) },
            onGenerateDeck = viewModel::generateSlideDeck,
            onExportPdf = viewModel::exportSlideDeckPdf
        )
    }

    if (state.isVoiceModalOpen) {
        FullScreenVoiceModal(
            isListening = isListening,
            isThinking = state.voiceModalThinking,
            isSpeaking = speakingMessageId == VOICE_REPLY_ID || speakingMessageId == VOICE_PERSONA_CONFIRM_ID,
            voiceGender = state.settings.voiceGender,
            onSelectVoiceGender = ::handleSelectVoiceGender,
            selectedLanguage = state.settings.selectedLanguage,
            replyInSelectedLanguage = state.settings.replyInSelectedLanguage,
            onSelectLanguage = ::handleSelectLanguage,
            onToggleReplyInSelectedLanguage = viewModel::setReplyInSelectedLanguage,
            rmsLevel = rmsLevel,
            elapsedSeconds = elapsedSeconds,
            partialTranscript = partialTranscript,
            lastUserTranscript = state.voiceLastTranscript,
            lastAiReply = state.voiceLastReply,
            onStartOrCommitMic = ::handleMicClick,
            onInterruptOrStop = {
                voiceController.cancelListening()
                ttsController.stop()
                viewModel.stopVoiceModalThinking()
            },
            onClose = {
                voiceController.cancelListening()
                ttsController.stop()
                viewModel.setVoiceModalOpen(false)
            }
        )
    }

    if (state.isSettingsOpen) {
        SettingsPopoverDialog(
            settings = state.settings,
            canExportChat = state.activeSession != null && state.messages.isNotEmpty(),
            onDismiss = { viewModel.setSettingsOpen(false) },
            onSelectModel = viewModel::selectModel,
            onTemperatureChange = viewModel::setTemperature,
            onMaxTokensChange = viewModel::setMaxOutputTokens,
            onEditCustomPersona = {
                viewModel.setSettingsOpen(false)
                viewModel.setCustomPersonaDialogOpen(true)
            },
            onExportSaveFile = {
                val exported = viewModel.exportActiveChatMarkdown()
                if (exported != null) {
                    pendingExportContent = exported.second
                    viewModel.setSettingsOpen(false)
                    exportDocLauncher.launch(exported.first)
                }
            },
            onExportShare = {
                val exported = viewModel.exportActiveChatMarkdown()
                if (exported != null) {
                    viewModel.setSettingsOpen(false)
                    MarkdownExporter.shareMarkdown(context, exported.first, exported.second)
                }
            },
            onClearAllHistory = viewModel::clearAllHistory
        )
    }

    if (state.isCustomPersonaDialogOpen) {
        CustomPersonaDialog(
            initialInstruction = state.settings.customSystemInstruction,
            onDismiss = { viewModel.setCustomPersonaDialogOpen(false) },
            onSave = viewModel::saveCustomInstruction
        )
    }

    if (voiceNoteDialogOpen) {
        WhatsAppVoiceNoteDialog(
            isRecording = vnRecording,
            elapsedSeconds = vnElapsed,
            amplitudeLevel = vnAmplitude,
            recordedFile = vnFile,
            recipientHint = voiceNoteRecipientHint,
            onStartRecording = ::startVoiceNoteRecordingWithPermission,
            onStopRecording = { voiceNoteRecorder.stopRecording(keepFile = true) },
            onDiscard = { voiceNoteRecorder.discard() },
            onShareToWhatsApp = { file ->
                val ok = CommandRouter.shareAudioToWhatsApp(context, file, "audio/mp4")
                if (ok) {
                    viewModel.showToast("Opening WhatsApp to share voice note", ToastTone.SUCCESS)
                    voiceNoteDialogOpen = false
                } else {
                    viewModel.showToast("Could not share voice note. Ensure WhatsApp is installed.", ToastTone.ERROR)
                }
            },
            onDismiss = {
                voiceNoteRecorder.discard()
                voiceNoteDialogOpen = false
            }
        )
    }

    if (state.isWeatherModalOpen) {
        WeatherModal(
            report = state.toolsWeatherReport,
            isLoading = state.isLoadingWeather,
            errorMessage = state.weatherError,
            effectsEnabled = state.settings.weatherEffectsEnabled,
            onToggleEffects = viewModel::setWeatherEffectsEnabled,
            onSearchCity = viewModel::fetchWeatherForTools,
            onUseCurrentLocation = viewModel::fetchWeatherForCurrentLocation,
            onDismiss = { viewModel.setWeatherModalOpen(false) }
        )
    }

    if (isDevModeOpen) {
        DevModeScreen(
            onClose = { isDevModeOpen = false }
        )
    }

    if (isWorldMonitorOpen) {
        WorldMonitorScreen(
            onClose = { isWorldMonitorOpen = false }
        )
    }
}

@Composable
private fun ChatConversationBody(
    state: ChatUiState,
    speakingMessageId: String?,
    isListening: Boolean,
    rmsLevel: Float,
    elapsedSeconds: Int,
    partialTranscript: String,
    onSelectVoiceGender: (VoiceGender) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleReplyInSelectedLanguage: (Boolean) -> Unit,
    onToggleWeatherEffects: (Boolean) -> Unit,
    onRefreshWeather: (String) -> Unit,
    onTapEmblemGreeting: (String) -> Unit,
    onSpeakAction: () -> Unit,
    onSnapClarifyAction: () -> Unit,
    onScanAnyAppAction: () -> Unit,
    onDayCalendarAction: () -> Unit,
    onMapsAction: () -> Unit,
    onStarterPrompt: (String) -> Unit,
    onComposerChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onCameraClick: () -> Unit,
    onAttachImage: () -> Unit,
    onAttachFile: () -> Unit,
    onRecordVoiceNote: (String?) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onMicClick: () -> Unit,
    onVoiceCancel: () -> Unit,
    onVoiceSend: () -> Unit,
    onCopyToast: () -> Unit,
    onSaveToNotes: (com.example.data.model.ChatMessage) -> Unit,
    onCallNow: (String) -> Unit,
    onSelectContactChoice: (com.example.data.model.ContactChoice) -> Unit,
    onSelectWhatsAppChoice: (com.example.data.model.ContactChoice, String) -> Unit,
    onSaveMissingContact: (String) -> Unit,
    onActionToast: (String) -> Unit,
    onRegenerate: (String) -> Unit,
    onStartEdit: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onSubmitEdit: (String, String) -> Unit,
    onToggleReadAloud: (com.example.data.model.ChatMessage) -> Unit
) {
    val colors = PrismThemeTokens.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val isAtBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            lastVisible.index >= layout.totalItemsCount - 1 &&
                (lastVisible.offset + lastVisible.size) <= (layout.viewportEndOffset + 80)
        }
    }

    var userPinnedAway by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress, isAtBottom) {
        if (listState.isScrollInProgress && !isAtBottom) {
            userPinnedAway = true
        } else if (isAtBottom) {
            userPinnedAway = false
        }
    }

    val lastContentLength = state.messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(state.messages.size, lastContentLength) {
        if (state.messages.isNotEmpty() && !userPinnedAway) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (state.messages.isEmpty()) {
                EmptyWelcomeState(
                    activeModel = state.settings.selectedModel,
                    deepThinkingEnabled = state.settings.deepThinkingEnabled,
                    isGreetingPlaying = speakingMessageId == HERO_GREETING_ID,
                    voiceGender = state.settings.voiceGender,
                    onSelectVoiceGender = onSelectVoiceGender,
                    selectedLanguage = state.settings.selectedLanguage,
                    replyInSelectedLanguage = state.settings.replyInSelectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onToggleReplyInSelectedLanguage = onToggleReplyInSelectedLanguage,
                    onTapEmblemGreeting = onTapEmblemGreeting,
                    onSpeakAction = onSpeakAction,
                    onSnapClarifyAction = onSnapClarifyAction,
                    onScanAnyAppAction = onScanAnyAppAction,
                    onDayCalendarAction = onDayCalendarAction,
                    onMapsAction = onMapsAction,
                    onSelectPrompt = onStarterPrompt
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(
                        items = state.messages,
                        key = { it.id },
                        contentType = { it.role }
                    ) { message ->
                        Box(
                            modifier = Modifier
                                .widthIn(max = 768.dp)
                                .fillMaxWidth()
                        ) {
                            MessageItem(
                                message = message,
                                isEditing = state.editingMessageId == message.id,
                                isSpeaking = speakingMessageId == message.id,
                                onCopyMessage = onCopyToast,
                                onSaveToNotes = { onSaveToNotes(message) },
                                onCallNow = onCallNow,
                                onSelectContactChoice = onSelectContactChoice,
                                onSelectWhatsAppChoice = onSelectWhatsAppChoice,
                                onRecordVoiceNote = onRecordVoiceNote,
                                onSaveMissingContact = onSaveMissingContact,
                                onToast = onActionToast,
                                onRegenerate = { onRegenerate(message.id) },
                                onStartEdit = { onStartEdit(message.id) },
                                onCancelEdit = onCancelEdit,
                                onSubmitEdit = { newText -> onSubmitEdit(message.id, newText) },
                                onToggleReadAloud = { onToggleReadAloud(message) },
                                isRtl = state.settings.selectedLanguage.isRtl,
                                weatherEffectsEnabled = state.settings.weatherEffectsEnabled,
                                onToggleWeatherEffects = onToggleWeatherEffects,
                                onRefreshWeather = onRefreshWeather
                            )
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = state.messages.isNotEmpty() && !isAtBottom,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderStrong, CircleShape)
                        .clickable {
                            userPinnedAway = false
                            scope.launch {
                                if (state.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(state.messages.lastIndex)
                                }
                            }
                        }
                        .testTag("scroll_to_bottom_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Scroll to bottom",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        ChatInputDock(
            text = state.composerText,
            attachments = state.pendingAttachments,
            isStreaming = state.isStreaming,
            isListening = isListening,
            rmsLevel = rmsLevel,
            elapsedSeconds = elapsedSeconds,
            partialTranscript = partialTranscript,
            onTextChange = onComposerChange,
            onSend = {
                userPinnedAway = false
                onSend()
            },
            onStop = onStop,
            onCameraClick = onCameraClick,
            onAttachImageClick = onAttachImage,
            onAttachFileClick = onAttachFile,
            onRecordVoiceNoteClick = { onRecordVoiceNote(null) },
            onRemoveAttachment = onRemoveAttachment,
            onMicClick = onMicClick,
            onVoiceCancel = onVoiceCancel,
            onVoiceSend = onVoiceSend
        )
    }
}
