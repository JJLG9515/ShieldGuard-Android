package com.shieldguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.RiskLevel
import com.shieldguard.app.domain.model.ScanSummary
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.theme.LocalUiStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScanResultsScreen(
    results: List<AppRiskResult>,
    scanHistory: List<ScanSummary>,
    onSelectApp: (AppRiskResult) -> Unit
) {
    val s = LocalUiStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(results, query, filter) {
        val q = query.trim().lowercase()
        results.filter { item ->
            val matchesFilter = when (filter) {
                "HIGH" -> item.riskLevel == RiskLevel.HIGH
                "MEDIUM" -> item.riskLevel == RiskLevel.MEDIUM
                "LOW" -> item.riskLevel == RiskLevel.LOW
                "HIDDEN" -> item.isHiddenApp
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                item.app.appName.lowercase().contains(q) ||
                item.app.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (s.isEs) "Resultados del Escaneo" else "Scan Results",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(if (s.isEs) "Buscar app o paquete..." else "Search app or package...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to (if (s.isEs) "Todas (${results.size})" else "All (${results.size})"),
                "HIGH" to "${s.highRisk.substringBefore(" ")} (${results.count { it.riskLevel == RiskLevel.HIGH }})",
                "MEDIUM" to "${s.mediumRisk.substringBefore(" ")} (${results.count { it.riskLevel == RiskLevel.MEDIUM }})",
                "LOW" to "${s.lowRisk.substringBefore(" ")} (${results.count { it.riskLevel == RiskLevel.LOW }})",
                "HIDDEN" to "${s.hiddenApps} (${results.count { it.isHiddenApp }})"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = if (results.isEmpty()) {
                            if (s.isEs) "Ejecuta un escaneo rápido desde el Panel para ver resultados." else "Run a Quick Scan from Dashboard to inspect apps."
                        } else {
                            if (s.isEs) "Ninguna app coincide con el filtro." else "No matching apps found."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
            }
            items(filtered, key = { it.app.packageName }) { result ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectApp(result) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(result.app.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${result.app.packageName} · ${result.app.installerSource.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            RiskLabelText(result.riskLevel, result.riskScore)
                            Text(
                                text = "A:${result.behavioralHits} · B:${result.stealthHits}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (scanHistory.isNotEmpty()) {
                item {
                    Text(
                        text = if (s.isEs) "Historial Reciente" else "Recent History",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                items(scanHistory.take(5), key = { it.id }) { h ->
                    Text(
                        text = "${fmt.format(Date(h.timestampMillis))} · ${h.scanType} · Score ${h.securityScore}/100 · ${h.appsScanned} apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
