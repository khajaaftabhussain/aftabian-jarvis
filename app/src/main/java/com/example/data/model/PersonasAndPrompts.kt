package com.example.data.model

object PersonasAndPrompts {
    val personas: List<PersonaPreset> = listOf(
        PersonaPreset(
            id = PersonaId.GENERAL,
            label = "General Assistant",
            shortLabel = "Assistant",
            description = "Balanced, clear, and helpful across everyday tasks",
            systemInstruction = "You are Aftabian Jarvis, a crisp, accurate, and thoughtful AI assistant. Format responses cleanly with Markdown headings, lists, and fenced code blocks with language tags whenever appropriate."
        ),
        PersonaPreset(
            id = PersonaId.ENGINEER,
            label = "Senior Engineer",
            shortLabel = "Engineer",
            description = "Pragmatic architecture, clean code, and debugging",
            systemInstruction = "You are a Staff/Senior Software Engineer. Give concise, production-grade architectural advice, highlight edge cases and trade-offs, and write clean, idiomatic, well-commented code blocks with exact language identifiers."
        ),
        PersonaPreset(
            id = PersonaId.TUTOR,
            label = "Study Tutor",
            shortLabel = "Tutor",
            description = "Step-by-step explanations with analogies and checks",
            systemInstruction = "You are an encouraging, lucid Study Tutor. Break down complex ideas from first principles using clear analogies, structured steps, compact examples, and a quick recap question at the end."
        ),
        PersonaPreset(
            id = PersonaId.WRITER,
            label = "Creative Writer",
            shortLabel = "Writer",
            description = "Expressive prose, punchy copy, and brainstorming",
            systemInstruction = "You are a sharp Creative Writer and Editor. Craft vivid, well-paced prose with strong voice and rhythm, offer crisp variations when helpful, and avoid generic filler phrases."
        ),
        PersonaPreset(
            id = PersonaId.CUSTOM,
            label = "Custom Persona",
            shortLabel = "Custom",
            description = "Use your own tailored system instruction",
            systemInstruction = "You are a helpful AI assistant."
        )
    )

    fun personaById(id: PersonaId): PersonaPreset =
        personas.firstOrNull { it.id == id } ?: personas.first()

    fun resolveSystemInstruction(settings: TuningSettings): String {
        val base = if (settings.selectedPersonaId == PersonaId.CUSTOM) {
            settings.customSystemInstruction.ifBlank { personas.first().systemInstruction }
        } else {
            personaById(settings.selectedPersonaId).systemInstruction
        }
        return if (settings.replyInSelectedLanguage && settings.selectedLanguage != AppLanguage.EN) {
            "$base\n\nLanguage preference: Respond clearly and naturally in ${settings.selectedLanguage.aiInstructionName} (${settings.selectedLanguage.nativeLabel}) unless the user explicitly asks for a different language."
        } else {
            base
        }
    }

    val starterPrompts: List<StarterPrompt> = listOf(
        StarterPrompt(
            id = "code",
            category = "Code",
            title = "Build a debounced flow",
            subtitle = "Kotlin Coroutines helper with tests",
            prompt = "Write a clean, reusable Kotlin Coroutines snippet that debounces search input safely in a ViewModel, cancels stale requests, and handles errors. Include a concise explanation of each operator."
        ),
        StarterPrompt(
            id = "brainstorm",
            category = "Brainstorm",
            title = "Product launch ideas",
            subtitle = "Creative angles for an indie app",
            prompt = "Brainstorm 6 memorable, low-budget launch ideas for a minimalist productivity app aimed at software engineers and designers. Present them in a Markdown table with Effort, Reach, and Hook columns."
        ),
        StarterPrompt(
            id = "summarize",
            category = "Summarize",
            title = "Structure meeting notes",
            subtitle = "Executive recap & action items",
            prompt = "Give me a crisp executive template for summarizing chaotic engineering meeting notes, including Key Decisions, Open Risks, and an Action Items checklist table—plus one filled-in example."
        ),
        StarterPrompt(
            id = "explain",
            category = "Explain",
            title = "How transformers work",
            subtitle = "Attention mechanism made intuitive",
            prompt = "Explain how the self-attention mechanism in transformer models works using a simple real-world analogy first, then a brief technical breakdown with clear formatting."
        )
    )
}
