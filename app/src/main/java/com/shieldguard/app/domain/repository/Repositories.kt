package com.shieldguard.app.domain.repository

import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.ScanSummary
import kotlinx.coroutines.flow.Flow

interface ScanRepository {
    fun observeScanHistory(): Flow<List<ScanSummary>>
    suspend fun runFullDeviceScan(
        deviceStatus: DeviceSecurityStatus,
        includeSystemApps: Boolean
    ): Pair<ScanSummary, List<AppRiskResult>>
    suspend fun clearScanHistory()
}
