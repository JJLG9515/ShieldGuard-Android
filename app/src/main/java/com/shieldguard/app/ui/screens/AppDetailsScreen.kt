package com.shieldguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DetectionEngine
import com.shieldguard.app.security.HashLookupResult
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.theme.RiskHighColor
import com.shieldguard.app.ui.theme.RiskLowColor
import com.shieldguard.app.ui.theme.RiskMediumColor
import com.shieldguard.app.utils.SettingsIntentHelper

@Composable
fun AppDetailsScreen(
    result: AppRiskResult?,
    vtResult: HashLookupResult?,
    isVtLoading: Boolean,
    onCheckVirusTotal: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalUiStrings.current

    if (result == null) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (s.isEs) "No se seleccionó ninguna app." else "No app selected.")
            OutlinedButton(onClick = onBack) { Text(s.back) }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(result.app.appName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(result.app.packageName, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        RiskLabelText(result.riskLevel, result.riskScore)
        Text(
            text = "Motor A: ${result.behavioralHits} · Motor B: ${result.stealthHits} · ${result.confidence.name}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "SHA-256: ${result.app.sha256}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )

        if (result.app.sha256.length == 64) {
            OutlinedButton(
                onClick = { onCheckVirusTotal(result.app.sha256) },
                enabled = !isVtLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isVtLoading) "..." else s.checkVt)
            }
        }

        vtResult?.let { vt ->
            when (vt) {
                is HashLookupResult.Found -> Text(
                    "VirusTotal: ${vt.malicious} malicious · ${vt.suspicious} suspicious · ${vt.undetected} clean",
                    color = if (vt.malicious > 0) RiskHighColor else RiskLowColor,
                    fontWeight = FontWeight.SemiBold
                )
                HashLookupResult.NotFound -> Text("VirusTotal: hash not found.")
                is HashLookupResult.Disabled -> Text(vt.reason, color = MaterialTheme.colorScheme.onSurfaceVariant)
                is HashLookupResult.Error -> Text(vt.message, color = RiskMediumColor)
            }
        }

        Text(
            text = if (s.isEs) "Evidencia y Reglas Activadas" else "Evidence & Rule Matches",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (result.findings.isEmpty()) {
            Text(
                if (s.isEs) "No se activaron reglas de riesgo para esta app." else "No risk rules triggered for this app.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            result.findings.forEach { finding ->
                val engineLabel = if (finding.engine == DetectionEngine.ENGINE_B_STEALTH) {
                    if (s.isEs) "Motor B · Ocultas/Origen" else "Engine B · Stealth/Source"
                } else {
                    if (s.isEs) "Motor A · Comportamiento" else "Engine A · Behavioral"
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(engineLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("${finding.ruleId} · ${finding.title}", fontWeight = FontWeight.SemiBold)
                        Text(finding.description, style = MaterialTheme.typography.bodySmall)
                        finding.settingsAction?.let { action ->
                            OutlinedButton(onClick = { SettingsIntentHelper.openByAction(context, action, result.app.packageName) }) {
                                Text(if (s.isEs) "Abrir ajustes correspondientes" else "Open Relevant Settings")
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { SettingsIntentHelper.openAppDetails(context, result.app.packageName) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (s.isEs) "Abrir Info de App (desinstalar manualmente)" else "Open App Info (Uninstall Manually)")
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(s.back)
        }
    }
}
