package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.max

class ClearDayRenderer(context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF4A8")
    }
    private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 180
    }

    private var cloudCount = 3
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudOffsets = FloatArray(0)

    private var sunCx = 0f
    private var sunCy = 0f
    private var sunRadius = 0f

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            Color.parseColor("#4FA8E8"),
            Color.parseColor("#A9D8FF"),
            Shader.TileMode.CLAMP
        )

        sunRadius = w * 0.09f
        sunCx = w * 0.78f
        sunCy = h * 0.18f

        sunGlowPaint.shader = RadialGradient(
            sunCx, sunCy, sunRadius * 2.6f,
            intArrayOf(
                Color.argb(220, 255, 245, 180),
                Color.argb(80, 255, 235, 140),
                Color.argb(0, 255, 235, 140)
            ),
            floatArrayOf(0.0f, 0.45f, 1.0f),
            Shader.TileMode.CLAMP
        )

        cloudCount = scaleParticles(3)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        val baseYs = floatArrayOf(0.22f, 0.30f, 0.18f, 0.26f, 0.14f)
        val baseScales = floatArrayOf(1.0f, 0.8f, 0.7f, 0.9f, 0.75f)
        val baseXs = floatArrayOf(0.10f, 0.55f, 0.82f, 0.35f, 0.68f)
        for (i in 0 until cloudCount) {
            val idx = i % baseYs.size
            cloudYs[i] = baseYs[idx]
            cloudScales[i] = baseScales[idx]
            cloudOffsets[i] = baseXs[idx] * w + (i / baseYs.size) * w * 0.12f
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        val drift = 0.02f * deltaMs
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += drift
            val maxX = width + 200f * cloudScales[i]
            if (cloudOffsets[i] > maxX) {
                cloudOffsets[i] = -200f * cloudScales[i]
            }
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        canvas.drawCircle(sunCx, sunCy, sunRadius * 2.6f, sunGlowPaint)
        canvas.drawCircle(sunCx, sunCy, sunRadius, sunPaint)

        for (i in 0 until cloudCount) {
            drawCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudScales[i])
        }
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val r = max(40f, width * 0.07f) * scale
        canvas.drawCircle(cx, cy, r, cloudPaint)
        canvas.drawCircle(cx + r * 0.8f, cy + r * 0.15f, r * 0.85f, cloudPaint)
        canvas.drawCircle(cx - r * 0.8f, cy + r * 0.2f, r * 0.75f, cloudPaint)
        canvas.drawCircle(cx + r * 0.2f, cy - r * 0.25f, r * 0.65f, cloudPaint)
    }
}
