package com.shieldguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.ui.components.StatusRowCard
import com.shieldguard.app.utils.SettingsIntentHelper

@Composable
fun ToolsScreen(
    results: List<AppRiskResult>,
    deviceStatus: DeviceSecurityStatus?
) {
    val context = LocalContext.current
    val accessibilityApps = results.filter { it.app.hasAccessibilityService }
    val adminApps = results.filter { it.app.hasDeviceAdmin }
    val listenerApps = results.filter { it.app.hasNotificationListener }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Cybersecurity Tools", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        StatusRowCard("Accessibility Services", "${accessibilityApps.size} apps")
        StatusRowCard("Device Administrators", "${adminApps.size} apps")
        StatusRowCard("Notification Listeners", "${listenerApps.size} apps")
        StatusRowCard(
            "Network Safety (No Packet Sniffing)",
            if (deviceStatus?.isVpnActive == true) "VPN Active" else "Standard Transport",
            if (deviceStatus?.hasCaptivePortal == true) "Captive portal detected — avoid sensitive logins." else "Verify Wi-Fi encryption before banking."
        )
        OutlinedButton(onClick = { SettingsIntentHelper.openByAction(context, "ACCESSIBILITY_SETTINGS") }) {
            Text("Review Accessibility Settings")
        }
        OutlinedButton(onClick = { SettingsIntentHelper.openByAction(context, "NOTIFICATION_LISTENER_SETTINGS") }) {
            Text("Review Notification Listeners")
        }
    }
}
