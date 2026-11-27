package com.axion.precisioncalc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.CurrencyEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "axion_calc_prefs")

data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val angleMode: AngleMode,
    val timestampMillis: Long
)

data class UserPreferences(
    val isDarkTheme: Boolean = true,
    val defaultAngleMode: AngleMode = AngleMode.DEG,
    val hapticsEnabled: Boolean = true,
    val memoryValue: String = "0",
    val hasMemory: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val cachedRates: Map<String, Double> = CurrencyEngine.defaultUsdRates,
    val ratesUpdatedAt: String = "Offline baseline",
    val isLiveRateSource: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ANGLE_MODE = stringPreferencesKey("angle_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val MEMORY = stringPreferencesKey("memory_value")
        val HAS_MEMORY = booleanPreferencesKey("has_memory")
        val HISTORY = stringPreferencesKey("history_json")
        val RATES_JSON = stringPreferencesKey("cached_rates_json")
        val RATES_UPDATED = stringPreferencesKey("rates_updated_at")
        val RATES_LIVE = booleanPreferencesKey("rates_is_live")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val angle = if (prefs[Keys.ANGLE_MODE] == AngleMode.RAD.name) AngleMode.RAD else AngleMode.DEG
        UserPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            defaultAngleMode = angle,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            memoryValue = prefs[Keys.MEMORY] ?: "0",
            hasMemory = prefs[Keys.HAS_MEMORY] ?: false,
            history = decodeHistory(prefs[Keys.HISTORY]),
            cachedRates = decodeRates(prefs[Keys.RATES_JSON]),
            ratesUpdatedAt = prefs[Keys.RATES_UPDATED] ?: "Offline baseline",
            isLiveRateSource = prefs[Keys.RATES_LIVE] ?: false
        )
    }.flowOn(Dispatchers.IO)

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setDefaultAngleMode(mode: AngleMode) {
        context.dataStore.edit { it[Keys.ANGLE_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun saveMemory(value: String, hasMemory: Boolean) {
        context.dataStore.edit {
            it[Keys.MEMORY] = value
            it[Keys.HAS_MEMORY] = hasMemory
        }
    }

    suspend fun saveHistory(entries: List<HistoryEntry>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        entries.take(100).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("expression", e.expression)
                put("result", e.result)
                put("angleMode", e.angleMode.name)
                put("timestampMillis", e.timestampMillis)
            })
        }
        context.dataStore.edit { it[Keys.HISTORY] = arr.toString() }
    }

    suspend fun saveCachedRates(rates: Map<String, Double>, updatedAt: String, isLive: Boolean) = withContext(Dispatchers.IO) {
        val obj = JSONObject()
        rates.forEach { (k, v) -> obj.put(k, v) }
        context.dataStore.edit {
            it[Keys.RATES_JSON] = obj.toString()
            it[Keys.RATES_UPDATED] = updatedAt
            it[Keys.RATES_LIVE] = isLive
        }
    }

    private fun decodeHistory(json: String?): List<HistoryEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                HistoryEntry(
                    id = obj.getString("id"),
                    expression = obj.getString("expression"),
                    result = obj.getString("result"),
                    angleMode = if (obj.optString("angleMode") == "RAD") AngleMode.RAD else AngleMode.DEG,
                    timestampMillis = obj.optLong("timestampMillis", 0L)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeRates(json: String?): Map<String, Double> {
        if (json.isNullOrBlank()) return CurrencyEngine.defaultUsdRates
        return try {
            val obj = JSONObject(json)
            val map = CurrencyEngine.defaultUsdRates.toMutableMap()
            obj.keys().forEach { key -> map[key] = obj.getDouble(key) }
            map
        } catch (_: Exception) {
            CurrencyEngine.defaultUsdRates
        }
    }
}
