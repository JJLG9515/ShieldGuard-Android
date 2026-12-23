package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.ConfidenceLevel
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.InstalledAppProfile
import com.shieldguard.app.domain.model.InstallerSource
import com.shieldguard.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppScannerEngineTest {

    private val engine = AppScannerEngine()

    private fun sampleApp(
        packageName: String = "org.example.notes",
        installerSource: InstallerSource = InstallerSource.PLAY_STORE,
        accessibility: Boolean = false,
        overlay: Boolean = false,
        deviceAdmin: Boolean = false,
        hasLauncherIcon: Boolean = true,
        dangerousPerms: List<String> = emptyList()
    ) = InstalledAppProfile(
        packageName = packageName,
        appName = "Sample App",
        versionName = "1.0.0",
        versionCode = 1,
        sha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        installerSource = installerSource,
        installerPackage = if (installerSource == InstallerSource.PLAY_STORE) "com.android.vending" else null,
        apkPath = null,
        apkSizeBytes = 5_000_000,
        isSystemApp = false,
        requestedPermissions = dangerousPerms,
        dangerousPermissions = dangerousPerms,
        hasAccessibilityService = accessibility,
        hasDeviceAdmin = deviceAdmin,
        hasNotificationListener = false,
        hasOverlayPermission = overlay,
        hasVpnService = false,
        canInstallUnknownApps = false,
        hasLauncherIcon = hasLauncherIcon,
        usesCleartextTraffic = false
    )

    @Test
    fun cleanPlayStoreApp_isLowRisk() {
        val result = engine.evaluateApp(sampleApp())
        assertEquals(RiskLevel.LOW, result.riskLevel)
        assertEquals(0, result.riskScore)
        assertTrue(result.findings.isEmpty())
    }

    @Test
    fun tripleCapabilityTrojan_isHighRiskWithHighConfidence() {
        val app = sampleApp(
            packageName = "com.a9f8e7d6c5b4.sync",
            installerSource = InstallerSource.UNKNOWN_SIDELOAD,
            accessibility = true,
            overlay = true,
            deviceAdmin = true,
            hasLauncherIcon = false,
            dangerousPerms = listOf("android.permission.READ_SMS", "android.permission.RECORD_AUDIO")
        )
        val result = engine.evaluateApp(app)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertEquals(ConfidenceLevel.HIGH, result.confidence)
        assertTrue(result.findings.any { it.ruleId == "SG-002" })
        assertTrue(result.findings.any { it.ruleId == "SG-009" })
        assertTrue(result.findings.any { it.ruleId == "SG-011" })
    }

    @Test
    fun obfuscatedPackageDetection_worksAccurately() {
        assertFalse(HeuristicRules.isObfuscatedPackageName("org.mozilla.firefox"))
        assertTrue(HeuristicRules.isObfuscatedPackageName("com.a.b.c"))
        assertTrue(HeuristicRules.isObfuscatedPackageName("com.android.update99441"))
    }

    @Test
    fun deviceSecurityScore_penalizesUnprotectedSettings() {
        val exposedDevice = DeviceSecurityStatus(
            playProtectCheckSupported = true,
            playProtectEnabled = false,
            screenLockEnabled = false,
            deviceEncrypted = true,
            unknownSourcesRestricted = false,
            developerOptionsEnabled = true,
            adbEnabled = true,
            rootIndicatorsFound = listOf("Found /system/bin/su"),
            securityPatchLevel = "2026-12-05",
            androidVersion = "Android 15 (API 35)",
            isWifiConnected = true,
            isVpnActive = false,
            hasCaptivePortal = false,
            dangerousPermissionsTotal = 4
        )
        val score = engine.calculateDeviceScore(exposedDevice, emptyList())
        assertTrue(score < 60)
    }

    @Test
    fun dualEngine_countsBehavioralAndStealthSeparately() {
        val app = sampleApp(
            packageName = "com.a.b.c",
            installerSource = InstallerSource.UNKNOWN_SIDELOAD,
            accessibility = true,
            hasLauncherIcon = false,
            dangerousPerms = listOf("android.permission.READ_SMS")
        )
        val result = engine.evaluateApp(app)
        assertTrue(result.behavioralHits >= 1)
        assertTrue(result.stealthHits >= 2)
        assertTrue(result.isHiddenApp)
    }
}
