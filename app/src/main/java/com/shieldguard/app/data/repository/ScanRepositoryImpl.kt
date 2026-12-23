package com.shieldguard.app.data.repository

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.shieldguard.app.data.db.ScanHistoryDao
import com.shieldguard.app.data.db.ScanHistoryEntity
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.InstalledAppProfile
import com.shieldguard.app.domain.model.InstallerSource
import com.shieldguard.app.domain.model.RiskLevel
import com.shieldguard.app.domain.model.ScanSummary
import com.shieldguard.app.domain.repository.ScanRepository
import com.shieldguard.app.scanner.AppScannerEngine
import com.shieldguard.app.scanner.HeuristicRules
import com.shieldguard.app.security.QuarantineManager
import com.shieldguard.app.utils.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class ScanRepositoryImpl(
    private val context: Context,
    private val scanDao: ScanHistoryDao,
    private val scannerEngine: AppScannerEngine,
    private val quarantineManager: QuarantineManager
) : ScanRepository {

    override fun observeScanHistory(): Flow<List<ScanSummary>> =
        scanDao.observeAll().map { entities ->
            entities.map {
                ScanSummary(
                    id = it.id,
                    timestampMillis = it.timestampMillis,
                    scanType = it.scanType,
                    appsScanned = it.appsScanned,
                    highRiskCount = it.highRiskCount,
                    mediumRiskCount = it.mediumRiskCount,
                    lowRiskCount = it.lowRiskCount,
                    securityScore = it.securityScore,
                    durationMillis = it.durationMillis
                )
            }
        }

    override suspend fun runFullDeviceScan(
        deviceStatus: DeviceSecurityStatus,
        includeSystemApps: Boolean
    ): Pair<ScanSummary, List<AppRiskResult>> = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val pm = context.packageManager

        val enabledAccessibility = getEnabledAccessibilityPackages()
        val activeAdmins = getDeviceAdminPackages()
        val notificationListeners = getNotificationListenerPackages()
        val quarantinedNames = quarantineManager.listQuarantinedFiles().map { it.name }.toSet()

        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        val packages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags)
        }

        val results = packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem && !includeSystemApps) return@mapNotNull null

            val requested = pkg.requestedPermissions?.toList().orEmpty()
            val dangerous = requested.filter { it in HeuristicRules.DANGEROUS_PERMISSIONS }
            val installerPkg = getInstallerPackage(pm, pkg.packageName)
            val source = classifyInstaller(isSystem, installerPkg)
            val apkFile = appInfo.sourceDir?.let(::File)
            val sha256 = apkFile?.takeIf { it.canRead() && it.length() < 80_000_000L }
                ?.let { runCatching { HashUtils.sha256File(it) }.getOrDefault("unavailable") }
                ?: "unavailable"

            val hasVpn = pkg.services?.any {
                it.permission == "android.permission.BIND_VPN_SERVICE"
            } == true

            val profile = InstalledAppProfile(
                packageName = pkg.packageName,
                appName = appInfo.loadLabel(pm).toString(),
                versionName = pkg.versionName ?: "unknown",
                versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkg.longVersionCode
                } else {
                    @Suppress("DEPRECATION") pkg.versionCode.toLong()
                },
                sha256 = sha256,
                installerSource = source,
                installerPackage = installerPkg,
                apkPath = appInfo.sourceDir,
                apkSizeBytes = apkFile?.length() ?: 0L,
                isSystemApp = isSystem,
                requestedPermissions = requested,
                dangerousPermissions = dangerous,
                hasAccessibilityService = pkg.packageName in enabledAccessibility,
                hasDeviceAdmin = pkg.packageName in activeAdmins,
                hasNotificationListener = pkg.packageName in notificationListeners,
                hasOverlayPermission = requested.contains("android.permission.SYSTEM_ALERT_WINDOW"),
                hasVpnService = hasVpn,
                canInstallUnknownApps = requested.contains("android.permission.REQUEST_INSTALL_PACKAGES"),
                hasLauncherIcon = pm.getLaunchIntentForPackage(pkg.packageName) != null,
                usesCleartextTraffic = (appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0
            )
            scannerEngine.evaluateApp(profile, quarantinedNames)
        }.sortedByDescending { it.riskScore }

        val duration = System.currentTimeMillis() - startMs
        val securityScore = scannerEngine.calculateDeviceScore(deviceStatus, results)
        val summary = ScanSummary(
            timestampMillis = System.currentTimeMillis(),
            scanType = if (includeSystemApps) "FULL" else "QUICK",
            appsScanned = results.size,
            highRiskCount = results.count { it.riskLevel == RiskLevel.HIGH },
            mediumRiskCount = results.count { it.riskLevel == RiskLevel.MEDIUM },
            lowRiskCount = results.count { it.riskLevel == RiskLevel.LOW },
            securityScore = securityScore,
            durationMillis = duration
        )

        val insertedId = scanDao.insert(
            ScanHistoryEntity(
                timestampMillis = summary.timestampMillis,
                scanType = summary.scanType,
                appsScanned = summary.appsScanned,
                highRiskCount = summary.highRiskCount,
                mediumRiskCount = summary.mediumRiskCount,
                lowRiskCount = summary.lowRiskCount,
                securityScore = summary.securityScore,
                durationMillis = summary.durationMillis
            )
        )
        Pair(summary.copy(id = insertedId), results)
    }

    override suspend fun clearScanHistory() = withContext(Dispatchers.IO) {
        scanDao.clearAll()
    }

    private fun getInstallerPackage(pm: PackageManager, packageName: String): String? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()

    private fun classifyInstaller(isSystem: Boolean, installer: String?): InstallerSource = when {
        isSystem -> InstallerSource.SYSTEM_PREINSTALLED
        installer == "com.android.vending" -> InstallerSource.PLAY_STORE
        installer != null && (installer.contains("samsungapps") || installer.contains("amazon.venezia")) ->
            InstallerSource.OEM_STORE
        else -> InstallerSource.UNKNOWN_SIDELOAD
    }

    private fun getEnabledAccessibilityPackages(): Set<String> = runCatching {
        val am = context.getSystemService(AccessibilityManager::class.java)
        am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.mapNotNull { it.resolveInfo?.serviceInfo?.packageName }
            ?.toSet()
            .orEmpty()
    }.getOrDefault(emptySet())

    private fun getDeviceAdminPackages(): Set<String> = runCatching {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        dpm?.activeAdmins?.map { it.packageName }?.toSet().orEmpty()
    }.getOrDefault(emptySet())

    private fun getNotificationListenerPackages(): Set<String> = runCatching {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        flat.split(":")
            .mapNotNull { entry -> entry.substringBefore("/").takeIf { it.isNotBlank() } }
            .toSet()
    }.getOrDefault(emptySet())
}
