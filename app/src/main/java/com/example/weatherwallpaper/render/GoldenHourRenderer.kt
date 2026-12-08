package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.max

class GoldenHourRenderer(context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD38A")
    }
    private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFE6C7")
        alpha = 150
    }

    private var cloudCount = 2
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

        val (top, bottom) = pickGradient()
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            Color.parseColor(top),
            Color.parseColor(bottom),
            Shader.TileMode.CLAMP
        )

        sunRadius = w * 0.13f
        sunCx = w * 0.72f
        sunCy = h * 0.72f

        sunGlowPaint.shader = RadialGradient(
            sunCx, sunCy, sunRadius * 3.2f,
            intArrayOf(
                Color.argb(240, 255, 190, 110),
                Color.argb(120, 255, 140, 80),
                Color.argb(0, 255, 140, 80)
            ),
            floatArrayOf(0.0f, 0.45f, 1.0f),
            Shader.TileMode.CLAMP
        )

        cloudCount = scaleParticles(2)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        val baseYs = floatArrayOf(0.42f, 0.52f, 0.36f)
        val baseScales = floatArrayOf(1.0f, 0.8f, 0.9f)
        val baseXs = floatArrayOf(0.18f, 0.62f, 0.42f)
        for (i in 0 until cloudCount) {
            val idx = i % baseYs.size
            cloudYs[i] = baseYs[idx]
            cloudScales[i] = baseScales[idx]
            cloudOffsets[i] = baseXs[idx] * w
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        val drift = 0.01f * deltaMs
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += drift
            val maxX = width + 220f * cloudScales[i]
            if (cloudOffsets[i] > maxX) {
                cloudOffsets[i] = -220f * cloudScales[i]
            }
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        canvas.drawCircle(sunCx, sunCy, sunRadius * 3.2f, sunGlowPaint)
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

    private fun pickGradient(): Pair<String, String> {
        val repo = com.example.weatherwallpaper.data.WeatherRepository
        val weather = context?.let { repo.loadWeather(it) } ?: return "#F9A26C" to "#FFDDA8"
        val nowSec = System.currentTimeMillis() / 1000L
        val sunrise = normalizeEpochSeconds(weather.sunriseEpoch)
        val sunset = normalizeEpochSeconds(weather.sunsetEpoch)
        val sunriseDist = if (sunrise > 0) kotlin.math.abs(nowSec - sunrise) else Long.MAX_VALUE
        val sunsetDist = if (sunset > 0) kotlin.math.abs(nowSec - sunset) else Long.MAX_VALUE
        return if (sunriseDist <= sunsetDist) {
            "#F9A26C" to "#FFDDA8"
        } else {
            "#E86A5A" to "#F5B971"
        }
    }

    private fun normalizeEpochSeconds(value: Long): Long {
        if (value <= 0L) return 0L
        return if (value > 10_000_000_000L) value / 1000L else value
    }
}
