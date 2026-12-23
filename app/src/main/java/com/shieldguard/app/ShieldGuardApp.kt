package com.shieldguard.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.shieldguard.app.di.AppContainer

class ShieldGuardApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createScanNotificationChannel()
    }

    private fun createScanNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_SCANS,
                getString(R.string.notif_channel_scans),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Optional alerts when scheduled ShieldGuard scans complete."
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_SCANS = "shieldguard_scans"
    }
}
