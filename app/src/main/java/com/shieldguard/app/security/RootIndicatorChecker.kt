package com.shieldguard.app.security

import android.os.Build
import java.io.File

/**
 * Performs read-only heuristic checks for common root artifacts.
 * Does NOT execute su, attempt privilege escalation, or bypass SELinux.
 */
class RootIndicatorChecker {
    private val knownPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/app/Superuser.apk",
        "/system/xbin/daemonsu"
    )

    fun detectIndicators(): List<String> = buildList {
        if (Build.TAGS?.contains("test-keys") == true) {
            add("Build signed with test-keys")
        }
        knownPaths.forEach { path ->
            if (runCatching { File(path).exists() }.getOrDefault(false)) {
                add("Found potential root artifact: $path")
            }
        }
    }
}
