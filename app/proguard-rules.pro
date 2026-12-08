# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

-keep class com.example.weatherwallpaper.WeatherWallpaperService { *; }
-keep class com.example.weatherwallpaper.WeatherWidgetProvider { *; }
-keep class com.example.weatherwallpaper.render.** { *; }
