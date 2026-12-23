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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.UserSettings
import com.shieldguard.app.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    settings: UserSettings,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    var apiKeyInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.updateTheme("LIGHT") }) { Text("Light") }
            OutlinedButton(onClick = { viewModel.updateTheme("DARK") }) { Text("Dark") }
            OutlinedButton(onClick = { viewModel.updateTheme("SYSTEM") }) { Text("System") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "OFF") }) { Text("No Schedule") }
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "DAILY") }) { Text("Daily") }
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "WEEKLY") }) { Text("Weekly") }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enable VirusTotal hash-only lookup")
            Switch(
                checked = settings.cloudLookupEnabled,
                onCheckedChange = { enabled -> viewModel.updateCloudConsent(enabled, enabled) }
            )
        }
        OutlinedTextField(
            value = apiKeyInput,
            onValueChange = { apiKeyInput = it },
            label = { Text("Optional VirusTotal API key (encrypted locally)") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { viewModel.saveApiKey(apiKeyInput); apiKeyInput = "" }) {
            Text("Save Key Securely")
        }
        OutlinedButton(onClick = { viewModel.updateSchedule(context, "OFF") }) { Text("No Schedule") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenPrivacy) { Text("Privacy Policy") }
            OutlinedButton(onClick = onOpenAbout) { Text("Limitations") }
        }
    }
}
