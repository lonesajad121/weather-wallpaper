package com.example.weatherwallpaper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WeatherApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherData? {
        return withContext(Dispatchers.IO) {
            try {
                val url =
                    "https://api.open-meteo.com/v1/forecast" +
                        "?latitude=$latitude" +
                        "&longitude=$longitude" +
                        "&current=temperature_2m,is_day,weather_code,wind_speed_10m,cloud_cover" +
                        "&daily=sunrise,sunset" +
                        "&timezone=auto" +
                        "&timeformat=unixtime"

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    parseWeather(body)
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun parseWeather(json: String): WeatherData? {
        return try {
            val root = JSONObject(json)
            val current = root.getJSONObject("current")
            val daily = root.getJSONObject("daily")

            val sunriseArray = daily.getJSONArray("sunrise")
            val sunsetArray = daily.getJSONArray("sunset")

            WeatherData(
                temperatureC = current.getDouble("temperature_2m"),
                weatherCode = current.getInt("weather_code"),
                isDay = current.getInt("is_day") == 1,
                sunriseEpoch = sunriseArray.optLong(0, 0L),
                sunsetEpoch = sunsetArray.optLong(0, 0L),
                windSpeedKmh = current.getDouble("wind_speed_10m"),
                cloudCoverPercent = current.getInt("cloud_cover"),
                lastUpdatedEpoch = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
        }
    }
}
