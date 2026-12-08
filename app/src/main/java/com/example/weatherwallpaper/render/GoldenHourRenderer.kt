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
    private val sunCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFE6A0")
    }
    private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sunHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private var cloudCount = 2
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudOffsets = FloatArray(0)
    private var cloudRadii = FloatArray(0)
    private var cloudShaders = Array<Shader?>(0) { null }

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
            intArrayOf(
                Color.parseColor(top),
                Color.parseColor(bottom),
                Color.parseColor("#3A1C5A")
            ),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )

        sunRadius = w * 0.13f
        sunCx = w * 0.72f
        sunCy = h * 0.72f

        sunGlowPaint.shader = RadialGradient(
            sunCx, sunCy, sunRadius * 3.8f,
            intArrayOf(
                Color.argb(255, 255, 235, 170),
                Color.argb(200, 255, 170, 90),
                Color.argb(100, 255, 110, 70),
                Color.argb(0, 160, 60, 120)
            ),
            floatArrayOf(0.0f, 0.22f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sunHaloPaint.shader = RadialGradient(
            sunCx, sunCy, sunRadius * 1.6f,
            intArrayOf(
                Color.argb(220, 255, 245, 220),
                Color.argb(0, 255, 245, 220)
            ),
            floatArrayOf(0.0f, 1.0f),
            Shader.TileMode.CLAMP
        )

        cloudCount = scaleParticles(2)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }
        val baseYs = floatArrayOf(0.42f, 0.52f, 0.36f)
        val baseScales = floatArrayOf(1.0f, 0.8f, 0.9f)
        val baseXs = floatArrayOf(0.18f, 0.62f, 0.42f)
        for (i in 0 until cloudCount) {
            val idx = i % baseYs.size
            cloudYs[i] = baseYs[idx]
            cloudScales[i] = baseScales[idx]
            cloudOffsets[i] = baseXs[idx] * w
            val r = max(40f, width * 0.075f) * cloudScales[i]
            cloudRadii[i] = r
            val cy = cloudYs[i] * h
            cloudShaders[i] = LinearGradient(
                0f, cy - r, 0f, cy + r,
                intArrayOf(Color.argb(190, 255, 220, 190), Color.argb(150, 255, 160, 130)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        val drift = 0.01f * deltaMs.toFloat()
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

        canvas.drawCircle(sunCx, sunCy, sunRadius * 3.8f, sunGlowPaint)
        canvas.drawCircle(sunCx, sunCy, sunRadius * 1.6f, sunHaloPaint)
        canvas.drawCircle(sunCx, sunCy, sunRadius, sunCorePaint)

        for (i in 0 until cloudCount) {
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }
    }

    private fun pickGradient(): Pair<String, String> {
        val repo = com.example.weatherwallpaper.data.WeatherRepository
        val weather = context?.let { repo.loadWeather(it) } ?: return "#FF8A3D" to "#D94F7A"
        val nowSec = System.currentTimeMillis() / 1000L
        val sunrise = normalizeEpochSeconds(weather.sunriseEpoch)
        val sunset = normalizeEpochSeconds(weather.sunsetEpoch)
        val sunriseDist = if (sunrise > 0) kotlin.math.abs(nowSec - sunrise) else Long.MAX_VALUE
        val sunsetDist = if (sunset > 0) kotlin.math.abs(nowSec - sunset) else Long.MAX_VALUE
        return if (sunriseDist <= sunsetDist) {
            "#FFB35C" to "#D65A9A" // sunrise: warm orange to magenta/purple
        } else {
            "#FF6A3D" to "#7A2E8E" // sunset: deep orange to purple
        }
    }

    private fun normalizeEpochSeconds(value: Long): Long {
        if (value <= 0L) return 0L
        return if (value > 10_000_000_000L) value / 1000L else value
    }
}
