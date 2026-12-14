package com.linguaflow.app.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object InAppUpdateManager {

    data class ReleaseInfo(
        val tagName: String,
        val versionCodeHint: Int,
        val apkDownloadUrl: String,
        val notes: String,
        val isNewer: Boolean
    )

    private val executor = Executors.newSingleThreadExecutor()
    // Lazy initialization ensures pure-JVM JUnit tests never fail on Looper.getMainLooper()!
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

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

    fun checkLatestRelease(context: Context, repoSlug: String, onResult: (ReleaseInfo?, String?) -> Unit) {
        executor.execute {
            try {
                val cleanRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
                val conn = (URL("https://api.github.com/repos/$cleanRepo/releases/latest").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000; readTimeout = 9000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "LinguaFlow-Kids-Android")
                }
                if (conn.responseCode != 200) {
                    mainHandler.post { onResult(null, "Chưa có bản Release trên $cleanRepo (HTTP ${conn.responseCode}).") }
                    return@execute
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name", "v1.0.0")
                val notes = json.optString("body", "Cập nhật cải tiến mới.")
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url"); break
                        }
                    }
                }
                val (_, curCode) = getCurrentVersionInfo(context)
                val remoteCode = parseVersionCodeFromTag(tag)
                mainHandler.post { onResult(ReleaseInfo(tag, remoteCode, apkUrl, notes, remoteCode > curCode), null) }
            } catch (e: Exception) {
                mainHandler.post { onResult(null, "Không kiểm tra được cập nhật: ${e.localizedMessage}") }
            }
        }
    }

    fun downloadAndInstall(context: Context, apkUrl: String, onProgress: (Int) -> Unit, onError: (String) -> Unit) {
        executor.execute {
            try {
                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 25000 }
                val total = conn.contentLength
                val apk = File(File(context.cacheDir, "updates").apply { mkdirs() }, "linguaflow_update.apk")
                if (apk.exists()) apk.delete()
                conn.inputStream.use { input ->
                    FileOutputStream(apk).use { out ->
                        val buf = ByteArray(8192); var read: Int; var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read); done += read
                            if (total > 0) mainHandler.post { onProgress(((done * 100L) / total).toInt().coerceIn(0, 100)) }
                        }
                    }
                }
                mainHandler.post { installApkFile(context, apk) }
            } catch (e: Exception) {
                mainHandler.post { onError("Lỗi tải APK: ${e.localizedMessage}") }
            }
        }
    }

    fun installApkFile(context: Context, apkFile: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                Toast.makeText(context, "Vui lòng bật 'Cho phép cài ứng dụng từ nguồn này' rồi quay lại bấm Cài đặt nhé!", Toast.LENGTH_LONG).show()
                val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return
            }
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Không mở được trình cài đặt: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
