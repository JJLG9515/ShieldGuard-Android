package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.ConfidenceLevel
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

        // SG-001: Sideloaded provenance
        if (isUnknownSource) {
            findings += HeuristicFinding(
                ruleId = "SG-001",
                title = "Installed outside verified app store",
                description = app.installerPackage?.let {
                    "Installed by $it rather than Google Play or an OEM store."
                } ?: "No verified store installer metadata recorded.",
                weight = 20,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                settingsAction = "MANAGE_UNKNOWN_APP_SOURCES"
            )
        }

        // SG-002 / SG-003: High-risk capability combinations
        if (app.hasAccessibilityService && app.hasOverlayPermission && app.hasDeviceAdmin) {
            findings += HeuristicFinding(
                ruleId = "SG-002",
                title = "Accessibility + Overlay + Device Admin combination",
                description = "Triple capability set frequently seen in banking trojans and stalkerware.",
                weight = 42,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.HIGH,
                settingsAction = "ACCESSIBILITY_SETTINGS"
            )
        } else if (app.hasAccessibilityService && app.hasOverlayPermission) {
            findings += HeuristicFinding(
                ruleId = "SG-003",
                title = "Accessibility paired with screen overlay",
                description = "Can read screen content and render deceptive overlays simultaneously.",
                weight = 28,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                settingsAction = "MANAGE_OVERLAY_PERMISSION"
            )
        }

        if (app.hasAccessibilityService && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-004",
                title = "Accessibility service enabled",
                description = "Can observe on-screen text and perform UI actions. Verify you intentionally enabled it.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                settingsAction = "ACCESSIBILITY_SETTINGS"
            )
        }

        if (app.hasDeviceAdmin && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-005",
                title = "Device Administrator active",
                description = "Prevents normal uninstallation until deactivated in security settings.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                settingsAction = "SECURITY_SETTINGS"
            )
        }

        if (app.hasNotificationListener && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-006",
                title = "Notification Listener access granted",
                description = "Can read incoming notification text including one-time passcodes (OTPs).",
                weight = 15,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                settingsAction = "NOTIFICATION_LISTENER_SETTINGS"
            )
        }

        if (app.hasOverlayPermission && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-007",
                title = "Display over other apps enabled",
                description = "Allows drawing UI above other apps.",
                weight = 12,
                severity = RiskLevel.LOW,
                confidence = ConfidenceLevel.MEDIUM,
                settingsAction = "MANAGE_OVERLAY_PERMISSION"
            )
        }

        if (app.canInstallUnknownApps && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-008",
                title = "Can install unknown APKs",
                description = "Can request installation of additional APK files outside verified stores.",
                weight = 14,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.MEDIUM,
                settingsAction = "MANAGE_UNKNOWN_APP_SOURCES"
            )
        }

        val sensitiveCount = app.dangerousPermissions.count { it in HIGH_SENSITIVITY_PERMISSIONS }
        if (!app.hasLauncherIcon && !app.isSystemApp && (sensitiveCount > 0 || app.hasAccessibilityService)) {
            findings += HeuristicFinding(
                ruleId = "SG-009",
                title = "Hidden launcher icon with sensitive access",
                description = "Non-system app has no launcher activity while holding sensitive privileges.",
                weight = 22,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                settingsAction = "APPLICATION_DETAILS_SETTINGS"
            )
        }

        if (!app.isSystemApp && isObfuscatedPackageName(app.packageName)) {
            findings += HeuristicFinding(
                ruleId = "SG-010",
                title = "Obfuscated package identifier",
                description = "Package name matches random/hex or short-token patterns.",
                weight = 16,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.MEDIUM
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
                title = "SMS access combined with camera/mic/background location",
                description = "Permission cluster warrants manual review if unexpected.",
                weight = 24,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                settingsAction = "APPLICATION_DETAILS_SETTINGS"
            )
        }

        if (app.usesCleartextTraffic && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-013",
                title = "Cleartext HTTP traffic allowed",
                description = "App permits unencrypted HTTP requests in its manifest.",
                weight = 8,
                severity = RiskLevel.LOW,
                confidence = ConfidenceLevel.HIGH
            )
        }

        if (app.hasVpnService && !app.isSystemApp) {
            findings += HeuristicFinding(
                ruleId = "SG-014",
                title = if (isUnknownSource) "Sideloaded VPN service" else "VPN service capability",
                description = if (isUnknownSource) {
                    "Unverified app can route device network traffic."
                } else {
                    "Expected for privacy VPNs or DNS filters; confirm you trust the provider."
                },
                weight = if (isUnknownSource) 20 else 6,
                severity = if (isUnknownSource) RiskLevel.HIGH else RiskLevel.LOW,
                confidence = if (isUnknownSource) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
                settingsAction = "VPN_SETTINGS"
            )
        }

        return findings.sortedByDescending { it.weight }
    }
}
