package com.shieldguard.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.viewmodel.MainUiState

@Composable
fun ScanScreen(
    uiState: MainUiState,
    onStartScan: (Boolean) -> Unit,
    onPickApk: (Uri) -> Unit,
    onQuarantineApk: (Uri, String) -> Unit
) {
    var lastPickedUri by remember { mutableStateOf<Uri?>(null) }
    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lastPickedUri = uri
            onPickApk(uri)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("App & APK Scanner", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Runs local heuristic rules without uploading app lists or APK files.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (uiState.isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Button(
            onClick = { onStartScan(false) },
            enabled = !uiState.isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Quick Scan (User Apps)")
        }

        OutlinedButton(
            onClick = { onStartScan(true) },
            enabled = !uiState.isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Full Scan (Include System Apps)")
        }

        OutlinedButton(
            onClick = { apkPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Inspect Local APK File (SAF)")
        }

        uiState.lastApkInspection?.let { report ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(report.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    RiskLabelText(report.riskLevel, report.riskScore)
                    Text("SHA-256: ${report.sha256}", style = MaterialTheme.typography.bodySmall)
                    report.findings.forEach { finding ->
                        Text("• ${finding.ruleId}: ${finding.title}", style = MaterialTheme.typography.bodySmall)
                    }
                    lastPickedUri?.let { uri ->
                        OutlinedButton(onClick = { onQuarantineApk(uri, report.displayName) }) {
                            Text("Save Isolated Quarantine Copy")
                        }
                    }
                }
            }
        }
    }
}
