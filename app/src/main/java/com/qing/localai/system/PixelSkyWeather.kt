package com.qing.localai.system

import com.qing.localai.ui.theme.PixelSkyCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class LiveWeatherSnapshot(
    val condition: PixelSkyCondition,
    val label: String,
    val tempC: Int? = null,
    val isLiveForecast: Boolean = false,
)

/**
 * Lightweight, zero-API-key time & weather resolver for the Pixelated Sky theme.
 * Uses coarse IP geolocation (get.geojs.io) + Open-Meteo current weather code,
 * and falls back cleanly to local clock time when offline.
 */
object PixelSkyWeather {
    @Volatile
    private var cached: LiveWeatherSnapshot? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    private const val CACHE_TTL_MS = 30L * 60L * 1000L // 30 minutes

    fun timeFallback(): LiveWeatherSnapshot {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 6..17 -> LiveWeatherSnapshot(
                condition = PixelSkyCondition.SUNNY,
                label = "Local Time · Daytime",
                isLiveForecast = false,
            )
            hour in 18..19 -> LiveWeatherSnapshot(
                condition = PixelSkyCondition.CLOUDY,
                label = "Local Time · Dusk",
                isLiveForecast = false,
            )
            else -> LiveWeatherSnapshot(
                condition = PixelSkyCondition.NIGHT,
                label = "Local Time · Night",
                isLiveForecast = false,
            )
        }
    }

    suspend fun fetchLiveOrFallback(forceRefresh: Boolean = false): LiveWeatherSnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prev = cached
        if (!forceRefresh && prev != null && (now - cachedAtMs) < CACHE_TTL_MS) {
            return@withContext prev
        }

        val live = runCatching {
            val geoRaw = httpGet("https://get.geojs.io/v1/ip/geo.json")
            val geo = JSONObject(geoRaw)
            val lat = geo.optString("latitude").toDoubleOrNull() ?: return@runCatching null
            val lon = geo.optString("longitude").toDoubleOrNull() ?: return@runCatching null
            val city = geo.optString("city").ifBlank { geo.optString("country") }

            val wxRaw = httpGet(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day",
            )
            val current = JSONObject(wxRaw).optJSONObject("current") ?: return@runCatching null
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            val tempC = current.optDouble("temperature_2m", Double.NaN).takeIf { !it.isNaN() }?.toInt()

            val condition = mapWmoCode(code, isDay)
            val desc = when (condition) {
                PixelSkyCondition.RAIN -> "Rainy"
                PixelSkyCondition.CLOUDY -> "Cloudy"
                PixelSkyCondition.NIGHT -> "Clear Night"
                PixelSkyCondition.SUNNY -> "Sunny"
            }
            val tempPart = tempC?.let { " · ${it}°C" }.orEmpty()
            val placePart = city.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
            LiveWeatherSnapshot(
                condition = condition,
                label = "$placePart$desc$tempPart",
                tempC = tempC,
                isLiveForecast = true,
            )
        }.getOrNull()

        val resolved = live ?: timeFallback()
        cached = resolved
        cachedAtMs = now
        resolved
    }

    private fun mapWmoCode(code: Int, isDay: Boolean): PixelSkyCondition = when {
        code in 51..67 || code in 80..82 || code in 95..99 -> PixelSkyCondition.RAIN
        !isDay -> PixelSkyCondition.NIGHT
        code in 2..3 || code in 45..48 -> PixelSkyCondition.CLOUDY
        else -> PixelSkyCondition.SUNNY
    }

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4500
            readTimeout = 4500
            setRequestProperty("User-Agent", "QinAi-Mobile/1.4")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
