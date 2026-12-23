package com.shieldguard.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shieldguard.app.ui.screens.AboutLimitationsScreen
import com.shieldguard.app.ui.screens.AppDetailsScreen
import com.shieldguard.app.ui.screens.DashboardScreen
import com.shieldguard.app.ui.screens.PrivacyPermissionsScreen
import com.shieldguard.app.ui.screens.ScanResultsScreen
import com.shieldguard.app.ui.screens.ScanScreen
import com.shieldguard.app.ui.screens.SettingsScreen
import com.shieldguard.app.ui.screens.ToolsScreen
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.theme.ShieldGuardTheme
import com.shieldguard.app.ui.viewmodel.MainViewModel

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object Scan : Screen("scan")
    data object Results : Screen("results")
    data object AppDetails : Screen("app_details")
    data object Tools : Screen("tools")
    data object Privacy : Screen("privacy")
    data object Settings : Screen("settings")
    data object About : Screen("about")
}

@Composable
fun ShieldGuardNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Jump straight to Tools -> Link & QR Shield when user shares a link from WhatsApp/SMS/Chrome
    LaunchedEffect(uiState.pendingSharedPayload) {
        if (!uiState.pendingSharedPayload.isNullOrBlank()) {
            navController.navigate(Screen.Tools.route) { launchSingleTop = true }
        }
    }

    val isDark = when (uiState.settings.themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    ShieldGuardTheme(darkTheme = isDark, languageTag = uiState.settings.languageTag) {
        val strings = LocalUiStrings.current
        val bottomItems = listOf(
            Triple(Screen.Dashboard, Icons.Filled.Dashboard, strings.navDashboard),
            Triple(Screen.Scan, Icons.Filled.Security, strings.navScan),
            Triple(Screen.Results, Icons.Filled.List, strings.navResults),
            Triple(Screen.Tools, Icons.Filled.Build, strings.navTools),
            Triple(Screen.Settings, Icons.Filled.Settings, strings.navSettings)
        )

        Scaffold(
            bottomBar = {
                NavigationBar {
                    bottomItems.forEach { (screen, icon, label) ->
                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = { navController.navigate(screen.route) { launchSingleTop = true } },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        uiState = uiState,
                        onQuickScan = {
                            viewModel.runScan(includeSystemApps = false)
                            navController.navigate(Screen.Results.route)
                        },
                        onOpenApkScan = { navController.navigate(Screen.Scan.route) },
                        onOpenToolsTab = { tabIndex ->
                            viewModel.requestToolsTab(tabIndex)
                            navController.navigate(Screen.Tools.route)
                        },
                        onSelectApp = { app ->
                            viewModel.selectApp(app)
                            navController.navigate(Screen.AppDetails.route)
                        },
                        onOpenPrivacy = { navController.navigate(Screen.Privacy.route) },
                        onOpenAbout = { navController.navigate(Screen.About.route) }
                    )
                }
                composable(Screen.Scan.route) {
                    ScanScreen(
                        uiState = uiState,
                        onStartScan = { includeSys -> viewModel.runScan(includeSys) },
                        onPickApk = { uri -> viewModel.inspectApkUri(uri) },
                        onQuarantineApk = { uri, name -> viewModel.quarantineApkUri(uri, name) },
                        onDeleteQuarantined = { name -> viewModel.deleteQuarantinedFile(name) },
                        onCheckVirusTotal = { sha -> viewModel.lookupSha256InVirusTotal(sha) },
                        onOpenResults = { navController.navigate(Screen.Results.route) }
                    )
                }
                composable(Screen.Results.route) {
                    ScanResultsScreen(
                        results = uiState.results,
                        scanHistory = uiState.scanHistory,
                        onSelectApp = { app ->
                            viewModel.selectApp(app)
                            navController.navigate(Screen.AppDetails.route)
                        }
                    )
                }
                composable(Screen.AppDetails.route) {
                    AppDetailsScreen(
                        result = uiState.selectedApp,
                        vtResult = uiState.vtResult,
                        isVtLoading = uiState.isVtLoading,
                        onCheckVirusTotal = { sha -> viewModel.lookupSha256InVirusTotal(sha) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Tools.route) {
                    ToolsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onSelectApp = { app ->
                            viewModel.selectApp(app)
                            navController.navigate(Screen.AppDetails.route)
                        }
                    )
                }
                composable(Screen.Privacy.route) {
                    PrivacyPermissionsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = viewModel,
                        settings = uiState.settings,
                        hasApiKey = uiState.hasApiKey,
                        statusMessage = uiState.statusMessage,
                        onOpenPrivacy = { navController.navigate(Screen.Privacy.route) },
                        onOpenAbout = { navController.navigate(Screen.About.route) }
                    )
                }
                composable(Screen.About.route) {
                    AboutLimitationsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
