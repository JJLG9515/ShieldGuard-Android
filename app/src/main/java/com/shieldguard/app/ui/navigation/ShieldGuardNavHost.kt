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
import com.shieldguard.app.ui.viewmodel.MainViewModel

sealed class Screen(val route: String, val label: String) {
    data object Dashboard : Screen("dashboard", "Dashboard")
    data object Scan : Screen("scan", "Scan")
    data object Results : Screen("results", "Results")
    data object AppDetails : Screen("app_details", "App Details")
    data object Tools : Screen("tools", "Tools")
    data object Privacy : Screen("privacy", "Privacy")
    data object Settings : Screen("settings", "Settings")
    data object About : Screen("about", "About")
}

@Composable
fun ShieldGuardNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val bottomItems = listOf(
        Triple(Screen.Dashboard, Icons.Filled.Dashboard, "Dashboard"),
        Triple(Screen.Scan, Icons.Filled.Security, "Scan"),
        Triple(Screen.Results, Icons.Filled.List, "Results"),
        Triple(Screen.Tools, Icons.Filled.Build, "Tools"),
        Triple(Screen.Settings, Icons.Filled.Settings, "Settings")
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
                    onOpenTools = { navController.navigate(Screen.Tools.route) },
                    onOpenPrivacy = { navController.navigate(Screen.Privacy.route) },
                    onOpenAbout = { navController.navigate(Screen.About.route) }
                )
            }
            composable(Screen.Scan.route) {
                ScanScreen(
                    uiState = uiState,
                    onStartScan = { includeSys -> viewModel.runScan(includeSys) },
                    onPickApk = { uri -> viewModel.inspectApkUri(uri) },
                    onQuarantineApk = { uri, name -> viewModel.quarantineApkUri(uri, name) }
                )
            }
            composable(Screen.Results.route) {
                ScanResultsScreen(
                    results = uiState.results,
                    onSelectApp = { app ->
                        viewModel.selectApp(app)
                        navController.navigate(Screen.AppDetails.route)
                    }
                )
            }
            composable(Screen.AppDetails.route) {
                AppDetailsScreen(
                    result = uiState.selectedApp,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Tools.route) {
                ToolsScreen(results = uiState.results, deviceStatus = uiState.deviceStatus)
            }
            composable(Screen.Privacy.route) {
                PrivacyPermissionsScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    settings = uiState.settings,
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
