package com.shieldguard.app.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shieldguard.app.R
import com.shieldguard.app.ShieldGuardApp
import java.util.concurrent.TimeUnit

class ScheduledScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val container = (applicationContext as ShieldGuardApp).container
            val deviceStatus = container.deviceInspector.inspect()
            val (summary, _) = container.scanRepository.runFullDeviceScan(deviceStatus, includeSystemApps = false)
            notifyIfPermitted(summary.appsScanned, summary.highRiskCount, summary.securityScore)
            Result.success()
        } catch (ex: Exception) {
            Result.retry()
        }
    }

    private fun notifyIfPermitted(appsScanned: Int, highRisk: Int, score: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val text = "Score: $score/100 · $appsScanned apps · $highRisk high risk"
        val notification = NotificationCompat.Builder(applicationContext, ShieldGuardApp.CHANNEL_SCANS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(applicationContext.getString(R.string.notif_scan_complete_title))
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIF_ID, notification)
        }
    }

    companion object {
        private const val WORK_NAME = "shieldguard_periodic_scan"
        private const val NOTIF_ID = 2001

        fun schedule(context: Context, interval: String, wifiOnly: Boolean = true) {
            val manager = WorkManager.getInstance(context)
            if (interval == "OFF") {
                manager.cancelUniqueWork(WORK_NAME)
                return
            }

            val hours = if (interval == "DAILY") 24L else 168L
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .apply {
                    if (wifiOnly) setRequiredNetworkType(NetworkType.UNMETERED)
                }
                .build()

            val request = PeriodicWorkRequestBuilder<ScheduledScanWorker>(hours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            manager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
