package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import com.example.weatherwallpaper.SettingsPrefs

abstract class BaseRenderer(protected val context: Context? = null) {
    protected val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG)
    protected var width: Int = 0
    protected var height: Int = 0

    abstract fun onSizeChanged(w: Int, h: Int)
    abstract fun update(deltaMs: Long)
    abstract fun draw(canvas: Canvas)
    open fun onAttached(context: Context) {}
    open fun release() {}

    protected fun scaleParticles(baseCount: Int): Int {
        val ctx = context ?: return baseCount
        return when (SettingsPrefs.getAnimIntensity(ctx)) {
            0 -> (baseCount * 0.5f).toInt().coerceAtLeast(1)
            2 -> (baseCount * 1.5f).toInt()
            else -> baseCount
        }
    }
}
