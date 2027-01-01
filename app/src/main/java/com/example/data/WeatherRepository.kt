package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class WeatherHourlyPoint(
    val timeLabel: String,
    val tempC: Double,
    val weatherCode: Int,
)

data class WeatherDailyPoint(
    val dateIso: String,
    val minC: Double,
    val maxC: Double,
    val weatherCode: Int,
    val precipProbPct: Int,
)

data class WeatherData(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val tempC: Double,
    val feelsLikeC: Double,
    val humidityPct: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val conditionText: String,
    val hourly: List<WeatherHourlyPoint>,
    val daily: List<WeatherDailyPoint>,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class GeoCityResult(
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
) {
    val displayLabel: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.joinToString(", ")
}

object WeatherRepository {
    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun formatTemp(tempC: Double, useFahrenheit: Boolean): String {
        return if (useFahrenheit) {
            "${(tempC * 9.0 / 5.0 + 32.0).roundToInt()}°F"
        } else {
            "${tempC.roundToInt()}°C"
        }
    }

    fun conditionForWmo(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Moderate rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71, 73, 75 -> "Snowfall"
        77 -> "Snow grains"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm & hail"
        else -> "Mixed conditions"
    }

    @SuppressLint("MissingPermission")
    suspend fun getBestLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { p ->
            runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)
        }

        val lastKnown = providers.mapNotNull { p ->
            runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        }.maxByOrNull { it.time }

        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 15 * 60_000L) {
            return lastKnown
        }

        val activeProvider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
            ?: return lastKnown

        val fresh = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    runCatching {
                        lm.getCurrentLocation(
                            activeProvider,
                            null,
                            context.mainExecutor,
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }
                        override fun onProviderEnabled(provider: String) = Unit
                        override fun onProviderDisabled(provider: String) = Unit
                    }
                    runCatching {
                        @Suppress("DEPRECATION")
                        lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                        cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
        return fresh ?: lastKnown
    }

    suspend fun searchCities(query: String): Result<List<GeoCityResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val json = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json")
            val root = JSONObject(json)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        GeoCityResult(
                            name = o.optString("name"),
                            country = o.optString("country"),
                            admin1 = o.optString("admin1"),
                            latitude = o.optDouble("latitude"),
                            longitude = o.optDouble("longitude"),
                        ),
                    )
                }
            }
        }
    }

    suspend fun fetchWeather(
        lat: Double,
        lon: Double,
        label: String,
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&forecast_days=7&timezone=auto"
            val root = JSONObject(httpGet(url))
            val cur = root.getJSONObject("current")
            val code = cur.optInt("weather_code", 0)

            val hourlyObj = root.optJSONObject("hourly")
            val hTimes = hourlyObj?.optJSONArray("time")
            val hTemps = hourlyObj?.optJSONArray("temperature_2m")
            val hCodes = hourlyObj?.optJSONArray("weather_code")
            val hourly = buildList {
                if (hTimes != null && hTemps != null && hCodes != null) {
                    val count = minOf(12, hTimes.length(), hTemps.length(), hCodes.length())
                    for (i in 0 until count) {
                        val raw = hTimes.optString(i)
                        add(
                            WeatherHourlyPoint(
                                timeLabel = raw.substringAfter('T', raw).take(5),
                                tempC = hTemps.optDouble(i),
                                weatherCode = hCodes.optInt(i),
                            ),
                        )
                    }
                }
            }

            val dailyObj = root.optJSONObject("daily")
            val dDates = dailyObj?.optJSONArray("time")
            val dMin = dailyObj?.optJSONArray("temperature_2m_min")
            val dMax = dailyObj?.optJSONArray("temperature_2m_max")
            val dCode = dailyObj?.optJSONArray("weather_code")
            val dProb = dailyObj?.optJSONArray("precipitation_probability_max")
            val daily = buildList {
                if (dDates != null && dMin != null && dMax != null && dCode != null) {
                    val count = minOf(7, dDates.length(), dMin.length(), dMax.length(), dCode.length())
                    for (i in 0 until count) {
                        add(
                            WeatherDailyPoint(
                                dateIso = dDates.optString(i),
                                minC = dMin.optDouble(i),
                                maxC = dMax.optDouble(i),
                                weatherCode = dCode.optInt(i),
                                precipProbPct = dProb?.optInt(i, 0) ?: 0,
                            ),
                        )
                    }
                }
            }

            WeatherData(
                locationLabel = label.ifBlank { String.format(java.util.Locale.US, "%.2f, %.2f", lat, lon) },
                latitude = lat,
                longitude = lon,
                tempC = cur.optDouble("temperature_2m"),
                feelsLikeC = cur.optDouble("apparent_temperature"),
                humidityPct = cur.optInt("relative_humidity_2m"),
                windKmh = cur.optDouble("wind_speed_10m"),
                weatherCode = code,
                isDay = cur.optInt("is_day", 1) == 1,
                conditionText = conditionForWmo(code),
                hourly = hourly,
                daily = daily,
            )
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Weather service returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
