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
        style = Paint.Style.FILL
    }

    private var cloudCount = 5
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudOffsets = FloatArray(0)
    private var cloudSpeeds = FloatArray(0)
    private var cloudRadii = FloatArray(0)
    private var cloudShaders = Array<Shader?>(0) { null }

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
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }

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
            val r = max(45f, width * 0.08f) * cloudScales[i]
            cloudRadii[i] = r
            val cy = cloudYs[i] * h
            val topColor = if (isDay) Color.argb(210, 255, 255, 255) else Color.argb(190, 168, 182, 200)
            val bottomColor = if (isDay) Color.argb(180, 210, 220, 230) else Color.argb(170, 120, 135, 155)
            cloudShaders[i] = LinearGradient(
                0f, cy - r, 0f, cy + r,
                intArrayOf(topColor, bottomColor),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += cloudSpeeds[i] * deltaMs.toFloat()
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
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }
    }
}
