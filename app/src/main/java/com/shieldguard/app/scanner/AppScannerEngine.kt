package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.ConfidenceLevel
import com.shieldguard.app.domain.model.DetectionEngine
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.HeuristicFinding
import com.shieldguard.app.domain.model.InstalledAppProfile
import com.shieldguard.app.domain.model.RiskLevel
import kotlin.math.max
import kotlin.math.min

class AppScannerEngine {

    fun classifyRisk(score: Int): RiskLevel = when {
        score >= 60 -> RiskLevel.HIGH
        score >= 28 -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }

    fun computeConfidence(findings: List<HeuristicFinding>): ConfidenceLevel {
        if (findings.isEmpty()) return ConfidenceLevel.LOW
        val highCount = findings.count { it.confidence == ConfidenceLevel.HIGH }
        val maxWeight = findings.maxOfOrNull { it.weight } ?: 0
        return when {
            highCount >= 2 || maxWeight >= 30 -> ConfidenceLevel.HIGH
            findings.size >= 2 || maxWeight >= 18 -> ConfidenceLevel.MEDIUM
            else -> ConfidenceLevel.LOW
        }
    }

    fun evaluateApp(
        app: InstalledAppProfile,
        quarantinedPackages: Set<String> = emptySet()
    ): AppRiskResult {
        val findings = HeuristicRules.evaluateAll(app)
        val rawScore = findings.sumOf { it.weight }
        val score = min(100, max(0, rawScore))
        val level = classifyRisk(score)
        val confidence = computeConfidence(findings)

        val actions = buildList {
            if (app.hasDeviceAdmin && level != RiskLevel.LOW) {
                add("Deactivate Device Admin before uninstalling.")
            }
            if (app.hasAccessibilityService && level != RiskLevel.LOW) {
                add("Review and disable Accessibility access in Android Settings.")
            }
            if (app.hasNotificationListener && level != RiskLevel.LOW) {
                add("Revoke Notification access to protect OTP codes.")
            }
            if (level == RiskLevel.HIGH) {
                add("Quarantine any downloaded APK copy and uninstall via App Info.")
            } else if (level == RiskLevel.MEDIUM) {
                add("Audit dangerous permissions and confirm you recognize the developer.")
            } else {
                add("No immediate action needed; keep updated via official store.")
            }
        }

        val behavioralHits = findings.count { it.engine == DetectionEngine.ENGINE_A_BEHAVIORAL }
        val stealthHits = findings.count { it.engine == DetectionEngine.ENGINE_B_STEALTH }
        val isHidden = !app.hasLauncherIcon && !app.isSystemApp

        return AppRiskResult(
            app = app,
            riskScore = score,
            riskLevel = level,
            confidence = confidence,
            findings = findings,
            recommendedActions = actions,
            isQuarantined = app.packageName in quarantinedPackages,
            behavioralHits = behavioralHits,
            stealthHits = stealthHits,
            isHiddenApp = isHidden
        )
    }

    fun calculateDeviceScore(
        device: DeviceSecurityStatus,
        results: List<AppRiskResult>
    ): Int {
        var score = 100
        if (device.playProtectEnabled == false) score -= 14
        if (!device.screenLockEnabled) score -= 12
        if (!device.deviceEncrypted) score -= 12
        if (device.unknownSourcesRestricted == false) score -= 6
        if (device.developerOptionsEnabled) score -= 4
        if (device.adbEnabled) score -= 7
        if (device.rootIndicatorsFound.isNotEmpty()) score -= 15

        val active = results.filterNot { it.isQuarantined }
        val highCount = active.count { it.riskLevel == RiskLevel.HIGH }
        val mediumCount = active.count { it.riskLevel == RiskLevel.MEDIUM }
        score -= min(28, highCount * 10)
        score -= min(12, mediumCount * 3)
        return min(100, max(0, score))
    }
}
