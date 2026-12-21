package com.example.feature.devmode.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.feature.devmode.model.CodeLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.devModeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aftabian_dev_mode_prefs"
)

data class DevModeSettings(
    val isDarkTheme: Boolean = true,
    val lastLanguage: CodeLanguage = CodeLanguage.KOTLIN
)

/**
 * Independent persistence store solely for Developer Mode settings.
 */
class DevModePreferences(private val context: Context) {

    private object Keys {
        val IS_DARK = booleanPreferencesKey("dev_mode_is_dark")
        val LAST_LANGUAGE = stringPreferencesKey("dev_mode_last_language")
    }

    val settingsFlow: Flow<DevModeSettings> = context.devModeDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            DevModeSettings(
                isDarkTheme = prefs[Keys.IS_DARK] ?: true,
                lastLanguage = CodeLanguage.fromId(prefs[Keys.LAST_LANGUAGE])
            )
        }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.devModeDataStore.edit { it[Keys.IS_DARK] = isDark }
    }

    suspend fun setLastLanguage(language: CodeLanguage) {
        context.devModeDataStore.edit { it[Keys.LAST_LANGUAGE] = language.id }
    }
}
