package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.linguaflow.app.core.model.*
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

data class WorldInfo(
    val id: String, val worldNo: Int, val stage: String, val titleVi: String,
    val titleEn: String, val emoji: String, val sceneTheme: SceneTheme, val accentHex: String
)

data class LessonSummary(
    val id: String, val worldId: String, val stage: String, val islandNo: Int, val lessonNo: Int,
    val globalNo: Int, val title: String, val vi: String, val emoji: String,
    val sceneTheme: SceneTheme, val isAbstract: Boolean
)

object LessonsDatabase {
    private const val ASSET_GZ = "linguaflow_lessons_1000.db.gz"
    private const val DB_NAME = "linguaflow_lessons_1000_v3.db"
    private var db: SQLiteDatabase? = null
    @Volatile var isReady: Boolean = false
        private set

    @Synchronized
    fun ensureOpen(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) { isReady = true; return it } }
        return try {
            val dbFile = context.getDatabasePath(DB_NAME)
            if (!dbFile.exists() || dbFile.length() < 32_768L) {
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

    fun getTotalLessonCount(context: Context): Int {
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllLessons().size
        return d.rawQuery("SELECT COUNT(*) FROM lessons", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    fun getAllWorlds(context: Context): List<WorldInfo> {
        val d = ensureOpen(context) ?: return emptyList()
        val out = mutableListOf<WorldInfo>()
        d.rawQuery("SELECT id,world_no,stage,title_vi,title_en,emoji,scene_theme,accent_hex FROM worlds ORDER BY world_no ASC", null).use { c ->
            while (c.moveToNext()) out.add(WorldInfo(c.getString(0), c.getInt(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), SceneTheme.fromString(c.getString(6)), c.getString(7)))
        }
        return out
    }

    fun getWorldsForStage(context: Context, stage: String): List<WorldInfo> =
        getAllWorlds(context).filter { it.stage == stage }.ifEmpty { getAllWorlds(context) }

    fun getLessonsInWorld(context: Context, worldId: String): List<LessonSummary> {
        val d = ensureOpen(context) ?: return emptyList()
        val out = mutableListOf<LessonSummary>()
        d.rawQuery("SELECT id,world_id,stage,island_no,lesson_no,global_no,title,vi,emoji,scene_theme,is_abstract FROM lessons WHERE world_id=? ORDER BY island_no ASC, lesson_no ASC", arrayOf(worldId)).use { c ->
            while (c.moveToNext()) out.add(LessonSummary(c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4), c.getInt(5), c.getString(6), c.getString(7), c.getString(8), SceneTheme.fromString(c.getString(9)), c.getInt(10) == 1))
        }
        return out
    }

    fun searchLessons(context: Context, query: String, limit: Int = 40): List<LessonSummary> {
        val d = ensureOpen(context) ?: return emptyList()
        val like = "%${query.trim()}%"
        val out = mutableListOf<LessonSummary>()
        d.rawQuery("SELECT id,world_id,stage,island_no,lesson_no,global_no,title,vi,emoji,scene_theme,is_abstract FROM lessons WHERE title LIKE ? OR vi LIKE ? OR vocab_json LIKE ? ORDER BY global_no ASC LIMIT ?", arrayOf(like, like, like, limit.toString())).use { c ->
            while (c.moveToNext()) out.add(LessonSummary(c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4), c.getInt(5), c.getString(6), c.getString(7), c.getString(8), SceneTheme.fromString(c.getString(9)), c.getInt(10) == 1))
        }
        return out
    }

    fun getLessonById(context: Context, id: String): Lesson? {
        val d = ensureOpen(context) ?: return CurriculumRepository.getLesson(id)
        d.rawQuery("SELECT id,legacy_group,global_no,title,vi,emoji,duration_min,slogan,subtitle,scene_theme,grammar_note,is_abstract,practice_sentence,challenge,vocab_json,dialogue_json,extra_json,goals_json FROM lessons WHERE id=? LIMIT 1", arrayOf(id)).use { c ->
            return if (c.moveToFirst()) parseLessonRow(c) else CurriculumRepository.getLesson(id)
        }
    }

    fun getAdjacentLessonId(context: Context, currentId: String, delta: Int): String? {
        val d = ensureOpen(context) ?: return null
        val curNo = d.rawQuery("SELECT global_no FROM lessons WHERE id=? LIMIT 1", arrayOf(currentId)).use { c -> if (c.moveToFirst()) c.getInt(0) else return null }
        return d.rawQuery("SELECT id FROM lessons WHERE global_no=? LIMIT 1", arrayOf((curNo + delta).toString())).use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }

    fun getFirstUncompletedLesson(context: Context, stage: String, completed: Set<String>): Lesson? {
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllLessons().firstOrNull()
        d.rawQuery("SELECT id FROM lessons WHERE stage=? ORDER BY global_no ASC", arrayOf(stage)).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                if (!completed.contains(id)) return getLessonById(context, id)
            }
        }
        return d.rawQuery("SELECT id FROM lessons ORDER BY global_no ASC LIMIT 1", null).use { c ->
            if (c.moveToFirst()) getLessonById(context, c.getString(0)) else CurriculumRepository.getAllLessons().firstOrNull()
        }
    }

    fun getWorldVocabSample(context: Context, worldId: String, limit: Int = 25): List<VocabItem> {
        val summaries = getLessonsInWorld(context, worldId).take(8)
        val out = mutableListOf<VocabItem>()
        val seen = mutableSetOf<String>()
        for (s in summaries) {
            val l = getLessonById(context, s.id) ?: continue
            for (v in l.vocab) {
                if (seen.add(v.en.lowercase())) out.add(v)
                if (out.size >= limit) return out
            }
        }
        return out
    }

    private fun parseLessonRow(c: android.database.Cursor): Lesson {
        val vArr = JSONArray(c.getString(14))
        val vocabs = (0 until vArr.length()).map { i ->
            val vo = vArr.getJSONObject(i)
            val altsArr = vo.optJSONArray("alts")
            val alts = if (altsArr != null) (0 until altsArr.length()).map { altsArr.getString(it) } else emptyList()
            VocabItem(vo.getString("en"), vo.optString("ipa", ""), vo.getString("vi"), vo.optString("emoji", "📘"), alts, VisualType.fromString(vo.optString("visualType")), vo.optString("visualSpec", ""))
        }
        val dArr = JSONArray(c.getString(15))
        val dlgs = (0 until dArr.length()).map { i -> val d = dArr.getJSONObject(i); DialogueLine(d.optString("role", "KID"), d.optString("roleLabel", "Bạn"), d.optString("avatar", "👧"), d.getString("en"), d.getString("vi")) }
        val eArr = JSONArray(c.getString(16))
        val extras = (0 until eArr.length()).map { i -> val eo = eArr.getJSONObject(i); ExtraSentence(eo.getString("en"), eo.getString("vi")) }
        val gArr = JSONArray(c.getString(17))
        return Lesson(c.getString(0), c.getString(1), c.getInt(2), c.getString(3), c.getString(4), c.getString(5), c.getInt(6), c.getString(7), c.getString(8), SceneTheme.fromString(c.getString(9)), c.getString(10), c.getInt(11) == 1, vocabs, dlgs, extras, c.getString(12), (0 until gArr.length()).map { gArr.getString(it) }, c.getString(13))
    }
}
