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
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8D4E8")
        strokeWidth = 2.2f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CFE7F5")
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val rnd = Random(1234L)

    private var dropCount = 0
    private var dropX = FloatArray(0)
    private var dropY = FloatArray(0)
    private var dropSpeed = FloatArray(0)
    private var dropLength = FloatArray(0)
    private var dropAlpha = IntArray(0)

    private var splashCount = 0
    private var splashX = FloatArray(0)
    private var splashY = FloatArray(0)
    private var splashLife = FloatArray(0)
    private var splashMaxLife = FloatArray(0)

    private var cloudCount = 6
    private var cloudOffsets = FloatArray(0)
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudRadii = FloatArray(0)
    private var cloudShaders = Array<Shader?>(0) { null }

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
        dropAlpha = IntArray(dropCount)

        for (i in 0 until dropCount) {
            resetDrop(i, randomY = true)
        }

        splashCount = (dropCount / 4).coerceAtLeast(12)
        splashX = FloatArray(splashCount)
        splashY = FloatArray(splashCount)
        splashLife = FloatArray(splashCount)
        splashMaxLife = FloatArray(splashCount)
        for (i in 0 until splashCount) {
            spawnSplash(i)
            splashLife[i] = 0f
        }

        cloudCount = scaleParticles(6)
        cloudOffsets = FloatArray(cloudCount)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }
        val startXs = floatArrayOf(0.05f, 0.22f, 0.42f, 0.60f, 0.78f, 0.93f, 0.12f, 0.52f, 0.86f)
        val ys = floatArrayOf(0.10f, 0.14f, 0.08f, 0.16f, 0.12f, 0.09f, 0.18f, 0.07f, 0.15f)
        val scales = floatArrayOf(1.2f, 1.0f, 1.3f, 0.9f, 1.1f, 1.0f, 0.95f, 1.15f, 0.85f)
        for (i in 0 until cloudCount) {
            val idx = i % startXs.size
            cloudOffsets[i] = startXs[idx] * w
            cloudYs[i] = ys[idx]
            cloudScales[i] = scales[idx]
            val r = max(45f, width * 0.085f) * cloudScales[i]
            cloudRadii[i] = r
            val cy = cloudYs[i] * h
            val topC = if (isDay) Color.argb(190, 190, 200, 215) else Color.argb(170, 120, 135, 155)
            val botC = if (isDay) Color.argb(170, 140, 155, 175) else Color.argb(150, 80, 95, 115)
            cloudShaders[i] = LinearGradient(0f, cy - r, 0f, cy + r, intArrayOf(topC, botC), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        }
    }

    private fun resetDrop(i: Int, randomY: Boolean) {
        dropX[i] = rnd.nextFloat() * width
        dropY[i] = if (randomY) rnd.nextFloat() * height else -rnd.nextFloat() * 60f
        dropSpeed[i] = 0.55f + rnd.nextFloat() * 0.30f // px/ms
        dropLength[i] = 14f + rnd.nextFloat() * 18f
        dropAlpha[i] = 90 + rnd.nextInt(120) // 90..209
    }

    private fun spawnSplash(i: Int) {
        splashX[i] = rnd.nextFloat() * width
        splashY[i] = height - rnd.nextFloat() * height * 0.08f
        splashMaxLife[i] = 180f + rnd.nextFloat() * 180f
        splashLife[i] = splashMaxLife[i]
    }

    override fun update(deltaMs: Long) {
        if (width <= 0 || height <= 0) return
        for (i in 0 until dropCount) {
            dropY[i] += dropSpeed[i] * deltaMs.toFloat()
            dropX[i] += 0.10f * deltaMs.toFloat()
            if (dropY[i] - dropLength[i] > height || dropX[i] > width + 20f) {
                // spawn a splash near bottom impact
                val si = i % splashCount
                splashX[si] = dropX[i].coerceIn(0f, width.toFloat())
                splashY[si] = height - rnd.nextFloat() * 8f
                splashLife[si] = splashMaxLife[si]

                dropX[i] = rnd.nextFloat() * width
                dropY[i] = -rnd.nextFloat() * 60f
                dropSpeed[i] = 0.55f + rnd.nextFloat() * 0.30f
                dropLength[i] = 14f + rnd.nextFloat() * 18f
                dropAlpha[i] = 90 + rnd.nextInt(120)
            }
        }

        for (i in 0 until splashCount) {
            if (splashLife[i] > 0f) {
                splashLife[i] -= deltaMs.toFloat()
                if (splashLife[i] < 0f) splashLife[i] = 0f
            } else if (rnd.nextFloat() < 0.01f) {
                spawnSplash(i)
            }
        }

        val drift = 0.01f * deltaMs.toFloat()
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
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }

        // Rain streaks with varying alpha
        for (i in 0 until dropCount) {
            val x = dropX[i]
            val y = dropY[i]
            val len = dropLength[i]
            rainPaint.alpha = dropAlpha[i]
            canvas.drawLine(x, y, x + len * 0.18f, y + len, rainPaint)
        }

        // Small splashes near bottom
        for (i in 0 until splashCount) {
            val life = splashLife[i]
            if (life <= 0f) continue
            val t = (life / splashMaxLife[i]).coerceIn(0f, 1f)
            splashPaint.alpha = (t * 120f).toInt().coerceIn(0, 120)
            val x = splashX[i]
            val y = splashY[i]
            canvas.drawLine(x - 4f, y, x - 8f, y - 3f, splashPaint)
            canvas.drawLine(x + 4f, y, x + 8f, y - 3f, splashPaint)
        }
    }
}
