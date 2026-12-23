package com.shieldguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shieldguard.app.ui.navigation.ShieldGuardNavHost
import com.shieldguard.app.ui.theme.ShieldGuardTheme
import com.shieldguard.app.ui.viewmodel.MainViewModel
import com.shieldguard.app.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShieldGuardApp).container

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(container)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.settings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            ShieldGuardTheme(darkTheme = darkTheme) {
                ShieldGuardNavHost(viewModel = viewModel)
            }
        }
    }
}
