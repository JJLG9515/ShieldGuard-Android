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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.ui.components.StatusRowCard

@Composable
fun PrivacyPermissionsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Privacy & Permissions", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        StatusRowCard("QUERY_ALL_PACKAGES", "Required", "Inspects installed packages for local risk heuristics only.")
        StatusRowCard("ACCESS_NETWORK_STATE", "Minimal", "Checks Wi-Fi/VPN/captive-portal metadata only; no packet inspection.")
        StatusRowCard("INTERNET", "Opt-in only", "Used solely if you consent to VirusTotal SHA-256 hash lookups.")
        StatusRowCard("Local-First Storage", "No Telemetry", "No analytics, no ad SDKs, and no background uploads.")
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}
