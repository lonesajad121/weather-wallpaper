package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.sin
import kotlin.random.Random

class SnowRenderer(private val isDay: Boolean, context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = if (isDay) 220 else 200
    }

    private val rnd = Random(99L)
    private var flakeCount = 0
    private var flakeX = FloatArray(0)
    private var flakeY = FloatArray(0)
    private var flakeR = FloatArray(0)
    private var flakeSpeed = FloatArray(0)
    private var flakePhase = FloatArray(0)
    private var flakeSwayAmp = FloatArray(0)

    private var timeMs = 0L

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        val top = if (isDay) Color.parseColor("#B8C6D6") else Color.parseColor("#1A2230")
        val bottom = if (isDay) Color.parseColor("#E0E8F0") else Color.parseColor("#2C3648")
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)

        var base = scaleParticles(150)
        if (h > 2000) base = (base * 0.7f).toInt()
        flakeCount = base.coerceAtLeast(20)
        flakeX = FloatArray(flakeCount)
        flakeY = FloatArray(flakeCount)
        flakeR = FloatArray(flakeCount)
        flakeSpeed = FloatArray(flakeCount)
        flakePhase = FloatArray(flakeCount)
        flakeSwayAmp = FloatArray(flakeCount)

        for (i in 0 until flakeCount) {
            flakeX[i] = rnd.nextFloat() * w
            flakeY[i] = rnd.nextFloat() * h
            flakeR[i] = 1f + rnd.nextFloat() * 2f
            val sizeFactor = (flakeR[i] - 1f) / 2f // 0..1 (bigger => slower)
            flakeSpeed[i] = 0.10f - sizeFactor * 0.06f // 0.04..0.10 px/ms
            flakePhase[i] = rnd.nextFloat() * (Math.PI.toFloat() * 2f)
            flakeSwayAmp[i] = 6f + rnd.nextFloat() * 10f
        }
    }

    override fun update(deltaMs: Long) {
        if (width <= 0 || height <= 0) return
        timeMs += deltaMs
        val t = timeMs / 1000f
        for (i in 0 until flakeCount) {
            flakeY[i] += flakeSpeed[i] * deltaMs.toFloat()
            flakeX[i] += sin(t * 0.8f + flakePhase[i]) * (flakeSwayAmp[i] * deltaMs.toFloat() / 1000f)

            if (flakeY[i] - flakeR[i] > height) {
                flakeY[i] = -flakeR[i] - rnd.nextFloat() * 20f
                flakeX[i] = rnd.nextFloat() * width
            }
            if (flakeX[i] < -10f) flakeX[i] = width + 10f
            if (flakeX[i] > width + 10f) flakeX[i] = -10f
        }
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
        for (i in 0 until flakeCount) {
            canvas.drawCircle(flakeX[i], flakeY[i], flakeR[i], snowPaint)
        }
    }
}
