package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.BufferedInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * Mở một cơ sở dữ liệu SQLite được đóng gói sẵn trong assets.
 *
 * Tệp trong mã nguồn có đuôi ".db.gz", nhưng khi đóng gói APK, công cụ của Android tự giải nén tệp .gz và bỏ đuôi.
 * Các bản trước chỉ tìm đúng tên ".db.gz" nên trên máy thật luôn mở hỏng: từ điển còn 1.503 từ, kho bài còn 163 bài.
 * Ở đây thử cả hai tên và tự nhận biết nội dung đã nén hay chưa.
 */
internal object PackedDatabase {

    /** Lỗi gần nhất của từng cơ sở dữ liệu, hiện trong Cài đặt để dễ tìm nguyên nhân. */
    private val errors = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun errorOf(name: String): String? = errors[name]

    /** [name]: tên không đuôi, ví dụ "linguaflow_dict_100k". [probe]: câu lệnh kiểm tra dữ liệu có đọc được không. */
    fun open(context: Context, name: String, probe: String): SQLiteDatabase? {
        if (errors.containsKey(name)) return null // Đã thử và hỏng trong lần chạy này, không bung lại hàng chục MB mỗi lần tra.
        val app = context.applicationContext
        // Tên tệp gắn với phiên bản ứng dụng: cập nhật app là nhận ngay dữ liệu mới, không dùng lại bản cũ.
        val file = app.getDatabasePath("${name}_${AssetVersion.code(app)}.db")
        var failure: Throwable? = null
        repeat(2) {
            try {
                if (!file.exists() || file.length() < 32_768L) unpack(app, name, file)
                val db = openAndCheck(file, probe)
                errors.remove(name)
                AssetVersion.deleteOldCopies(app, name.substringBeforeLast('_'), file.name)
                return db
            } catch (t: Throwable) {
                // Tệp bung dở hoặc hỏng (hết bộ nhớ, bị tắt giữa chừng): xóa đi và bung lại một lần nữa.
                failure = t
                file.delete()
            }
        }
        errors[name] = failure?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "không rõ"
        return null
    }

    private fun openAndCheck(file: File, probe: String): SQLiteDatabase {
        // NO_LOCALIZED_COLLATORS: không cho Android ghi bảng ngôn ngữ vào cơ sở dữ liệu chỉ đọc.
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
        try {
            db.rawQuery(probe, null).use { c -> check(c.moveToFirst()) { "cơ sở dữ liệu trống" } }
            return db
        } catch (t: Throwable) { db.close(); throw t }
    }

    private fun unpack(app: Context, name: String, target: File) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        openAsset(app, name).use { input -> FileOutputStream(tmp).use { out -> input.copyTo(out, 64 * 1024) } }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) { tmp.copyTo(target, overwrite = true); tmp.delete() }
    }

    private fun openAsset(app: Context, name: String): InputStream {
        val raw = listOf("$name.db", "$name.db.gz").firstNotNullOfOrNull { candidate ->
            try { app.assets.open(candidate) } catch (_: java.io.IOException) { null }
        } ?: throw FileNotFoundException("assets/$name.db")
        val input = BufferedInputStream(raw, 64 * 1024)
        input.mark(4)
        val gzip = input.read() == 0x1f && input.read() == 0x8b
        input.reset()
        return if (gzip) GZIPInputStream(input, 64 * 1024) else input
    }
}
