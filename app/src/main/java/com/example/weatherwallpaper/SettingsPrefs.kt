package com.example.weatherwallpaper

import android.content.Context

object SettingsPrefs {
    const val PREFS = "app_settings"
    private const val KEY_FORCE_DAY = "force_day"
    private const val KEY_FORCE_NIGHT = "force_night"
    private const val KEY_ANIM_INTENSITY = "anim_intensity"
    private const val KEY_SETUP_NOTIF_SHOWN = "setup_notif_shown"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isForceDay(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FORCE_DAY, false)

    fun isForceNight(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FORCE_NIGHT, false)

    fun setForceDay(context: Context, enabled: Boolean) {
        val edit = prefs(context).edit().putBoolean(KEY_FORCE_DAY, enabled)
        if (enabled) edit.putBoolean(KEY_FORCE_NIGHT, false)
        edit.apply()
    }

    fun setForceNight(context: Context, enabled: Boolean) {
        val edit = prefs(context).edit().putBoolean(KEY_FORCE_NIGHT, enabled)
        if (enabled) edit.putBoolean(KEY_FORCE_DAY, false)
        edit.apply()
    }

    fun getAnimIntensity(context: Context): Int =
        prefs(context).getInt(KEY_ANIM_INTENSITY, 1).coerceIn(0, 2)

    fun setAnimIntensity(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_ANIM_INTENSITY, value.coerceIn(0, 2)).apply()
    }

    fun clearWeatherCache(context: Context) {
        context.applicationContext.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun isSetupNotifShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SETUP_NOTIF_SHOWN, false)

    fun setSetupNotifShown(context: Context, shown: Boolean) {
        prefs(context).edit().putBoolean(KEY_SETUP_NOTIF_SHOWN, shown).apply()
    }
}
