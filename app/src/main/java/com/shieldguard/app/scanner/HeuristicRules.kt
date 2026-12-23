package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.ConfidenceLevel
import com.shieldguard.app.domain.model.DetectionEngine
import com.shieldguard.app.domain.model.HeuristicFinding
import com.shieldguard.app.domain.model.InstalledAppProfile
import com.shieldguard.app.domain.model.InstallerSource
import com.shieldguard.app.domain.model.RiskLevel

object HeuristicRules {

    val DANGEROUS_PERMISSIONS: Set<String> = setOf(
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.CALL_PHONE",
        "android.permission.READ_CALL_LOG",
        "android.permission.READ_CONTACTS",
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.READ_PHONE_STATE",
        "android.permission.RECEIVE_BOOT_COMPLETED"
    )

    private val HIGH_SENSITIVITY_PERMISSIONS: Set<String> = setOf(
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA"
    )

    fun isObfuscatedPackageName(packageName: String): Boolean {
        val parts = packageName.lowercase().split(".").filter { it.isNotBlank() }
        if (parts.size < 2) return true

        val shortCount = parts.count { it.length <= 2 }
        if (parts.size >= 3 && shortCount >= 2 && parts.first() !in listOf("io", "me")) {
            return true
        }

        val hexRegex = Regex("^[a-f0-9]{10,}$")
        val digitsRegex = Regex("\\d{5,}")
        for (segment in parts) {
            if (hexRegex.matches(segment)) return true
            if (digitsRegex.containsMatchIn(segment)) return true
            if (segment.length >= 10) {
                val vowels = segment.count { it in "aeiou" }
                if (vowels.toDouble() / segment.length < 0.16) return true
            }
        }

        return Regex("^com\\.(android|google)\\.(update|sec|system|service|play)\\d+$")
            .matches(packageName.lowercase())
    }

    fun evaluateAll(app: InstalledAppProfile): List<HeuristicFinding> {
        val findings = mutableListOf<HeuristicFinding>()
        val isUnknownSource = app.installerSource == InstallerSource.UNKNOWN_SIDELOAD ||
            app.installerSource == InstallerSource.LOCAL_APK_FILE

        // Motor B: Origen externo
        if (isUnknownSource) {
            findings += HeuristicFinding(
                ruleId = "SG-001",
                title = "Instalada fuera de una tienda verificada",
                description = app.installerPackage?.let {
                    "Instalada por $it en lugar de Google Play o una tienda oficial."
                } ?: "No se registró un instalador de tienda verificado.",
                weight = 20,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_B_STEALTH,
                settingsAction = "MANAGE_UNKNOWN_APP_SOURCES"
            )
        }

        // Motor A: Combinaciones de capacidades de alto riesgo
        if (app.hasAccessibilityService && app.hasOverlayPermission && app.hasDeviceAdmin) {
            findings += HeuristicFinding(
                ruleId = "SG-002",
                title = "Accesibilidad + Superposición + Admin",
                description = "Triple combinación frecuente en troyanos bancarios y spyware.",
                weight = 42,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "ACCESSIBILITY_SETTINGS"
            )
        } else if (app.hasAccessibilityService && app.hasOverlayPermission) {
            findings += HeuristicFinding(
                ruleId = "SG-003",
                title = "Accesibilidad junto con superposición",
                description = "Puede leer la pantalla y mostrar ventanas engañosas al mismo tiempo.",
                weight = 28,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "MANAGE_OVERLAY_PERMISSION"
            )
        }

        if (app.hasAccessibilityService && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-004",
                title = "Servicio de Accesibilidad habilitado",
                description = "Puede leer texto en pantalla y realizar gestos. Verifica que lo activaste intencionalmente.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "ACCESSIBILITY_SETTINGS"
            )
        }

        if (app.hasDeviceAdmin && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-005",
                title = "Administrador del dispositivo activo",
                description = "Impide la desinstalación normal hasta desactivarlo en los ajustes de seguridad.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "SECURITY_SETTINGS"
            )
        }

        if (app.hasNotificationListener && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-006",
                title = "Acceso para leer notificaciones",
                description = "Puede leer notificaciones entrantes, incluidos códigos de un solo uso (OTP).",
                weight = 15,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "NOTIFICATION_LISTENER_SETTINGS"
            )
        }

        if (app.hasOverlayPermission && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-007",
                title = "Mostrar sobre otras apps activo",
                description = "Permite dibujar pantallas encima de otras aplicaciones.",
                weight = 12,
                severity = RiskLevel.LOW,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "MANAGE_OVERLAY_PERMISSION"
            )
        }

        if (app.canInstallUnknownApps && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-008",
                title = "Puede instalar APKs desconocidos (riesgo dropper)",
                description = "Puede solicitar la instalación de otros APK fuera de tiendas verificadas.",
                weight = 14,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "MANAGE_UNKNOWN_APP_SOURCES"
            )
        }

        // Motor B: Icono oculto / sigilo
        val sensitiveCount = app.dangerousPermissions.count { it in HIGH_SENSITIVITY_PERMISSIONS }
        if (!app.hasLauncherIcon && !app.isSystemApp && (sensitiveCount > 0 || app.hasAccessibilityService)) {
            findings += HeuristicFinding(
                ruleId = "SG-009",
                title = "Icono oculto con acceso sensible",
                description = "App externa sin icono en el inicio que mantiene privilegios sensibles.",
                weight = 22,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_B_STEALTH,
                settingsAction = "APPLICATION_DETAILS_SETTINGS"
            )
        }

        // Motor B: Nombre de paquete ofuscado
        if (!app.isSystemApp && isObfuscatedPackageName(app.packageName)) {
            findings += HeuristicFinding(
                ruleId = "SG-010",
                title = "Identificador de paquete ofuscado",
                description = "El paquete coincide con patrones aleatorios, hexadecimales o demasiado cortos.",
                weight = 16,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_B_STEALTH
            )
        }

        val hasSms = app.dangerousPermissions.any {
            it == "android.permission.READ_SMS" || it == "android.permission.RECEIVE_SMS"
        }
        val hasSurveillance = app.dangerousPermissions.any {
            it == "android.permission.RECORD_AUDIO" ||
                it == "android.permission.ACCESS_BACKGROUND_LOCATION" ||
                it == "android.permission.CAMERA"
        }
        if (hasSms && hasSurveillance && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-011",
                title = "SMS combinado con cámara/micrófono/ubicación",
                description = "Este grupo de permisos requiere revisión manual si no lo esperabas.",
                weight = 24,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "APPLICATION_DETAILS_SETTINGS"
            )
        } else if (sensitiveCount >= 3 && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-012",
                title = "Cantidad elevada de permisos sensibles",
                description = "Solicita $sensitiveCount permisos sensibles. Verifica que coincidan con su función.",
                weight = 12,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.LOW,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "APPLICATION_DETAILS_SETTINGS"
            )
        }

        if (app.usesCleartextTraffic && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-013",
                title = "Tráfico HTTP sin cifrar permitido",
                description = "La app permite conexiones HTTP sin cifrado en su manifiesto.",
                weight = 8,
                severity = RiskLevel.LOW,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL
            )
        }

        if (app.hasVpnService && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-014",
                title = if (isUnknownSource) "Servicio VPN de origen externo" else "Capacidad de servicio VPN",
                description = if (isUnknownSource) {
                    "Una app no verificada puede enrutar todo el tráfico de red del dispositivo."
                } else {
                    "Normal en VPNs de privacidad o filtros DNS; confirma que confías en el proveedor."
                },
                weight = if (isUnknownSource) 20 else 6,
                severity = if (isUnknownSource) RiskLevel.HIGH else RiskLevel.LOW,
                confidence = if (isUnknownSource) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
                engine = DetectionEngine.ENGINE_A_BEHAVIORAL,
                settingsAction = "VPN_SETTINGS"
            )
        }

        return findings.sortedByDescending { it.weight }
    }
}
