package com.example.data.model

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val locale: String,
    val fallbackLocale: String?,
    val isRtl: Boolean,
    val label: String,
    val nativeLabel: String,
    val shortBadge: String,
    val aiInstructionName: String,
    val greetingDay: String,
    val greetingSubtitle: String,
    val tapToGreetLabel: String,
    val confirmFemale: String,
    val confirmMale: String
) {
    EN(
        code = "en",
        locale = "en-IN",
        fallbackLocale = "en-US",
        isRtl = false,
        label = "English",
        nativeLabel = "English",
        shortBadge = "EN",
        aiInstructionName = "English",
        greetingDay = "Good afternoon",
        greetingSubtitle = "how can I help?",
        tapToGreetLabel = "Tap to greet",
        confirmFemale = "Hi, I am Aftabian Jarvis. English voice is now active.",
        confirmMale = "Hello, I am Aftabian Jarvis. English voice is now active."
    ),
    TE(
        code = "te",
        locale = "te-IN",
        fallbackLocale = "te",
        isRtl = false,
        label = "Telugu",
        nativeLabel = "తెలుగు",
        shortBadge = "TE",
        aiInstructionName = "Telugu",
        greetingDay = "నమస్కారం",
        greetingSubtitle = "నేను ఎలా సహాయం చేయగలను?",
        tapToGreetLabel = "పలకరించడానికి నొక్కండి",
        confirmFemale = "నమస్కారం, నేను అఫ్తాబియన్ జార్విస్. తెలుగు భాష ఇప్పుడు సక్రియంగా ఉంది.",
        confirmMale = "నమస్కారం, నేను అఫ్తాబియన్ జార్విస్. తెలుగు భాష ఇప్పుడు సక్రియంగా ఉంది."
    ),
    HI(
        code = "hi",
        locale = "hi-IN",
        fallbackLocale = "hi",
        isRtl = false,
        label = "Hindi",
        nativeLabel = "हिन्दी",
        shortBadge = "HI",
        aiInstructionName = "Hindi",
        greetingDay = "नमस्ते",
        greetingSubtitle = "मैं आपकी क्या मदद कर सकता हूँ?",
        tapToGreetLabel = "अभिवादन सुनें",
        confirmFemale = "नमस्ते, मैं अफ़्ताबियन जार्विस हूँ। हिन्दी भाषा अब सक्रिय है।",
        confirmMale = "नमस्ते, मैं अफ़्ताबियन जार्विस हूँ। हिन्दी भाषा अब सक्रिय है।"
    ),
    UR(
        code = "ur",
        locale = "ur-PK",
        fallbackLocale = "ur-IN",
        isRtl = true,
        label = "Urdu",
        nativeLabel = "اردو",
        shortBadge = "UR",
        aiInstructionName = "Urdu",
        greetingDay = "السلام علیکم",
        greetingSubtitle = "میں آپ کی کیا مدد کر سکتا ہوں؟",
        tapToGreetLabel = "سلام سنیں",
        confirmFemale = "السلام علیکم، میں آفتابین جاروس ہوں۔ اردو زبان اب فعال ہے۔",
        confirmMale = "السلام علیکم، میں آفتابین جاروس ہوں۔ اردو زبان اب فعال ہے۔"
    ),
    AR(
        code = "ar",
        locale = "ar-SA",
        fallbackLocale = "ar",
        isRtl = true,
        label = "Arabic",
        nativeLabel = "العربية",
        shortBadge = "AR",
        aiInstructionName = "Arabic",
        greetingDay = "مرحباً",
        greetingSubtitle = "كيف يمكنني مساعدتك؟",
        tapToGreetLabel = "اضغط للتحية",
        confirmFemale = "مرحباً، أنا أفتابيان جارفيس. اللغة العربية مفعلة الآن.",
        confirmMale = "مرحباً، أنا أفتابيان جارفيس. اللغة العربية مفعلة الآن."
    ),
    FR(
        code = "fr",
        locale = "fr-FR",
        fallbackLocale = "fr",
        isRtl = false,
        label = "French",
        nativeLabel = "Français",
        shortBadge = "FR",
        aiInstructionName = "French",
        greetingDay = "Bonjour",
        greetingSubtitle = "comment puis-je vous aider ?",
        tapToGreetLabel = "Appuyez pour saluer",
        confirmFemale = "Bonjour, je suis Aftabian Jarvis. Le français est maintenant actif.",
        confirmMale = "Bonjour, je suis Aftabian Jarvis. Le français est maintenant actif."
    );

    fun toJavaLocale(): Locale = Locale.forLanguageTag(locale)

    fun toFallbackJavaLocale(): Locale? = fallbackLocale?.let { Locale.forLanguageTag(it) }

    fun confirmationGreeting(gender: VoiceGender): String =
        if (gender == VoiceGender.MALE) confirmMale else confirmFemale

    fun heroGreeting(hourOfDay: Int): String = if (this == EN) {
        when (hourOfDay) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    } else {
        greetingDay
    }

    fun heroHeadline(hourOfDay: Int): String = if (isRtl) {
        "${heroGreeting(hourOfDay)}، $greetingSubtitle"
    } else if (this == FR) {
        "${heroGreeting(hourOfDay)}, $greetingSubtitle"
    } else {
        "${heroGreeting(hourOfDay)}, $greetingSubtitle"
    }

    fun spokenHeroGreeting(hourOfDay: Int): String = when (this) {
        EN -> "${heroGreeting(hourOfDay)}. I am Aftabian Jarvis, your first-class AI assistant. How can I help you today?"
        TE -> "నమస్కారం. నేను అఫ్తాబియన్ జార్విస్, మీ AI సహాయకుడిని. ఈరోజు నేను ఎలా సహాయం చేయగలను?"
        HI -> "नमस्ते। मैं अफ़्ताबियन जार्विस हूँ। आज मैं आपकी क्या मदद कर सकता हूँ?"
        UR -> "السلام علیکم۔ میں آفتابین جاروس ہوں۔ آج میں آپ کی کیا مدد کر سکتا ہوں؟"
        AR -> "مرحباً. أنا أفتابيان جارفيس. كيف يمكنني مساعدتك اليوم؟"
        FR -> "Bonjour. Je suis Aftabian Jarvis, votre assistant IA. Comment puis-je vous aider aujourd'hui ?"
    }

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.locale.equals(raw, ignoreCase = true) }
                ?: EN
    }
}
