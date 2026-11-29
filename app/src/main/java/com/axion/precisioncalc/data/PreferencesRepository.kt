package com.axion.precisioncalc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.CourseEntry
import com.axion.precisioncalc.domain.CurrencyEngine
import com.axion.precisioncalc.domain.EverydayMoneyEngine
import com.axion.precisioncalc.domain.ExpenseItem
import com.axion.precisioncalc.domain.GpaScale
import com.axion.precisioncalc.domain.StudentHubEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal val Context.axionDataStore: DataStore<Preferences> by preferencesDataStore(name = "axion_calc_prefs")

data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val angleMode: AngleMode,
    val timestampMillis: Long
)

data class QuickWidgetSnapshot(
    val currencyFrom: String,
    val currencyTo: String,
    val cachedRates: Map<String, Double>,
    val ratesUpdatedAt: String,
    val isLiveRateSource: Boolean
)

data class UserPreferences(
    val isDarkTheme: Boolean = true,
    val defaultAngleMode: AngleMode = AngleMode.DEG,
    val hapticsEnabled: Boolean = true,
    val memoryValue: String = "0",
    val hasMemory: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val currencyFrom: String = "USD",
    val currencyTo: String = "NGN",
    val cachedRates: Map<String, Double> = CurrencyEngine.defaultUsdRates,
    val ratesUpdatedAt: String = "Offline baseline",
    val isLiveRateSource: Boolean = false,
    val gpaScale: GpaScale = GpaScale.FIVE_POINT,
    val gpaCourses: List<CourseEntry> = StudentHubEngine.defaultStarterCourses(),
    val expenseItems: List<ExpenseItem> = EverydayMoneyEngine.defaultStarterExpenses(),
    val onboardingCompleted: Boolean = false,
    val activeExpression: String = "",
    val activeCursor: Int = 0
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ANGLE_MODE = stringPreferencesKey("angle_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val MEMORY = stringPreferencesKey("memory_value")
        val HAS_MEMORY = booleanPreferencesKey("has_memory")
        val HISTORY = stringPreferencesKey("history_json")
        val CURRENCY_FROM = stringPreferencesKey("currency_from")
        val CURRENCY_TO = stringPreferencesKey("currency_to")
        val RATES_JSON = stringPreferencesKey("cached_rates_json")
        val RATES_UPDATED = stringPreferencesKey("rates_updated_at")
        val RATES_LIVE = booleanPreferencesKey("rates_is_live")
        val GPA_SCALE = stringPreferencesKey("gpa_scale")
        val GPA_COURSES = stringPreferencesKey("gpa_courses_json")
        val EXPENSE_ITEMS = stringPreferencesKey("expense_items_json")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_EXPRESSION = stringPreferencesKey("active_expression")
        val ACTIVE_CURSOR = intPreferencesKey("active_cursor")
    }

    val preferencesFlow: Flow<UserPreferences> = context.axionDataStore.data.map { prefs ->
        val angle = if (prefs[Keys.ANGLE_MODE] == AngleMode.RAD.name) AngleMode.RAD else AngleMode.DEG
        val scale = if (prefs[Keys.GPA_SCALE] == GpaScale.FOUR_POINT.name) GpaScale.FOUR_POINT else GpaScale.FIVE_POINT
        UserPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            defaultAngleMode = angle,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            memoryValue = prefs[Keys.MEMORY] ?: "0",
            hasMemory = prefs[Keys.HAS_MEMORY] ?: false,
            history = decodeHistory(prefs[Keys.HISTORY]),
            currencyFrom = prefs[Keys.CURRENCY_FROM] ?: "USD",
            currencyTo = prefs[Keys.CURRENCY_TO] ?: "NGN",
            cachedRates = decodeRates(prefs[Keys.RATES_JSON]),
            ratesUpdatedAt = prefs[Keys.RATES_UPDATED] ?: "Offline baseline",
            isLiveRateSource = prefs[Keys.RATES_LIVE] ?: false,
            gpaScale = scale,
            gpaCourses = decodeCourses(prefs[Keys.GPA_COURSES]),
            expenseItems = decodeExpenseItems(prefs[Keys.EXPENSE_ITEMS]),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            activeExpression = prefs[Keys.ACTIVE_EXPRESSION] ?: "",
            activeCursor = prefs[Keys.ACTIVE_CURSOR] ?: 0
        )
    }.flowOn(Dispatchers.IO)

    suspend fun readQuickWidgetSnapshot(): QuickWidgetSnapshot = withContext(Dispatchers.IO) {
        val prefs = try {
            context.axionDataStore.data.firstOrNull()
        } catch (_: Exception) {
            null
        }
        QuickWidgetSnapshot(
            currencyFrom = prefs?.get(Keys.CURRENCY_FROM) ?: "USD",
            currencyTo = prefs?.get(Keys.CURRENCY_TO) ?: "NGN",
            cachedRates = decodeRates(prefs?.get(Keys.RATES_JSON)),
            ratesUpdatedAt = prefs?.get(Keys.RATES_UPDATED) ?: "Offline baseline",
            isLiveRateSource = prefs?.get(Keys.RATES_LIVE) ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.axionDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.axionDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setDefaultAngleMode(mode: AngleMode) {
        context.axionDataStore.edit { it[Keys.ANGLE_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.axionDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun saveActiveCalculatorState(expression: String, cursor: Int) = withContext(Dispatchers.IO) {
        context.axionDataStore.edit {
            it[Keys.ACTIVE_EXPRESSION] = expression
            it[Keys.ACTIVE_CURSOR] = cursor
        }
    }

    suspend fun clearActiveCalculatorState() = withContext(Dispatchers.IO) {
        context.axionDataStore.edit {
            it[Keys.ACTIVE_EXPRESSION] = ""
            it[Keys.ACTIVE_CURSOR] = 0
        }
    }

    suspend fun saveMemory(value: String, hasMemory: Boolean) {
        context.axionDataStore.edit {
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
        context.axionDataStore.edit { it[Keys.HISTORY] = arr.toString() }
    }

    suspend fun saveCurrencyPair(fromCode: String, toCode: String) = withContext(Dispatchers.IO) {
        context.axionDataStore.edit {
            it[Keys.CURRENCY_FROM] = fromCode
            it[Keys.CURRENCY_TO] = toCode
        }
    }

    suspend fun saveCachedRates(rates: Map<String, Double>, updatedAt: String, isLive: Boolean) = withContext(Dispatchers.IO) {
        val obj = JSONObject()
        rates.forEach { (k, v) -> obj.put(k, v) }
        context.axionDataStore.edit {
            it[Keys.RATES_JSON] = obj.toString()
            it[Keys.RATES_UPDATED] = updatedAt
            it[Keys.RATES_LIVE] = isLive
        }
    }

    suspend fun saveGpaScale(scale: GpaScale) = withContext(Dispatchers.IO) {
        context.axionDataStore.edit { it[Keys.GPA_SCALE] = scale.name }
    }

    suspend fun saveGpaCourses(courses: List<CourseEntry>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        courses.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("code", c.code)
                put("units", c.units)
                put("grade", c.grade)
            })
        }
        context.axionDataStore.edit { it[Keys.GPA_COURSES] = arr.toString() }
    }

    suspend fun saveExpenseItems(items: List<ExpenseItem>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("amount", item.amount)
            })
        }
        context.axionDataStore.edit { it[Keys.EXPENSE_ITEMS] = arr.toString() }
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

    private fun decodeCourses(json: String?): List<CourseEntry> {
        if (json == null) return StudentHubEngine.defaultStarterCourses()
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                CourseEntry(
                    id = obj.getString("id"),
                    code = obj.optString("code", ""),
                    units = obj.optString("units", "3"),
                    grade = obj.optString("grade", "A")
                )
            }
        } catch (_: Exception) {
            StudentHubEngine.defaultStarterCourses()
        }
    }

    private fun decodeExpenseItems(json: String?): List<ExpenseItem> {
        if (json == null) return EverydayMoneyEngine.defaultStarterExpenses()
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ExpenseItem(
                    id = obj.getString("id"),
                    label = obj.optString("label", ""),
                    amount = obj.optString("amount", "0")
                )
            }
        } catch (_: Exception) {
            EverydayMoneyEngine.defaultStarterExpenses()
        }
    }
}
