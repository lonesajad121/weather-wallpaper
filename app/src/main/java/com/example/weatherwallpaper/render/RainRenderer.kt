package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.max
import kotlin.random.Random

class RainRenderer(private val isDay: Boolean, context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDay) Color.parseColor("#AAB6C4") else Color.parseColor("#6A7688")
        alpha = 140
    }
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8D4E8")
        alpha = 180
        strokeWidth = 2f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val rnd = Random(1234L)

    private var dropCount = 0
    private var dropX = FloatArray(0)
    private var dropY = FloatArray(0)
    private var dropSpeed = FloatArray(0)
    private var dropLength = FloatArray(0)
    private var linePts = FloatArray(0)

    private var cloudCount = 6
    private var cloudOffsets = FloatArray(0)
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        val top = if (isDay) Color.parseColor("#3D4A5C") else Color.parseColor("#121A26")
        val bottom = if (isDay) Color.parseColor("#6E7E95") else Color.parseColor("#263447")
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)

        var base = scaleParticles(120)
        if (h > 2000) base = (base * 0.7f).toInt()
        dropCount = base.coerceAtLeast(20)
        dropX = FloatArray(dropCount)
        dropY = FloatArray(dropCount)
        dropSpeed = FloatArray(dropCount)
        dropLength = FloatArray(dropCount)
        linePts = FloatArray(dropCount * 4)

        for (i in 0 until dropCount) {
            resetDrop(i, randomY = true)
        }

        cloudCount = scaleParticles(6)
        cloudOffsets = FloatArray(cloudCount)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        val startXs = floatArrayOf(0.05f, 0.22f, 0.42f, 0.60f, 0.78f, 0.93f, 0.12f, 0.52f, 0.86f)
        val ys = floatArrayOf(0.10f, 0.14f, 0.08f, 0.16f, 0.12f, 0.09f, 0.18f, 0.07f, 0.15f)
        val scales = floatArrayOf(1.2f, 1.0f, 1.3f, 0.9f, 1.1f, 1.0f, 0.95f, 1.15f, 0.85f)
        for (i in 0 until cloudCount) {
            val idx = i % startXs.size
            cloudOffsets[i] = startXs[idx] * w
            cloudYs[i] = ys[idx]
            cloudScales[i] = scales[idx]
        }
    }

    private fun resetDrop(i: Int, randomY: Boolean) {
        dropX[i] = rnd.nextFloat() * width
        dropY[i] = if (randomY) rnd.nextFloat() * height else -rnd.nextFloat() * 60f
        dropSpeed[i] = 0.55f + rnd.nextFloat() * 0.25f // px/ms
        dropLength[i] = 12f + rnd.nextFloat() * 14f
    }

    override fun update(deltaMs: Long) {
        if (width <= 0 || height <= 0) return
        for (i in 0 until dropCount) {
            dropY[i] += dropSpeed[i] * deltaMs
            dropX[i] += 0.08f * deltaMs
            if (dropY[i] - dropLength[i] > height || dropX[i] > width + 20f) {
                dropX[i] = rnd.nextFloat() * width
                dropY[i] = -rnd.nextFloat() * 60f
                dropSpeed[i] = 0.55f + rnd.nextFloat() * 0.25f
                dropLength[i] = 12f + rnd.nextFloat() * 14f
            }
        }

        val drift = 0.01f * deltaMs
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += drift
            val limit = width + 240f * cloudScales[i]
            if (cloudOffsets[i] > limit) cloudOffsets[i] = -240f * cloudScales[i]
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        for (i in 0 until cloudCount) {
            drawCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudScales[i])
        }

        var p = 0
        for (i in 0 until dropCount) {
            val x = dropX[i]
            val y = dropY[i]
            val len = dropLength[i]
            linePts[p++] = x
            linePts[p++] = y
            linePts[p++] = x + len * 0.2f
            linePts[p++] = y + len
        }
        canvas.drawLines(linePts, rainPaint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val r = max(45f, width * 0.08f) * scale
        canvas.drawCircle(cx, cy, r, cloudPaint)
        canvas.drawCircle(cx + r * 0.9f, cy + r * 0.1f, r * 0.85f, cloudPaint)
        canvas.drawCircle(cx - r * 0.85f, cy + r * 0.18f, r * 0.8f, cloudPaint)
        canvas.drawCircle(cx + r * 0.25f, cy - r * 0.28f, r * 0.7f, cloudPaint)
    }
}
