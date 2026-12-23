package com.shieldguard.app.scanner

import com.shieldguard.app.domain.model.QrPayloadType
import com.shieldguard.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkQrAnalyzerTest {

    private val analyzer = LinkQrAnalyzer()

    @Test
    fun rawIpHttpApkLink_isHighRisk() {
        val result = analyzer.analyze("http://192.168.1.44/bank-verify-login.apk")
        assertEquals(QrPayloadType.URL, result.payloadType)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertTrue(result.riskScore >= 60)
    }

    @Test
    fun openWifiQr_isHighRisk_whileWpa3IsLowRisk() {
        val open = analyzer.analyze("WIFI:T:nopass;S:Airport_Free;;")
        assertEquals(QrPayloadType.WIFI_QR, open.payloadType)
        assertEquals(RiskLevel.HIGH, open.riskLevel)

        val safe = analyzer.analyze("WIFI:T:WPA3;S:HomeNet;P:StrongPass123;;")
        assertEquals(QrPayloadType.WIFI_QR, safe.payloadType)
        assertEquals(RiskLevel.LOW, safe.riskLevel)
    }

    @Test
    fun spanishPhishingAndSmsQr_areFlagged() {
        val esShort = analyzer.analyze("https://bit.ly/verificar-factura-banco")
        assertTrue(esShort.riskScore >= 40)

        val sms = analyzer.analyze("SMSTO:+1555000111:Tu banco detecto un problema urgente verificar")
        assertEquals(QrPayloadType.SMS_QR, sms.payloadType)
        assertEquals(RiskLevel.HIGH, sms.riskLevel)

        val jsUri = analyzer.analyze("javascript:alert(1)")
        assertEquals(QrPayloadType.URI_SCHEME, jsUri.payloadType)
        assertEquals(RiskLevel.HIGH, jsUri.riskLevel)
    }
}
