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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.UserSettings
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    settings: UserSettings,
    hasApiKey: Boolean,
    statusMessage: String?,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalUiStrings.current
    var apiKeyInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (s.isEs) "Ajustes" else "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        statusMessage?.let { msg ->
            Text(msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }

        // Language
        Text(if (s.isEs) "Idioma" else "Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.updateLanguage("es") }) { Text("Español") }
            OutlinedButton(onClick = { viewModel.updateLanguage("en") }) { Text("English") }
        }

        // Theme
        Text(if (s.isEs) "Tema" else "Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.updateTheme("LIGHT") }) { Text(if (s.isEs) "Claro" else "Light") }
            OutlinedButton(onClick = { viewModel.updateTheme("DARK") }) { Text(if (s.isEs) "Oscuro" else "Dark") }
            OutlinedButton(onClick = { viewModel.updateTheme("SYSTEM") }) { Text(if (s.isEs) "Sistema" else "System") }
        }

        // Battery-Smart Scheduled Scans
        Text(
            if (s.isEs) "Escaneo Automático (Ahorro de batería)" else "Scheduled Scan (Battery-Smart)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "OFF", settings.scanWifiOnly) }) {
                Text(if (s.isEs) "No" else "Off")
            }
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "DAILY", settings.scanWifiOnly) }) {
                Text(if (s.isEs) "Diario" else "Daily")
            }
            OutlinedButton(onClick = { viewModel.updateSchedule(context, "WEEKLY", settings.scanWifiOnly) }) {
                Text(if (s.isEs) "Semanal" else "Weekly")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (s.isEs) "Ejecutar solo con Wi-Fi" else "Run on Wi-Fi only",
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = settings.scanWifiOnly,
                onCheckedChange = { wifi -> viewModel.updateSchedule(context, settings.scheduledScanInterval, wifi) }
            )
        }

        // Optional Cloud Hash Lookup
        Text(
            if (s.isEs) "Inteligencia en la Nube (Opcional · Solo Hash)" else "Optional Cloud Lookup (Hash-Only)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (s.isEs) "Permitir consultas SHA-256 en VirusTotal" else "Enable VirusTotal SHA-256 lookup",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = settings.cloudLookupEnabled,
                onCheckedChange = { enabled -> viewModel.updateCloudConsent(enabled, enabled) }
            )
        }
        OutlinedTextField(
            value = apiKeyInput,
            onValueChange = { apiKeyInput = it },
            visualTransformation = PasswordVisualTransformation(),
            label = {
                Text(
                    if (s.isEs) "Clave API VirusTotal (cifrada localmente)" else "VirusTotal API key (encrypted locally)"
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.saveApiKey(apiKeyInput); apiKeyInput = "" }) {
                Text(if (s.isEs) "Guardar clave" else "Save Key")
            }
            if (hasApiKey) {
                OutlinedButton(onClick = { viewModel.clearApiKey() }) {
                    Text(if (s.isEs) "Eliminar clave" else "Remove Key")
                }
            }
        }

        OutlinedButton(onClick = { viewModel.clearHistory() }, modifier = Modifier.fillMaxWidth()) {
            Text(if (s.isEs) "Borrar historial de escaneos" else "Clear Scan History")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f)) {
                Text(if (s.isEs) "Privacidad" else "Privacy")
            }
            OutlinedButton(onClick = onOpenAbout, modifier = Modifier.weight(1f)) {
                Text(if (s.isEs) "Límites" else "Limitations")
            }
        }
    }
}
