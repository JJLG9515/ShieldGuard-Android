package com.shieldguard.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shieldguard.app.di.AppContainer
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.LinkQrAnalysisResult
import com.shieldguard.app.domain.model.ScanSummary
import com.shieldguard.app.domain.model.UserSettings
import com.shieldguard.app.scanner.ApkInspectionResult
import com.shieldguard.app.security.HashLookupResult
import com.shieldguard.app.worker.ScheduledScanWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val isScanning: Boolean = false,
    val securityScore: Int = 85,
    val deviceStatus: DeviceSecurityStatus? = null,
    val results: List<AppRiskResult> = emptyList(),
    val selectedApp: AppRiskResult? = null,
    val lastApkInspection: ApkInspectionResult? = null,
    val lastLinkResult: LinkQrAnalysisResult? = null,
    val pendingSharedPayload: String? = null,
    val handledInitialShare: Boolean = false,
    val requestedToolsTab: Int? = null,
    val vtResult: HashLookupResult? = null,
    val isVtLoading: Boolean = false,
    val hasApiKey: Boolean = false,
    val quarantinedFiles: List<File> = emptyList(),
    val scanHistory: List<ScanSummary> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshDeviceStatus()
        refreshQuarantine()
        _uiState.update { it.copy(hasApiKey = container.secureKeyStore.getVirusTotalApiKey() != null) }
        viewModelScope.launch {
            container.scanRepository.observeScanHistory().collect { history ->
                _uiState.update { it.copy(scanHistory = history) }
            }
        }
        viewModelScope.launch {
            container.settingsDataStore.settingsFlow.collect { prefs ->
                _uiState.update { it.copy(settings = prefs) }
            }
        }
    }

    fun refreshDeviceStatus() {
        val dangerCount = _uiState.value.results.sumOf { it.app.dangerousPermissions.size }
        val status = container.deviceInspector.inspect(dangerCount)
        val score = container.scannerEngine.calculateDeviceScore(status, _uiState.value.results)
        _uiState.update { it.copy(deviceStatus = status, securityScore = score) }
    }

    fun refreshQuarantine() {
        _uiState.update { it.copy(quarantinedFiles = container.quarantineManager.listQuarantinedFiles()) }
    }

    fun runScan(includeSystemApps: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, statusMessage = null) }
            val currentDevice = container.deviceInspector.inspect()
            val (summary, results) = container.scanRepository.runFullDeviceScan(
                deviceStatus = currentDevice,
                includeSystemApps = includeSystemApps
            )
            val updatedDevice = currentDevice.copy(
                dangerousPermissionsTotal = results.sumOf { it.app.dangerousPermissions.size }
            )
            _uiState.update {
                it.copy(
                    isScanning = false,
                    deviceStatus = updatedDevice,
                    results = results,
                    securityScore = summary.securityScore,
                    statusMessage = if (it.settings.languageTag == "en") {
                        "Scanned ${summary.appsScanned} apps locally."
                    } else {
                        "Se analizaron ${summary.appsScanned} apps localmente."
                    }
                )
            }
        }
    }

    fun selectApp(result: AppRiskResult) {
        _uiState.update { it.copy(selectedApp = result, vtResult = null) }
    }

    fun requestToolsTab(index: Int) {
        _uiState.update { it.copy(requestedToolsTab = index) }
    }

    fun consumeRequestedToolsTab() {
        _uiState.update { it.copy(requestedToolsTab = null) }
    }

    fun receiveSharedPayload(text: String, isInitial: Boolean) {
        val analyzed = container.linkQrAnalyzer.analyze(text)
        _uiState.update {
            it.copy(
                pendingSharedPayload = text,
                handledInitialShare = it.handledInitialShare || isInitial,
                lastLinkResult = analyzed,
                requestedToolsTab = 0
            )
        }
    }

    fun consumeSharedPayload() {
        _uiState.update { it.copy(pendingSharedPayload = null) }
    }

    fun analyzeLinkOrQr(input: String) {
        val result = container.linkQrAnalyzer.analyze(input)
        _uiState.update { it.copy(lastLinkResult = result) }
    }

    fun inspectApkUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, vtResult = null) }
            runCatching { container.apkFileScanner.inspectUri(uri) }
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            lastApkInspection = report,
                            statusMessage = if (it.settings.languageTag == "en") {
                                "APK inspected & SHA-256 computed locally."
                            } else {
                                "APK analizado y SHA-256 calculado en el dispositivo."
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            statusMessage = if (it.settings.languageTag == "en") {
                                "Could not read selected file."
                            } else {
                                "No se pudo leer el archivo seleccionado."
                            }
                        )
                    }
                }
        }
    }

    fun lookupSha256InVirusTotal(sha256: String) {
        viewModelScope.launch {
            val s = _uiState.value.settings
            val key = container.secureKeyStore.getVirusTotalApiKey()
            _uiState.update { it.copy(isVtLoading = true, vtResult = null) }
            val result = container.virusTotalClient.lookupSha256(
                sha256 = sha256,
                apiKey = key,
                explicitConsentGranted = s.cloudConsentAccepted && s.cloudLookupEnabled
            )
            _uiState.update { it.copy(isVtLoading = false, vtResult = result) }
        }
    }

    fun quarantineApkUri(uri: Uri, safeName: String) {
        viewModelScope.launch {
            runCatching { container.quarantineManager.quarantineCopyFromUri(uri, safeName) }
                .onSuccess {
                    refreshQuarantine()
                    _uiState.update {
                        it.copy(
                            statusMessage = if (it.settings.languageTag == "en") {
                                "Isolated copy saved to app-private quarantine."
                            } else {
                                "Copia aislada guardada en cuarentena privada."
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            statusMessage = if (it.settings.languageTag == "en") {
                                "Unable to quarantine file. Delete manually."
                            } else {
                                "No se pudo aislar. Bórralo manualmente."
                            }
                        )
                    }
                }
        }
    }

    fun deleteQuarantinedFile(name: String) {
        container.quarantineManager.deleteQuarantinedFile(name)
        refreshQuarantine()
    }

    fun updateTheme(mode: String) {
        viewModelScope.launch { container.settingsDataStore.updateTheme(mode) }
    }

    fun updateLanguage(tag: String) {
        viewModelScope.launch { container.settingsDataStore.updateLanguage(tag) }
    }

    fun updateSchedule(context: Context, interval: String, wifiOnly: Boolean = _uiState.value.settings.scanWifiOnly) {
        viewModelScope.launch {
            container.settingsDataStore.updateSchedule(interval)
            container.settingsDataStore.updateScanWifiOnly(wifiOnly)
            ScheduledScanWorker.schedule(context, interval, wifiOnly)
        }
    }

    fun updateCloudConsent(accepted: Boolean, enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.updateCloudConsent(accepted, enabled) }
    }

    fun saveApiKey(key: String) {
        if (key.isBlank()) return
        container.secureKeyStore.saveVirusTotalApiKey(key)
        _uiState.update {
            it.copy(
                hasApiKey = true,
                statusMessage = if (it.settings.languageTag == "en") {
                    "API key saved in EncryptedSharedPreferences."
                } else {
                    "Clave API guardada de forma cifrada localmente."
                }
            )
        }
    }

    fun clearApiKey() {
        container.secureKeyStore.clearVirusTotalApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                statusMessage = if (it.settings.languageTag == "en") {
                    "API key removed."
                } else {
                    "Clave API eliminada."
                }
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch { container.scanRepository.clearScanHistory() }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}

class MainViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(container) as T
    }
}
