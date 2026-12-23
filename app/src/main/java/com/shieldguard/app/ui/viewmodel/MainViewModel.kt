package com.shieldguard.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shieldguard.app.di.AppContainer
import com.shieldguard.app.domain.model.AppRiskResult
import com.shieldguard.app.domain.model.DeviceSecurityStatus
import com.shieldguard.app.domain.model.ScanSummary
import com.shieldguard.app.domain.model.UserSettings
import com.shieldguard.app.scanner.ApkInspectionResult
import com.shieldguard.app.worker.ScheduledScanWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isScanning: Boolean = false,
    val securityScore: Int = 85,
    val deviceStatus: DeviceSecurityStatus? = null,
    val results: List<AppRiskResult> = emptyList(),
    val selectedApp: AppRiskResult? = null,
    val lastApkInspection: ApkInspectionResult? = null,
    val scanHistory: List<ScanSummary> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshDeviceStatus()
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
                    statusMessage = "Scanned ${summary.appsScanned} apps locally."
                )
            }
        }
    }

    fun selectApp(result: AppRiskResult) {
        _uiState.update { it.copy(selectedApp = result) }
    }

    fun inspectApkUri(uri: Uri) {
        viewModelScope.launch {
            runCatching { container.apkFileScanner.inspectUri(uri) }
                .onSuccess { report ->
                    _uiState.update { it.copy(lastApkInspection = report, statusMessage = "SHA-256 computed locally.") }
                }
                .onFailure {
                    _uiState.update { it.copy(statusMessage = "Could not read selected file.") }
                }
        }
    }

    fun quarantineApkUri(uri: Uri, safeName: String) {
        viewModelScope.launch {
            runCatching { container.quarantineManager.quarantineCopyFromUri(uri, safeName) }
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Isolated copy saved to app-private quarantine.") }
                }
                .onFailure {
                    _uiState.update { it.copy(statusMessage = "Unable to quarantine file. Delete manually.") }
                }
        }
    }

    fun updateTheme(mode: String) {
        viewModelScope.launch { container.settingsDataStore.updateTheme(mode) }
    }

    fun updateLanguage(tag: String) {
        viewModelScope.launch { container.settingsDataStore.updateLanguage(tag) }
    }

    fun updateSchedule(context: Context, interval: String) {
        viewModelScope.launch {
            container.settingsDataStore.updateSchedule(interval)
            ScheduledScanWorker.schedule(context, interval)
        }
    }

    fun updateCloudConsent(accepted: Boolean, enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.updateCloudConsent(accepted, enabled) }
    }

    fun saveApiKey(key: String) {
        container.secureKeyStore.saveVirusTotalApiKey(key)
        _uiState.update { it.copy(statusMessage = "API key saved in EncryptedSharedPreferences.") }
    }

    fun clearHistory() {
        viewModelScope.launch { container.scanRepository.clearScanHistory() }
    }
}

class MainViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(container) as T
    }
}
