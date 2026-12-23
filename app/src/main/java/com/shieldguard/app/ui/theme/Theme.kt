package com.shieldguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val RiskHighColor = Color(0xFFB91C1C)
val RiskMediumColor = Color(0xFFB45309)
val RiskLowColor = Color(0xFF15803D)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    error = RiskHighColor,
    onError = Color.White,
    outline = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF14B8A6),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFEF4444),
    onError = Color(0xFF450A0A),
    outline = Color(0xFF334155)
)

data class UiStrings(
    val isEs: Boolean,
    val navDashboard: String,
    val navScan: String,
    val navResults: String,
    val navTools: String,
    val navSettings: String,
    val securityScore: String,
    val quickScan: String,
    val fullScan: String,
    val scanning: String,
    val highRisk: String,
    val mediumRisk: String,
    val lowRisk: String,
    val hiddenApps: String,
    val inspectApk: String,
    val checkVt: String,
    val back: String
)

val StringsEs = UiStrings(
    isEs = true,
    navDashboard = "Panel",
    navScan = "Escáner",
    navResults = "Resultados",
    navTools = "Herramientas",
    navSettings = "Ajustes",
    securityScore = "Puntuación de Seguridad",
    quickScan = "Escaneo Rápido",
    fullScan = "Escaneo Completo",
    scanning = "Analizando...",
    highRisk = "Riesgo alto",
    mediumRisk = "Riesgo medio",
    lowRisk = "Riesgo bajo",
    hiddenApps = "Ocultas",
    inspectApk = "Analizar archivo APK antes de instalar",
    checkVt = "Verificar hash SHA-256 en VirusTotal",
    back = "Volver"
)

val StringsEn = UiStrings(
    isEs = false,
    navDashboard = "Dashboard",
    navScan = "Scanner",
    navResults = "Results",
    navTools = "Tools",
    navSettings = "Settings",
    securityScore = "Security Score",
    quickScan = "Quick Scan",
    fullScan = "Full Scan",
    scanning = "Scanning...",
    highRisk = "High risk",
    mediumRisk = "Medium risk",
    lowRisk = "Low risk",
    hiddenApps = "Hidden",
    inspectApk = "Scan APK file before installing",
    checkVt = "Check SHA-256 hash on VirusTotal",
    back = "Back"
)

val LocalUiStrings = staticCompositionLocalOf { StringsEs }

@Composable
fun ShieldGuardTheme(
    darkTheme: Boolean,
    languageTag: String = "es",
    content: @Composable () -> Unit
) {
    val strings = if (languageTag == "en") StringsEn else StringsEs
    CompositionLocalProvider(LocalUiStrings provides strings) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
