package com.example.weatherwallpaper.data

data class WeatherData(
    val temperatureC: Double,
    val weatherCode: Int, // WMO code from Open-Meteo
    val isDay: Boolean,
    val sunriseEpoch: Long,
    val sunsetEpoch: Long,
    val windSpeedKmh: Double,
    val cloudCoverPercent: Int,
    val lastUpdatedEpoch: Long
)
