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
fun PrivacyPermissionsScreen(onBack: () -> Unit) {
    val s = LocalUiStrings.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (s.isEs) "Privacidad y Permisos" else "Privacy & Permissions",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        StatusRowCard(
            "QUERY_ALL_PACKAGES",
            if (s.isEs) "Requerido" else "Required",
            if (s.isEs) "Audita metadatos y permisos instalados únicamente de forma local." else "Inspects installed packages for local risk heuristics only."
        )
        StatusRowCard(
            "ACCESS_NETWORK_STATE",
            if (s.isEs) "Mínimo" else "Minimal",
            if (s.isEs) "Consulta metadatos Wi-Fi/VPN/DNS privado sin capturar tráfico." else "Checks Wi-Fi/VPN/Private DNS metadata only; no packet sniffing."
        )
        StatusRowCard(
            "INTERNET",
            if (s.isEs) "Solo opcional" else "Opt-in only",
            if (s.isEs) "Se usa únicamente si aceptas consultar el hash SHA-256 en VirusTotal." else "Used solely if you consent to VirusTotal SHA-256 hash lookups."
        )
        StatusRowCard(
            if (s.isEs) "Sin Cámara · Sin Anuncios" else "No Camera · No Ads",
            "0 Trackers",
            if (s.isEs) "El escáner QR usa Google Code Scanner sin permiso de cámara. Cero publicidad." else "QR uses zero-permission Google Code Scanner. Zero ads or analytics."
        )
        OutlinedButton(onClick = onBack) { Text(s.back) }
    }
}
