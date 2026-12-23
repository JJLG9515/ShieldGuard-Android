package com.shieldguard.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object SettingsIntentHelper {

    fun openAppDetails(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeStart(context, intent)
    }

    fun openByAction(context: Context, actionKey: String, packageName: String? = null) {
        val intent = when (actionKey) {
            "ACCESSIBILITY_SETTINGS" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "SECURITY_SETTINGS" -> Intent(Settings.ACTION_SECURITY_SETTINGS)
            "NOTIFICATION_LISTENER_SETTINGS" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            "VPN_SETTINGS" -> Intent(Settings.ACTION_VPN_SETTINGS)
            "WIFI_SETTINGS" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            "WIRELESS_SETTINGS" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            "MANAGE_OVERLAY_PERMISSION" -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                packageName?.let { Uri.fromParts("package", it, null) }
            )
            "MANAGE_UNKNOWN_APP_SOURCES" -> Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                packageName?.let { Uri.fromParts("package", it, null) }
            )
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                if (packageName != null) data = Uri.fromParts("package", packageName, null)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        safeStart(context, intent)
    }

    private fun safeStart(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
