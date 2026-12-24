package com.example.data

import android.content.Context
import androidx.core.content.edit

data class CachedWeatherSnapshot(
    val cityName: String,
    val country: String,
    val region: String,
    val temperature: Double,
    val apparentTemp: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val minTemp: Double,
    val maxTemp: Double,
    val rainProbability: Int,
    val sunriseIso: String,
    val sunsetIso: String,
    val fetchedAtMillis: Long
)

class WeatherPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveCity(city: SavedCity) {
        prefs.edit {
            putString(KEY_NAME, city.name)
            putString(KEY_COUNTRY, city.country)
            putString(KEY_REGION, city.region)
            putString(KEY_LAT, city.latitude.toString())
            putString(KEY_LON, city.longitude.toString())
        }
    }

    fun getSavedCity(): SavedCity? {
        val name = prefs.getString(KEY_NAME, null) ?: return null
        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull() ?: return null
        return SavedCity(
            name = name,
            country = prefs.getString(KEY_COUNTRY, "").orEmpty(),
            region = prefs.getString(KEY_REGION, "").orEmpty(),
            latitude = lat,
            longitude = lon,
            source = LocationSource.SAVED
        )
    }

    fun clearSavedCity() {
        prefs.edit {
            remove(KEY_NAME)
            remove(KEY_COUNTRY)
            remove(KEY_REGION)
            remove(KEY_LAT)
            remove(KEY_LON)
        }
    }

    fun saveAmoledMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AMOLED_MODE, enabled) }
    }

    fun isAmoledMode(): Boolean = prefs.getBoolean(KEY_AMOLED_MODE, false)

    fun saveSnapshot(forecast: WeatherForecast) {
        val today = forecast.daily.firstOrNull()
        val nowHour = forecast.hourly.firstOrNull()
        prefs.edit {
            putString(KEY_SNAP_CITY, forecast.city.name)
            putString(KEY_SNAP_COUNTRY, forecast.city.country)
            putString(KEY_SNAP_REGION, forecast.city.region)
            putFloat(KEY_SNAP_TEMP, forecast.currentTemp.toFloat())
            putFloat(KEY_SNAP_FEELS, forecast.apparentTemp.toFloat())
            putInt(KEY_SNAP_HUMIDITY, forecast.humidity)
            putFloat(KEY_SNAP_WIND, forecast.windSpeedKmh.toFloat())
            putInt(KEY_SNAP_CODE, forecast.weatherCode)
            putBoolean(KEY_SNAP_IS_DAY, forecast.isDay)
            putFloat(KEY_SNAP_MIN, (today?.minTemp ?: forecast.currentTemp).toFloat())
            putFloat(KEY_SNAP_MAX, (today?.maxTemp ?: forecast.currentTemp).toFloat())
            putInt(KEY_SNAP_RAIN_PROB, nowHour?.precipitationProbability ?: today?.precipitationProbabilityMax ?: 0)
            putString(KEY_SNAP_SUNRISE, forecast.sunriseIso)
            putString(KEY_SNAP_SUNSET, forecast.sunsetIso)
            putLong(KEY_SNAP_TIME, forecast.fetchedAtMillis)
        }
    }

    fun getSnapshot(): CachedWeatherSnapshot? {
        val city = prefs.getString(KEY_SNAP_CITY, null) ?: return null
        val time = prefs.getLong(KEY_SNAP_TIME, 0L)
        if (time == 0L) return null
        return CachedWeatherSnapshot(
            cityName = city,
            country = prefs.getString(KEY_SNAP_COUNTRY, "").orEmpty(),
            region = prefs.getString(KEY_SNAP_REGION, "").orEmpty(),
            temperature = prefs.getFloat(KEY_SNAP_TEMP, 0f).toDouble(),
            apparentTemp = prefs.getFloat(KEY_SNAP_FEELS, 0f).toDouble(),
            humidity = prefs.getInt(KEY_SNAP_HUMIDITY, 0),
            windSpeedKmh = prefs.getFloat(KEY_SNAP_WIND, 0f).toDouble(),
            weatherCode = prefs.getInt(KEY_SNAP_CODE, 0),
            isDay = prefs.getBoolean(KEY_SNAP_IS_DAY, true),
            minTemp = prefs.getFloat(KEY_SNAP_MIN, 0f).toDouble(),
            maxTemp = prefs.getFloat(KEY_SNAP_MAX, 0f).toDouble(),
            rainProbability = prefs.getInt(KEY_SNAP_RAIN_PROB, 0),
            sunriseIso = prefs.getString(KEY_SNAP_SUNRISE, "").orEmpty(),
            sunsetIso = prefs.getString(KEY_SNAP_SUNSET, "").orEmpty(),
            fetchedAtMillis = time
        )
    }

    companion object {
        private const val PREFS_NAME = "zenith_meteo_prefs"
        private const val KEY_NAME = "saved_city_name"
        private const val KEY_COUNTRY = "saved_city_country"
        private const val KEY_REGION = "saved_city_region"
        private const val KEY_LAT = "saved_city_lat"
        private const val KEY_LON = "saved_city_lon"
        private const val KEY_AMOLED_MODE = "amoled_mode"

        private const val KEY_SNAP_CITY = "snap_city"
        private const val KEY_SNAP_COUNTRY = "snap_country"
        private const val KEY_SNAP_REGION = "snap_region"
        private const val KEY_SNAP_TEMP = "snap_temp"
        private const val KEY_SNAP_FEELS = "snap_feels"
        private const val KEY_SNAP_HUMIDITY = "snap_humidity"
        private const val KEY_SNAP_WIND = "snap_wind"
        private const val KEY_SNAP_CODE = "snap_code"
        private const val KEY_SNAP_IS_DAY = "snap_is_day"
        private const val KEY_SNAP_MIN = "snap_min"
        private const val KEY_SNAP_MAX = "snap_max"
        private const val KEY_SNAP_RAIN_PROB = "snap_rain_prob"
        private const val KEY_SNAP_SUNRISE = "snap_sunrise"
        private const val KEY_SNAP_SUNSET = "snap_sunset"
        private const val KEY_SNAP_TIME = "snap_time"
    }
}
