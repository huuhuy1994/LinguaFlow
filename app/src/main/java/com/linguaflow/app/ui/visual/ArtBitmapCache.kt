package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import com.linguaflow.app.core.data.PictureNames
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

/**
 * Nạp tranh từ hai gói trong assets và giữ sẵn trong bộ nhớ những tranh vừa dùng:
 * - linguaflow_art_25d_v90.zip: 546 tranh vẽ.
 * - linguaflow_art_words_v97.zip: tranh minh họa cho từng từ vựng.
 * Mỗi gói là một tệp zip không nén, chép ra bộ nhớ máy một lần rồi đọc thẳng từng tranh.
 */
object ArtBitmapCache {

    private class Pack(val asset: String, val local: String, val family: String) { @Volatile var zip: ZipFile? = null }

    // Đổi nội dung gói thì phải đổi cả tên tệp, để máy đã cài bản cũ chép lại gói mới.
    private val drawings = Pack("linguaflow_art_25d_v90.zip", "art_25d_v90.zip", "art_25d_v")
    private val words = Pack("linguaflow_art_words_v97.zip", "art_words_v97.zip", "art_words_v")

    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(10240, 32768)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    /** Mở sẵn cả hai gói; gọi ở luồng nền khi ứng dụng vừa chạy. */
    fun preloadPack(context: Context) { open(context, drawings); open(context, words) }

    private fun open(context: Context, pack: Pack): ZipFile? = pack.zip ?: synchronized(pack) {
        pack.zip?.let { return it }
        try {
            val appCtx = context.applicationContext
            val outFile = File(appCtx.filesDir, pack.local)
            if (!outFile.exists() || outFile.length() < 1_000_000L) {
                appCtx.filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith(pack.family) && f.name != pack.local) {
                        try { f.delete() } catch (_: Throwable) {}
                    }
                }
                val tmp = File(appCtx.filesDir, "${pack.local}.tmp")
                appCtx.assets.open(pack.asset).use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
                if (outFile.exists()) outFile.delete()
                if (!tmp.renameTo(outFile)) {
                    tmp.copyTo(outFile, overwrite = true)
                    tmp.delete()
                }
            }
            val opened = ZipFile(outFile)
            pack.zip = opened
            opened
        } catch (_: Throwable) { null }
    }

    fun normalizeKey(raw: String): String = PictureNames.normalizeKey(raw)

    fun hasWebp(raw: String): Boolean = PictureNames.hasPainting(raw)

    fun getWebpBitmap(context: Context, rawKey: String): Bitmap? {
        val key = normalizeKey(rawKey)
        if (!PictureNames.isPainting(key)) return null
        val cacheKey = "w:$key"
        cache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        val zf = open(context, if (PictureNames.isWordPicture(key)) words else drawings) ?: return null
        return try {
            synchronized(zf) {
                val entry = zf.getEntry("$key.webp") ?: return null
                zf.getInputStream(entry).use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) cache.put(cacheKey, bmp)
                    bmp
                }
            }
        } catch (_: Throwable) { null }
    }

    fun getOrRenderVectorBitmap(rawKey: String, pixelSize: Int): Bitmap? {
        val key = rawKey.trim().lowercase().removePrefix("art:").substringBefore(":")
        val bucket = when {
            pixelSize <= 112 -> 112
            pixelSize <= 192 -> 192
            else -> 256
        }
        val cacheKey = "v:$key:$bucket"
        cache.get(cacheKey)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(bucket, bucket, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = bucket / 2f; val cy = bucket / 2f; val sz = bucket * 0.88f
        val drawn = KidsArtRenderer.draw(c, key, cx, cy, sz) || KidsVectorFallbackRenderer.draw(c, key, cx, cy, sz)
        if (!drawn) {
            bmp.recycle()
            return null
        }
        cache.put(cacheKey, bmp)
        return bmp
    }

    /** Loads a full-screen 2.5D storybook scenic backdrop (bg_home_sky, bg_pet_garden, bg_theater_stage, etc.). */
    fun getScenicBitmap(context: Context, key: String): Bitmap? = getWebpBitmap(context, key)

    /** Loads one of the 6 glossy 3D porcelain Robot Lingua poses (`robot_3d_happy`, `robot_3d_singing`, etc.). */
    fun getRobot3dBitmap(context: Context, poseKey: String): Bitmap? = getWebpBitmap(context, poseKey)

    fun clear() { cache.evictAll() }
}
