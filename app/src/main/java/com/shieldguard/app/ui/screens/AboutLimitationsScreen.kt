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
import com.shieldguard.app.ui.theme.LocalUiStrings

@Composable
fun AboutLimitationsScreen(onBack: () -> Unit) {
    val s = LocalUiStrings.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (s.isEs) "Acerca de y Limitaciones" else "About & Limitations",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        StatusRowCard(
            if (s.isEs) "Sin eliminación silenciosa" else "No Silent Removal",
            "Sandbox",
            if (s.isEs) "Por seguridad de Android, ninguna app normal puede borrar otras apps sin permiso del usuario." else "Android sandboxing prevents normal apps from deleting other apps or system binaries."
        )
        StatusRowCard(
            if (s.isEs) "Basado en evidencia" else "Evidence-Based Only",
            "Heurística",
            if (s.isEs) "Los niveles Bajo/Medio/Alto son indicadores de riesgo, nunca garantías absolutas." else "Risk labels reflect heuristic indicators, not guaranteed proof of malware."
        )
        StatusRowCard(
            if (s.isEs) "Cuándo restablecer de fábrica" else "When to Factory Reset",
            "SOS",
            if (s.isEs) "Si detectas root no autorizado o admins persistentes, respalda fotos y contactos y restablece el equipo." else "Consider a full reset after backing up photos/contacts if rooted compromise or unremovable admins appear."
        )
        OutlinedButton(onClick = onBack) { Text(s.back) }
    }
}
