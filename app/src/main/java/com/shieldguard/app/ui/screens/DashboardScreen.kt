package com.shieldguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.RiskLevel
import com.shieldguard.app.ui.components.PillarTile
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.components.SecurityScoreGauge
import com.shieldguard.app.ui.components.StatusRowCard
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.theme.RiskHighColor
import com.shieldguard.app.ui.theme.RiskLowColor
import com.shieldguard.app.ui.theme.RiskMediumColor
import com.shieldguard.app.ui.viewmodel.MainUiState
import com.shieldguard.app.utils.SettingsIntentHelper

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onQuickScan: () -> Unit,
    onOpenApkScan: () -> Unit,
    onOpenToolsTab: (Int) -> Unit,
    onSelectApp: (AppRiskResult) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalUiStrings.current
    val device = uiState.deviceStatus
    val highCount = uiState.results.count { it.riskLevel == RiskLevel.HIGH }
    val medCount = uiState.results.count { it.riskLevel == RiskLevel.MEDIUM }
    val hiddenCount = uiState.results.count { it.isHiddenApp }
    val priorityApps = uiState.results.filter { it.riskLevel != RiskLevel.LOW }.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "ShieldGuard",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (s.isEs) {
                    "Ligero · Sin anuncios · Privacidad local primero"
                } else {
                    "Lightweight · Zero ads · Local-first privacy"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Hero Score Gauge Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    SecurityScoreGauge(score = uiState.securityScore)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.securityScore,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (s.isEs) {
                                "Motor dual heurístico + inspección APK sin bases pesadas."
                            } else {
                                "Dual heuristic engine + APK checks with zero heavy DBs."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${s.highRisk.substringBefore(" ")}: $highCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (highCount > 0) RiskHighColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${s.mediumRisk.substringBefore(" ")}: $medCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (medCount > 0) RiskMediumColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${s.hiddenApps}: $hiddenCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hiddenCount > 0) RiskMediumColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Button(
                    onClick = onQuickScan,
                    enabled = !uiState.isScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(if (uiState.isScanning) s.scanning else s.quickScan)
                }
            }
        }

        // 4 Core Protection Pillars
        Text(
            text = if (s.isEs) "Escudos de Protección" else "Protection Pillars",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            PillarTile(
                icon = Icons.Filled.FolderOpen,
                title = if (s.isEs) "Escáner APK" else "APK Shield",
                subtitle = if (s.isEs) "Antes de instalar" else "Pre-install check",
                onClick = onOpenApkScan,
                modifier = Modifier.weight(1f)
            )
            PillarTile(
                icon = Icons.Filled.QrCodeScanner,
                title = if (s.isEs) "Enlaces y QR" else "Links & QR",
                subtitle = if (s.isEs) "Antiestafas offline" else "Offline anti-scam",
                onClick = { onOpenToolsTab(0) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            PillarTile(
                icon = Icons.Filled.BugReport,
                title = if (s.isEs) "Motor Dual" else "Dual Engine",
                subtitle = if (s.isEs) "Spyware y ocultas" else "Spyware & stealth",
                onClick = { onOpenToolsTab(1) },
                modifier = Modifier.weight(1f)
            )
            PillarTile(
                icon = Icons.Filled.Wifi,
                title = if (s.isEs) "Wi-Fi y DNS" else "Wi-Fi & DNS",
                subtitle = if (device?.isVpnActive == true) "VPN activa" else if (s.isEs) "Red pública" else "Public safety",
                onClick = { onOpenToolsTab(3) },
                modifier = Modifier.weight(1f)
            )
        }

        if (priorityApps.isNotEmpty()) {
            Text(
                text = if (s.isEs) "Hallazgos Prioritarios" else "Priority Findings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            priorityApps.forEach { result ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(result.app.appName, fontWeight = FontWeight.SemiBold)
                            RiskLabelText(result.riskLevel, result.riskScore)
                        }
                        OutlinedButton(onClick = { onSelectApp(result) }) {
                            Text(if (s.isEs) "Ver" else "Review")
                        }
                    }
                }
            }
        }

        // Device Posture Summary
        Text(
            text = if (s.isEs) "Postura del Dispositivo" else "Device Posture",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        StatusRowCard(
            title = "Play Protect",
            value = if (device?.playProtectCheckSupported == true) {
                if (s.isEs) "Verificar" else "Verify"
            } else "N/A",
            icon = Icons.Filled.Shield,
            valueColor = MaterialTheme.colorScheme.primary
        )
        StatusRowCard(
            title = if (s.isEs) "Bloqueo de pantalla" else "Screen Lock",
            value = if (device?.screenLockEnabled == true) {
                if (s.isEs) "Protegido" else "Protected"
            } else {
                if (s.isEs) "Revisar" else "Not set"
            },
            icon = Icons.Filled.Lock,
            valueColor = if (device?.screenLockEnabled == true) RiskLowColor else RiskHighColor,
            onClick = { SettingsIntentHelper.openByAction(context, "SECURITY_SETTINGS") }
        )
        StatusRowCard(
            title = if (s.isEs) "Cifrado del almacenamiento" else "Storage Encryption",
            value = if (device?.deviceEncrypted == true) {
                if (s.isEs) "Activo" else "Active"
            } else {
                if (s.isEs) "Revisar" else "Review"
            },
            icon = Icons.Filled.Key,
            valueColor = if (device?.deviceEncrypted == true) RiskLowColor else RiskMediumColor
        )
        StatusRowCard(
            title = if (s.isEs) "Opciones de desarrollador / ADB" else "Dev Options / ADB",
            value = if (device?.developerOptionsEnabled == false && device.adbEnabled == false) {
                if (s.isEs) "Seguro" else "Off"
            } else {
                if (s.isEs) "Activo" else "On"
            },
            icon = Icons.Filled.Terminal,
            valueColor = if (device?.developerOptionsEnabled == false && device.adbEnabled == false) RiskLowColor else RiskMediumColor
        )
        StatusRowCard(
            title = if (s.isEs) "Parche de seguridad SO" else "OS Security Patch",
            value = device?.securityPatchLevel ?: "Unknown",
            helper = device?.androidVersion,
            icon = Icons.Filled.Refresh,
            valueColor = MaterialTheme.colorScheme.primary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f)) {
                Text(if (s.isEs) "Privacidad" else "Privacy")
            }
            OutlinedButton(onClick = onOpenAbout, modifier = Modifier.weight(1f)) {
                Text(if (s.isEs) "Límites" else "Limits")
            }
        }
    }
}
