package com.example.weatherwallpaper.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * Shared helper for drawing fluffy cloud shapes.
 * Uses a preallocated Path to avoid allocations during draw().
 */
object CloudShape {
    private val path = Path()

    fun drawFluffyCloud(canvas: Canvas, x: Float, y: Float, scale: Float, paint: Paint) {
        val r = scale
        path.reset()
        // Fluffy cloud silhouette built from overlapping circles.
        path.addCircle(x - r * 0.70f, y + r * 0.18f, r * 0.52f, Path.Direction.CW)
        path.addCircle(x - r * 0.20f, y - r * 0.08f, r * 0.68f, Path.Direction.CW)
        path.addCircle(x + r * 0.35f, y - r * 0.18f, r * 0.58f, Path.Direction.CW)
        path.addCircle(x + r * 0.85f, y + r * 0.12f, r * 0.48f, Path.Direction.CW)
        path.addCircle(x + r * 0.15f, y + r * 0.24f, r * 0.66f, Path.Direction.CW)
        path.addCircle(x - r * 0.45f, y + r * 0.30f, r * 0.44f, Path.Direction.CW)
        canvas.drawPath(path, paint)
    }
}
