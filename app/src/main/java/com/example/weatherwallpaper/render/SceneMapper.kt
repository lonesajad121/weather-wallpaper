package com.example.weatherwallpaper.render

import android.content.Context
import com.example.weatherwallpaper.SettingsPrefs
import com.example.weatherwallpaper.data.WeatherData

object SceneMapper {

    private const val GOLDEN_HOUR_WINDOW_SEC = 30 * 60L

    fun map(weather: WeatherData?): SceneType {
        if (weather == null) return SceneType.CLEAR_DAY
        val base = mapForDayNight(weather.weatherCode, weather.isDay)
        return applyAuroraOverride(weather, base)
    }

    fun map(weather: WeatherData?, context: Context): SceneType {
        if (weather == null) return SceneType.CLEAR_DAY

        var isDay = weather.isDay
        if (SettingsPrefs.isForceDay(context)) {
            isDay = true
        } else if (SettingsPrefs.isForceNight(context)) {
            isDay = false
        }

        val base = mapForDayNight(weather.weatherCode, isDay)
        val aurora = applyAuroraOverride(weather, base, isDayOverride = isDay)
        if (aurora == SceneType.AURORA_NIGHT) return aurora

        if (isDay && isGoldenHour(weather) && isClearOrCloudy(weather.weatherCode)) {
            return SceneType.GOLDEN_HOUR_DAY
        }

        return base
    }

    private fun applyAuroraOverride(
        weather: WeatherData,
        base: SceneType,
        isDayOverride: Boolean? = null
    ): SceneType {
        val isDay = isDayOverride ?: weather.isDay
        if (!isDay && weather.temperatureC < 5.0 && weather.weatherCode in listOf(0, 1)) {
            return SceneType.AURORA_NIGHT
        }
        return base
    }

    private fun isClearOrCloudy(code: Int): Boolean {
        return code == 0 || code == 1 || code == 2 || code == 3
    }

    private fun isGoldenHour(weather: WeatherData): Boolean {
        val sunriseSec = normalizeEpochSeconds(weather.sunriseEpoch)
        val sunsetSec = normalizeEpochSeconds(weather.sunsetEpoch)
        if (sunriseSec <= 0L || sunsetSec <= 0L) return false
        val nowSec = System.currentTimeMillis() / 1000L
        val nearSunrise = kotlin.math.abs(nowSec - sunriseSec) <= GOLDEN_HOUR_WINDOW_SEC
        val nearSunset = kotlin.math.abs(nowSec - sunsetSec) <= GOLDEN_HOUR_WINDOW_SEC
        return nearSunrise || nearSunset
    }

    private fun normalizeEpochSeconds(value: Long): Long {
        if (value <= 0L) return 0L
        // Open-Meteo may provide seconds; guard against milliseconds.
        return if (value > 10_000_000_000L) value / 1000L else value
    }

    private fun mapForDayNight(weatherCode: Int, isDay: Boolean): SceneType {
        return when (weatherCode) {
            0, 1 -> if (isDay) SceneType.CLEAR_DAY else SceneType.CLEAR_NIGHT
            2, 3 -> if (isDay) SceneType.CLOUDY_DAY else SceneType.CLOUDY_NIGHT
            45, 48 -> if (isDay) SceneType.FOG_DAY else SceneType.FOG_NIGHT
            51, 53, 55, 56, 57 -> if (isDay) SceneType.RAIN_DAY else SceneType.RAIN_NIGHT
            61, 63, 65, 66, 67, 80, 81, 82 -> if (isDay) SceneType.RAIN_DAY else SceneType.RAIN_NIGHT
            71, 73, 75, 77, 85, 86 -> if (isDay) SceneType.SNOW_DAY else SceneType.SNOW_NIGHT
            95, 96, 99 -> if (isDay) SceneType.THUNDERSTORM_DAY else SceneType.THUNDERSTORM_NIGHT
            else -> SceneType.CLEAR_DAY
        }
    }
}
