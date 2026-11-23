package com.vivek.pulsetrade.core.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class SecurityPosture(
    val isRootSuspected: Boolean,
    val isDebuggableBuild: Boolean,
    val isEmulator: Boolean,
) {
    val hasRiskWarning: Boolean get() = isRootSuspected
}

@Singleton
class SecurityIntegrityChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun inspect(): SecurityPosture = SecurityPosture(
        isRootSuspected = hasRootArtifacts(),
        isDebuggableBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
        isEmulator = isRunningOnEmulator(),
    )

    private fun hasRootArtifacts(): Boolean {
        val testKeys = Build.TAGS?.contains("test-keys") == true
        val binaryFound = SU_PATHS.any { path -> File(path).exists() }
        return testKeys || binaryFound
    }

    private fun isRunningOnEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            model.contains("Emulator") ||
            model.contains("Android SDK built for") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    private companion object {
        val SU_PATHS = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
        )
    }
}
