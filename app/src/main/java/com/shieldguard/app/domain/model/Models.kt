package com.shieldguard.app.domain.model

enum class RiskLevel { LOW, MEDIUM, HIGH }
enum class ConfidenceLevel { LOW, MEDIUM, HIGH }
enum class DetectionEngine { ENGINE_A_BEHAVIORAL, ENGINE_B_STEALTH }
enum class QrPayloadType { URL, WIFI_QR, SMS_QR, TEL_QR, URI_SCHEME }

enum class InstallerSource {
    PLAY_STORE,
    SYSTEM_PREINSTALLED,
    OEM_STORE,
    UNKNOWN_SIDELOAD,
    LOCAL_APK_FILE
}

data class InstalledAppProfile(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val sha256: String,
    val installerSource: InstallerSource,
    val installerPackage: String?,
    val apkPath: String?,
    val apkSizeBytes: Long,
    val isSystemApp: Boolean,
    val requestedPermissions: List<String>,
    val dangerousPermissions: List<String>,
    val hasAccessibilityService: Boolean,
    val hasDeviceAdmin: Boolean,
    val hasNotificationListener: Boolean,
    val hasOverlayPermission: Boolean,
    val hasVpnService: Boolean,
    val canInstallUnknownApps: Boolean,
    val hasLauncherIcon: Boolean,
    val usesCleartextTraffic: Boolean
)

data class HeuristicFinding(
    val ruleId: String,
    val title: String,
    val description: String,
    val weight: Int,
    val severity: RiskLevel,
    val confidence: ConfidenceLevel,
    val engine: DetectionEngine = DetectionEngine.ENGINE_A_BEHAVIORAL,
    val settingsAction: String? = null
)

data class AppRiskResult(
    val app: InstalledAppProfile,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val confidence: ConfidenceLevel,
    val findings: List<HeuristicFinding>,
    val recommendedActions: List<String>,
    val isQuarantined: Boolean = false,
    val behavioralHits: Int = 0,
    val stealthHits: Int = 0,
    val isHiddenApp: Boolean = false
)

data class LinkQrAnalysisResult(
    val rawInput: String,
    val payloadType: QrPayloadType,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val reasons: List<String>,
    val safeSummary: String
)

data class DeviceSecurityStatus(
    val playProtectCheckSupported: Boolean,
    val playProtectEnabled: Boolean?,
    val screenLockEnabled: Boolean,
    val deviceEncrypted: Boolean,
    val unknownSourcesRestricted: Boolean?,
    val developerOptionsEnabled: Boolean,
    val adbEnabled: Boolean,
    val rootIndicatorsFound: List<String>,
    val securityPatchLevel: String,
    val androidVersion: String,
    val isWifiConnected: Boolean,
    val isVpnActive: Boolean,
    val hasCaptivePortal: Boolean,
    val isPrivateDnsActive: Boolean = false,
    val privateDnsServer: String? = null,
    val dangerousPermissionsTotal: Int
)

data class ScanSummary(
    val id: Long = 0,
    val timestampMillis: Long,
    val scanType: String,
    val appsScanned: Int,
    val highRiskCount: Int,
    val mediumRiskCount: Int,
    val lowRiskCount: Int,
    val securityScore: Int,
    val durationMillis: Long
)

data class UserSettings(
    val themeMode: String = "SYSTEM",
    val languageTag: String = "es",
    val scheduledScanInterval: String = "OFF",
    val scanWifiOnly: Boolean = true,
    val cloudLookupEnabled: Boolean = false,
    val cloudConsentAccepted: Boolean = false,
    val showSystemApps: Boolean = false
)
