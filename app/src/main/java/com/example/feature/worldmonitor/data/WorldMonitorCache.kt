package com.example.feature.worldmonitor.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.worldMonitorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aftabian_world_monitor_cache"
)

/**
 * Isolated cache for World Monitor feeds. Never overwrites existing Weather or app preferences.
 */
class WorldMonitorCache(private val context: Context) {

    private object Keys {
        val NEWS_JSON = stringPreferencesKey("wm_news_json")
        val NEWS_TS = longPreferencesKey("wm_news_ts")
        val DISASTERS_JSON = stringPreferencesKey("wm_disasters_json")
        val DISASTERS_TS = longPreferencesKey("wm_disasters_ts")
        val REFRESH_MINUTES = longPreferencesKey("wm_refresh_minutes")
    }

    data class CachedPayload(val json: String, val savedAtMs: Long)

    suspend fun saveNews(json: String, nowMs: Long = System.currentTimeMillis()) {
        context.worldMonitorDataStore.edit {
            it[Keys.NEWS_JSON] = json
            it[Keys.NEWS_TS] = nowMs
        }
    }

    suspend fun readNews(): CachedPayload? {
        val prefs = context.worldMonitorDataStore.data.first()
        val json = prefs[Keys.NEWS_JSON] ?: return null
        val ts = prefs[Keys.NEWS_TS] ?: 0L
        return CachedPayload(json, ts)
    }

    suspend fun saveDisasters(json: String, nowMs: Long = System.currentTimeMillis()) {
        context.worldMonitorDataStore.edit {
            it[Keys.DISASTERS_JSON] = json
            it[Keys.DISASTERS_TS] = nowMs
        }
    }

    suspend fun readDisasters(): CachedPayload? {
        val prefs = context.worldMonitorDataStore.data.first()
        val json = prefs[Keys.DISASTERS_JSON] ?: return null
        val ts = prefs[Keys.DISASTERS_TS] ?: 0L
        return CachedPayload(json, ts)
    }

    suspend fun getRefreshMinutes(): Long {
        val prefs = context.worldMonitorDataStore.data.first()
        return prefs[Keys.REFRESH_MINUTES] ?: 0L // 0 = manual only
    }

    suspend fun setRefreshMinutes(minutes: Long) {
        context.worldMonitorDataStore.edit { it[Keys.REFRESH_MINUTES] = minutes.coerceAtLeast(0L) }
    }
}
