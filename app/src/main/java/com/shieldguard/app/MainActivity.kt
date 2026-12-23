package com.shieldguard.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shieldguard.app.ui.navigation.ShieldGuardNavHost
import com.shieldguard.app.ui.theme.ShieldGuardTheme
import com.shieldguard.app.ui.viewmodel.MainViewModel
import com.shieldguard.app.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    private var mainViewModel: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShieldGuardApp).container
        val initialShared = extractSharedText(intent)

        setContent {
            val vm: MainViewModel = viewModel(
                factory = MainViewModelFactory(container)
            )
            mainViewModel = vm
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(initialShared) {
                if (!initialShared.isNullOrBlank() && !uiState.handledInitialShare) {
                    vm.receiveSharedPayload(initialShared, isInitial = true)
                }
            }

            val darkTheme = when (uiState.settings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            ShieldGuardTheme(darkTheme = darkTheme, languageTag = uiState.settings.languageTag) {
                ShieldGuardNavHost(viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { shared ->
            mainViewModel?.receiveSharedPayload(shared, isInitial = false)
        }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
