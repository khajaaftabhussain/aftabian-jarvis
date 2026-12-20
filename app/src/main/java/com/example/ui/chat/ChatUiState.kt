package com.example.ui.chat

import androidx.compose.runtime.Immutable
import com.example.data.model.AppTab
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ContactItem
import com.example.data.model.MapPlaceItem
import com.example.data.model.NoteItem
import com.example.data.model.PdfDocumentState
import com.example.data.model.SidebarTab
import com.example.data.model.SlideDeck
import com.example.data.model.TuningSettings

enum class ToastTone {
    INFO,
    SUCCESS,
    ERROR
}

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    val tone: ToastTone = ToastTone.INFO,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Immutable
data class ChatUiState(
    val activeAppTab: AppTab = AppTab.CHAT,
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val contacts: List<ContactItem> = emptyList(),
    val calendarEvents: List<com.example.data.model.CalendarEvent> = emptyList(),
    val activeSidebarTab: SidebarTab = SidebarTab.CHATS,
    val prefillContactName: String? = null,
    val searchQuery: String = "",
    val composerText: String = "",
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val isStreaming: Boolean = false,
    val streamingMessageId: String? = null,
    val settings: TuningSettings = TuningSettings(),
    val isSettingsOpen: Boolean = false,
    val isCustomPersonaDialogOpen: Boolean = false,
    val isNotesModalOpen: Boolean = false,
    val isScannerModalOpen: Boolean = false,
    val scannerModeTitle: String = "Scan Any App",
    val isPdfModalOpen: Boolean = false,
    val pdfState: PdfDocumentState? = null,
    val isSlidesModalOpen: Boolean = false,
    val slideDeck: SlideDeck? = null,
    val isGeneratingSlides: Boolean = false,
    val isVoiceModalOpen: Boolean = false,
    val voiceModalThinking: Boolean = false,
    val voiceLastTranscript: String = "",
    val voiceLastReply: String = "",
    val mapPlaces: List<MapPlaceItem> = com.example.data.ai.ToolsAiHelper.defaultFallbackPlaces(),
    val mapLastQuery: String = "",
    val isSearchingMaps: Boolean = false,
    val directionsOrigin: String = "",
    val directionsDestination: String = "",
    val directionsTravelMode: com.example.data.model.TravelMode = com.example.data.model.TravelMode.DRIVE,
    val directionsResult: com.example.data.model.DirectionsResult? = null,
    val isLoadingDirections: Boolean = false,
    val isWeatherModalOpen: Boolean = false,
    val toolsWeatherReport: com.example.data.model.WeatherReport? = null,
    val isLoadingWeather: Boolean = false,
    val weatherError: String? = null,
    val editingMessageId: String? = null,
    val toast: ToastMessage? = null
) {
    val activeSession: ChatSession?
        get() = sessions.firstOrNull { it.id == activeSessionId }

    val filteredSessions: List<ChatSession>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return sessions
            return sessions.filter { it.title.contains(q, ignoreCase = true) }
        }
}
