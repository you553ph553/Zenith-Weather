package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SavedCity
import com.example.data.WeatherForecast
import com.example.data.WeatherPreferences
import com.example.data.WeatherRepository
import com.example.widget.GradientWeatherWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppDisplayMode {
    PHONE,
    AUTO_FULLSCREEN,
    WIDGET_PREVIEW
}

data class WeatherUiState(
    val displayMode: AppDisplayMode = AppDisplayMode.PHONE,
    val isAmoledMode: Boolean = false,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val forecast: WeatherForecast? = null,
    val lastUpdatedLabel: String? = null,
    val errorMessage: String? = null,
    val isSearchExpanded: Boolean = false,
    val searchQuery: String = "",
    val isSearchingCities: Boolean = false,
    val searchResults: List<SavedCity> = emptyList(),
    val searchError: String? = null
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = WeatherPreferences(application.applicationContext)
    private val repository = WeatherRepository(prefs)

    private val _uiState = MutableStateFlow(
        WeatherUiState(isAmoledMode = prefs.isAmoledMode())
    )
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var currentCity: SavedCity? = null
    private var lastFetchMillis: Long = 0L
    private var searchJob: Job? = null
    private var autoRefreshJob: Job? = null

    init {
        loadInitialWeather()
        startAutoRefreshTicker()
    }

    fun setDisplayMode(mode: AppDisplayMode) {
        _uiState.update { it.copy(displayMode = mode, isSearchExpanded = false) }
    }

    fun toggleAmoledMode() {
        val next = !_uiState.value.isAmoledMode
        prefs.saveAmoledMode(next)
        _uiState.update { it.copy(isAmoledMode = next) }
    }

    private fun startAutoRefreshTicker() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(AUTO_REFRESH_INTERVAL_MS)
                refresh(silentIfRecent = false)
            }
        }
    }

    fun onAppResumed() {
        if (lastFetchMillis == 0L) return
        val elapsed = System.currentTimeMillis() - lastFetchMillis
        if (elapsed >= RESUME_REFRESH_MIN_GAP_MS) {
            refresh(silentIfRecent = false)
        }
    }

    fun loadInitialWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
            val resolvedCity = repository.resolveInitialCity(forceIpDetection = false)
            currentCity = resolvedCity
            fetchForCity(resolvedCity, isManualRefresh = false)
        }
    }

    fun refresh(silentIfRecent: Boolean = false) {
        val city = currentCity
        if (city == null) {
            loadInitialWeather()
            return
        }
        if (_uiState.value.isRefreshing) return
        if (silentIfRecent && System.currentTimeMillis() - lastFetchMillis < RESUME_REFRESH_MIN_GAP_MS) {
            return
        }
        viewModelScope.launch {
            fetchForCity(city, isManualRefresh = true)
        }
    }

    fun toggleSearch() {
        _uiState.update { state ->
            val next = !state.isSearchExpanded
            state.copy(
                isSearchExpanded = next,
                searchError = null,
                searchQuery = if (!next) "" else state.searchQuery,
                searchResults = if (!next) emptyList() else state.searchResults
            )
        }
    }

    fun closeSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                isSearchExpanded = false,
                searchQuery = "",
                searchResults = emptyList(),
                isSearchingCities = false,
                searchError = null
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()

        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearchingCities = false) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(320L)
            _uiState.update { it.copy(isSearchingCities = true, searchError = null) }
            runCatching {
                repository.searchCities(query)
            }.onSuccess { cities ->
                _uiState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = cities,
                        searchError = null
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = emptyList(),
                        searchError = "La recherche de ville a échoué. Vérifiez votre connexion."
                    )
                }
            }
        }
    }

    fun selectCity(city: SavedCity) {
        repository.persistCity(city)
        currentCity = city
        closeSearch()
        viewModelScope.launch {
            fetchForCity(city, isManualRefresh = true)
        }
    }

    fun resetToIpLocation() {
        repository.clearPersistedCity()
        closeSearch()
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val detected = repository.resolveInitialCity(forceIpDetection = true)
            currentCity = detected
            fetchForCity(detected, isManualRefresh = true)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun fetchForCity(city: SavedCity, isManualRefresh: Boolean) {
        _uiState.update {
            it.copy(
                isInitialLoading = it.forecast == null,
                isRefreshing = it.forecast != null || isManualRefresh,
                errorMessage = null
            )
        }
        runCatching {
            repository.fetchForecast(city)
        }.onSuccess { forecast ->
            lastFetchMillis = forecast.fetchedAtMillis
            prefs.saveSnapshot(forecast)
            GradientWeatherWidgetProvider.notifyAllWidgets(getApplication())
            val timeLabel = formatUpdateTime(forecast.fetchedAtMillis)
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    forecast = forecast,
                    lastUpdatedLabel = timeLabel,
                    errorMessage = null
                )
            }
        }.onFailure {
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    errorMessage = "Impossible d'actualiser la météo pour ${city.name}. Vérifiez votre connexion internet et réessayez."
                )
            }
        }
    }

    private fun formatUpdateTime(millis: Long): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.FRENCH)
        return formatter.format(Date(millis))
    }

    companion object {
        private const val AUTO_REFRESH_INTERVAL_MS = 30L * 60L * 1000L
        private const val RESUME_REFRESH_MIN_GAP_MS = 60L * 1000L
    }
}
