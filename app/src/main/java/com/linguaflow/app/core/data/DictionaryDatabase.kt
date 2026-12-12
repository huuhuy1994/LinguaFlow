package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VisualType
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

object DictionaryDatabase {
    private const val ASSET_GZ = "linguaflow_dict_100k.db.gz"
    private const val DB_NAME = "linguaflow_dict_100k_v3.db"
    private var db: SQLiteDatabase? = null
    @Volatile private var cachedCount: Int = -1
    @Volatile var isReady: Boolean = false
        private set

    @Synchronized
    fun ensureOpen(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) { isReady = true; return it } }
        return try {
            val dbFile = context.getDatabasePath(DB_NAME)
            if (!dbFile.exists() || dbFile.length() < 65_536L) {
                dbFile.parentFile?.mkdirs()
                val tmp = File(dbFile.parentFile, "$DB_NAME.tmp")
                context.assets.open(ASSET_GZ).use { raw ->
                    GZIPInputStream(raw).use { gz -> FileOutputStream(tmp).use { out -> gz.copyTo(out) } }
                }
                if (dbFile.exists()) dbFile.delete()
                tmp.renameTo(dbFile)
            }
            val opened = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            db = opened; isReady = true
            opened
        } catch (_: Throwable) { null }
    }

    fun getTotalWordCount(context: Context): Int {
        if (cachedCount > 0) return cachedCount
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllDictionary().size
        val n = d.rawQuery("SELECT COUNT(*) FROM entries", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        cachedCount = n
        return n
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
        val ftsTokens = qFold.replace(Regex("[^a-z0-9\\s]"), " ").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val results = mutableListOf<DictEntry>()
        if (ftsTokens.isNotEmpty()) {
            val ftsExpr = ftsTokens.joinToString(" ") { "${it}*" }
            val sql = StringBuilder("SELECT e.en,e.ipa,e.vi,e.pos,e.emoji,e.topic,e.example_en,e.example_vi,e.lesson_id,e.antonym,e.visual_type,e.visual_spec FROM entries_fts f JOIN entries e ON e.id = f.rowid WHERE entries_fts MATCH ?")
            val args = mutableListOf(ftsExpr)
            if (kidsTierOnly) sql.append(" AND e.tier=1")
            if (topic.isNotBlank()) { sql.append(" AND e.topic=?"); args.add(topic) }
            sql.append(" ORDER BY (CASE WHEN e.en_fold = ? THEN 0 WHEN e.en_fold LIKE ? THEN 1 ELSE 2 END), e.tier ASC, LENGTH(e.en) ASC LIMIT ?")
            args.add(qFold); args.add("$qFold%"); args.add(limit.toString())
            try { results.addAll(runSelect(d, sql.toString(), args.toTypedArray())) } catch (_: Throwable) {}
        }
        if (results.isEmpty() && qFold.length >= 4) {
            val candidates = runSelect(d, "SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE en_fold LIKE ? ORDER BY tier ASC LIMIT 60", arrayOf(qFold.take(3) + "%"))
            results.addAll(candidates.sortedBy { SpeechDiffEvaluator.levenshtein(qFold, CurriculumRepository.foldVi(it.en)) }.take(12))
        }
        return results
    }

    fun findExactWord(context: Context, en: String): DictEntry? {
        val d = ensureOpen(context) ?: return CurriculumRepository.findDictWord(en)
        return runSelect(d, "SELECT en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec FROM entries WHERE en_fold=? ORDER BY tier ASC LIMIT 1", arrayOf(CurriculumRepository.foldVi(en.trim()))).firstOrNull()
    }

    private fun runSelect(d: SQLiteDatabase, sql: String, args: Array<String>): List<DictEntry> {
        val out = mutableListOf<DictEntry>()
        d.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) out.add(DictEntry(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getString(7), c.getString(8), c.getString(9), VisualType.fromString(c.getString(10)), c.getString(11)))
        }
        return out
    }
}
