package com.shieldguard.app.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface HashLookupResult {
    data class Found(val malicious: Int, val suspicious: Int, val undetected: Int) : HashLookupResult
    data object NotFound : HashLookupResult
    data class Disabled(val reason: String) : HashLookupResult
    data class Error(val message: String) : HashLookupResult
}

/**
 * Strictly opt-in SHA-256 hash lookup. File bytes and installed app lists are NEVER transmitted.
 */
class VirusTotalHashClient {
    suspend fun lookupSha256(
        sha256: String,
        apiKey: String?,
        explicitConsentGranted: Boolean
    ): HashLookupResult = withContext(Dispatchers.IO) {
        if (!explicitConsentGranted) {
            return@withContext HashLookupResult.Disabled("Cloud hash lookup requires explicit user consent.")
        }
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isEmpty()) {
            return@withContext HashLookupResult.Disabled("No VirusTotal API key configured.")
        }
        if (!Regex("^[a-fA-F0-9]{64}$").matches(sha256)) {
            return@withContext HashLookupResult.Error("Invalid SHA-256 digest format.")
        }

        val url = URL("https://www.virustotal.com/api/v3/files/$sha256")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("x-apikey", cleanKey)
            setRequestProperty("Accept", "application/json")
        }

        try {
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val stats = JSONObject(body)
                        .getJSONObject("data")
                        .getJSONObject("attributes")
                        .getJSONObject("last_analysis_stats")
                    HashLookupResult.Found(
                        malicious = stats.optInt("malicious", 0),
                        suspicious = stats.optInt("suspicious", 0),
                        undetected = stats.optInt("undetected", 0)
                    )
                }
                HttpURLConnection.HTTP_NOT_FOUND -> HashLookupResult.NotFound
                else -> HashLookupResult.Error("Lookup failed (HTTP ${conn.responseCode}).")
            }
        } catch (ex: Exception) {
            HashLookupResult.Error("Network error during optional hash lookup.")
        } finally {
            conn.disconnect()
        }
    }
}
