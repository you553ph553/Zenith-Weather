package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LocationSource
import com.example.data.SavedCity
import com.example.data.WeatherForecast
import com.example.data.WmoWeatherHelper
import com.example.ui.components.AndroidAutoCockpitView
import com.example.ui.components.AndroidAutoWidgetPreview
import com.example.ui.components.AtmosphericMetricsRow
import com.example.ui.components.DailyForecastCard
import com.example.ui.components.GradientSkyBackdrop
import com.example.ui.components.HourlyForecastCard
import com.example.ui.components.SearchBarSection
import com.example.ui.components.SunCycleCard
import com.example.ui.components.WeatherSvgIcon
import com.example.ui.theme.GradientWeatherPalettes
import com.example.ui.theme.SkyGradientPalette
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    uiState: WeatherUiState,
    onRefresh: () -> Unit,
    onToggleSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCity: (SavedCity) -> Unit,
    onDetectIpLocation: () -> Unit,
    onDismissError: () -> Unit,
    onSetDisplayMode: (AppDisplayMode) -> Unit,
    onToggleAmoled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forecast = uiState.forecast
    val palette = GradientWeatherPalettes.paletteFor(
        weatherCode = forecast?.weatherCode ?: 0,
        isDay = forecast?.isDay ?: true,
        amoledMode = uiState.isAmoledMode
    )

    val maxContentWidth = when (uiState.displayMode) {
        AppDisplayMode.AUTO_FULLSCREEN -> 920.dp
        else -> 440.dp
    }

    GradientSkyBackdrop(palette = palette, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                HeaderBar(
                    forecast = forecast,
                    palette = palette,
                    isRefreshing = uiState.isRefreshing,
                    isSearchExpanded = uiState.isSearchExpanded,
                    isAmoledMode = uiState.isAmoledMode,
                    onToggleSearch = onToggleSearch,
                    onToggleAmoled = onToggleAmoled,
                    onRefresh = onRefresh
                )

                Spacer(modifier = Modifier.height(10.dp))

                SearchBarSection(
                    expanded = uiState.isSearchExpanded,
                    query = uiState.searchQuery,
                    isSearching = uiState.isSearchingCities,
                    results = uiState.searchResults,
                    searchError = uiState.searchError,
                    accentColor = palette.accent,
                    onQueryChange = onSearchQueryChange,
                    onSelectCity = onSelectCity,
                    onDetectIpLocation = onDetectIpLocation,
                    onClose = onCloseSearch
                )

                AnimatedVisibility(
                    visible = uiState.errorMessage != null && forecast != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (uiState.errorMessage != null) {
                        ErrorBanner(
                            message = uiState.errorMessage,
                            onRetry = onRefresh,
                            onDismiss = onDismissError,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                    }
                }

                when {
                    uiState.isInitialLoading && forecast == null -> LoadingPlaceholder(palette.accent)
                    forecast == null && uiState.errorMessage != null -> FullErrorState(
                        message = uiState.errorMessage,
                        onRetry = onRefresh
                    )
                    forecast != null -> {
                        AnimatedContent(
                            targetState = uiState.displayMode,
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                            label = "display_mode_switch"
                        ) { mode ->
                            when (mode) {
                                AppDisplayMode.PHONE -> {
                                    PhoneGradientContent(
                                        forecast = forecast,
                                        palette = palette,
                                        lastUpdatedLabel = uiState.lastUpdatedLabel,
                                        isRefreshing = uiState.isRefreshing,
                                        onRefresh = onRefresh
                                    )
                                }

                                AppDisplayMode.AUTO_FULLSCREEN -> {
                                    AndroidAutoCockpitView(
                                        forecast = forecast,
                                        palette = palette,
                                        lastUpdatedLabel = uiState.lastUpdatedLabel,
                                        isRefreshing = uiState.isRefreshing,
                                        onRefresh = onRefresh,
                                        onOpenSearch = onToggleSearch
                                    )
                                }

                                AppDisplayMode.WIDGET_PREVIEW -> {
                                    AndroidAutoWidgetPreview(
                                        forecast = forecast,
                                        palette = palette,
                                        lastUpdatedLabel = uiState.lastUpdatedLabel
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom clearance for floating pill switcher
                Spacer(modifier = Modifier.height(86.dp))
            }

            // Sleek floating bottom mode bar (Météo · Auto Plein Écran · Widget Auto)
            FloatingModeSwitcher(
                currentMode = uiState.displayMode,
                accentColor = palette.accent,
                onSelectMode = onSetDisplayMode,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun PhoneGradientContent(
    forecast: WeatherForecast,
    palette: SkyGradientPalette,
    lastUpdatedLabel: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

        Text(
            text = "Open-Meteo · Position IP (ipapi.co) · Compatible Android Auto & Widget",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
private fun FloatingModeSwitcher(
    currentMode: AppDisplayMode,
    accentColor: Color,
    onSelectMode: (AppDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(max = 420.dp),
        shape = RoundedCornerShape(99.dp),
        color = Color(0xFF0B121A).copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModePillItem(
                icon = Icons.Rounded.WbSunny,
                label = stringResource(R.string.tab_phone),
                selected = currentMode == AppDisplayMode.PHONE,
                accent = accentColor,
                onClick = { onSelectMode(AppDisplayMode.PHONE) },
                testTag = "tab_phone",
                modifier = Modifier.weight(1f)
            )
            ModePillItem(
                icon = Icons.Rounded.DirectionsCar,
                label = "Auto",
                selected = currentMode == AppDisplayMode.AUTO_FULLSCREEN,
                accent = accentColor,
                onClick = { onSelectMode(AppDisplayMode.AUTO_FULLSCREEN) },
                testTag = "tab_auto_fullscreen",
                modifier = Modifier.weight(1f)
            )
            ModePillItem(
                icon = Icons.Rounded.Widgets,
                label = "Widget",
                selected = currentMode == AppDisplayMode.WIDGET_PREVIEW,
                accent = accentColor,
                onClick = { onSelectMode(AppDisplayMode.WIDGET_PREVIEW) },
                testTag = "tab_widget_preview",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModePillItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = if (selected) Color.White else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF0E1720) else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF0E1720) else Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeaderBar(
    forecast: WeatherForecast?,
    palette: SkyGradientPalette,
    isRefreshing: Boolean,
    isSearchExpanded: Boolean,
    isAmoledMode: Boolean,
    onToggleSearch: () -> Unit,
    onToggleAmoled: () -> Unit,
    onRefresh: () -> Unit
) {
    val rotation by rememberSpinRotation(isSpinning = isRefreshing)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = forecast?.city?.name ?: stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (forecast != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val subtitle = listOf(forecast.city.region, forecast.city.country)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    SourceBadge(source = forecast.city.source)
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onToggleAmoled,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isAmoledMode) Color.White else Color.White.copy(alpha = 0.16f),
                    contentColor = if (isAmoledMode) Color(0xFF0E1720) else Color.White
                ),
                modifier = Modifier.testTag("toggle_amoled_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Contrast,
                    contentDescription = stringResource(R.string.amoled_mode_cd),
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onToggleSearch,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isSearchExpanded) Color.White else Color.White.copy(alpha = 0.16f),
                    contentColor = if (isSearchExpanded) Color(0xFF0E1720) else Color.White
                ),
                modifier = Modifier.testTag("toggle_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_city_cd),
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onRefresh,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("header_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.refresh_action),
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}

@Composable
private fun SourceBadge(source: LocationSource) {
    val label = when (source) {
        LocationSource.SAVED -> stringResource(R.string.location_source_saved)
        LocationSource.IP -> stringResource(R.string.location_source_ip)
        LocationSource.FALLBACK -> stringResource(R.string.location_source_fallback)
    }
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun HeroWeatherSection(
    forecast: WeatherForecast,
    palette: SkyGradientPalette,
    lastUpdatedLabel: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val conditionLabel = WmoWeatherHelper.descriptionFr(forecast.weatherCode, forecast.isDay)
    val today = forecast.daily.firstOrNull()
    val rotation by rememberSpinRotation(isSpinning = isRefreshing)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${forecast.currentTemp.roundToInt()}°",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 86.sp,
                            lineHeight = 84.sp
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = conditionLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        ),
                        color = Color.White
                    )
                    if (today != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Min ${today.minTemp.roundToInt()}°  ·  Max ${today.maxTemp.roundToInt()}°",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }

                WeatherSvgIcon(
                    weatherCode = forecast.weatherCode,
                    isDay = forecast.isDay,
                    modifier = Modifier.size(110.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isRefreshing) palette.accent else Color(0xFF86EFAC))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        val updatedText = if (isRefreshing) {
                            stringResource(R.string.refreshing)
                        } else if (lastUpdatedLabel != null) {
                            stringResource(R.string.last_updated_prefix, lastUpdatedLabel)
                        } else {
                            stringResource(R.string.loading_weather)
                        }
                        Text(
                            text = updatedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Text(
                            text = stringResource(R.string.auto_refresh_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(rotation),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.refresh_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF5A1A1A).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("banner_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.retry_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFDE68A)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_error_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Fermer",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingPlaceholder(accentColor: Color) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 56.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 3.dp,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = stringResource(R.string.loading_weather),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FullErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 44.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Données indisponibles",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E1720)
                ),
                modifier = Modifier.testTag("full_error_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.retry_action))
            }
        }
    }
}

@Composable
private fun rememberSpinRotation(isSpinning: Boolean) =
    if (isSpinning) {
        rememberInfiniteTransition(label = "refresh_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin_angle"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
