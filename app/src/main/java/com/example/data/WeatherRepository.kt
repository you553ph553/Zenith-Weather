package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WeatherRepository(
    private val preferences: WeatherPreferences,
    private val forecastApi: OpenMeteoForecastApi = NetworkModule.forecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi = NetworkModule.geocodingApi,
    private val ipLocationApi: IpLocationApi = NetworkModule.ipLocationApi
) {
    val defaultCity = SavedCity(
        name = "Rabat",
        country = "Maroc",
        region = "Rabat-Salé-Kénitra",
        latitude = 34.0209,
        longitude = -6.8416,
        source = LocationSource.FALLBACK
    )

    suspend fun resolveInitialCity(forceIpDetection: Boolean = false): SavedCity =
        withContext(Dispatchers.IO) {
            if (!forceIpDetection) {
                preferences.getSavedCity()?.let { return@withContext it }
            }

            // Approximate IP location without asking Android location permission
            val ipCity = runCatching {
                val res = ipLocationApi.getApproximateLocation()
                if (res.error != true && res.latitude != null && res.longitude != null && !res.city.isNullOrBlank()) {
                    SavedCity(
                        name = res.city.trim(),
                        country = res.countryName.orEmpty().trim(),
                        region = res.region.orEmpty().trim(),
                        latitude = res.latitude,
                        longitude = res.longitude,
                        source = LocationSource.IP
                    )
                } else {
                    null
                }
            }.getOrNull()

            ipCity ?: defaultCity
        }

    fun persistCity(city: SavedCity) {
        preferences.saveCity(city.copy(source = LocationSource.SAVED))
    }

    fun clearPersistedCity() {
        preferences.clearSavedCity()
    }

    suspend fun searchCities(query: String): List<SavedCity> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val response = geocodingApi.searchCities(query = trimmed)
        response.results.orEmpty().map { dto ->
            SavedCity(
                name = dto.name,
                country = dto.country.orEmpty(),
                region = dto.admin1.orEmpty(),
                latitude = dto.latitude,
                longitude = dto.longitude,
                source = LocationSource.SAVED
            )
        }
    }

    suspend fun fetchForecast(city: SavedCity): WeatherForecast = withContext(Dispatchers.IO) {
        val response = forecastApi.getForecast(
            latitude = city.latitude,
            longitude = city.longitude
        )
        val current = response.current
            ?: throw IllegalStateException("Données actuelles indisponibles")
        val hourlyDto = response.hourly
        val dailyDto = response.daily

        val todaySunrise = dailyDto?.sunrise?.firstOrNull().orEmpty()
        val todaySunset = dailyDto?.sunset?.firstOrNull().orEmpty()

        val hourlyItems = parseHourly(hourlyDto, current.time)
        val dailyItems = parseDaily(dailyDto)

        WeatherForecast(
            city = city,
            timezone = response.timezone,
            currentTemp = current.temperature2m,
            apparentTemp = current.apparentTemperature,
            humidity = current.relativeHumidity2m,
            windSpeedKmh = current.windSpeed10m,
            windDirectionDeg = current.windDirection10m,
            weatherCode = current.weatherCode,
            isDay = current.isDay == 1,
            currentTimeIso = current.time,
            sunriseIso = todaySunrise,
            sunsetIso = todaySunset,
            hourly = hourlyItems,
            daily = dailyItems,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun parseHourly(hourlyDto: HourlyDto?, currentTimeIso: String): List<HourlyForecastItem> {
        if (hourlyDto == null || hourlyDto.time.isEmpty()) return emptyList()
        val currentHourPrefix = currentTimeIso.take(13) // "yyyy-MM-ddTHH"
        var startIndex = hourlyDto.time.indexOfFirst { it.startsWith(currentHourPrefix) }
        if (startIndex < 0) startIndex = 0

        val endIndex = (startIndex + 24).coerceAtMost(hourlyDto.time.size)
        return (startIndex until endIndex).mapIndexed { offset, idx ->
            val timeStr = hourlyDto.time[idx]
            val hourPart = timeStr.substringAfter('T', "").take(2)
            val label = if (offset == 0) "Maint." else "${hourPart}h"
            HourlyForecastItem(
                timeIso = timeStr,
                hourLabel = label,
                temperature = hourlyDto.temperature2m.getOrNull(idx) ?: 0.0,
                precipitationProbability = hourlyDto.precipitationProbability.getOrNull(idx) ?: 0,
                weatherCode = hourlyDto.weatherCode.getOrNull(idx) ?: 0,
                isDay = (hourlyDto.isDay.getOrNull(idx) ?: 1) == 1,
                isNow = offset == 0
            )
        }
    }

    private fun parseDaily(dailyDto: DailyDto?): List<DailyForecastItem> {
        if (dailyDto == null || dailyDto.time.isEmpty()) return emptyList()
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormat = SimpleDateFormat("EEE", Locale.FRENCH)

        return dailyDto.time.take(5).mapIndexed { idx, dateStr ->
            val dayLabel = if (idx == 0) {
                "Aujourd'hui"
            } else {
                val parsed = runCatching { inputFormat.parse(dateStr) }.getOrNull()
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    dayFormat.format(cal.time)
                        .replace(".", "")
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRENCH) else it.toString() }
                } else {
                    dateStr.takeLast(5)
                }
            }
            DailyForecastItem(
                dateIso = dateStr,
                dayLabel = dayLabel,
                weatherCode = dailyDto.weatherCode.getOrNull(idx) ?: 0,
                minTemp = dailyDto.temperature2mMin.getOrNull(idx) ?: 0.0,
                maxTemp = dailyDto.temperature2mMax.getOrNull(idx) ?: 0.0,
                precipitationProbabilityMax = dailyDto.precipitationProbabilityMax.getOrNull(idx) ?: 0,
                isToday = idx == 0
            )
        }
    }
}
