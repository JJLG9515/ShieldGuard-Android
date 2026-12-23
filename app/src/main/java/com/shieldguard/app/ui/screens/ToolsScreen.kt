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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.InstallerSource
import com.shieldguard.app.ui.components.RiskLabelText
import com.shieldguard.app.ui.components.StatusRowCard
import com.shieldguard.app.ui.theme.LocalUiStrings
import com.shieldguard.app.ui.theme.RiskLowColor
import com.shieldguard.app.ui.theme.RiskMediumColor
import com.shieldguard.app.ui.viewmodel.MainUiState
import com.shieldguard.app.ui.viewmodel.MainViewModel
import com.shieldguard.app.utils.SettingsIntentHelper

@Composable
fun ToolsScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
    onSelectApp: (AppRiskResult) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val s = LocalUiStrings.current

    var activeTab by remember { mutableIntStateOf(0) }
    var linkInput by remember { mutableStateOf("http://192.168.1.44/banco-verificar-factura.apk") }
    var qrError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.requestedToolsTab) {
        uiState.requestedToolsTab?.let { idx ->
            activeTab = idx
            viewModel.consumeRequestedToolsTab()
        }
    }

    LaunchedEffect(uiState.pendingSharedPayload) {
        uiState.pendingSharedPayload?.let { shared ->
            linkInput = shared
            activeTab = 0
            viewModel.consumeSharedPayload()
        }
    }

    val tabs = if (s.isEs) {
        listOf("Enlaces y QR", "Spyware Dual", "Permisos", "Wi-Fi y DNS", "Guía")
    } else {
        listOf("Links & QR", "Dual Spyware", "Permissions", "Wi-Fi & DNS", "Checklist")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (s.isEs) "Herramientas de Ciberseguridad" else "Cybersecurity Tools",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label) }
                )
            }
        }

        when (activeTab) {
            // 0: Links & Zero-Permission QR Scanner
            0 -> {
                Text(
                    text = if (s.isEs) {
                        "Escudo antiestafas offline para enlaces, acortadores, APKs y códigos QR (sin permiso de cámara)."
                    } else {
                        "Offline anti-scam shield for URLs, shorteners, APK links, and QR codes (zero camera permission)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    label = { Text(if (s.isEs) "URL o contenido QR" else "URL or QR payload") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            qrError = null
                            viewModel.analyzeLinkOrQr(linkInput)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (s.isEs) "Analizar" else "Analyze")
                    }
                    OutlinedButton(
                        onClick = {
                            val pasted = clipboard.getText()?.text.orEmpty()
                            if (pasted.isNotBlank()) {
                                linkInput = pasted
                                viewModel.analyzeLinkOrQr(pasted)
                            }
                        }
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null)
                    }
                }

                OutlinedButton(
                    onClick = {
                        qrError = null
                        val scanner = GmsBarcodeScanning.getClient(context)
                        scanner.startScan()
                            .addOnSuccessListener { barcode ->
                                val raw = barcode.rawValue.orEmpty()
                                if (raw.isNotBlank()) {
                                    linkInput = raw
                                    viewModel.analyzeLinkOrQr(raw)
                                }
                            }
                            .addOnFailureListener {
                                qrError = if (s.isEs) {
                                    "Escáner QR de Google Play Services no disponible en este dispositivo."
                                } else {
                                    "Google Play Services QR scanner unavailable on this device."
                                }
                            }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Text(if (s.isEs) "Escanear código QR con cámara (sin permiso)" else "Scan QR Code (Zero-Permission)")
                }

                qrError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = RiskMediumColor)
                }

                uiState.lastLinkResult?.let { res ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(res.payloadType.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            RiskLabelText(res.riskLevel, res.riskScore)
                            Text(res.rawInput, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            Text(res.safeSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            res.reasons.forEach { r ->
                                Text("• $r", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 1: Dual-Engine Spyware & Hidden Apps
            1 -> {
                val results = uiState.results
                val hiddenApps = results.filter { it.isHiddenApp }
                val sideloaded = results.filter { it.app.installerSource == InstallerSource.UNKNOWN_SIDELOAD }
                val accessibilityApps = results.filter { it.app.hasAccessibilityService }
                val adminApps = results.filter { it.app.hasDeviceAdmin }
                val listenerApps = results.filter { it.app.hasNotificationListener }

                Text(
                    text = if (s.isEs) "Motor B · Apps Ocultas y Origen" else "Engine B · Hidden & Sideloaded",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                StatusRowCard(
                    title = if (s.isEs) "Apps sin icono en el lanzador" else "Apps without launcher icon",
                    value = "${hiddenApps.size} apps"
                )
                hiddenApps.take(5).forEach { app ->
                    Text(
                        text = "→ ${app.app.appName} (${app.app.packageName})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.clickable { onSelectApp(app) }
                    )
                }
                StatusRowCard(
                    title = if (s.isEs) "Instaladas fuera de la tienda" else "Installed outside app store",
                    value = "${sideloaded.size} apps"
                )

                Text(
                    text = if (s.isEs) "Motor A · Capacidades Sensibles" else "Engine A · Sensitive Capabilities",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                StatusRowCard(
                    title = if (s.isEs) "Servicios de Accesibilidad" else "Accessibility Services",
                    value = "${accessibilityApps.size} apps",
                    onClick = { SettingsIntentHelper.openByAction(context, "ACCESSIBILITY_SETTINGS") }
                )
                StatusRowCard(
                    title = if (s.isEs) "Administradores del Dispositivo" else "Device Administrators",
                    value = "${adminApps.size} apps",
                    onClick = { SettingsIntentHelper.openByAction(context, "SECURITY_SETTINGS") }
                )
                StatusRowCard(
                    title = if (s.isEs) "Lectores de Notificaciones (OTP)" else "Notification Listeners (OTP)",
                    value = "${listenerApps.size} apps",
                    onClick = { SettingsIntentHelper.openByAction(context, "NOTIFICATION_LISTENER_SETTINGS") }
                )
            }

            // 2: Sensitive Permission Audit
            2 -> {
                val categories = listOf(
                    "Camera" to "android.permission.CAMERA",
                    "Microphone" to "android.permission.RECORD_AUDIO",
                    "Location" to "android.permission.ACCESS_FINE_LOCATION",
                    "Background Location" to "android.permission.ACCESS_BACKGROUND_LOCATION",
                    "Contacts" to "android.permission.READ_CONTACTS",
                    "SMS" to "android.permission.READ_SMS"
                )
                categories.forEach { (label, perm) ->
                    val apps = uiState.results.filter { perm in it.app.dangerousPermissions }
                    StatusRowCard(
                        title = label,
                        value = "${apps.size} apps",
                        helper = apps.take(4).joinToString(", ") { it.app.appName }.ifBlank { null }
                    )
                }
            }

            // 3: Wi-Fi & Private DNS Safety
            3 -> {
                val d = uiState.deviceStatus
                StatusRowCard(
                    title = if (s.isEs) "Conexión Wi-Fi" else "Wi-Fi Transport",
                    value = if (d?.isWifiConnected == true) "Connected" else "Mobile/Offline",
                    icon = Icons.Filled.Wifi,
                    onClick = { SettingsIntentHelper.openByAction(context, "WIFI_SETTINGS") }
                )
                StatusRowCard(
                    title = "Private DNS (DNS-over-TLS)",
                    value = if (d?.isPrivateDnsActive == true) "Active" else "Off/Auto",
                    helper = d?.privateDnsServer ?: if (s.isEs) "Recomendado en Ajustes > Red > DNS privado." else "Recommended under Settings > Network > Private DNS.",
                    icon = Icons.Filled.Dns,
                    valueColor = if (d?.isPrivateDnsActive == true) RiskLowColor else RiskMediumColor,
                    onClick = { SettingsIntentHelper.openByAction(context, "WIRELESS_SETTINGS") }
                )
                StatusRowCard(
                    title = "VPN",
                    value = if (d?.isVpnActive == true) "Active" else "Inactive",
                    helper = if (s.isEs) "Útil en redes Wi-Fi públicas de cafés o aeropuertos." else "Recommended on public café or airport Wi-Fi.",
                    icon = Icons.Filled.VpnKey,
                    valueColor = if (d?.isVpnActive == true) RiskLowColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { SettingsIntentHelper.openByAction(context, "VPN_SETTINGS") }
                )
                StatusRowCard(
                    title = if (s.isEs) "Portal cautivo" else "Captive Portal",
                    value = if (d?.hasCaptivePortal == true) "Detected" else "Clear",
                    helper = if (d?.hasCaptivePortal == true) "Evita iniciar sesión en bancos en esta red." else "Sin avisos de portal cautivo.",
                    valueColor = if (d?.hasCaptivePortal == true) RiskMediumColor else RiskLowColor
                )
            }

            // 4: Security Checklist & Guidance
            else -> {
                StatusRowCard(
                    title = if (s.isEs) "1. Revisa APKs antes de instalar" else "1. Scan APKs before installing",
                    value = "APK",
                    helper = if (s.isEs) "Usa la pestaña Escáner para revisar permisos y firma SHA-256." else "Use the Scanner tab to check permissions and signer SHA-256."
                )
                StatusRowCard(
                    title = if (s.isEs) "2. Mantén Play Protect activo" else "2. Keep Play Protect enabled",
                    value = "Play",
                    helper = if (s.isEs) "Complementa la auditoría local con la verificación de Google Play." else "Pairs with local heuristics for official store apps."
                )
                StatusRowCard(
                    title = if (s.isEs) "3. Desactiva Fuentes Desconocidas" else "3. Restrict Unknown Sources",
                    value = "OS",
                    helper = if (s.isEs) "No permitas que navegadores o apps de chat instalen APKs." else "Block browsers and chat apps from installing unknown APKs."
                )
                StatusRowCard(
                    title = if (s.isEs) "4. Modo Seguro si algo resiste" else "4. Use Safe Mode for stubborn apps",
                    value = "SOS",
                    helper = if (s.isEs) "Si un Admin de Dispositivo no se deja quitar, inicia en Modo Seguro." else "Boot into Safe Mode to revoke abusive Device Admins."
                )
            }
        }
    }
}
