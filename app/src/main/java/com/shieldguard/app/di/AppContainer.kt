package com.shieldguard.app.di

import android.content.Context
import com.shieldguard.app.data.db.ShieldGuardDatabase
import com.shieldguard.app.data.preferences.SettingsDataStore
import com.shieldguard.app.data.repository.ScanRepositoryImpl
import com.shieldguard.app.domain.repository.ScanRepository
import com.shieldguard.app.scanner.ApkFileScanner
import com.shieldguard.app.scanner.AppScannerEngine
import com.shieldguard.app.scanner.DeviceSecurityInspector
import com.shieldguard.app.scanner.LinkQrAnalyzer
import com.shieldguard.app.security.QuarantineManager
import com.shieldguard.app.security.RootIndicatorChecker
import com.shieldguard.app.security.SecureKeyStore
import com.shieldguard.app.security.VirusTotalHashClient

class AppContainer(private val context: Context) {
    val database: ShieldGuardDatabase by lazy { ShieldGuardDatabase.getInstance(context) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(context) }
    val secureKeyStore: SecureKeyStore by lazy { SecureKeyStore(context) }
    val quarantineManager: QuarantineManager by lazy { QuarantineManager(context) }
    val rootChecker: RootIndicatorChecker by lazy { RootIndicatorChecker() }
    val deviceInspector: DeviceSecurityInspector by lazy {
        DeviceSecurityInspector(context, rootChecker)
    }
    val scannerEngine: AppScannerEngine by lazy { AppScannerEngine() }
    val apkFileScanner: ApkFileScanner by lazy { ApkFileScanner(context) }
    val linkQrAnalyzer: LinkQrAnalyzer by lazy { LinkQrAnalyzer() }
    val virusTotalClient: VirusTotalHashClient by lazy { VirusTotalHashClient() }
    val scanRepository: ScanRepository by lazy {
        ScanRepositoryImpl(
            context = context,
            scanDao = database.scanHistoryDao(),
            scannerEngine = scannerEngine,
            quarantineManager = quarantineManager
        )
    }
}
