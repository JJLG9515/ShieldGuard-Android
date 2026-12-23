package com.shieldguard.app.scanner

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.security.RootIndicatorChecker

class DeviceSecurityInspector(
    private val context: Context,
    private val rootChecker: RootIndicatorChecker
) {
    fun inspect(dangerousPermissionsTotal: Int = 0): DeviceSecurityStatus {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val cm = context.getSystemService(ConnectivityManager::class.java)

        val screenLock = runCatching { keyguard?.isDeviceSecure == true }.getOrDefault(false)
        val encrypted = runCatching {
            val status = dpm?.storageEncryptionStatus ?: DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED
            status == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE ||
                status == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER
        }.getOrDefault(false)

        val devOptions = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)

        val adbEnabled = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.ADB_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)

        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val captivePortal = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        val privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { linkProps?.isPrivateDnsActive == true }.getOrDefault(false)
        } else {
            false
        }
        val privateDnsServer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { linkProps?.privateDnsServerName }.getOrNull()
        } else {
            null
        }

        val playProtectPresent = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo("com.android.vending", PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo("com.android.vending", 0)
            }
            true
        }.getOrDefault(false)

        return DeviceSecurityStatus(
            playProtectCheckSupported = playProtectPresent,
            playProtectEnabled = null,
            screenLockEnabled = screenLock,
            deviceEncrypted = encrypted,
            unknownSourcesRestricted = null,
            developerOptionsEnabled = devOptions,
            adbEnabled = adbEnabled,
            rootIndicatorsFound = rootChecker.detectIndicators(),
            securityPatchLevel = Build.VERSION.SECURITY_PATCH,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isWifiConnected = isWifi,
            isVpnActive = isVpn,
            hasCaptivePortal = captivePortal,
            isPrivateDnsActive = privateDnsActive,
            privateDnsServer = privateDnsServer,
            dangerousPermissionsTotal = dangerousPermissionsTotal
        )
    }
}
