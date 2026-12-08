package com.example.weatherwallpaper

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Space
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    private var suppressSwitchCallbacks = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        val pad24 = (24 * density).toInt()
        val pad16 = (16 * density).toInt()
        val pad12 = (12 * density).toInt()
        val pad8 = (8 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad24, pad24, pad24, pad24)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val backArrow = TextView(this).apply {
            text = "←"
            textSize = 22f
            setPadding(0, 0, pad16, 0)
            setOnClickListener { finish() }
        }

        val header = TextView(this).apply {
            text = "Settings"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
        }

        headerRow.addView(backArrow)
        headerRow.addView(header)

        val forceDaySwitch = Switch(this).apply {
            text = "Force day mode"
            isChecked = SettingsPrefs.isForceDay(this@SettingsActivity)
        }

        val forceNightSwitch = Switch(this).apply {
            text = "Force night mode"
            isChecked = SettingsPrefs.isForceNight(this@SettingsActivity)
        }

        forceDaySwitch.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            SettingsPrefs.setForceDay(this, isChecked)
            if (isChecked) {
                suppressSwitchCallbacks = true
                forceNightSwitch.isChecked = false
                suppressSwitchCallbacks = false
            }
            sendSceneRefreshBroadcast()
        }

        forceNightSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            SettingsPrefs.setForceNight(this, isChecked)
            if (isChecked) {
                suppressSwitchCallbacks = true
                forceDaySwitch.isChecked = false
                suppressSwitchCallbacks = false
            }
            sendSceneRefreshBroadcast()
        }

        val intensityLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }

        val intensitySeek = SeekBar(this).apply {
            max = 2
            progress = SettingsPrefs.getAnimIntensity(this@SettingsActivity)
        }

        fun updateIntensityLabel(value: Int) {
            val name = when (value) {
                0 -> "Low"
                2 -> "High"
                else -> "Normal"
            }
            intensityLabel.text = "Animation intensity: $name"
        }
        updateIntensityLabel(intensitySeek.progress)

        intensitySeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateIntensityLabel(progress)
                if (fromUser) {
                    SettingsPrefs.setAnimIntensity(this@SettingsActivity, progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        val wallpaperButton = makeButton("Open system wallpaper picker") {
            openWallpaperPicker()
        }

        val clearCacheButton = makeButton("Clear cached weather") {
            SettingsPrefs.clearWeatherCache(this)
            Toast.makeText(this, "Cached weather cleared", Toast.LENGTH_SHORT).show()
        }

        root.addView(headerRow)
        root.addView(spaceView(pad16))
        root.addView(forceDaySwitch, fullWidthLayoutParams())
        root.addView(spaceView(pad12))
        root.addView(forceNightSwitch, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(intensityLabel, fullWidthLayoutParams())
        root.addView(spaceView(pad8))
        root.addView(intensitySeek, fullWidthLayoutParams())
        root.addView(spaceView(pad24))
        root.addView(wallpaperButton, fullWidthLayoutParams())
        root.addView(spaceView(pad16))
        root.addView(clearCacheButton, fullWidthLayoutParams())

        val scroll = ScrollView(this).apply {
            addView(root)
        }
        setContentView(scroll)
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

    private fun sendSceneRefreshBroadcast() {
        val intent = Intent(ACTION_SCENE_REFRESH).apply {
            setPackage(packageName)
        }
        sendBroadcast(intent)
    }

    companion object {
        const val ACTION_SCENE_REFRESH = "com.example.weatherwallpaper.SCENE_REFRESH"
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
}
