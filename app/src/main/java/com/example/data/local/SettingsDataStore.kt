package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.GeminiModelOption
import com.example.data.model.PersonaId
import com.example.data.model.ThinkingBudget
import com.example.data.model.TuningSettings
import com.example.data.model.VoiceGender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prismSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "prism_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_OUTPUT_TOKENS = intPreferencesKey("max_output_tokens")
        val PERSONA_ID = stringPreferencesKey("persona_id")
        val CUSTOM_INSTRUCTION = stringPreferencesKey("custom_instruction")
        val DEEP_THINKING_ENABLED = booleanPreferencesKey("deep_thinking_enabled")
        val THINKING_BUDGET = stringPreferencesKey("thinking_budget")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val REPLY_IN_SELECTED_LANGUAGE = booleanPreferencesKey("reply_in_selected_language")
        val WEATHER_EFFECTS_ENABLED = booleanPreferencesKey("weather_effects_enabled")
    }

    val settingsFlow: Flow<TuningSettings> = context.prismSettingsDataStore.data.map { prefs ->
        val personaIdStr = prefs[Keys.PERSONA_ID]
        val personaId = PersonaId.entries.firstOrNull { it.id == personaIdStr } ?: PersonaId.GENERAL
        TuningSettings(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            selectedModel = GeminiModelOption.fromModelName(prefs[Keys.MODEL_NAME]),
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.7f).coerceIn(0f, 2f),
            maxOutputTokens = (prefs[Keys.MAX_OUTPUT_TOKENS] ?: 4096).coerceIn(512, 8192),
            selectedPersonaId = personaId,
            customSystemInstruction = prefs[Keys.CUSTOM_INSTRUCTION]
                ?: "You are a helpful, concise AI assistant tailored to my preferences.",
            deepThinkingEnabled = prefs[Keys.DEEP_THINKING_ENABLED] ?: true,
            thinkingBudget = ThinkingBudget.fromId(prefs[Keys.THINKING_BUDGET]),
            voiceGender = VoiceGender.fromId(prefs[Keys.VOICE_GENDER]),
            selectedLanguage = AppLanguage.fromCode(prefs[Keys.SELECTED_LANGUAGE]),
            replyInSelectedLanguage = prefs[Keys.REPLY_IN_SELECTED_LANGUAGE] ?: true,
            weatherEffectsEnabled = prefs[Keys.WEATHER_EFFECTS_ENABLED] ?: true
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.prismSettingsDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setModel(model: GeminiModelOption) {
        context.prismSettingsDataStore.edit { it[Keys.MODEL_NAME] = model.modelName }
    }

    suspend fun setTemperature(temperature: Float) {
        context.prismSettingsDataStore.edit { it[Keys.TEMPERATURE] = temperature.coerceIn(0f, 2f) }
    }

    suspend fun setMaxOutputTokens(maxTokens: Int) {
        context.prismSettingsDataStore.edit { it[Keys.MAX_OUTPUT_TOKENS] = maxTokens.coerceIn(512, 8192) }
    }

    suspend fun setPersona(personaId: PersonaId) {
        context.prismSettingsDataStore.edit { it[Keys.PERSONA_ID] = personaId.id }
    }

    suspend fun setCustomInstruction(instruction: String) {
        context.prismSettingsDataStore.edit { it[Keys.CUSTOM_INSTRUCTION] = instruction }
    }

    suspend fun setDeepThinkingEnabled(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[Keys.DEEP_THINKING_ENABLED] = enabled }
    }

    suspend fun setThinkingBudget(budget: ThinkingBudget) {
        context.prismSettingsDataStore.edit { it[Keys.THINKING_BUDGET] = budget.id }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        context.prismSettingsDataStore.edit { it[Keys.VOICE_GENDER] = gender.id }
    }

    suspend fun setSelectedLanguage(language: AppLanguage) {
        context.prismSettingsDataStore.edit { it[Keys.SELECTED_LANGUAGE] = language.code }
    }

    suspend fun setReplyInSelectedLanguage(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[Keys.REPLY_IN_SELECTED_LANGUAGE] = enabled }
    }

    suspend fun setWeatherEffectsEnabled(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[Keys.WEATHER_EFFECTS_ENABLED] = enabled }
    }

    suspend fun isContactsSeeded(userId: String): Boolean {
        val key = booleanPreferencesKey("seeded_contacts_$userId")
        return context.prismSettingsDataStore.data.first()[key] ?: false
    }

    suspend fun markContactsSeeded(userId: String) {
        val key = booleanPreferencesKey("seeded_contacts_$userId")
        context.prismSettingsDataStore.edit { it[key] = true }
    }
}
