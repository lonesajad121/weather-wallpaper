package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class ThunderstormRenderer(context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8D4E8")
        strokeWidth = 2.2f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val flashPaint = Paint().apply { color = Color.WHITE; alpha = 0 }
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 220
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val rnd = Random(2024L)

    private var dropCount = 0
    private var dropX = FloatArray(0)
    private var dropY = FloatArray(0)
    private var dropSpeed = FloatArray(0)
    private var dropLength = FloatArray(0)
    private var dropAlpha = IntArray(0)

    private var cloudCount = 6
    private var cloudOffsets = FloatArray(0)
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudRadii = FloatArray(0)
    private var cloudShaders = Array<Shader?>(0) { null }

    private var timeMs = 0L
    private var nextFlashAtMs = 3000L
    private var flashSeqStartMs = -1L
    private var boltPts = FloatArray(24)
    private var boltSegCount = 0

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            Color.parseColor("#0A0F18"),
            Color.parseColor("#1A2030"),
            Shader.TileMode.CLAMP
        )

        var base = scaleParticles(150)
        if (h > 2000) base = (base * 0.7f).toInt()
        dropCount = base.coerceAtLeast(30)
        dropX = FloatArray(dropCount)
        dropY = FloatArray(dropCount)
        dropSpeed = FloatArray(dropCount)
        dropLength = FloatArray(dropCount)
        dropAlpha = IntArray(dropCount)

        for (i in 0 until dropCount) {
            dropX[i] = rnd.nextFloat() * w
            dropY[i] = rnd.nextFloat() * h
            dropSpeed[i] = 0.60f + rnd.nextFloat() * 0.35f
            dropLength[i] = 14f + rnd.nextFloat() * 18f
            dropAlpha[i] = 100 + rnd.nextInt(120)
        }

        cloudCount = scaleParticles(6)
        cloudOffsets = FloatArray(cloudCount)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }
        val startXs = floatArrayOf(0.05f, 0.22f, 0.42f, 0.60f, 0.78f, 0.93f, 0.12f, 0.52f, 0.86f)
        val ys = floatArrayOf(0.10f, 0.14f, 0.08f, 0.16f, 0.12f, 0.09f, 0.18f, 0.07f, 0.15f)
        val scales = floatArrayOf(1.3f, 1.0f, 1.4f, 0.95f, 1.1f, 1.05f, 1.0f, 1.2f, 0.9f)
        for (i in 0 until cloudCount) {
            val idx = i % startXs.size
            cloudOffsets[i] = startXs[idx] * w
            cloudYs[i] = ys[idx]
            cloudScales[i] = scales[idx]
            val r = max(45f, width * 0.085f) * cloudScales[i]
            cloudRadii[i] = r
            val cy = cloudYs[i] * h
            cloudShaders[i] = LinearGradient(
                0f, cy - r, 0f, cy + r,
                intArrayOf(Color.argb(200, 140, 150, 165), Color.argb(170, 90, 100, 120)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        nextFlashAtMs = 2000L + rnd.nextInt(3000).toLong()
        flashSeqStartMs = -1L
    }

    override fun update(deltaMs: Long) {
        if (width <= 0 || height <= 0) return
        timeMs += deltaMs

        for (i in 0 until dropCount) {
            dropY[i] += dropSpeed[i] * deltaMs.toFloat()
            dropX[i] += 0.10f * deltaMs.toFloat()
            if (dropY[i] - dropLength[i] > height || dropX[i] > width + 20f) {
                dropX[i] = rnd.nextFloat() * width
                dropY[i] = -rnd.nextFloat() * 60f
                dropSpeed[i] = 0.60f + rnd.nextFloat() * 0.35f
                dropLength[i] = 14f + rnd.nextFloat() * 18f
                dropAlpha[i] = 100 + rnd.nextInt(120)
            }
        }

        val drift = 0.01f * deltaMs.toFloat()
        for (i in 0 until cloudCount) {
            cloudOffsets[i] += drift
            val limit = width + 260f * cloudScales[i]
            if (cloudOffsets[i] > limit) cloudOffsets[i] = -260f * cloudScales[i]
        }

        if (flashSeqStartMs < 0 && timeMs >= nextFlashAtMs) {
            flashSeqStartMs = timeMs
            generateBolt()
            nextFlashAtMs = timeMs + 4000L + rnd.nextInt(4001).toLong()
        }
        if (flashSeqStartMs >= 0 && timeMs - flashSeqStartMs > 1600L) {
            flashSeqStartMs = -1L
            boltSegCount = 0
        }
    }

    private fun generateBolt() {
        val segments = 5
        boltSegCount = segments
        var x = width * (0.25f + rnd.nextFloat() * 0.5f)
        var y = height * 0.08f
        val endY = height * (0.35f + rnd.nextFloat() * 0.25f)
        val stepY = (endY - y) / segments
        var p = 0
        for (i in 0 until segments) {
            val nx = x + (rnd.nextFloat() - 0.5f) * width * 0.12f
            val ny = y + stepY
            boltPts[p++] = x
            boltPts[p++] = y
            boltPts[p++] = nx
            boltPts[p++] = ny
            x = nx
            y = ny
        }
    }

    private fun flashAlpha(): Int {
        if (flashSeqStartMs < 0) return 0
        val t = (timeMs - flashSeqStartMs).toInt()
        val a1 = pulseAlpha(t, 0, 150)
        val a2 = pulseAlpha(t, 180, 150)
        return max(a1, a2)
    }

    private fun pulseAlpha(t: Int, start: Int, duration: Int): Int {
        if (t < start || t > start + duration) return 0
        val half = duration / 2f
        val local = (t - start).toFloat()
        val v = if (local <= half) (local / half) * 200f else ((duration - local) / half) * 200f
        return v.toInt().coerceIn(0, 200)
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        for (i in 0 until cloudCount) {
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }

        for (i in 0 until dropCount) {
            val x = dropX[i]
            val y = dropY[i]
            val len = dropLength[i]
            rainPaint.alpha = dropAlpha[i]
            canvas.drawLine(x, y, x + len * 0.2f, y + len, rainPaint)
        }

        val alpha = flashAlpha()
        if (alpha > 0) {
            flashPaint.alpha = alpha
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), flashPaint)
            if (boltSegCount > 0) {
                boltPaint.alpha = min(255, alpha + 55)
                canvas.drawLines(boltPts, 0, boltSegCount * 4, boltPaint)
            }
        }
    }
}
