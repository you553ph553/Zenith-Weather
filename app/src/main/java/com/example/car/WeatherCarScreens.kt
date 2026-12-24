package com.example.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.data.WeatherForecast
import com.example.data.WeatherPreferences
import com.example.data.WeatherRepository
import com.example.data.WmoWeatherHelper
import com.example.util.WeatherBitmapRenderer
import com.example.widget.GradientWeatherWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Primary distraction-safe Android Auto full-screen weather dashboard template.
 * Uses vibrant Gradient Weather-inspired CarIcon badges and concise French metrics.
 */
class WeatherDashboardCarScreen(carContext: CarContext) : Screen(carContext) {

    private val prefs = WeatherPreferences(carContext)
    private val repository = WeatherRepository(prefs)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var forecast: WeatherForecast? = null
    private var isLoading: Boolean = true
    private var errorText: String? = null

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                loadWeather()
                startAutoRefresh()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                scope.cancel()
            }
        })
    }

    private fun startAutoRefresh() {
        scope.launch {
            while (isActive) {
                delay(30L * 60L * 1000L)
                loadWeather()
            }
        }
    }

    private fun loadWeather() {
        isLoading = forecast == null
        errorText = null
        invalidate()
        scope.launch {
            runCatching {
                val city = repository.resolveInitialCity(forceIpDetection = false)
                repository.fetchForecast(city)
            }.onSuccess { result ->
                forecast = result
                prefs.saveSnapshot(result)
                GradientWeatherWidgetProvider.notifyAllWidgets(carContext)
                isLoading = false
                errorText = null
                invalidate()
            }.onFailure {
                isLoading = false
                errorText = "Connexion indisponible. Touchez Actualiser."
                invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Actualiser")
                    .setOnClickListener { loadWeather() }
                    .build()
            )
            .build()

        val paneBuilder = Pane.Builder()
        val current = forecast

        when {
            isLoading && current == null -> {
                paneBuilder.setLoading(true)
            }

            current == null -> {
                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("Météo indisponible")
                        .addText(errorText ?: "Vérifiez la connexion internet.")
                        .build()
                )
                paneBuilder.addAction(
                    Action.Builder()
                        .setTitle("Réessayer")
                        .setBackgroundColor(CarColor.BLUE)
                        .setOnClickListener { loadWeather() }
                        .build()
                )
            }

            else -> {
                val desc = WmoWeatherHelper.descriptionFr(current.weatherCode, current.isDay)
                val badge = WeatherBitmapRenderer.renderCarBadgeIcon(
                    sizePx = 220,
                    weatherCode = current.weatherCode,
                    isDay = current.isDay
                )
                paneBuilder.setImage(CarIcon.Builder(IconCompat.createWithBitmap(badge)).build())

                val today = current.daily.firstOrNull()
                val minMaxLine = if (today != null) {
                    " · Min ${today.minTemp.roundToInt()}° / Max ${today.maxTemp.roundToInt()}°"
                } else ""

                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("${current.currentTemp.roundToInt()}°  ·  $desc")
                        .addText("${current.city.name}$minMaxLine")
                        .build()
                )
                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("Ressenti ${current.apparentTemp.roundToInt()}°  ·  Humidité ${current.humidity}%")
                        .addText("Vent ${current.windSpeedKmh.roundToInt()} km/h (${WmoWeatherHelper.windCardinalFr(current.windDirectionDeg)})")
                        .build()
                )
                val rise = current.sunriseIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }
                val set = current.sunsetIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }
                val updated = SimpleDateFormat("HH:mm", Locale.FRENCH)
                    .format(Date(current.fetchedAtMillis))
                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("Soleil : $rise → $set")
                        .addText("Mis à jour à $updated · Auto 30 min")
                        .build()
                )

                paneBuilder.addAction(
                    Action.Builder()
                        .setTitle("24 heures")
                        .setOnClickListener {
                            screenManager.push(WeatherHourlyCarScreen(carContext, current))
                        }
                        .build()
                )
                paneBuilder.addAction(
                    Action.Builder()
                        .setTitle("5 jours")
                        .setOnClickListener {
                            screenManager.push(WeatherDailyCarScreen(carContext, current))
                        }
                        .build()
                )
            }
        }

        val title = current?.city?.name ?: "Zénith Météo"
        return PaneTemplate.Builder(paneBuilder.build())
            .setTitle(title)
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .build()
    }
}

/**
 * Glanceable 24-hour forecast list for Android Auto (max 6 rows while driving-safe).
 */
class WeatherHourlyCarScreen(
    carContext: CarContext,
    private val forecast: WeatherForecast
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        // Show 6 evenly spaced key hours for safe driver glanceability
        val sampled = forecast.hourly.filterIndexed { index, _ -> index % 4 == 0 }.take(6)
        sampled.forEach { item ->
            val iconBmp = WeatherBitmapRenderer.renderCarBadgeIcon(
                sizePx = 128,
                weatherCode = item.weatherCode,
                isDay = item.isDay
            )
            val desc = WmoWeatherHelper.descriptionFr(item.weatherCode, item.isDay)
            listBuilder.addItem(
                Row.Builder()
                    .setImage(CarIcon.Builder(IconCompat.createWithBitmap(iconBmp)).build())
                    .setTitle("${item.hourLabel}  ·  ${item.temperature.roundToInt()}°")
                    .addText("$desc · Pluie ${item.precipitationProbability}%")
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle("24 heures · ${forecast.city.name}")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }
}

/**
 * Glanceable 5-day forecast list for Android Auto.
 */
class WeatherDailyCarScreen(
    carContext: CarContext,
    private val forecast: WeatherForecast
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        forecast.daily.take(5).forEach { day ->
            val iconBmp = WeatherBitmapRenderer.renderCarBadgeIcon(
                sizePx = 128,
                weatherCode = day.weatherCode,
                isDay = true
            )
            val desc = WmoWeatherHelper.descriptionFr(day.weatherCode, true)
            listBuilder.addItem(
                Row.Builder()
                    .setImage(CarIcon.Builder(IconCompat.createWithBitmap(iconBmp)).build())
                    .setTitle("${day.dayLabel}  ·  ${day.minTemp.roundToInt()}° / ${day.maxTemp.roundToInt()}°")
                    .addText("$desc · Pluie ${day.precipitationProbabilityMax}%")
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle("5 jours · ${forecast.city.name}")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }
}
