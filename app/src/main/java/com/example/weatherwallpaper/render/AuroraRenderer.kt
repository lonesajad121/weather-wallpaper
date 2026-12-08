package com.example.weatherwallpaper.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class AuroraRenderer(context: Context) : BaseRenderer(context) {

    private val skyPaint = Paint()
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val bandPaint1 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bandPaint2 = Paint(Paint.ANTI_ALIAS_FLAG)

    private var starCount = 0
    private var starX = FloatArray(0)
    private var starY = FloatArray(0)
    private var starR = FloatArray(0)
    private var starPhase = FloatArray(0)

    private var band1X = 0f
    private var band2X = 0f
    private var band1W = 0f
    private var band2W = 0f

    private var timeMs = 0L
    @Volatile private var parallaxOffsetPx = 0f

    private var sensorManager: SensorManager? = null
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val x = event?.values?.getOrNull(0) ?: return
            val w = width
            if (w <= 0) return
            // Small horizontal offset (±5% of width) based on tilt.
            val normalized = (x / 10f).coerceIn(-1f, 1f)
            parallaxOffsetPx = -normalized * w * 0.05f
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
            Color.parseColor("#050B18"),
            Color.parseColor("#10233D"),
            Shader.TileMode.CLAMP
        )

        var count = scaleParticles(90)
        if (h > 2000) count = (count * 0.7f).toInt()
        starCount = count.coerceAtLeast(20)
        starX = FloatArray(starCount)
        starY = FloatArray(starCount)
        starR = FloatArray(starCount)
        starPhase = FloatArray(starCount)
        val rnd = Random(77L)
        for (i in 0 until starCount) {
            starX[i] = rnd.nextFloat() * w
            starY[i] = rnd.nextFloat() * h * 0.8f
            starR[i] = 1f + rnd.nextFloat() * 2.2f
            starPhase[i] = rnd.nextFloat() * (Math.PI.toFloat() * 2f)
        }

        band1W = w * 0.22f
        band2W = w * 0.18f
        band1X = w * 0.28f
        band2X = w * 0.62f

        bandPaint1.shader = LinearGradient(
            0f, h * 0.05f, 0f, h * 0.65f,
            intArrayOf(
                Color.argb(0, 127, 255, 170),
                Color.argb(120, 127, 255, 170),
                Color.argb(30, 127, 255, 170),
                Color.argb(0, 127, 255, 170)
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )

        bandPaint2.shader = LinearGradient(
            0f, h * 0.08f, 0f, h * 0.7f,
            intArrayOf(
                Color.argb(0, 181, 126, 220),
                Color.argb(110, 181, 126, 220),
                Color.argb(25, 181, 126, 220),
                Color.argb(0, 181, 126, 220)
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun update(deltaMs: Long) {
        timeMs += deltaMs
        if (width <= 0) return
        val t = timeMs / 1000f
        band1X += 0.01f * deltaMs.toFloat() + sin(t * 0.4f) * 0.05f
        band2X -= 0.008f * deltaMs.toFloat() + sin(t * 0.35f + 1f) * 0.04f

        val maxX = width + band1W
        if (band1X > maxX) band1X = -band1W
        if (band1X < -band1W) band1X = maxX
        if (band2X > width + band2W) band2X = -band2W
        if (band2X < -band2W) band2X = width + band2W
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        val px = parallaxOffsetPx
        val t = timeMs / 1000f
        for (i in 0 until starCount) {
            val twinkle = (sin(t * 1.5f + starPhase[i]) + 1f) * 0.5f
            val alpha = (100 + 130 * twinkle).toInt().coerceIn(70, 255)
            starPaint.alpha = alpha
            canvas.drawCircle(starX[i] + px, starY[i], starR[i], starPaint)
        }

        // Aurora bands (vertical shimmering bands drifting horizontally)
        canvas.drawRect(band1X, 0f, band1X + band1W, height * 0.7f, bandPaint1)
        canvas.drawRect(band2X, 0f, band2X + band2W, height * 0.75f, bandPaint2)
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
