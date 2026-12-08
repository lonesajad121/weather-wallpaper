package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

class FogRenderer(private val isDay: Boolean, context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vignettePaint = Paint()

    private var bandCount = 3
    private var bandOffsets = FloatArray(0)
    private var bandYs = FloatArray(0)
    private var bandHeights = FloatArray(0)
    private var bandSpeeds = FloatArray(0)
    private var bandAlphas = IntArray(0)

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        val top = if (isDay) Color.parseColor("#B4BECC") else Color.parseColor("#1A1E26")
        val bottom = if (isDay) Color.parseColor("#D8DEE6") else Color.parseColor("#2A2E36")
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)

        bandPaint.color = if (isDay) Color.WHITE else Color.parseColor("#C8D0DA")

        val cx = w / 2f
        val cy = h / 2f
        val radius = maxOf(w, h) * 0.75f
        vignettePaint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(
                Color.argb(0, 0, 0, 0),
                Color.argb(20, 0, 0, 0),
                Color.argb(90, 0, 0, 0)
            ),
            floatArrayOf(0.2f, 0.7f, 1.0f),
            Shader.TileMode.CLAMP
        )

        bandCount = scaleParticles(3)
        bandOffsets = FloatArray(bandCount)
        bandYs = FloatArray(bandCount)
        bandHeights = FloatArray(bandCount)
        bandSpeeds = FloatArray(bandCount)
        bandAlphas = IntArray(bandCount)

        val baseYs = floatArrayOf(0.30f, 0.50f, 0.68f, 0.40f, 0.58f)
        val baseHeights = floatArrayOf(0.12f, 0.14f, 0.12f, 0.10f, 0.13f)
        val baseSpeeds = floatArrayOf(0.012f, -0.008f, 0.010f, -0.011f, 0.009f)
        val baseAlphas = intArrayOf(55, 45, 60, 40, 50)
        for (i in 0 until bandCount) {
            val idx = i % baseYs.size
            bandOffsets[i] = (i - bandCount / 2) * w * 0.05f
            bandYs[i] = baseYs[idx]
            bandHeights[i] = baseHeights[idx]
            bandSpeeds[i] = baseSpeeds[idx]
            bandAlphas[i] = baseAlphas[idx]
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        for (i in 0 until bandCount) {
            bandOffsets[i] += bandSpeeds[i] * deltaMs.toFloat()
            val limit = width * 0.25f
            if (bandOffsets[i] > limit) bandOffsets[i] = -limit
            if (bandOffsets[i] < -limit) bandOffsets[i] = limit
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        val bandWidth = width * 1.6f
        for (i in 0 until bandCount) {
            bandPaint.alpha = bandAlphas[i]
            val left = -width * 0.3f + bandOffsets[i]
            val top = bandYs[i] * height
            val bottom = top + bandHeights[i] * height
            canvas.drawRect(left, top, left + bandWidth, bottom, bandPaint)
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
    }
}
