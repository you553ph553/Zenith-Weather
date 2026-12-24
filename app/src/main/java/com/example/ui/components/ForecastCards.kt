package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyForecastItem
import com.example.data.HourlyForecastItem
import com.example.data.WmoWeatherHelper
import com.example.ui.theme.SkyGradientPalette
import com.example.ui.theme.TempCool
import com.example.ui.theme.TempHot
import com.example.ui.theme.TempMild
import com.example.ui.theme.TempWarm
import kotlin.math.roundToInt

@Composable
fun AtmosphericMetricsRow(
    apparentTemp: Double,
    humidity: Int,
    windSpeedKmh: Double,
    windDirectionDeg: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val cardinal = WmoWeatherHelper.windCardinalFr(windDirectionDeg)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricTile(
            icon = Icons.Outlined.DeviceThermostat,
            label = stringResource(R.string.feels_like_label),
            value = "${apparentTemp.roundToInt()}°",
            subLabel = "Ressenti",
            accentColor = accentColor,
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            icon = Icons.Outlined.WaterDrop,
            label = stringResource(R.string.humidity_label),
            value = "$humidity%",
            subLabel = if (humidity >= 70) "Humide" else if (humidity <= 35) "Sec" else "Agréable",
            accentColor = accentColor,
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            icon = Icons.Outlined.Air,
            label = stringResource(R.string.wind_label),
            value = "${windSpeedKmh.roundToInt()}",
            subLabel = "${stringResource(R.string.wind_unit)} · $cardinal",
            accentColor = accentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.70f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun HourlyForecastCard(
    items: List<HourlyForecastItem>,
    palette: SkyGradientPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.hourly_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.timeIso }) { item ->
                    HourlyItemChip(item = item, accent = palette.accent)
                }
            }
        }
    }
}

@Composable
private fun HourlyItemChip(item: HourlyForecastItem, accent: Color) {
    val bgColor = if (item.isNow) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f)
    val borderColor = if (item.isNow) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.16f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .width(62.dp)
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.hourLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (item.isNow) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (item.isNow) accent else Color.White.copy(alpha = 0.80f),
                maxLines = 1
            )

            WeatherSvgIcon(
                weatherCode = item.weatherCode,
                isDay = item.isDay,
                modifier = Modifier.size(30.dp)
            )

            Text(
                text = "${item.temperature.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (item.precipitationProbability > 0) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                }
                Text(
                    text = "${item.precipitationProbability}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.precipitationProbability > 0) accent else Color.White.copy(alpha = 0.60f)
                )
            }
        }
    }
}

@Composable
fun DailyForecastCard(
    items: List<DailyForecastItem>,
    currentTemp: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val globalMin = items.minOfOrNull { it.minTemp } ?: 0.0
    val globalMax = items.maxOfOrNull { it.maxTemp } ?: 1.0
    val span = (globalMax - globalMin).coerceAtLeast(1.0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.daily_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            items.forEachIndexed { index, day ->
                if (index > 0) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.16f),
                        thickness = 0.7.dp
                    )
                }
                DailyForecastRow(
                    day = day,
                    globalMin = globalMin,
                    span = span,
                    accentColor = accentColor,
                    currentTemp = if (day.isToday) currentTemp else null
                )
            }
        }
    }
}

@Composable
private fun DailyForecastRow(
    day: DailyForecastItem,
    globalMin: Double,
    span: Double,
    accentColor: Color,
    currentTemp: Double?
) {
    val startFraction = ((day.minTemp - globalMin) / span).toFloat().coerceIn(0f, 1f)
    val endFraction = ((day.maxTemp - globalMin) / span).toFloat().coerceIn(startFraction, 1f)
    val currentFraction = currentTemp?.let { ((it - globalMin) / span).toFloat().coerceIn(0f, 1f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = day.dayLabel,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
            ),
            color = Color.White,
            modifier = Modifier.width(96.dp),
            maxLines = 1
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(42.dp)
        ) {
            WeatherSvgIcon(
                weatherCode = day.weatherCode,
                isDay = true,
                modifier = Modifier.size(28.dp)
            )
            if (day.precipitationProbabilityMax >= 15) {
                Text(
                    text = "${day.precipitationProbabilityMax}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${day.minTemp.roundToInt()}°",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.70f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            val barH = size.height * 0.65f
            val barTop = (size.height - barH) / 2f
            val radius = CornerRadius(barH / 2f, barH / 2f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barH),
                cornerRadius = radius
            )

            val segStart = size.width * startFraction
            val segWidth = (size.width * (endFraction - startFraction)).coerceAtLeast(barH)
            val clampedStart = segStart.coerceAtMost(size.width - segWidth)

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(TempCool, TempMild, TempWarm, TempHot),
                    startX = 0f,
                    endX = size.width
                ),
                topLeft = Offset(clampedStart, barTop),
                size = Size(segWidth, barH),
                cornerRadius = radius
            )

            if (currentFraction != null) {
                val dotX = (size.width * currentFraction).coerceIn(barH / 2f, size.width - barH / 2f)
                val dotY = size.height / 2f
                drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = size.height * 0.58f, center = Offset(dotX, dotY))
                drawCircle(color = Color.White, radius = size.height * 0.42f, center = Offset(dotX, dotY))
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "${day.maxTemp.roundToInt()}°",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}
