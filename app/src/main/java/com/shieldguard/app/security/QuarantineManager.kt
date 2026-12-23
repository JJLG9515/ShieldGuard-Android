package com.shieldguard.app.security

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stores isolated APK copies strictly inside app-private filesDir/quarantine.
 * Does NOT have permission to delete other apps or system binaries.
 */
class QuarantineManager(private val context: Context) {

    private val quarantineDir: File
        get() = File(context.filesDir, "quarantine").apply { mkdirs() }

    suspend fun quarantineCopyFromUri(uri: Uri, safeId: String): File = withContext(Dispatchers.IO) {
        val sanitized = safeId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(quarantineDir, "$sanitized.quarantined")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("Cannot read source URI for quarantine.")
        destFile.setExecutable(false)
        destFile
    }

    fun listQuarantinedFiles(): List<File> =
        quarantineDir.listFiles()?.toList().orEmpty().sortedByDescending { it.lastModified() }

    fun deleteQuarantinedFile(name: String): Boolean {
        val target = File(quarantineDir, name)
        return if (target.canonicalPath.startsWith(quarantineDir.canonicalPath) && target.exists()) {
            target.delete()
        } else {
            false
        }
    }
}
