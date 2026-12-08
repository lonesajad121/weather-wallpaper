package com.example.weatherwallpaper

import com.example.weatherwallpaper.data.WeatherData
import com.example.weatherwallpaper.render.SceneMapper
import com.example.weatherwallpaper.render.SceneType
import org.junit.Assert.assertEquals
import org.junit.Test

class SceneMapperTest {

    private fun weather(
        code: Int,
        isDay: Boolean,
        tempC: Double = 20.0
    ): WeatherData {
        return WeatherData(
            temperatureC = tempC,
            weatherCode = code,
            isDay = isDay,
            sunriseEpoch = 1_700_000_000L,
            sunsetEpoch = 1_700_050_000L,
            windSpeedKmh = 5.0,
            cloudCoverPercent = 20,
            lastUpdatedEpoch = 1_700_000_000_000L
        )
    }

    @Test
    fun `null weather maps to clear day`() {
        assertEquals(SceneType.CLEAR_DAY, SceneMapper.map(null))
    }

    @Test
    fun `clear day and clear night`() {
        assertEquals(SceneType.CLEAR_DAY, SceneMapper.map(weather(code = 0, isDay = true)))
        assertEquals(SceneType.CLEAR_NIGHT, SceneMapper.map(weather(code = 0, isDay = false, tempC = 10.0)))
    }

    @Test
    fun `cloudy mapping`() {
        assertEquals(SceneType.CLOUDY_DAY, SceneMapper.map(weather(code = 2, isDay = true)))
        assertEquals(SceneType.CLOUDY_NIGHT, SceneMapper.map(weather(code = 3, isDay = false, tempC = 10.0)))
    }

    @Test
    fun `fog mapping`() {
        assertEquals(SceneType.FOG_DAY, SceneMapper.map(weather(code = 45, isDay = true)))
        assertEquals(SceneType.FOG_NIGHT, SceneMapper.map(weather(code = 48, isDay = false, tempC = 10.0)))
    }

    @Test
    fun `rain mapping`() {
        assertEquals(SceneType.RAIN_DAY, SceneMapper.map(weather(code = 61, isDay = true)))
        assertEquals(SceneType.RAIN_DAY, SceneMapper.map(weather(code = 80, isDay = true)))
    }

    @Test
    fun `snow mapping`() {
        assertEquals(SceneType.SNOW_DAY, SceneMapper.map(weather(code = 71, isDay = true)))
        assertEquals(SceneType.SNOW_NIGHT, SceneMapper.map(weather(code = 85, isDay = false, tempC = -2.0)))
    }

    @Test
    fun `thunderstorm mapping`() {
        assertEquals(SceneType.THUNDERSTORM_DAY, SceneMapper.map(weather(code = 95, isDay = true)))
        assertEquals(SceneType.THUNDERSTORM_NIGHT, SceneMapper.map(weather(code = 95, isDay = false, tempC = 10.0)))
    }

    @Test
    fun `unmapped code falls back to clear day`() {
        assertEquals(SceneType.CLEAR_DAY, SceneMapper.map(weather(code = 999, isDay = true)))
    }
}
