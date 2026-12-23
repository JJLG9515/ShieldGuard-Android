package com.shieldguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.ui.components.StatusRowCard
import com.shieldguard.app.ui.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onQuickScan: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val device = uiState.deviceStatus
    val lastScan = uiState.scanHistory.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ShieldGuard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Local-first Android posture check. Evidence-based findings only.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Security Score", style = MaterialTheme.typography.labelLarge)
                Text(
                    "${uiState.securityScore} / 100",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(onClick = onQuickScan, modifier = Modifier.fillMaxWidth()) {
                    Text(if (uiState.isScanning) "Scanning..." else "Quick Scan")
                }
            }
        }

        Text("Device Protection Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        StatusRowCard("Play Protect", if (device?.playProtectCheckSupported == true) "Play Store present (manual verify)" else "Unavailable")
        StatusRowCard("Screen Lock", if (device?.screenLockEnabled == true) "Protected" else "Not configured")
        StatusRowCard("Device Encryption", if (device?.deviceEncrypted == true) "Active" else "Review required")
        StatusRowCard("Unknown Sources", "Review per app in Settings")
        StatusRowCard("Developer Options / ADB", "Dev: ${if (device?.developerOptionsEnabled == true) "On" else "Off"} · ADB: ${if (device?.adbEnabled == true) "On" else "Off"}")
        StatusRowCard("Root Indicators", if (device?.rootIndicatorsFound.isNullOrEmpty()) "None found" else "${device?.rootIndicatorsFound?.size} indicator(s)")
        StatusRowCard("OS Security Patch", device?.securityPatchLevel ?: "Unknown")
        StatusRowCard("Dangerous Permissions", "${device?.dangerousPermissionsTotal ?: 0} across scanned apps")

        if (lastScan != null) {
            StatusRowCard(
                "Recent Scan",
                "${lastScan.appsScanned} apps",
                "High: ${lastScan.highRiskCount} · Medium: ${lastScan.mediumRiskCount} · Low: ${lastScan.lowRiskCount}"
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenTools, modifier = Modifier.weight(1f)) { Text("Tools") }
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f)) { Text("Privacy") }
            OutlinedButton(onClick = onOpenAbout, modifier = Modifier.weight(1f)) { Text("Limits") }
        }
    }
}
