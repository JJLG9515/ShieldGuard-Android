package com.shieldguard.app.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureKeyStore(context: Context) {
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "shieldguard_secure_keys",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveVirusTotalApiKey(key: String) {
        prefs.edit().putString(KEY_VT_API, key.trim()).apply()
    }

    fun getVirusTotalApiKey(): String? =
        prefs.getString(KEY_VT_API, null)?.takeIf { it.isNotBlank() }

    fun clearVirusTotalApiKey() {
        prefs.edit().remove(KEY_VT_API).apply()
    }

    companion object {
        private const val KEY_VT_API = "vt_api_key"
    }
}
