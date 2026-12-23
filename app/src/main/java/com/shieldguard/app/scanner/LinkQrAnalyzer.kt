package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.LinkQrAnalysisResult
import com.shieldguard.app.domain.model.QrPayloadType
import com.shieldguard.app.domain.model.RiskLevel
import java.net.URI

class LinkQrAnalyzer {

    private val suspiciousTlds = listOf(
        ".zip", ".mov", ".tk", ".ml", ".ga", ".cf", ".gq",
        ".top", ".xyz", ".click", ".rest", ".cfd", ".sbs"
    )

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly",
        "is.gd", "rebrand.ly", "shorturl.at", "rb.gy"
    )

    private val lureKeywords = listOf(
        "login", "verify", "account-locked", "password-reset", "bank",
        "invoice", "urgent", "security-update", "giftcard", "crypto-claim", "apk",
        "banco", "verificar", "factura", "urgente", "cuenta-bloqueada",
        "premio", "paquete", "soporte", "whatsapp-gold"
    )

    fun detectType(input: String): QrPayloadType {
        val trimmed = input.trim()
        val upper = trimmed.uppercase()
        return when {
            upper.startsWith("WIFI:") -> QrPayloadType.WIFI_QR
            upper.startsWith("SMSTO:") || upper.startsWith("SMS:") -> QrPayloadType.SMS_QR
            upper.startsWith("TEL:") -> QrPayloadType.TEL_QR
            Regex("^(javascript|data|intent|market):", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) ->
                QrPayloadType.URI_SCHEME
            else -> QrPayloadType.URL
        }
    }

    fun analyze(rawInput: String): LinkQrAnalysisResult {
        val trimmed = rawInput.trim()
        val type = detectType(trimmed)
        val reasons = mutableListOf<String>()
        var score = 0

        if (trimmed.isEmpty()) {
            return LinkQrAnalysisResult(
                rawInput = "",
                payloadType = QrPayloadType.URL,
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                reasons = listOf("Ingresa o escanea una URL o código QR para analizar sin conexión."),
                safeSummary = "Aún no hay contenido analizado."
            )
        }

        when (type) {
            QrPayloadType.WIFI_QR -> {
                val auth = Regex("T:([^;]*)", RegexOption.IGNORE_CASE)
                    .find(trimmed)?.groupValues?.get(1)?.uppercase().orEmpty()
                val ssid = Regex("S:([^;]*)", RegexOption.IGNORE_CASE)
                    .find(trimmed)?.groupValues?.get(1).orEmpty().ifBlank { "Red desconocida" }
                when {
                    auth.isBlank() || auth == "NOPASS" -> {
                        score += 65
                        reasons += "QR de Wi-Fi abierto (sin cifrado) para \"$ssid\". El tráfico puede ser interceptado."
                    }
                    auth == "WEP" -> {
                        score += 48
                        reasons += "Cifrado WEP antiguo y débil para \"$ssid\"."
                    }
                    else -> {
                        reasons += "Configuración cifrada $auth para \"$ssid\". Confirma que confías en la etiqueta QR física."
                    }
                }
                val level = classify(score)
                return LinkQrAnalysisResult(
                    rawInput = trimmed,
                    payloadType = type,
                    riskScore = score.coerceIn(0, 100),
                    riskLevel = level,
                    reasons = reasons,
                    safeSummary = when (level) {
                        RiskLevel.HIGH -> "Evita redes Wi-Fi abiertas para banca o inicios de sesión."
                        RiskLevel.MEDIUM -> "Cifrado obsoleto. Usa una VPN confiable si te conectas."
                        RiskLevel.LOW -> "QR de Wi-Fi cifrado. Aun así verifica su origen."
                    }
                )
            }

            QrPayloadType.SMS_QR -> {
                score += 32
                reasons += "El QR prepara un mensaje SMS prellenado."
                if (lureKeywords.any { trimmed.lowercase().contains(it) }) {
                    score += 32
                    reasons += "Contiene términos señuelo de urgencia, banca o verificación."
                }
                val level = classify(score)
                return LinkQrAnalysisResult(
                    rawInput = trimmed,
                    payloadType = type,
                    riskScore = score.coerceIn(0, 100),
                    riskLevel = level,
                    reasons = reasons,
                    safeSummary = "Verifica el número de destino antes de enviar un SMS generado por QR."
                )
            }

            QrPayloadType.TEL_QR -> {
                return LinkQrAnalysisResult(
                    rawInput = trimmed,
                    payloadType = type,
                    riskScore = 24,
                    riskLevel = RiskLevel.LOW,
                    reasons = listOf("El QR inicia una llamada telefónica. Confirma que no sea soporte falso ni tarificación especial."),
                    safeSummary = "Comprueba el número en un sitio web oficial antes de marcar."
                )
            }

            QrPayloadType.URI_SCHEME -> {
                return LinkQrAnalysisResult(
                    rawInput = trimmed,
                    payloadType = type,
                    riskScore = 78,
                    riskLevel = RiskLevel.HIGH,
                    reasons = listOf("Esquema URI ejecutable o no estándar (javascript/data/intent)."),
                    safeSummary = "No abras enlaces QR ejecutables o intent de fuentes no confiables."
                )
            }

            QrPayloadType.URL -> {
                val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                    trimmed
                } else {
                    "https://$trimmed"
                }

                val uri = runCatching { URI(normalized) }.getOrNull()
                if (uri == null || uri.host.isNullOrBlank()) {
                    return LinkQrAnalysisResult(
                        rawInput = trimmed,
                        payloadType = type,
                        riskScore = 40,
                        riskLevel = RiskLevel.MEDIUM,
                        reasons = listOf("Estructura de URL mal formada o inusual."),
                        safeSummary = "Inspecciona con cuidado antes de abrir enlaces extraños."
                    )
                }

                val host = uri.host.lowercase()
                val path = (uri.rawPath ?: "").lowercase()
                val fullLower = (host + path + (uri.rawQuery ?: "")).lowercase()

                if (trimmed.lowercase().startsWith("http://")) {
                    score += 20
                    reasons += "Usa HTTP sin cifrar en lugar de HTTPS."
                }
                if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) {
                    score += 36
                    reasons += "Apunta directamente a una dirección IP en vez de un dominio verificado."
                }
                if (host.contains("xn--")) {
                    score += 32
                    reasons += "Contiene caracteres punycode (xn--) que imitan dominios reales."
                }
                if (trimmed.contains("@")) {
                    score += 28
                    reasons += "Contiene el símbolo @ que puede ocultar el destino real."
                }
                if (shorteners.any { host == it || host.endsWith(".$it") }) {
                    score += 22
                    reasons += "Usa un acortador de URL que oculta el dominio final."
                }
                if (suspiciousTlds.any { host.endsWith(it) }) {
                    score += 22
                    reasons += "Usa una extensión de dominio frecuentemente abusada en phishing."
                }
                if (host.split(".").size >= 5) {
                    score += 18
                    reasons += "Exceso de subdominios intentando imitar marcas legítimas."
                }
                if (Regex("\\.(apk|xapk|apks)($|\\?)").containsMatchIn(path + (uri.rawQuery?.let { "?$it" } ?: ""))) {
                    score += 35
                    reasons += "Enlace directo a un instalador APK: alto riesgo de malware."
                }

                val matched = lureKeywords.filter { fullLower.contains(it) }
                if (matched.size >= 2) {
                    score += 24
                    reasons += "Varias palabras señuelo detectadas: ${matched.take(3).joinToString(", ")}."
                } else if (matched.size == 1 && !host.endsWith(".gov") && !host.endsWith(".edu")) {
                    score += 10
                    reasons += "Palabra clave sensible detectada: ${matched.first()}."
                }

                if (reasons.isEmpty()) {
                    reasons += "No coincidieron indicadores obvios de phishing en las reglas offline."
                }

                val finalScore = score.coerceIn(0, 100)
                val level = classify(finalScore)
                val summary = when (level) {
                    RiskLevel.HIGH -> "Alto riesgo detectado sin conexión. No ingreses contraseñas ni descargues archivos."
                    RiskLevel.MEDIUM -> "Señales de precaución encontradas. Verifica el dominio en una app o sitio oficial."
                    RiskLevel.LOW -> "Riesgo heurístico bajo. Mantente alerta frente a la ingeniería social."
                }
                return LinkQrAnalysisResult(
                    rawInput = trimmed,
                    payloadType = type,
                    riskScore = finalScore,
                    riskLevel = level,
                    reasons = reasons,
                    safeSummary = summary
                )
            }
        }
    }

    private fun classify(score: Int): RiskLevel = when {
        score >= 60 -> RiskLevel.HIGH
        score >= 28 -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }
}
