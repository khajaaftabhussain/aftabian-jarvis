package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AppTab(val label: String) {
    CHAT("Chat"),
    TOOLS("Tools"),
    CALENDAR("Calendar"),
    MAPS("Maps"),
    VELTRIX("Jarvis")
}

enum class ThinkingBudget(val id: String, val label: String, val description: String) {
    MINIMAL("minimal", "Minimal", "Fastest replies with light reasoning"),
    LOW("low", "Low", "Quick step-by-step checks"),
    MEDIUM("medium", "Medium", "Balanced reasoning for tough questions"),
    HIGH("high", "High", "Deep multi-step reasoning & verification");

    companion object {
        fun fromId(raw: String?): ThinkingBudget =
            entries.firstOrNull { it.id == raw } ?: MEDIUM
    }
}

enum class SidebarTab(val label: String) {
    CHATS("Chats"),
    NOTES("Notes"),
    CONTACTS("Contacts")
}

enum class MessageRole(val apiRole: String) {
    USER("user"),
    ASSISTANT("model")
}

enum class AttachmentKind {
    IMAGE,
    TEXT_FILE
}

@Immutable
data class ChatAttachment(
    val id: String,
    val name: String,
    val mimeType: String,
    val kind: AttachmentKind,
    val sizeBytes: Long,
    val localPath: String? = null,
    val textContent: String? = null
)

@Immutable
sealed interface MessageActionCard {
    @Immutable
    data class CallingCard(
        val name: String,
        val nickname: String,
        val phone: String,
        val callMode: String = "dialer"
    ) : MessageActionCard

    @Immutable
    data class ContactChoices(
        val query: String,
        val matches: List<ContactChoice>
    ) : MessageActionCard

    @Immutable
    data class SaveContactPrompt(
        val suggestedName: String
    ) : MessageActionCard

    @Immutable
    data class WhatsAppDraftCard(
        val name: String,
        val nickname: String,
        val phone: String,
        val messageText: String
    ) : MessageActionCard

    @Immutable
    data class WhatsAppContactChoices(
        val query: String,
        val messageText: String,
        val matches: List<ContactChoice>
    ) : MessageActionCard

    @Immutable
    data class WeatherCard(
        val report: WeatherReport
    ) : MessageActionCard
}

@Immutable
data class ContactChoice(
    val id: String,
    val name: String,
    val nickname: String,
    val phone: String
)

@Immutable
data class ChatMessage(
    val id: String,
    val sessionId: String,
    val role: MessageRole,
    val content: String,
    val attachments: List<ChatAttachment> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val modelUsed: String? = null,
    val actionCard: MessageActionCard? = null
)

@Immutable
data class ChatSession(
    val id: String,
    val title: String,
    val isPinned: Boolean = false,
    val personaId: String = PersonaId.GENERAL.id,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class NoteKind(val wireValue: String) {
    NOTE("note"),
    TODO("todo");

    companion object {
        fun fromWire(raw: String?): NoteKind =
            entries.firstOrNull { it.wireValue == raw } ?: NOTE
    }
}

enum class NoteFilter(val label: String) {
    ALL("All"),
    TODOS("To-Dos"),
    NOTES("Notes")
}

@Immutable
data class NoteItem(
    val id: String,
    val kind: NoteKind,
    val title: String,
    val body: String = "",
    val isCompleted: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class ContactItem(
    val id: String,
    val name: String,
    val nickname: String = "",
    val phone: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class PersonaId(val id: String) {
    GENERAL("general"),
    ENGINEER("engineer"),
    TUTOR("tutor"),
    WRITER("writer"),
    CUSTOM("custom")
}

@Immutable
data class PersonaPreset(
    val id: PersonaId,
    val label: String,
    val shortLabel: String,
    val description: String,
    val systemInstruction: String
)

enum class GeminiModelOption(
    val modelName: String,
    val displayName: String,
    val badge: String,
    val description: String
) {
    HYDROGEN(
        modelName = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        badge = "Default",
        description = "Balanced speed & intelligence for everyday chat, code & vision"
    ),
    FLASH_LITE(
        modelName = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        badge = "Fastest",
        description = "Ultra-low latency for rapid brainstorming & quick answers"
    ),
    FLASH_38(
        modelName = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        badge = "Capable",
        description = "Rich general-purpose reasoning for complex tasks & analysis"
    );

    companion object {
        fun fromModelName(name: String?): GeminiModelOption =
            entries.firstOrNull { it.modelName == name } ?: HYDROGEN
    }
}

enum class VoiceGender(val id: String, val label: String, val confirmationGreeting: String) {
    FEMALE("female", "Female", "Hi, I am Aftabian Jarvis. Female voice is now active."),
    MALE("male", "Male", "Hello, I am Aftabian Jarvis. Male voice is now active.");

    companion object {
        fun fromId(raw: String?): VoiceGender =
            entries.firstOrNull { it.id == raw } ?: FEMALE
    }
}

@Immutable
data class TuningSettings(
    val isDarkMode: Boolean = true,
    val selectedModel: GeminiModelOption = GeminiModelOption.HYDROGEN,
    val temperature: Float = 0.7f,
    val maxOutputTokens: Int = 4096,
    val selectedPersonaId: PersonaId = PersonaId.GENERAL,
    val customSystemInstruction: String = "You are a helpful, concise AI assistant tailored to my preferences.",
    val deepThinkingEnabled: Boolean = true,
    val thinkingBudget: ThinkingBudget = ThinkingBudget.MEDIUM,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val selectedLanguage: AppLanguage = AppLanguage.EN,
    val replyInSelectedLanguage: Boolean = true,
    val weatherEffectsEnabled: Boolean = true
)

@Immutable
data class SlideItem(
    val title: String,
    val bullets: List<String>,
    val speakerNotes: String
)

@Immutable
data class SlideDeck(
    val topic: String,
    val subtitle: String,
    val slides: List<SlideItem>,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class PdfDocumentState(
    val fileName: String,
    val localPath: String,
    val pageCount: Int,
    val extractedText: String,
    val summary: String? = null,
    val isProcessing: Boolean = false,
    val qaMessages: List<Pair<String, String>> = emptyList()
)

@Immutable
data class MapPlaceItem(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val rating: String? = null,
    val description: String,
    val sourceLabel: String = "AI-suggested"
)

enum class TravelMode(val label: String, val mapsParam: String) {
    DRIVE("Drive", "driving"),
    TRANSIT("Transit", "transit"),
    WALK("Walk", "walking"),
    BIKE("Bike", "bicycling")
}

@Immutable
data class DirectionStep(
    val instruction: String,
    val distance: String = ""
)

@Immutable
data class DirectionsResult(
    val origin: String,
    val destination: String,
    val travelMode: TravelMode,
    val distanceSummary: String,
    val durationSummary: String,
    val routeNotes: String,
    val steps: List<DirectionStep>,
    val sourceLabel: String = "AI-estimated • Not live traffic"
)

@Immutable
data class StarterPrompt(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val prompt: String
)
