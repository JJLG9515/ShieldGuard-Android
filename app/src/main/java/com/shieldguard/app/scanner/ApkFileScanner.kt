package com.shieldguard.app.scanner

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.shieldguard.app.domain.model.ConfidenceLevel
import com.shieldguard.app.domain.model.DetectionEngine
import com.shieldguard.app.domain.model.HeuristicFinding
import com.shieldguard.app.domain.model.RiskLevel
import com.shieldguard.app.utils.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class ApkInspectionResult(
    val displayName: String,
    val sizeBytes: Long,
    val sha256: String,
    val parsedPackageName: String? = null,
    val parsedAppLabel: String? = null,
    val parsedVersionName: String? = null,
    val signerSha256: String? = null,
    val dangerousPermissions: List<String> = emptyList(),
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
        } ?: error("No se pudo abrir el archivo seleccionado.")

        val findings = mutableListOf<HeuristicFinding>()
        val lower = displayName.lowercase()
        val isApkName = lower.endsWith(".apk") || lower.endsWith(".apks") || lower.endsWith(".xapk")

        if (isApkName) {
            findings += HeuristicFinding(
                ruleId = "APK-001",
                title = "APK independiente fuera de la tienda",
                description = "Los APK descargados manualmente omiten la revisión previa de la tienda.",
                weight = 22,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_B_STEALTH
            )
        }

        if (Regex("\\.(pdf|jpg|png|doc|mp4)\\.apk$").containsMatchIn(lower)) {
            findings += HeuristicFinding(
                ruleId = "APK-002",
                title = "Nombre de archivo con doble extensión",
                description = "Añade .apk después de una extensión de documento o imagen.",
                weight = 38,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.HIGH,
                engine = DetectionEngine.ENGINE_B_STEALTH
            )
        }

        if (Regex("(update|bank|banco|invoice|factura|crack|mod|hack|verify|verificar|whatsapp)").containsMatchIn(lower)) {
            findings += HeuristicFinding(
                ruleId = "APK-003",
                title = "Palabra señuelo en el nombre",
                description = "El nombre incluye términos frecuentes en instaladores troyanizados.",
                weight = 24,
                severity = RiskLevel.HIGH,
                confidence = ConfidenceLevel.MEDIUM,
                engine = DetectionEngine.ENGINE_B_STEALTH
            )
        }

        if (lower.endsWith(".apk") && sizeBytes in 1 until 256_000L) {
            findings += HeuristicFinding(
                ruleId = "APK-004",
                title = "APK inusualmente pequeño",
                description = "Menos de 250 KB; podría tratarse de un cargador (dropper) ligero.",
                weight = 18,
                severity = RiskLevel.MEDIUM,
                confidence = ConfidenceLevel.LOW,
                engine = DetectionEngine.ENGINE_B_STEALTH
            )
        }

        // Inspección profunda previa a la instalación con PackageManager.getPackageArchiveInfo()
        var parsedPkg: String? = null
        var parsedLabel: String? = null
        var parsedVersion: String? = null
        var signerSha256: String? = null
        var dangerousPerms: List<String> = emptyList()

        if (lower.endsWith(".apk")) {
            val tempApk = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempApk.outputStream().use { output -> input.copyTo(output) }
                }
                val pm = context.packageManager
                val pkgInfo = readArchiveInfo(pm, tempApk.absolutePath)
                if (pkgInfo != null) {
                    parsedPkg = pkgInfo.packageName
                    parsedVersion = pkgInfo.versionName ?: "desconocida"
                    pkgInfo.applicationInfo?.let { appInfo ->
                        appInfo.sourceDir = tempApk.absolutePath
                        appInfo.publicSourceDir = tempApk.absolutePath
                        parsedLabel = runCatching { appInfo.loadLabel(pm).toString() }.getOrNull()
                        val cleartext = (appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0
                        if (cleartext) {
                            findings += HeuristicFinding(
                                ruleId = "APK-007",
                                title = "El APK permite tráfico HTTP sin cifrar",
                                description = "El manifiesto habilita conexiones de red sin cifrado.",
                                weight = 8,
                                severity = RiskLevel.LOW,
                                confidence = ConfidenceLevel.HIGH,
                                engine = DetectionEngine.ENGINE_A_BEHAVIORAL
                            )
                        }
                    }

                    val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
                    dangerousPerms = requested.filter { it in HeuristicRules.DANGEROUS_PERMISSIONS }
                    signerSha256 = extractSignerSha256(pkgInfo)

                    if (parsedPkg != null && HeuristicRules.isObfuscatedPackageName(parsedPkg)) {
                        findings += HeuristicFinding(
                            ruleId = "APK-005",
                            title = "Nombre de paquete ofuscado en el APK",
                            description = "El ID interno ($parsedPkg) parece aleatorio o de imitación.",
                            weight = 18,
                            severity = RiskLevel.MEDIUM,
                            confidence = ConfidenceLevel.MEDIUM,
                            engine = DetectionEngine.ENGINE_B_STEALTH
                        )
                    }

                    val hasOverlay = requested.contains("android.permission.SYSTEM_ALERT_WINDOW")
                    val hasDropper = requested.contains("android.permission.REQUEST_INSTALL_PACKAGES")
                    val hasSms = requested.any { it.contains("SMS") }
                    if (hasSms || hasOverlay || hasDropper) {
                        val labels = buildList {
                            if (hasSms) add("SMS")
                            if (hasOverlay) add("Superposición")
                            if (hasDropper) add("Instalar APKs")
                        }.joinToString(", ")
                        findings += HeuristicFinding(
                            ruleId = "APK-006",
                            title = "Permisos de alto impacto en el instalador",
                            description = "El manifiesto del APK solicita: $labels.",
                            weight = if (hasSms && hasOverlay) 32 else 18,
                            severity = if (hasSms && hasOverlay) RiskLevel.HIGH else RiskLevel.MEDIUM,
                            confidence = ConfidenceLevel.HIGH,
                            engine = DetectionEngine.ENGINE_A_BEHAVIORAL
                        )
                    }
                }
            } finally {
                runCatching { if (tempApk.exists()) tempApk.delete() }
            }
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
            parsedPackageName = parsedPkg,
            parsedAppLabel = parsedLabel,
            parsedVersionName = parsedVersion,
            signerSha256 = signerSha256,
            dangerousPermissions = dangerousPerms,
            riskScore = score,
            riskLevel = level,
            findings = findings.sortedByDescending { it.weight }
        )
    }

    @Suppress("DEPRECATION")
    private fun readArchiveInfo(pm: PackageManager, path: String): PackageInfo? {
        val baseFlags = PackageManager.GET_PERMISSIONS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(baseFlags.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, baseFlags)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerSha256(pkgInfo: PackageInfo): String? = runCatching {
        val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }.getOrNull()
}
