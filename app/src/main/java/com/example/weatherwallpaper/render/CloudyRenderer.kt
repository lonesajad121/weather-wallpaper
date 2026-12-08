package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.max

class CloudyRenderer(private val isDay: Boolean, context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDay) Color.WHITE else Color.parseColor("#A8B6C8")
        alpha = 90
    }

    private var cloudCount = 5
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudOffsets = FloatArray(0)
    private var cloudSpeeds = FloatArray(0)

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        val top = if (isDay) Color.parseColor("#8FA3B8") else Color.parseColor("#1A2432")
        val bottom = if (isDay) Color.parseColor("#C5D1DD") else Color.parseColor("#2E3A4A")
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)

        cloudCount = scaleParticles(5)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        cloudSpeeds = FloatArray(cloudCount)

        val baseXs = floatArrayOf(0.05f, 0.28f, 0.52f, 0.74f, 0.92f, 0.15f, 0.63f, 0.85f)
        val baseYs = floatArrayOf(0.20f, 0.32f, 0.18f, 0.36f, 0.24f, 0.42f, 0.28f, 0.14f)
        val baseScales = floatArrayOf(1.2f, 0.9f, 1.1f, 1.0f, 0.8f, 1.05f, 0.85f, 0.95f)
        val baseSpeeds = floatArrayOf(0.012f, 0.018f, 0.010f, 0.016f, 0.014f, 0.011f, 0.017f, 0.013f)
        for (i in 0 until cloudCount) {
            val idx = i % baseXs.size
            cloudOffsets[i] = baseXs[idx] * w
            cloudYs[i] = baseYs[idx]
            cloudScales[i] = baseScales[idx]
            cloudSpeeds[i] = baseSpeeds[idx]
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += cloudSpeeds[i] * deltaMs
            val limit = width + 260f * cloudScales[i]
            if (cloudOffsets[i] > limit) {
                cloudOffsets[i] = -260f * cloudScales[i]
            }
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
        for (i in 0 until cloudCount) {
            drawCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudScales[i])
        }
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val r = max(45f, width * 0.075f) * scale
        canvas.drawCircle(cx, cy, r, cloudPaint)
        canvas.drawCircle(cx + r * 0.9f, cy + r * 0.1f, r * 0.85f, cloudPaint)
        canvas.drawCircle(cx - r * 0.85f, cy + r * 0.18f, r * 0.8f, cloudPaint)
        canvas.drawCircle(cx + r * 0.25f, cy - r * 0.28f, r * 0.7f, cloudPaint)
        canvas.drawCircle(cx - r * 0.25f, cy - r * 0.15f, r * 0.6f, cloudPaint)
    }
}
