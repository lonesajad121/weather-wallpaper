package com.example.weatherwallpaper

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.weatherwallpaper.data.WeatherRepository
import com.example.weatherwallpaper.render.SceneMapper
import java.util.concurrent.TimeUnit

class PermissionActivity : Activity() {

    private lateinit var locationStatusText: TextView
    private lateinit var weatherStatusText: TextView
    private lateinit var updatedStatusText: TextView
    private lateinit var grantLocationButton: Button
    private lateinit var refreshWeatherButton: Button
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        val pad24 = (24 * density).toInt()
        val pad16 = (16 * density).toInt()
        val pad8 = (8 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad24, (32 * density).toInt(), pad24, pad24)
        }

        val title = TextView(this).apply {
            text = "Weather Wallpaper"
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val subtitle = TextView(this).apply {
            text = "Live wallpaper that changes with real weather and time of day."
            textSize = 14f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, pad8, 0, 0)
        }

        val spacer = Space(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (20 * density).toInt()
            )
        }

        val statusBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad16, pad16, pad16, pad16)
            setBackgroundColor(Color.parseColor("#F2F4F7"))
        }

        locationStatusText = TextView(this).apply { textSize = 14f }
        weatherStatusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }
        updatedStatusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }

        statusBox.addView(locationStatusText)
        statusBox.addView(weatherStatusText)
        statusBox.addView(updatedStatusText)

        grantLocationButton = makeButton("Grant Location") {
            requestLocationPermissions()
        }

        refreshWeatherButton = makeButton("Refresh Weather") {
            WeatherUpdateWorker.scheduleImmediate(this)
            refreshWeatherButton.isEnabled = false
            handler.postDelayed({ refreshWeatherButton.isEnabled = true }, 500)
            Toast.makeText(this, "Weather refresh scheduled", Toast.LENGTH_SHORT).show()
        }

        val setWallpaperButton = makeButton("Set as Live Wallpaper") {
            openWallpaperPicker()
        }

        val settingsButton = makeButton("Settings") {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(spacer)
        root.addView(statusBox, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(grantLocationButton, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(refreshWeatherButton, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(setWallpaperButton, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(settingsButton, fullWidthLayoutParams())

        val scroll = ScrollView(this).apply {
            addView(root)
        }
        setContentView(scroll)

        NotificationHelper.showSetupNotificationIfNeeded(this)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { onClick() }
        }
    }

    private fun fullWidthLayoutParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun spaceView(heightPx: Int): Space {
        return Space(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
    }

    private fun refreshStatus() {
        val granted = hasLocationPermission()
        grantLocationButton.visibility = if (granted) View.GONE else View.VISIBLE

        if (granted) {
            locationStatusText.text = "Location: ✓ Granted"
            locationStatusText.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            locationStatusText.text = "Location: ✗ Not granted"
            locationStatusText.setTextColor(Color.parseColor("#C62828"))
        }

        val weather = WeatherRepository.loadWeather(this)
        if (weather != null) {
            val scene = SceneMapper.map(weather, this)
            weatherStatusText.text =
                "Weather data: ${scene.name} / ${"%.1f".format(weather.temperatureC)}°C"

            val mins = TimeUnit.MILLISECONDS.toMinutes(
                (System.currentTimeMillis() - weather.lastUpdatedEpoch).coerceAtLeast(0L)
            )
            updatedStatusText.text = "Last updated: $mins minute${if (mins == 1L) "" else "s"} ago"
        } else {
            weatherStatusText.text = "Weather data: Not fetched yet"
            updatedStatusText.text = "Last updated: Never"
        }
    }

    private fun requestLocationPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(
            this,
            permissions.toTypedArray(),
            REQUEST_LOCATION_PERMISSIONS
        )
    }

    private fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    private fun openWallpaperPicker() {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            intent.putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, WeatherWallpaperService::class.java)
            )
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                "Please set wallpaper from Settings > Wallpaper",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Throwable) {
            Toast.makeText(
                this,
                "Please set wallpaper from Settings > Wallpaper",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_LOCATION_PERMISSIONS) {
            val granted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
            if (granted) {
                WeatherUpdateWorker.schedule(this)
                WeatherUpdateWorker.scheduleImmediate(this)
                refreshWeatherButton.isEnabled = true
            }
            refreshStatus()
        }
    }

    companion object {
        private const val REQUEST_LOCATION_PERMISSIONS = 1001
    }
}
