package com.shieldguard.app.scanner

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.shieldguard.app.domain.model.ConfidenceLevel
import com.shieldguard.app.domain.model.HeuristicFinding
import com.shieldguard.app.domain.model.RiskLevel
import com.shieldguard.app.utils.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ApkInspectionResult(
    val displayName: String,
    val sizeBytes: Long,
    val sha256: String,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val findings: List<HeuristicFinding>
)

class ApkFileScanner(private val context: Context) {

    suspend fun inspectUri(uri: Uri): ApkInspectionResult = withContext(Dispatchers.IO) {
        var displayName = "selected_file.apk"
        var sizeBytes = 0L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) sizeBytes = cursor.getLong(sizeIndex)
            }
        }

        val sha256 = context.contentResolver.openInputStream(uri)?.use { input ->
            HashUtils.sha256(input)
        } ?: error("Unable to open selected file stream.")

        val findings = mutableListOf<HeuristicFinding>()
        val lower = displayName.lowercase()

        if (lower.endsWith(".apk") || lower.endsWith(".apks") || lower.endsWith(".xapk")) {
            findings += HeuristicFinding(
                ruleId = "APK-001",
                title = "Standalone APK outside store",
                description = "Manually downloaded APKs bypass store review before installation.",
                weight = 22,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH
            )
        }

        if (Regex("\\.(pdf|jpg|png|doc|mp4)\\.apk$").containsMatchIn(lower)) {
            findings += HeuristicFinding(
                ruleId = "APK-002",
                title = "Double-extension lure filename",
                description = "Appends .apk after a document or media extension.",
                weight = 38,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.HIGH
            )
        }

        if (Regex("(update|bank|invoice|crack|mod|hack|verify)").containsMatchIn(lower)) {
            findings += HeuristicFinding(
                ruleId = "APK-003",
                title = "Lure keyword in filename",
                description = "Filename contains keywords frequently used in trojanized installers.",
                weight = 24,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM
            )
        }

        if (lower.endsWith(".apk") && sizeBytes in 1 until 256_000L) {
            findings += HeuristicFinding(
                ruleId = "APK-004",
                title = "Unusually small APK payload",
                description = "Under 250 KB; could indicate a lightweight dropper stub.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.LOW
            )
        }

        val score = findings.sumOf { it.weight }.coerceIn(0, 100)
        val level = when {
            score >= 60 -> RiskLevel.HIGH
            score >= 28 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }

        ApkInspectionResult(
            displayName = displayName,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            riskScore = score,
            riskLevel = level,
            findings = findings
        )
    }
}
