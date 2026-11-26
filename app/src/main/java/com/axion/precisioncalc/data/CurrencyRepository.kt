package com.axion.precisioncalc.data

import com.axion.precisioncalc.domain.CurrencyEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CurrencyRepository(private val prefsRepo: PreferencesRepository) {

    suspend fun refreshRates(): Result<Pair<Map<String, Double>, String>> = withContext(Dispatchers.IO) {
        val primary = fetchUrl("https://open.er-api.com/v6/latest/USD")
        val parsed = primary?.let { parseOpenErApi(it) }
            ?: fetchUrl("https://api.frankfurter.app/latest?from=USD")?.let { parseFrankfurter(it) }

        if (parsed != null) {
            val nowLabel = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
            prefsRepo.saveCachedRates(parsed, nowLabel, isLive = true)
            Result.success(parsed to nowLabel)
        } else {
            Result.failure(Exception("Offline: using cached exchange rates"))
        }
    }

    private fun fetchUrl(urlString: String): String? {
        return try {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseOpenErApi(json: String): Map<String, Double>? {
        return try {
            val root = JSONObject(json)
            if (root.optString("result") != "success") return null
            val ratesObj = root.getJSONObject("rates")
            val merged = CurrencyEngine.defaultUsdRates.toMutableMap()
            ratesObj.keys().forEach { k -> merged[k] = ratesObj.getDouble(k) }
            merged
        } catch (_: Exception) {
            null
        }
    }

    private fun parseFrankfurter(json: String): Map<String, Double>? {
        return try {
            val root = JSONObject(json)
            val ratesObj = root.getJSONObject("rates")
            val merged = CurrencyEngine.defaultUsdRates.toMutableMap()
            merged["USD"] = 1.0
            ratesObj.keys().forEach { k -> merged[k] = ratesObj.getDouble(k) }
            merged
        } catch (_: Exception) {
            null
        }
    }
}
