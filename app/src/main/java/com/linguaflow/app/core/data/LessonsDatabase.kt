package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.linguaflow.app.core.model.*
import org.json.JSONArray

data class WorldInfo(
    val id: String, val worldNo: Int, val stage: String, val titleVi: String,
    val titleEn: String, val emoji: String, val sceneTheme: SceneTheme, val accentHex: String
)

data class LessonSummary(
    val id: String, val worldId: String, val stage: String, val islandNo: Int, val lessonNo: Int,
    val globalNo: Int, val title: String, val vi: String, val emoji: String,
    val sceneTheme: SceneTheme, val isAbstract: Boolean,
    /** Tranh đại diện của bài, để trống nếu bài chưa có từ nào có tranh. */
    val cover: String = ""
)

/**
 * Tên bài trong kho có dạng "Island 4 · Pharaoh" và "Làm quen từ mới · Pha-ra-ông".
 * Bé và bố mẹ chỉ cần thấy "Pharaoh" và "Pha-ra-ông".
 */
object LessonNames {
    private val ISLAND = Regex("^Island \\d+ · ")
    fun title(raw: String): String = raw.replace(ISLAND, "")
    fun meaning(rawTitle: String, rawVi: String): String {
        val vi = if (ISLAND.containsMatchIn(rawTitle)) rawVi.substringAfter(" · ") else rawVi
        return vi.replace("Việt nam", "Việt Nam").replaceFirstChar { it.uppercase() }
    }
}

/** Ưu tiên tranh nhìn là biết ngay, không có mới lấy tranh gợi ý nghĩa. */
internal fun bestCover(specs: List<String>): String = specs.firstOrNull { PictureNames.canName(it) } ?: specs.firstOrNull { PictureNames.canShow(it) }.orEmpty()

val Lesson.coverSpec: String get() = bestCover(vocab.map { it.visualSpec })

object LessonsDatabase {
    const val ASSET_NAME = "linguaflow_lessons_1000"
    private var db: SQLiteDatabase? = null
    @Volatile var isReady: Boolean = false
        private set

    @Synchronized
    fun ensureOpen(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        return PackedDatabase.open(context, ASSET_NAME, "SELECT id FROM lessons LIMIT 1")?.also { db = it; isReady = true }
    }

    fun getTotalLessonCount(context: Context): Int {
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllLessons().size
        return try {
            d.rawQuery("SELECT COUNT(*) FROM lessons", null).use { c -> if (c.moveToFirst()) c.getInt(0) else CurriculumRepository.getAllLessons().size }
        } catch (_: Throwable) { CurriculumRepository.getAllLessons().size }
    }

    fun getAllWorlds(context: Context): List<WorldInfo> {
        val d = ensureOpen(context) ?: return fallbackWorlds()
        return try {
            val out = mutableListOf<WorldInfo>()
            d.rawQuery("SELECT id,world_no,stage,title_vi,title_en,emoji,scene_theme,accent_hex FROM worlds ORDER BY world_no ASC", null).use { c ->
                while (c.moveToNext()) out.add(WorldInfo(c.getString(0), c.getInt(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), SceneTheme.fromString(c.getString(6)), c.getString(7)))
            }
            out.ifEmpty { fallbackWorlds() }
        } catch (_: Throwable) { fallbackWorlds() }
    }

    fun getWorldsForStage(context: Context, stage: String): List<WorldInfo> {
        val all = getAllWorlds(context)
        return all.filter { it.stage == stage }.ifEmpty { all }
    }

    fun getLessonsInWorld(context: Context, worldId: String): List<LessonSummary> {
        val d = ensureOpen(context) ?: return fallbackLessonsForWorld(worldId)
        return try {
            val out = mutableListOf<LessonSummary>()
            d.rawQuery("SELECT id,world_id,stage,island_no,lesson_no,global_no,title,vi,emoji,scene_theme,is_abstract,vocab_json FROM lessons WHERE world_id=? ORDER BY island_no ASC, lesson_no ASC", arrayOf(worldId)).use { c ->
                while (c.moveToNext()) out.add(readSummary(c))
            }
            out.ifEmpty { fallbackLessonsForWorld(worldId) }
        } catch (_: Throwable) { fallbackLessonsForWorld(worldId) }
    }

    private class IndexRow(val id: String, val text: String)
    @Volatile private var searchIndex: List<IndexRow>? = null

    /** Lập sẵn danh sách tên bài, nghĩa và từ vựng đã bỏ dấu, để gõ "con meo" vẫn ra "con mèo". */
    @Synchronized
    fun prepareSearch(context: Context) {
        if (searchIndex != null) return
        val d = ensureOpen(context) ?: return
        try {
            val word = Regex("\"(?:en|vi)\"\\s*:\\s*\"([^\"]*)\"")
            val rows = ArrayList<IndexRow>(1100)
            d.rawQuery("SELECT id,title,vi,vocab_json FROM lessons ORDER BY global_no ASC", null).use { c ->
                while (c.moveToNext()) {
                    val names = LessonNames.title(c.getString(1)) + " | " + LessonNames.meaning(c.getString(1), c.getString(2))
                    val words = word.findAll(c.getString(3)).joinToString(" | ") { it.groupValues[1] }
                    rows.add(IndexRow(c.getString(0), CurriculumRepository.foldVi("$names | $words")))
                }
            }
            searchIndex = rows
        } catch (_: Throwable) {}
    }

    fun searchLessons(context: Context, query: String, limit: Int = 40): List<LessonSummary> {
        val q = CurriculumRepository.foldVi(query.trim())
        val d = ensureOpen(context) ?: return fallbackSearchLessons(query.trim(), limit)
        prepareSearch(context)
        val index = searchIndex ?: return fallbackSearchLessons(query.trim(), limit)
        if (q.isBlank()) return emptyList()
        // Bài có từ bắt đầu bằng chữ đang gõ đứng trước, bài chỉ chứa ở giữa từ đứng sau
        val starts = index.filter { it.text.startsWith(q) || it.text.contains(" $q") }
        val ids = (if (starts.size >= limit) starts else starts + index.filter { it.text.contains(q) && it !in starts }).take(limit).map { it.id }
        if (ids.isEmpty()) return emptyList()
        return try {
            val found = HashMap<String, LessonSummary>()
            d.rawQuery(
                "SELECT id,world_id,stage,island_no,lesson_no,global_no,title,vi,emoji,scene_theme,is_abstract,vocab_json FROM lessons WHERE id IN (${ids.joinToString(",") { "?" }})",
                ids.toTypedArray()
            ).use { c -> while (c.moveToNext()) readSummary(c).let { found[it.id] = it } }
            ids.mapNotNull { found[it] }
        } catch (_: Throwable) { emptyList() }
    }

    private fun readSummary(c: android.database.Cursor): LessonSummary {
        val rawTitle = c.getString(6)
        return LessonSummary(
            c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4), c.getInt(5),
            LessonNames.title(rawTitle), LessonNames.meaning(rawTitle, c.getString(7)), c.getString(8),
            SceneTheme.fromString(c.getString(9)), c.getInt(10) == 1, coverOf(LessonNames.title(rawTitle), c.getString(11))
        )
    }

    /** Ưu tiên tranh đúng tên bài, rồi tới từ đầu tiên trong bài có tranh. */
    private fun coverOf(title: String, vocabJson: String): String {
        if (PictureNames.hasPainting(title)) return "ART:" + PictureNames.normalizeKey(title)
        return try {
            val words = JSONArray(vocabJson)
            bestCover((0 until words.length()).map { i -> words.getJSONObject(i).let { PictureNames.bestSpec(it.optString("en"), it.optString("visualSpec")) } })
        } catch (_: Throwable) { "" }
    }

    /** Số bài đã xong và tổng số bài của một thế giới, không phải đọc hết nội dung bài. */
    fun countProgress(context: Context, worldId: String, completed: Set<String>): Pair<Int, Int> {
        val d = ensureOpen(context) ?: return fallbackLessonsForWorld(worldId).let { l -> l.count { it.id in completed } to l.size }
        return try {
            var done = 0; var total = 0
            d.rawQuery("SELECT id FROM lessons WHERE world_id=?", arrayOf(worldId)).use { c -> while (c.moveToNext()) { total++; if (c.getString(0) in completed) done++ } }
            done to total
        } catch (_: Throwable) { 0 to 0 }
    }

    fun getLessonById(context: Context, id: String): Lesson? {
        val d = ensureOpen(context) ?: return CurriculumRepository.getLesson(id)
        return try {
            d.rawQuery("SELECT id,legacy_group,global_no,title,vi,emoji,duration_min,slogan,subtitle,scene_theme,grammar_note,is_abstract,practice_sentence,challenge,vocab_json,dialogue_json,extra_json,goals_json FROM lessons WHERE id=? LIMIT 1", arrayOf(id)).use { c ->
                if (c.moveToFirst()) parseLessonRow(c) else CurriculumRepository.getLesson(id)
            }
        } catch (_: Throwable) { CurriculumRepository.getLesson(id) }
    }

    fun getAdjacentLessonId(context: Context, currentId: String, delta: Int): String? {
        val d = ensureOpen(context) ?: return null
        return try {
            val curNo = d.rawQuery("SELECT global_no FROM lessons WHERE id=? LIMIT 1", arrayOf(currentId)).use { c -> if (c.moveToFirst()) c.getInt(0) else return null }
            d.rawQuery("SELECT id FROM lessons WHERE global_no=? LIMIT 1", arrayOf((curNo + delta).toString())).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Throwable) { null }
    }

    fun getFirstUncompletedLesson(context: Context, stage: String, completed: Set<String>): Lesson? {
        val d = ensureOpen(context) ?: return CurriculumRepository.getAllLessons().firstOrNull()
        return try {
            d.rawQuery("SELECT id FROM lessons WHERE stage=? ORDER BY global_no ASC", arrayOf(stage)).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    if (!completed.contains(id)) return getLessonById(context, id)
                }
            }
            d.rawQuery("SELECT id FROM lessons ORDER BY global_no ASC LIMIT 1", null).use { c ->
                if (c.moveToFirst()) getLessonById(context, c.getString(0)) else CurriculumRepository.getAllLessons().firstOrNull()
            }
        } catch (_: Throwable) { CurriculumRepository.getAllLessons().firstOrNull() }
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

    private fun fallbackWorlds(): List<WorldInfo> = listOf(
        WorldInfo("fb_46", 1, "3-5", "Bé Mầm Non (4–6 tuổi)", "Kids Starter", "🐣", SceneTheme.FARM_NATURE, "#3B82F6"),
        WorldInfo("fb_710", 2, "7-10", "Tiểu Học (7–10 tuổi)", "Junior Explorer", "🚀", SceneTheme.SPACE_COSMOS, "#10B981"),
        WorldInfo("fb_basic", 3, "10-12", "Giao Tiếp Đời Sống", "Daily Communication", "🌟", SceneTheme.TRAVEL_WORLD, "#8B5CF6")
    )

    private fun fallbackLessonsForWorld(worldId: String): List<LessonSummary> {
        val group = when (worldId) { "fb_710" -> "7-10"; "fb_basic" -> "basic"; else -> "4-6" }
        return CurriculumRepository.getLessonsByGroup(group).mapIndexed { idx, l ->
            LessonSummary(l.id, worldId, group, (idx / 5) + 1, (idx % 5) + 1, l.no, l.title, l.vi, l.emoji, l.sceneTheme, l.isAbstractLesson, l.coverSpec)
        }
    }

    private fun fallbackSearchLessons(q: String, limit: Int): List<LessonSummary> {
        val qFold = CurriculumRepository.foldVi(q)
        return CurriculumRepository.getAllLessons().filter { l ->
            CurriculumRepository.foldVi(l.title).contains(qFold) ||
                CurriculumRepository.foldVi(l.vi).contains(qFold) ||
                l.vocab.any { CurriculumRepository.foldVi(it.en).contains(qFold) || CurriculumRepository.foldVi(it.vi).contains(qFold) }
        }.take(limit).mapIndexed { idx, l ->
            LessonSummary(l.id, "fb", l.group, 1, idx + 1, l.no, l.title, l.vi, l.emoji, l.sceneTheme, l.isAbstractLesson, l.coverSpec)
        }
    }

    private fun parseLessonRow(c: android.database.Cursor): Lesson {
        val vArr = JSONArray(c.getString(14))
        val vocabs = (0 until vArr.length()).map { i ->
            val vo = vArr.getJSONObject(i)
            val altsArr = vo.optJSONArray("alts")
            val alts = if (altsArr != null) (0 until altsArr.length()).map { altsArr.getString(it) } else emptyList()
            VocabItem(vo.getString("en"), vo.optString("ipa", ""), vo.getString("vi"), vo.optString("emoji", "📘"), alts, VisualType.fromString(vo.optString("visualType")), vo.optString("visualSpec", "")).illustrated()
        }
        val dArr = JSONArray(c.getString(15))
        val dlgs = (0 until dArr.length()).map { i -> val d = dArr.getJSONObject(i); DialogueLine(d.optString("role", "KID"), d.optString("roleLabel", "Bạn"), d.optString("avatar", "👧"), d.getString("en"), d.getString("vi")) }
        val eArr = JSONArray(c.getString(16))
        val extras = (0 until eArr.length()).map { i -> val eo = eArr.getJSONObject(i); ExtraSentence(eo.getString("en"), eo.getString("vi")) }
        val gArr = JSONArray(c.getString(17))
        return Lesson(c.getString(0), c.getString(1), c.getInt(2), LessonNames.title(c.getString(3)), LessonNames.meaning(c.getString(3), c.getString(4)), c.getString(5), c.getInt(6), c.getString(7), c.getString(8), SceneTheme.fromString(c.getString(9)), c.getString(10), c.getInt(11) == 1, vocabs, dlgs, extras, c.getString(12), (0 until gArr.length()).map { gArr.getString(it) }, c.getString(13))
    }
}
