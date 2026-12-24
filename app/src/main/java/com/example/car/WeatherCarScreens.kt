package com.example.car

import android.graphics.Rect
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapWithContentTemplate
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
 * Primary Android Auto screen using MapWithContentTemplate + SurfaceCallback
 * so the car displays the exact same full-bleed Gradient Weather view as the phone
 * (sky-reactive gradient, starfield, hero temperature, icon, sun arc, metrics, 24h & 5d).
 */
class WeatherDashboardCarScreen(carContext: CarContext) : Screen(carContext) {

    private val prefs = WeatherPreferences(carContext)
    private val repository = WeatherRepository(prefs)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var forecast: WeatherForecast? = null
    private var isLoading: Boolean = true
    private var errorText: String? = null
    private var isAmoled: Boolean = prefs.isAmoledMode()

    private var surfaceContainer: SurfaceContainer? = null
    private var visibleArea: Rect? = null

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            this@WeatherDashboardCarScreen.surfaceContainer = surfaceContainer
            drawWeatherSurface()
        }

        override fun onVisibleAreaChanged(visibleArea: Rect) {
            this@WeatherDashboardCarScreen.visibleArea = visibleArea
            drawWeatherSurface()
        }

        override fun onStableAreaChanged(stableArea: Rect) {
            if (this@WeatherDashboardCarScreen.visibleArea == null) {
                this@WeatherDashboardCarScreen.visibleArea = stableArea
            }
            drawWeatherSurface()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            this@WeatherDashboardCarScreen.surfaceContainer = null
        }
    }

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                runCatching {
                    carContext.getCarService(AppManager::class.java)
                        .setSurfaceCallback(surfaceCallback)
                }
                loadWeather()
                startAutoRefresh()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                runCatching {
                    carContext.getCarService(AppManager::class.java)
                        .setSurfaceCallback(null)
                }
                scope.cancel()
            }
        })
    }

    private fun drawWeatherSurface() {
        val container = surfaceContainer ?: return
        val surface = container.surface ?: return
        if (!surface.isValid || container.width <= 0 || container.height <= 0) return

        val canvas = runCatching { surface.lockCanvas(null) }.getOrNull() ?: return
        try {
            WeatherBitmapRenderer.renderCarFullSurface(
                canvas = canvas,
                widthPx = container.width,
                heightPx = container.height,
                visibleArea = visibleArea,
                forecast = forecast,
                amoledMode = isAmoled
            )
        } finally {
            runCatching { surface.unlockCanvasAndPost(canvas) }
        }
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
                drawWeatherSurface()
                invalidate()
            }.onFailure {
                isLoading = false
                errorText = "Connexion indisponible. Touchez Actualiser."
                drawWeatherSurface()
                invalidate()
            }
        }
    }

    private fun toggleAmoled() {
        isAmoled = !isAmoled
        prefs.saveAmoledMode(isAmoled)
        drawWeatherSurface()
        invalidate()
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(if (isAmoled) "Dégradé" else "AMOLED")
                    .setOnClickListener { toggleAmoled() }
                    .build()
            )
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
                    sizePx = 160,
                    weatherCode = current.weatherCode,
                    isDay = current.isDay
                )
                paneBuilder.setImage(CarIcon.Builder(IconCompat.createWithBitmap(badge)).build())

                val today = current.daily.firstOrNull()
                val minMaxLine = if (today != null) {
                    "Min ${today.minTemp.roundToInt()}° / Max ${today.maxTemp.roundToInt()}°"
                } else ""
                val updated = SimpleDateFormat("HH:mm", Locale.FRENCH)
                    .format(Date(current.fetchedAtMillis))

                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("${current.currentTemp.roundToInt()}° · $desc")
                        .addText(if (minMaxLine.isNotEmpty()) "$minMaxLine · Mis à jour $updated" else "Mis à jour $updated")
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

        val header = Header.Builder()
            .setStartHeaderAction(Action.APP_ICON)
            .setTitle(current?.city?.name ?: "Zénith Météo")
            .build()

        val contentTemplate = PaneTemplate.Builder(paneBuilder.build())
            .setHeader(header)
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(contentTemplate)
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
