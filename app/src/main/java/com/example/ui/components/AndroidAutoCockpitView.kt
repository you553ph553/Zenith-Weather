package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.WeatherForecast
import com.example.ui.HeroWeatherSection
import com.example.ui.theme.SkyGradientPalette

/**
 * Full-screen Android Auto view displaying the EXACT same Gradient Weather layout
 * as the phone (hero temperature, custom sky icon, atmospheric metrics, solar cycle arc,
 * 24-hour horizontal strip, and 5-day min/max gradient bars).
 */
@Composable
fun AndroidAutoCockpitView(
    forecast: WeatherForecast,
    palette: SkyGradientPalette,
    lastUpdatedLabel: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWideScreen = maxWidth >= 640.dp

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Subtle Android Auto active badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Android Auto · Vue identique au téléphone",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Text(
                        text = "Surface",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (isWideScreen) {
                // Wide landscape Android Auto / tablet layout: exact phone cards side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.46f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HeroWeatherSection(
                            forecast = forecast,
                            palette = palette,
                            lastUpdatedLabel = lastUpdatedLabel,
                            isRefreshing = isRefreshing,
                            onRefresh = onRefresh
                        )
                        SunCycleCard(
                            sunriseIso = forecast.sunriseIso,
                            sunsetIso = forecast.sunsetIso,
                            currentTimeIso = forecast.currentTimeIso,
                            isDay = forecast.isDay,
                            accentColor = palette.accent
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.54f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AtmosphericMetricsRow(
                            apparentTemp = forecast.apparentTemp,
                            humidity = forecast.humidity,
                            windSpeedKmh = forecast.windSpeedKmh,
                            windDirectionDeg = forecast.windDirectionDeg,
                            accentColor = palette.accent
                        )
                        if (forecast.hourly.isNotEmpty()) {
                            HourlyForecastCard(items = forecast.hourly, palette = palette)
                        }
                        if (forecast.daily.isNotEmpty()) {
                            DailyForecastCard(
                                items = forecast.daily,
                                currentTemp = forecast.currentTemp,
                                accentColor = palette.accent
                            )
                        }
                    }
                }
            } else {
                // Portrait phone: exact same full Gradient Weather phone view inside Auto tab
                HeroWeatherSection(
                    forecast = forecast,
                    palette = palette,
                    lastUpdatedLabel = lastUpdatedLabel,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh
                )
                AtmosphericMetricsRow(
                    apparentTemp = forecast.apparentTemp,
                    humidity = forecast.humidity,
                    windSpeedKmh = forecast.windSpeedKmh,
                    windDirectionDeg = forecast.windDirectionDeg,
                    accentColor = palette.accent
                )
                SunCycleCard(
                    sunriseIso = forecast.sunriseIso,
                    sunsetIso = forecast.sunsetIso,
                    currentTimeIso = forecast.currentTimeIso,
                    isDay = forecast.isDay,
                    accentColor = palette.accent
                )
                if (forecast.hourly.isNotEmpty()) {
                    HourlyForecastCard(items = forecast.hourly, palette = palette)
                }
                if (forecast.daily.isNotEmpty()) {
                    DailyForecastCard(
                        items = forecast.daily,
                        currentTemp = forecast.currentTemp,
                        accentColor = palette.accent
                    )
                }
            }
        }
    }
}
