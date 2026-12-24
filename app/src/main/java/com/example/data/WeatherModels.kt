package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Location Models ---

enum class LocationSource {
    SAVED,
    IP,
    FALLBACK
}

data class SavedCity(
    val name: String,
    val country: String = "",
    val region: String = "",
    val latitude: Double,
    val longitude: Double,
    val source: LocationSource = LocationSource.SAVED
)

// --- Domain Weather Models ---

data class WeatherForecast(
    val city: SavedCity,
    val timezone: String,
    val currentTemp: Double,
    val apparentTemp: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val currentTimeIso: String,
    val sunriseIso: String,
    val sunsetIso: String,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val fetchedAtMillis: Long
)

data class HourlyForecastItem(
    val timeIso: String,
    val hourLabel: String,
    val temperature: Double,
    val precipitationProbability: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val isNow: Boolean = false
)

data class DailyForecastItem(
    val dateIso: String,
    val dayLabel: String,
    val weatherCode: Int,
    val minTemp: Double,
    val maxTemp: Double,
    val precipitationProbabilityMax: Int,
    val isToday: Boolean = false
)

// --- Moshi DTOs ---

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "UTC",
    @Json(name = "utc_offset_seconds") val utcOffsetSeconds: Int = 0,
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentDto(
    val time: String = "",
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
    @Json(name = "is_day") val isDay: Int = 1,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirection10m: Int = 0
)

@JsonClass(generateAdapter = true)
data class HourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double> = emptyList(),
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "is_day") val isDay: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailyDto(
    val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long = 0L,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country: String? = null,
    val admin1: String? = null
)

@JsonClass(generateAdapter = true)
data class IpApiResponse(
    val city: String? = null,
    val region: String? = null,
    @Json(name = "country_name") val countryName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val error: Boolean? = null
)

// --- French WMO Weather Code Descriptions & Icon Categories ---

enum class WeatherConditionKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    SNOW,
    STORM
}

object WmoWeatherHelper {
    fun descriptionFr(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Ciel dégagé" else "Nuit claire"
        1 -> if (isDay) "Plutôt ensoleillé" else "Ciel peu nuageux"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        51 -> "Bruine légère"
        53 -> "Bruine modérée"
        55 -> "Bruine dense"
        56, 57 -> "Bruine verglaçante"
        61 -> "Pluie faible"
        63 -> "Pluie modérée"
        65 -> "Pluie forte"
        66, 67 -> "Pluie verglaçante"
        71 -> "Neige légère"
        73 -> "Neige modérée"
        75 -> "Neige abondante"
        77 -> "Grains de neige"
        80 -> "Averses légères"
        81 -> "Averses modérées"
        82 -> "Averses violentes"
        85, 86 -> "Averses de neige"
        95 -> "Orage"
        96, 99 -> "Orage et grêle"
        else -> "Conditions variables"
    }

    fun kindFor(code: Int): WeatherConditionKind = when (code) {
        0, 1 -> WeatherConditionKind.CLEAR
        2 -> WeatherConditionKind.PARTLY_CLOUDY
        3 -> WeatherConditionKind.CLOUDY
        45, 48 -> WeatherConditionKind.FOG
        51, 53, 55, 56, 57 -> WeatherConditionKind.DRIZZLE
        61, 63, 66, 80, 81 -> WeatherConditionKind.RAIN
        65, 67, 82 -> WeatherConditionKind.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherConditionKind.SNOW
        95, 96, 99 -> WeatherConditionKind.STORM
        else -> WeatherConditionKind.PARTLY_CLOUDY
    }

    fun windCardinalFr(degrees: Int): String {
        val directions = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return directions[index]
    }
}
