package com.example.weatherwallpaper

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.weatherwallpaper.data.WeatherRepository
import com.example.weatherwallpaper.render.SceneMapper
import com.example.weatherwallpaper.render.SceneType

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Schedule immediate weather refresh every widget update.
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            WeatherUpdateWorker.scheduleImmediate(context)
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateAll(context, mgr, ids)
            }
        }
    }

    private fun updateAll(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val weather = WeatherRepository.loadWeather(context)
        val scene = SceneMapper.map(weather, context)
        val sceneName = friendlySceneName(scene)
        val emoji = emojiForScene(scene)
        val temp = weather?.let { String.format("%.0f°C", it.temperatureC) } ?: "--°C"

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setTextViewText(R.id.widget_emoji, emoji)
            views.setTextViewText(R.id.widget_scene, sceneName)
            views.setTextViewText(R.id.widget_temp, temp)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun friendlySceneName(scene: SceneType): String {
        return when (scene) {
            SceneType.CLEAR_DAY -> "Sunny"
            SceneType.CLEAR_NIGHT -> "Clear Night"
            SceneType.CLOUDY_DAY -> "Cloudy"
            SceneType.CLOUDY_NIGHT -> "Cloudy Night"
            SceneType.RAIN_DAY -> "Rainy"
            SceneType.RAIN_NIGHT -> "Rainy Night"
            SceneType.THUNDERSTORM_DAY -> "Thunderstorm"
            SceneType.THUNDERSTORM_NIGHT -> "Thunderstorm Night"
            SceneType.SNOW_DAY -> "Snowy"
            SceneType.SNOW_NIGHT -> "Snowy Night"
            SceneType.FOG_DAY -> "Foggy"
            SceneType.FOG_NIGHT -> "Foggy Night"
            SceneType.GOLDEN_HOUR_DAY -> "Golden Hour"
            SceneType.AURORA_NIGHT -> "Aurora Night"
        }
    }

    private fun emojiForScene(scene: SceneType): String {
        return when (scene) {
            SceneType.CLEAR_DAY -> "☀️"
            SceneType.CLEAR_NIGHT -> "🌙"
            SceneType.CLOUDY_DAY, SceneType.CLOUDY_NIGHT -> "☁️"
            SceneType.RAIN_DAY, SceneType.RAIN_NIGHT -> "🌧️"
            SceneType.THUNDERSTORM_DAY, SceneType.THUNDERSTORM_NIGHT -> "⛈️"
            SceneType.SNOW_DAY, SceneType.SNOW_NIGHT -> "❄️"
            SceneType.FOG_DAY, SceneType.FOG_NIGHT -> "🌫️"
            SceneType.GOLDEN_HOUR_DAY -> "🌅"
            SceneType.AURORA_NIGHT -> "🌌"
        }
    }
}
