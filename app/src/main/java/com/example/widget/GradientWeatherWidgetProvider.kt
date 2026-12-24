package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.CachedWeatherSnapshot
import com.example.data.WeatherPreferences
import com.example.data.WeatherRepository
import com.example.data.WmoWeatherHelper
import com.example.util.WeatherBitmapRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact 3x2 Gradient Weather AppWidget compatible with the Android Auto
 * dashboard widget carousel.
 */
class GradientWeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Paint cached snapshot immediately for zero-lag display
        val prefs = WeatherPreferences(context)
        val cached = prefs.getSnapshot()
        appWidgetIds.forEach { id ->
            updateSingleWidget(context, appWidgetManager, id, cached)
        }

        // Refresh live data asynchronously
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = WeatherRepository(prefs)
                val city = repo.resolveInitialCity(forceIpDetection = false)
                val forecast = repo.fetchForecast(city)
                prefs.saveSnapshot(forecast)
                val fresh = prefs.getSnapshot()
                appWidgetIds.forEach { id ->
                    updateSingleWidget(context, appWidgetManager, id, fresh)
                }
            } catch (_: Exception) {
                // Keep cached snapshot visible on failure
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WEATHER) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GradientWeatherWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WEATHER = "com.example.widget.ACTION_REFRESH_WEATHER"

        fun notifyAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GradientWeatherWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val cached = WeatherPreferences(context).getSnapshot()
            ids.forEach { id ->
                updateSingleWidget(context, manager, id, cached)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: CachedWeatherSnapshot?
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_gradient_weather)

            val weatherCode = snapshot?.weatherCode ?: 0
            val isDay = snapshot?.isDay ?: true

            val bgBitmap = WeatherBitmapRenderer.renderWidgetBackground(
                widthPx = 560,
                heightPx = 320,
                weatherCode = weatherCode,
                isDay = isDay,
                cornerRadiusPx = 42f
            )
            val iconBitmap = WeatherBitmapRenderer.renderWeatherIcon(
                sizePx = 148,
                weatherCode = weatherCode,
                isDay = isDay
            )
            views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)
            views.setImageViewBitmap(R.id.widget_icon, iconBitmap)

            if (snapshot != null) {
                views.setTextViewText(R.id.widget_city, snapshot.cityName)
                views.setTextViewText(R.id.widget_temp, "${snapshot.temperature.roundToInt()}°")
                views.setTextViewText(
                    R.id.widget_condition,
                    WmoWeatherHelper.descriptionFr(snapshot.weatherCode, snapshot.isDay)
                )
                val rainSuffix = if (snapshot.rainProbability > 0) "  ·  ${snapshot.rainProbability}% pluie" else ""
                views.setTextViewText(
                    R.id.widget_minmax,
                    "↓ ${snapshot.minTemp.roundToInt()}°  ↑ ${snapshot.maxTemp.roundToInt()}°$rainSuffix"
                )
                val timeStr = SimpleDateFormat("HH:mm", Locale.FRENCH)
                    .format(Date(snapshot.fetchedAtMillis))
                views.setTextViewText(R.id.widget_meta, timeStr)
            } else {
                views.setTextViewText(R.id.widget_city, "Rabat")
                views.setTextViewText(R.id.widget_temp, "--°")
                views.setTextViewText(R.id.widget_condition, "Touchez pour actualiser")
                views.setTextViewText(R.id.widget_minmax, "↓ --°  ↑ --°")
                views.setTextViewText(R.id.widget_meta, "")
            }

            // Root click opens main app
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPending = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPending)

            // Refresh icon triggers immediate widget refresh
            val refreshIntent = Intent(context, GradientWeatherWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WEATHER
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                appWidgetId + 1000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
