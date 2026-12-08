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
    private val sunCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF7B2")
    }
    private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sunHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var cloudCount = 3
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
            sunCx, sunCy, sunRadius * 3.6f,
            intArrayOf(
                Color.argb(255, 255, 250, 210),
                Color.argb(180, 255, 235, 140),
                Color.argb(70, 255, 210, 90),
                Color.argb(0, 255, 200, 80)
            ),
            floatArrayOf(0.0f, 0.25f, 0.55f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sunHaloPaint.shader = RadialGradient(
            sunCx, sunCy, sunRadius * 1.5f,
            intArrayOf(
                Color.argb(220, 255, 255, 240),
                Color.argb(0, 255, 255, 240)
            ),
            floatArrayOf(0.0f, 1.0f),
            Shader.TileMode.CLAMP
        )

        cloudCount = scaleParticles(3)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }
        val baseYs = floatArrayOf(0.22f, 0.30f, 0.18f, 0.26f, 0.14f)
        val baseScales = floatArrayOf(1.0f, 0.8f, 0.7f, 0.9f, 0.75f)
        val baseXs = floatArrayOf(0.10f, 0.55f, 0.82f, 0.35f, 0.68f)
        for (i in 0 until cloudCount) {
            val idx = i % baseYs.size
            cloudYs[i] = baseYs[idx]
            cloudScales[i] = baseScales[idx]
            cloudOffsets[i] = baseXs[idx] * w + (i / baseYs.size) * w * 0.12f
            val r = max(40f, width * 0.075f) * cloudScales[i]
            cloudRadii[i] = r
            val cy = cloudYs[i] * h
            cloudShaders[i] = LinearGradient(
                0f, cy - r, 0f, cy + r,
                intArrayOf(Color.argb(235, 255, 255, 255), Color.argb(210, 225, 235, 245)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0) return
        val drift = 0.02f * deltaMs.toFloat()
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

        // Sun glow layers
        canvas.drawCircle(sunCx, sunCy, sunRadius * 3.6f, sunGlowPaint)
        canvas.drawCircle(sunCx, sunCy, sunRadius * 1.5f, sunHaloPaint)
        canvas.drawCircle(sunCx, sunCy, sunRadius, sunCorePaint)

        for (i in 0 until cloudCount) {
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }
    }
}
