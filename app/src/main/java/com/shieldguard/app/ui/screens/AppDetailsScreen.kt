package com.shieldguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.utils.SettingsIntentHelper

@Composable
fun AppDetailsScreen(
    result: AppRiskResult?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    if (result == null) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("No app selected.")
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(result.app.appName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(result.app.packageName, style = MaterialTheme.typography.bodySmall)
        RiskLabelText(result.riskLevel, result.riskScore)
        Text("Confidence: ${result.confidence.name} · SHA-256: ${result.app.sha256}", style = MaterialTheme.typography.bodySmall)

        Text("Evidence & Rule Matches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (result.findings.isEmpty()) {
            Text("No risk rules triggered for this app.", style = MaterialTheme.typography.bodyMedium)
        } else {
            result.findings.forEach { finding ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${finding.ruleId} · ${finding.title}", fontWeight = FontWeight.SemiBold)
                        Text(finding.description, style = MaterialTheme.typography.bodySmall)
                        finding.settingsAction?.let { action ->
                            OutlinedButton(onClick = { SettingsIntentHelper.openByAction(context, action, result.app.packageName) }) {
                                Text("Open Relevant Settings")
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
            Text("Open App Info (Uninstall Manually)")
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to Results")
        }
    }
}
