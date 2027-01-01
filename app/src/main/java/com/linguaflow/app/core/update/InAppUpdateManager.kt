package com.linguaflow.app.core.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Số phiên bản của ứng dụng. Việc tải và cài bản mới nằm ở [AutoUpdate]. */
object InAppUpdateManager {

    fun getCurrentVersionInfo(context: Context): Pair<String, Long> = try {
        val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val name = pi.versionName ?: "1.0.0"
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        name to code
    } catch (_: Exception) { "1.0.0" to 10000L }

    fun parseVersionCodeFromTag(tag: String): Int {
        val parts = tag.replace(Regex("[^0-9.]"), "").split(".")
        val major = parts.getOrNull(0)?.toIntOrNull() ?: 1
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 10000 + minor * 100 + patch
    }
}
