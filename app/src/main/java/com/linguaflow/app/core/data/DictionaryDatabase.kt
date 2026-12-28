package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VisualType
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

/**
 * Nghĩa ngắn để làm đáp án cho bé: chỉ lấy nghĩa đầu tiên, bỏ ghi chú như "(động vật học)".
 * Từ điển đầy đủ liệt kê nhiều nghĩa, để nguyên thì ô đáp án dài cả đoạn.
 */
fun shortMeaning(vi: String): String {
    val note = Regex("\\([^()]*\\)")
    val first = vi.split(";").map { it.replace(note, " ").replace(Regex("\\s+"), " ").trim(' ', ',') }.firstOrNull { it.isNotBlank() } ?: return vi.trim()
    if (first.startsWith("quá khứ của") || first.startsWith("số nhiều của")) return first
    val parts = first.split(",").map { it.trim() }.filter { it.isNotBlank() }
    return parts.take(2).joinToString(", ").takeIf { it.length <= 34 } ?: parts.first()
}

object DictionaryDatabase {
    private const val ASSET_GZ = "linguaflow_dict_100k.db.gz"
    private const val DB_PREFIX = "linguaflow_dict"
    private var db: SQLiteDatabase? = null
    @Volatile private var cachedCount: Int = -1
    @Volatile var isReady: Boolean = false
        private set

    @Synchronized
    fun ensureOpen(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) { isReady = true; return it } }
        return try {
            val appCtx = context.applicationContext
            // Tên tệp gắn với phiên bản ứng dụng: cập nhật app là nhận ngay dữ liệu mới, không dùng lại bản cũ.
            val dbName = "${DB_PREFIX}_${AssetVersion.code(appCtx)}.db"
            AssetVersion.deleteOldCopies(appCtx, DB_PREFIX, dbName)
            val dbFile = appCtx.getDatabasePath(dbName)
            if (!dbFile.exists() || dbFile.length() < 65_536L) {
                dbFile.parentFile?.mkdirs()
                val tmp = File(dbFile.parentFile, "$dbName.tmp")
                appCtx.assets.open(ASSET_GZ).use { raw ->
                    GZIPInputStream(raw).use { gz -> FileOutputStream(tmp).use { out -> gz.copyTo(out) } }
                }
                if (dbFile.exists()) dbFile.delete()
                if (!tmp.renameTo(dbFile)) {
                    tmp.copyTo(dbFile, overwrite = true)
                    tmp.delete()
                }
            }
            // CRITICAL ANDROID FIX: NO_LOCALIZED_COLLATORS prevents SQLiteReadOnlyDatabaseException on OPEN_READONLY!
            val opened = SQLiteDatabase.openDatabase(
                dbFile.path,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
            db = opened; isReady = true
            opened
        } catch (_: Throwable) { null }
    }

    fun getTotalWordCount(context: Context): Int {
        if (cachedCount > 0) return cachedCount
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllDictionary().size
        return try {
            val n = d.rawQuery("SELECT COUNT(*) FROM entries", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
            if (n > 0) cachedCount = n
            if (n > 0) n else CurriculumRepository.getAllDictionary().size
        } catch (_: Throwable) { CurriculumRepository.getAllDictionary().size }
    }

    fun search(context: Context, query: String, topic: String = "", kidsTierOnly: Boolean = false, limit: Int = 50): List<DictEntry> {
        val d = ensureOpen(context) ?: return CurriculumRepository.searchDictionary(query, topic)
        val qFold = CurriculumRepository.foldVi(query.trim())
        if (qFold.isEmpty()) {
            val sql = StringBuilder("SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE 1=1")
            val args = mutableListOf<String>()
            if (kidsTierOnly) sql.append(" AND tier=1")
            if (topic.isNotBlank()) { sql.append(" AND topic=?"); args.add(topic) }
            sql.append(" ORDER BY tier ASC, en_fold ASC LIMIT ?"); args.add(limit.toString())
            return runSelect(d, sql.toString(), args.toTypedArray())
        }

        val results = mutableListOf<DictEntry>()
        val ftsTokens = qFold.replace(Regex("[^a-z0-9\\s]"), " ").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (ftsTokens.isNotEmpty()) {
            val ftsExpr = ftsTokens.joinToString(" ") { "${it}*" }
            val sql = StringBuilder("SELECT e.en,e.ipa,e.vi,e.pos,e.emoji,e.topic,e.example_en,e.example_vi,e.lesson_id,e.antonym,e.visual_type,e.visual_spec FROM entries_fts f JOIN entries e ON e.id = f.docid WHERE entries_fts MATCH ?")
            val args = mutableListOf(ftsExpr)
            if (kidsTierOnly) sql.append(" AND e.tier=1")
            if (topic.isNotBlank()) { sql.append(" AND e.topic=?"); args.add(topic) }
            sql.append(" ORDER BY (CASE WHEN e.en_fold = ? THEN 0 WHEN e.en_fold LIKE ? THEN 1 ELSE 2 END), e.tier ASC, LENGTH(e.en) ASC LIMIT ?")
            args.add(qFold); args.add("$qFold%"); args.add(limit.toString())
            try { results.addAll(runSelect(d, sql.toString(), args.toTypedArray())) } catch (_: Throwable) {}
        }

        // Fast indexed prefix fallback if FTS4 returned empty
        if (results.isEmpty()) {
            val sql = StringBuilder("SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE (en_fold LIKE ? OR vi_fold LIKE ?)")
            val args = mutableListOf("$qFold%", "%$qFold%")
            if (kidsTierOnly) sql.append(" AND tier=1")
            if (topic.isNotBlank()) { sql.append(" AND topic=?"); args.add(topic) }
            sql.append(" ORDER BY tier ASC, LENGTH(en) ASC LIMIT ?"); args.add(limit.toString())
            try { results.addAll(runSelect(d, sql.toString(), args.toTypedArray())) } catch (_: Throwable) {}
        }

        // Fuzzy 1-char typo recovery
        if (results.isEmpty() && qFold.length >= 4) {
            try {
                val candidates = runSelect(d, "SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE en_fold LIKE ? ORDER BY tier ASC LIMIT 60", arrayOf(qFold.take(3) + "%"))
                results.addAll(candidates.sortedBy { SpeechDiffEvaluator.levenshtein(qFold, CurriculumRepository.foldVi(it.en)) }.take(12))
            } catch (_: Throwable) {}
        }
        return results
    }

    fun findExactWord(context: Context, en: String): DictEntry? {
        val d = ensureOpen(context) ?: return CurriculumRepository.findDictWord(en)
        return try {
            runSelect(d, "SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE en_fold=? ORDER BY tier ASC LIMIT 1", arrayOf(CurriculumRepository.foldVi(en.trim()))).firstOrNull()
        } catch (_: Throwable) { CurriculumRepository.findDictWord(en) }
    }

    private fun runSelect(d: SQLiteDatabase, sql: String, args: Array<String>): List<DictEntry> {
        val out = mutableListOf<DictEntry>()
        d.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) out.add(DictEntry(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getString(7), c.getString(8), c.getString(9), VisualType.fromString(c.getString(10)), c.getString(11)))
        }
        return out
    }
}
