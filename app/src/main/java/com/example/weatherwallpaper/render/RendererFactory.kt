package com.example.weatherwallpaper.render

import android.content.Context

object RendererFactory {
    fun create(scene: SceneType, context: Context): BaseRenderer {
        return when (scene) {
            SceneType.CLEAR_DAY -> ClearDayRenderer(context)
            SceneType.CLEAR_NIGHT -> ClearNightRenderer(context)
            SceneType.CLOUDY_DAY -> CloudyRenderer(isDay = true, context = context)
            SceneType.CLOUDY_NIGHT -> CloudyRenderer(isDay = false, context = context)
            SceneType.RAIN_DAY -> RainRenderer(isDay = true, context = context)
            SceneType.RAIN_NIGHT -> RainRenderer(isDay = false, context = context)
            SceneType.THUNDERSTORM_DAY -> ThunderstormRenderer(context)
            SceneType.THUNDERSTORM_NIGHT -> ThunderstormRenderer(context)
            SceneType.SNOW_DAY -> SnowRenderer(isDay = true, context = context)
            SceneType.SNOW_NIGHT -> SnowRenderer(isDay = false, context = context)
            SceneType.FOG_DAY -> FogRenderer(isDay = true, context = context)
            SceneType.FOG_NIGHT -> FogRenderer(isDay = false, context = context)
            SceneType.GOLDEN_HOUR_DAY -> GoldenHourRenderer(context)
            SceneType.AURORA_NIGHT -> AuroraRenderer(context)
        }
    }
}
