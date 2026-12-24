package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.WeatherScreen
import com.example.ui.WeatherViewModel
import com.example.ui.theme.ZenithMeteoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ZenithMeteoTheme {
                val viewModel: WeatherViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.onAppResumed()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                WeatherScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.refresh() },
                    onToggleSearch = { viewModel.toggleSearch() },
                    onCloseSearch = { viewModel.closeSearch() },
                    onSearchQueryChange = { viewModel.onSearchQueryChanged(it) },
                    onSelectCity = { viewModel.selectCity(it) },
                    onDetectIpLocation = { viewModel.resetToIpLocation() },
                    onDismissError = { viewModel.dismissError() },
                    onSetDisplayMode = { viewModel.setDisplayMode(it) },
                    onToggleAmoled = { viewModel.toggleAmoledMode() }
                )
            }
        }
    }
}
