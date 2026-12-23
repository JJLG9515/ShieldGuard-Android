package com.shieldguard.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.security.HashLookupResult
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.theme.RiskHighColor
import com.shieldguard.app.ui.theme.RiskLowColor
import com.shieldguard.app.ui.theme.RiskMediumColor
import com.shieldguard.app.ui.viewmodel.MainUiState

@Composable
fun ScanScreen(
    uiState: MainUiState,
    onStartScan: (Boolean) -> Unit,
    onPickApk: (Uri) -> Unit,
    onQuarantineApk: (Uri, String) -> Unit,
    onDeleteQuarantined: (String) -> Unit,
    onCheckVirusTotal: (String) -> Unit,
    onOpenResults: () -> Unit
) {
    val s = LocalUiStrings.current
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
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (s.isEs) "Escáner de Apps y APK" else "App & APK Scanner",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (s.isEs) {
                "Analiza instaladores APK antes de ejecutarlos y audita apps instaladas sin subir archivos."
            } else {
                "Inspect APK installers before running them and audit installed apps with zero file uploads."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (uiState.isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        uiState.statusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Button(
            onClick = {
                onStartScan(false)
                onOpenResults()
            },
            enabled = !uiState.isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(s.quickScan)
        }

        OutlinedButton(
            onClick = {
                onStartScan(true)
                onOpenResults()
            },
            enabled = !uiState.isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.fullScan)
        }

        OutlinedButton(
            onClick = { apkPicker.launch(arrayOf("*/*")) },
            enabled = !uiState.isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Text(s.inspectApk)
        }

        uiState.lastApkInspection?.let { report ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(report.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    RiskLabelText(report.riskLevel, report.riskScore)

                    if (!report.parsedPackageName.isNullOrBlank()) {
                        Text(
                            text = "${report.parsedAppLabel ?: "APK"} (${report.parsedPackageName} · v${report.parsedVersionName ?: "?"})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "SHA-256: ${report.sha256}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                    report.signerSha256?.let { cert ->
                        Text(
                            text = "Signer: ${cert.take(24)}...",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (report.dangerousPermissions.isNotEmpty()) {
                        Text(
                            text = if (s.isEs) {
                                "Permisos peligrosos (${report.dangerousPermissions.size}): ${report.dangerousPermissions.take(5).joinToString { it.substringAfterLast(".") }}"
                            } else {
                                "Dangerous perms (${report.dangerousPermissions.size}): ${report.dangerousPermissions.take(5).joinToString { it.substringAfterLast(".") }}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RiskMediumColor
                        )
                    }

                    report.findings.forEach { finding ->
                        Text(
                            text = "[${finding.ruleId}] ${finding.title}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onCheckVirusTotal(report.sha256) },
                            enabled = !uiState.isVtLoading
                        ) {
                            Icon(Icons.Filled.CloudDone, contentDescription = null)
                            Text(if (uiState.isVtLoading) "..." else "VirusTotal")
                        }
                        lastPickedUri?.let { uri ->
                            OutlinedButton(onClick = { onQuarantineApk(uri, report.displayName) }) {
                                Text(if (s.isEs) "Aislar copia" else "Quarantine")
                            }
                        }
                    }

                    uiState.vtResult?.let { vt ->
                        when (vt) {
                            is HashLookupResult.Found -> Text(
                                text = "VirusTotal: ${vt.malicious} malicious · ${vt.suspicious} suspicious · ${vt.undetected} clean",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (vt.malicious > 0) RiskHighColor else RiskLowColor
                            )
                            HashLookupResult.NotFound -> Text(
                                text = "VirusTotal: hash not found in public database.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            is HashLookupResult.Disabled -> Text(
                                text = vt.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            is HashLookupResult.Error -> Text(
                                text = vt.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = RiskMediumColor
                            )
                        }
                    }
                }
            }
        }

        // Quarantine Vault
        Text(
            text = if (s.isEs) "Bóveda de Cuarentena (${uiState.quarantinedFiles.size})" else "Quarantine Vault (${uiState.quarantinedFiles.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (uiState.quarantinedFiles.isEmpty()) {
            Text(
                text = if (s.isEs) "No hay archivos aislados actualmente." else "No isolated copies currently stored.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            uiState.quarantinedFiles.forEach { file ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteQuarantined(file.name) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete quarantined copy")
                        }
                    }
                }
            }
        }
    }
}
