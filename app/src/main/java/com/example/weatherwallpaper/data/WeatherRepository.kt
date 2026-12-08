package com.example.weatherwallpaper.data

import android.content.Context

object WeatherRepository {

    private const val PREFS_NAME = "weather_prefs"
    private const val KEY_TEMPERATURE_C = "w_temperature_c"
    private const val KEY_WEATHER_CODE = "w_weather_code"
    private const val KEY_IS_DAY = "w_is_day"
    private const val KEY_SUNRISE_EPOCH = "w_sunrise_epoch"
    private const val KEY_SUNSET_EPOCH = "w_sunset_epoch"
    private const val KEY_WIND_SPEED_KMH = "w_wind_speed_kmh"
    private const val KEY_CLOUD_COVER_PERCENT = "w_cloud_cover_percent"
    private const val KEY_LAST_UPDATED_EPOCH = "w_last_updated_epoch"

    fun saveWeather(context: Context, data: WeatherData) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TEMPERATURE_C, data.temperatureC.toFloat())
            .putInt(KEY_WEATHER_CODE, data.weatherCode)
            .putBoolean(KEY_IS_DAY, data.isDay)
            .putLong(KEY_SUNRISE_EPOCH, data.sunriseEpoch)
            .putLong(KEY_SUNSET_EPOCH, data.sunsetEpoch)
            .putFloat(KEY_WIND_SPEED_KMH, data.windSpeedKmh.toFloat())
            .putInt(KEY_CLOUD_COVER_PERCENT, data.cloudCoverPercent)
            .putLong(KEY_LAST_UPDATED_EPOCH, data.lastUpdatedEpoch)
            .apply()
    }

    fun loadWeather(context: Context): WeatherData? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAST_UPDATED_EPOCH)) return null

        return WeatherData(
            temperatureC = prefs.getFloat(KEY_TEMPERATURE_C, 0f).toDouble(),
            weatherCode = prefs.getInt(KEY_WEATHER_CODE, 0),
            isDay = prefs.getBoolean(KEY_IS_DAY, true),
            sunriseEpoch = prefs.getLong(KEY_SUNRISE_EPOCH, 0L),
            sunsetEpoch = prefs.getLong(KEY_SUNSET_EPOCH, 0L),
            windSpeedKmh = prefs.getFloat(KEY_WIND_SPEED_KMH, 0f).toDouble(),
            cloudCoverPercent = prefs.getInt(KEY_CLOUD_COVER_PERCENT, 0),
            lastUpdatedEpoch = prefs.getLong(KEY_LAST_UPDATED_EPOCH, 0L)
        )
    }

    fun isStale(context: Context, maxAgeMs: Long = 30 * 60 * 1000): Boolean {
        val weather = loadWeather(context) ?: return true
        val age = System.currentTimeMillis() - weather.lastUpdatedEpoch
        return age > maxAgeMs
    }

    suspend fun refresh(context: Context): Boolean {
        val (lat, lon) = LocationHelper.getLocation(context) ?: return false
        val weather = WeatherApiClient.fetchWeather(lat, lon) ?: return false
        saveWeather(context, weather)
        return true
    }
}
