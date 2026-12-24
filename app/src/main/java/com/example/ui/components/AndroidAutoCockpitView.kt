package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WeatherForecast
import com.example.data.WmoWeatherHelper
import com.example.ui.theme.SkyGradientPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen Android Auto cockpit dashboard inspired by Gradient Weather + Coolwalk.
 * Calm, high-contrast, distraction-safe layout with zero flashing animations.
 */
@Composable
fun AndroidAutoCockpitView(
    forecast: WeatherForecast,
    palette: SkyGradientPalette,
    lastUpdatedLabel: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentClock = SimpleDateFormat("HH:mm", Locale.FRENCH).format(Date())
    val desc = WmoWeatherHelper.descriptionFr(forecast.weatherCode, forecast.isDay)
    val today = forecast.daily.firstOrNull()
    val rise = forecast.sunriseIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }
    val set = forecast.sunsetIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWideScreen = maxWidth >= 600.dp

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Subtle cockpit label bar on narrow phone preview
            if (!isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Écran Android Auto · Plein écran",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "16:9",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Head-unit frame (full-bleed on landscape/tablet, sleek framed preview on vertical phone)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!isWideScreen) Modifier.aspectRatio(16f / 10f) else Modifier),
                shape = RoundedCornerShape(if (isWideScreen) 28.dp else 24.dp),
                color = Color.Black.copy(alpha = 0.35f),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.26f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    palette.top.copy(alpha = 0.94f),
                                    palette.mid.copy(alpha = 0.94f),
                                    palette.bottom.copy(alpha = 0.96f)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isWideScreen) 18.dp else 10.dp)
                    ) {
                        // Slim left Coolwalk rail
                        AutoSystemRail(
                            clock = currentClock,
                            isWide = isWideScreen,
                            onSearch = onOpenSearch,
                            onRefresh = onRefresh
                        )

                        Spacer(modifier = Modifier.width(if (isWideScreen) 18.dp else 10.dp))

                        // Main widescreen cluster
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 16.dp else 8.dp)
                        ) {
                            // LEFT HERO PANEL — Monumental temp + city + sun
                            Surface(
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxSize(),
                                shape = RoundedCornerShape(if (isWideScreen) 22.dp else 16.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(if (isWideScreen) 20.dp else 10.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(if (isWideScreen) 18.dp else 13.dp)
                                        )
                                        Text(
                                            text = forecast.city.name,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = if (isWideScreen) 20.sp else 12.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${forecast.currentTemp.roundToInt()}°",
                                                style = MaterialTheme.typography.displayLarge.copy(
                                                    fontSize = if (isWideScreen) 78.sp else 40.sp,
                                                    lineHeight = if (isWideScreen) 78.sp else 42.sp
                                                ),
                                                color = Color.White
                                            )
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = if (isWideScreen) 16.sp else 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = Color.White.copy(alpha = 0.90f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        WeatherSvgIcon(
                                            weatherCode = forecast.weatherCode,
                                            isDay = forecast.isDay,
                                            modifier = Modifier.size(if (isWideScreen) 78.dp else 40.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.WbTwilight,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(if (isWideScreen) 15.dp else 11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "$rise · $set",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (isWideScreen) 12.sp else 9.sp
                                                ),
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1
                                            )
                                        }
                                        if (today != null) {
                                            Text(
                                                text = "↓${today.minTemp.roundToInt()}° ↑${today.maxTemp.roundToInt()}°",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (isWideScreen) 12.sp else 9.sp
                                                ),
                                                color = Color.White.copy(alpha = 0.9f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // RIGHT DATA CLUSTER — Glanceable Metrics + Hours + Quick Actions
                            Column(
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 12.dp else 6.dp)
                            ) {
                                // Top 3 driver-safe metric pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 10.dp else 6.dp)
                                ) {
                                    AutoMetricChip(
                                        icon = Icons.Outlined.DeviceThermostat,
                                        label = "Ressenti",
                                        value = "${forecast.apparentTemp.roundToInt()}°",
                                        isWide = isWideScreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AutoMetricChip(
                                        icon = Icons.Outlined.WaterDrop,
                                        label = "Humidité",
                                        value = "${forecast.humidity}%",
                                        isWide = isWideScreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AutoMetricChip(
                                        icon = Icons.Outlined.Air,
                                        label = "Vent",
                                        value = "${forecast.windSpeedKmh.roundToInt()} km/h",
                                        isWide = isWideScreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Middle: Next 6 key hours strip
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(if (isWideScreen) 20.dp else 14.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                                ) {
                                    val sampled = forecast.hourly
                                        .filterIndexed { i, _ -> i % 4 == 0 }
                                        .take(6)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = if (isWideScreen) 12.dp else 6.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        sampled.forEach { h ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = if (h.isNow) "Maint." else h.hourLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = if (isWideScreen) 12.sp else 8.sp,
                                                        fontWeight = if (h.isNow) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (h.isNow) palette.accent else Color.White.copy(alpha = 0.78f),
                                                    maxLines = 1
                                                )
                                                WeatherSvgIcon(
                                                    weatherCode = h.weatherCode,
                                                    isDay = h.isDay,
                                                    modifier = Modifier.size(if (isWideScreen) 28.dp else 18.dp),
                                                    decorative = true
                                                )
                                                Text(
                                                    text = "${h.temperature.roundToInt()}°",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = if (isWideScreen) 14.sp else 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color.White
                                                )
                                                if (h.precipitationProbability > 0 && isWideScreen) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.WaterDrop,
                                                            contentDescription = null,
                                                            tint = palette.accent,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Text(
                                                            text = "${h.precipitationProbability}%",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            color = palette.accent
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Bottom: compact 5-day mini strip
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(if (isWideScreen) 16.dp else 12.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = if (isWideScreen) 14.dp else 6.dp,
                                                vertical = if (isWideScreen) 10.dp else 5.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        forecast.daily.take(5).forEach { day ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = if (day.isToday) "Auj." else day.dayLabel.take(3),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = if (isWideScreen) 11.sp else 8.sp
                                                    ),
                                                    color = Color.White.copy(alpha = 0.8f)
                                                )
                                                Text(
                                                    text = "${day.maxTemp.roundToInt()}°",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = if (isWideScreen) 12.sp else 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Helpful cockpit breakdown below the preview frame on portrait phones
            if (!isWideScreen) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Service Android Auto prêt",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Enregistré sous la catégorie officielle WEATHER via CarAppService. Inclut un tableau de bord épuré, les prévisions 24 h / 5 jours et un rafraîchissement automatique toutes les 30 min sans animation distrayante.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lastUpdatedLabel != null) "Mis à jour à $lastUpdatedLabel" else "En attente…",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            OutlinedButton(
                                onClick = onRefresh,
                                enabled = !isRefreshing,
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("auto_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Actualiser",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoSystemRail(
    clock: String,
    isWide: Boolean,
    onSearch: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(if (isWide) 20.dp else 14.dp),
        color = Color.Black.copy(alpha = 0.32f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .width(if (isWide) 60.dp else 38.dp)
                .fillMaxSize()
                .padding(vertical = if (isWide) 14.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = clock,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (isWide) 13.sp else 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 6.dp)
            ) {
                Surface(
                    onClick = onSearch,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.testTag("auto_rail_search")
                ) {
                    Box(
                        modifier = Modifier.size(if (isWide) 44.dp else 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Rechercher une ville",
                            tint = Color.White,
                            modifier = Modifier.size(if (isWide) 20.dp else 13.dp)
                        )
                    }
                }
                Surface(
                    onClick = onRefresh,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.testTag("auto_rail_refresh")
                ) {
                    Box(
                        modifier = Modifier.size(if (isWide) 44.dp else 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Actualiser",
                            tint = Color.White,
                            modifier = Modifier.size(if (isWide) 20.dp else 13.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(if (isWide) 10.dp else 6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f))
            )
        }
    }
}

@Composable
private fun AutoMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (isWide) 16.dp else 12.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isWide) 12.dp else 6.dp,
                vertical = if (isWide) 10.dp else 6.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (isWide) 15.dp else 10.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isWide) 11.sp else 8.sp
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (isWide) 17.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
