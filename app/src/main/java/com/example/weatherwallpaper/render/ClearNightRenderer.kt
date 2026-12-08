package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class ClearNightRenderer(context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F4F1D8")
    }
    private val moonGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val moonHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var starCount = 0
    private var starX = FloatArray(0)
    private var starY = FloatArray(0)
    private var starR = FloatArray(0)
    private var starPhase = FloatArray(0)

    private var cloudCount = 2
    private var cloudYs = FloatArray(0)
    private var cloudScales = FloatArray(0)
    private var cloudOffsets = FloatArray(0)
    private var cloudRadii = FloatArray(0)
    private var cloudShaders = Array<Shader?>(0) { null }

    private var moonCx = 0f
    private var moonCy = 0f
    private var moonRadius = 0f
    private var timeMs = 0L
    @Volatile private var parallaxOffsetPx = 0f
    private var sensorManager: SensorManager? = null
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val x = event?.values?.getOrNull(0) ?: return
            if (width <= 0) return
            val normalized = (x / 10f).coerceIn(-1f, 1f)
            parallaxOffsetPx = -normalized * width * 0.05f
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun onAttached(context: Context) {
        try {
            val mgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
            val sensor = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            sensorManager = mgr
            mgr.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_UI)
        } catch (_: Throwable) {
            // Optional sensor; ignore.
        }
    }

    override fun onSizeChanged(w: Int, h: Int) {
        width = w
        height = h
        if (w <= 0 || h <= 0) return

        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            Color.parseColor("#0B1B3A"),
            Color.parseColor("#1A2C5C"),
            Shader.TileMode.CLAMP
        )

        moonRadius = w * 0.08f
        moonCx = w * 0.76f
        moonCy = h * 0.2f
        moonGlowPaint.shader = RadialGradient(
            moonCx, moonCy, moonRadius * 3.2f,
            intArrayOf(
                Color.argb(160, 220, 230, 255),
                Color.argb(60, 180, 200, 255),
                Color.argb(0, 180, 200, 255)
            ),
            floatArrayOf(0.0f, 0.45f, 1.0f),
            Shader.TileMode.CLAMP
        )
        moonHaloPaint.shader = RadialGradient(
            moonCx, moonCy, moonRadius * 1.4f,
            intArrayOf(
                Color.argb(90, 245, 245, 255),
                Color.argb(0, 245, 245, 255)
            ),
            floatArrayOf(0.0f, 1.0f),
            Shader.TileMode.CLAMP
        )

        var count = scaleParticles(80)
        if (h > 2000) count = (count * 0.7f).toInt()
        starCount = count.coerceAtLeast(10)
        starX = FloatArray(starCount)
        starY = FloatArray(starCount)
        starR = FloatArray(starCount)
        starPhase = FloatArray(starCount)
        val rnd = Random(42)
        for (i in 0 until starCount) {
            starX[i] = rnd.nextFloat() * w
            starY[i] = rnd.nextFloat() * h * 0.75f
            starR[i] = 1f + rnd.nextFloat() * 2.2f
            starPhase[i] = rnd.nextFloat() * (Math.PI.toFloat() * 2f)
        }

        cloudCount = scaleParticles(2)
        cloudYs = FloatArray(cloudCount)
        cloudScales = FloatArray(cloudCount)
        cloudOffsets = FloatArray(cloudCount)
        cloudRadii = FloatArray(cloudCount)
        cloudShaders = Array(cloudCount) { null }
        val baseYs = floatArrayOf(0.28f, 0.20f, 0.34f)
        val baseScales = floatArrayOf(1.0f, 0.75f, 0.85f)
        val baseXs = floatArrayOf(0.15f, 0.7f, 0.45f)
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
                intArrayOf(Color.argb(90, 140, 155, 180), Color.argb(60, 90, 105, 130)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun update(deltaMs: Long) {
        timeMs += deltaMs
        if (width <= 0) return
        val drift = 0.008f * deltaMs.toFloat()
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

        val t = timeMs / 1000f
        val px = parallaxOffsetPx
        for (i in 0 until starCount) {
            val twinkle = (sin(t * 1.5f + starPhase[i]) + 1f) * 0.5f
            val alpha = (120 + 135 * twinkle).toInt().coerceIn(80, 255)
            starPaint.alpha = alpha
            canvas.drawCircle(starX[i] + px, starY[i], starR[i], starPaint)
        }

        // Moon glow + halo + core
        canvas.drawCircle(moonCx, moonCy, moonRadius * 3.2f, moonGlowPaint)
        canvas.drawCircle(moonCx, moonCy, moonRadius * 1.4f, moonHaloPaint)
        canvas.drawCircle(moonCx, moonCy, moonRadius, moonPaint)

        for (i in 0 until cloudCount) {
            cloudPaint.shader = cloudShaders[i]
            CloudShape.drawFluffyCloud(canvas, cloudOffsets[i], cloudYs[i] * height, cloudRadii[i], cloudPaint)
        }
    }

    override fun release() {
        try {
            sensorManager?.unregisterListener(sensorListener)
        } catch (_: Throwable) {
            // Ignore.
        }
        sensorManager = null
    }
}
