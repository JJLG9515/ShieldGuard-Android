package com.shieldguard.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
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
            container.scanRepository.runFullDeviceScan(deviceStatus, includeSystemApps = false)
            Result.success()
        } catch (ex: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "shieldguard_periodic_scan"

        fun schedule(context: Context, interval: String) {
            val manager = WorkManager.getInstance(context)
            if (interval == "OFF") {
                manager.cancelUniqueWork(WORK_NAME)
                return
            }

            val hours = if (interval == "DAILY") 24L else 168L
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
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
