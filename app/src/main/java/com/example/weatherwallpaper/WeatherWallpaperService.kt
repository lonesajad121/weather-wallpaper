package com.example.weatherwallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import com.example.weatherwallpaper.data.WeatherRepository
import com.example.weatherwallpaper.render.BaseRenderer
import com.example.weatherwallpaper.render.RendererFactory
import com.example.weatherwallpaper.render.SceneMapper
import com.example.weatherwallpaper.render.SceneType

class WeatherWallpaperService : WallpaperService() {

    companion object {
        private const val SHOW_DEBUG_TEXT = false
        private const val FRAME_DELAY_MS = 16L
        private const val SCENE_CHECK_INTERVAL_MS = 60_000L
        private const val MAX_DELTA_MS = 50L
    }

    override fun onCreate() {
        super.onCreate()
        WeatherUpdateWorker.schedule(this)
        WeatherUpdateWorker.scheduleImmediate(this)
    }

    override fun onCreateEngine(): Engine = WeatherEngine()

    inner class WeatherEngine : Engine() {

        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var renderer: BaseRenderer? = null
        private var currentScene: SceneType = SceneType.CLEAR_DAY
        private var lastWidth = 0
        private var lastHeight = 0
        private var lastFrameTimeMs = 0L
        private var lastSceneCheckMs = 0L
        private var sceneRefreshReceiverRegistered = false

        private val sceneRefreshReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == SettingsActivity.ACTION_SCENE_REFRESH) {
                    refreshSceneFromRepo()
                }
            }
        }

        private val debugBgPaint = Paint().apply {
            color = Color.argb(160, 0, 0, 0)
        }
        private val debugTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                if (!visible) return

                val now = SystemClock.elapsedRealtime()
                val deltaMs = if (lastFrameTimeMs == 0L) {
                    FRAME_DELAY_MS
                } else {
                    (now - lastFrameTimeMs).coerceAtMost(MAX_DELTA_MS)
                }
                lastFrameTimeMs = now

                if (now - lastSceneCheckMs >= SCENE_CHECK_INTERVAL_MS) {
                    lastSceneCheckMs = now
                    refreshSceneFromRepo()
                }

                val currentRenderer = renderer
                if (currentRenderer != null) {
                    try {
                        currentRenderer.update(deltaMs)
                        drawFrame(currentRenderer)
                    } catch (_: Throwable) {
                        drawFallbackBlue()
                    }
                } else {
                    drawFallbackBlue()
                }

                if (visible) {
                    handler.postDelayed(this, FRAME_DELAY_MS)
                }
            }
        }

        fun refreshSceneFromRepo() {
            val weather = WeatherRepository.loadWeather(this@WeatherWallpaperService)
            val newScene = SceneMapper.map(weather, this@WeatherWallpaperService)
            if (newScene != currentScene || renderer == null) {
                currentScene = newScene
                replaceRenderer(newScene)
            }
        }

        private fun replaceRenderer(scene: SceneType) {
            val old = renderer
            val newRenderer = try {
                RendererFactory.create(scene, this@WeatherWallpaperService)
            } catch (_: Throwable) {
                null
            }
            renderer = newRenderer
            if (newRenderer != null) {
                try {
                    newRenderer.onAttached(this@WeatherWallpaperService)
                } catch (_: Throwable) {
                    // Ignore optional sensor/setup failures.
                }
            }
            if (newRenderer != null && lastWidth > 0 && lastHeight > 0) {
                try {
                    newRenderer.onSizeChanged(lastWidth, lastHeight)
                } catch (_: Throwable) {
                    renderer = null
                }
            }
            try {
                old?.release()
            } catch (_: Throwable) {
                // Ignore renderer cleanup errors.
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                registerSceneRefreshReceiver()
                if (WeatherRepository.isStale(this@WeatherWallpaperService)) {
                    WeatherUpdateWorker.scheduleImmediate(this@WeatherWallpaperService)
                }
                refreshSceneFromRepo()
                lastSceneCheckMs = SystemClock.elapsedRealtime()
                startLoop()
            } else {
                stopLoop()
                unregisterSceneRefreshReceiver()
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            lastWidth = width
            lastHeight = height

            val weather = WeatherRepository.loadWeather(this@WeatherWallpaperService)
            val newScene = SceneMapper.map(weather, this@WeatherWallpaperService)
            if (renderer == null || newScene != currentScene) {
                currentScene = newScene
                replaceRenderer(newScene)
            } else {
                try {
                    renderer?.onSizeChanged(width, height)
                } catch (_: Throwable) {
                    // Keep existing renderer; draw fallback will catch render issues.
                }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            stopLoop()
            unregisterSceneRefreshReceiver()
            try {
                renderer?.release()
            } catch (_: Throwable) {
                // Ignore renderer cleanup errors.
            }
            renderer = null
        }

        private fun registerSceneRefreshReceiver() {
            if (sceneRefreshReceiverRegistered) return
            val filter = IntentFilter(SettingsActivity.ACTION_SCENE_REFRESH)
            try {
                ContextCompat.registerReceiver(
                    this@WeatherWallpaperService,
                    sceneRefreshReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                sceneRefreshReceiverRegistered = true
            } catch (_: Throwable) {
                // Ignore receiver registration failures.
            }
        }

        private fun unregisterSceneRefreshReceiver() {
            if (!sceneRefreshReceiverRegistered) return
            try {
                unregisterReceiver(sceneRefreshReceiver)
            } catch (_: Throwable) {
                // Ignore receiver unregistration failures.
            } finally {
                sceneRefreshReceiverRegistered = false
            }
        }

        private fun startLoop() {
            handler.removeCallbacks(drawRunnable)
            lastFrameTimeMs = 0L
            handler.post(drawRunnable)
        }

        private fun stopLoop() {
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame(currentRenderer: BaseRenderer) {
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    currentRenderer.draw(canvas)
                    if (SHOW_DEBUG_TEXT) {
                        drawDebugOverlay(canvas)
                    }
                }
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (_: Throwable) {
                        // Surface may have been abandoned.
                    }
                }
            }
        }

        private fun drawFallbackBlue() {
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    canvas.drawColor(Color.BLUE)
                }
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (_: Throwable) {
                        // Ignore unlock errors on destroyed surface.
                    }
                }
            }
        }

        private fun drawDebugOverlay(canvas: Canvas) {
            val weather = WeatherRepository.loadWeather(this@WeatherWallpaperService)
            val line1 = "Scene: ${currentScene.name}"
            val line2 = "WMO: ${weather?.weatherCode ?: "null"} day=${weather?.isDay ?: "null"}"
            canvas.drawRect(10f, 10f, 560f, 110f, debugBgPaint)
            canvas.drawText(line1, 20f, 50f, debugTextPaint)
            canvas.drawText(line2, 20f, 95f, debugTextPaint)
        }
    }
}
