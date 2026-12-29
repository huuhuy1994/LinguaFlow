package com.linguaflow.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VisualType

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

/**
 * Cả cuốn từ điển. Mỗi từ có id từ 1 tới [getTotalWordCount], đã xếp theo bảng chữ cái,
 * nên màn hình từ điển chỉ cần đọc đúng những hàng đang hiện mà vẫn cuộn được hết mọi từ.
 */
object DictionaryDatabase {
    const val ASSET_NAME = "linguaflow_dict_100k"
    private const val COLUMNS = "id,en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec"
    /** Đọc từng đoạn nhỏ: con trỏ của Android chậm dần khi một lần đọc quá nhiều hàng. */
    private const val BATCH = 6000

    private var db: SQLiteDatabase? = null
    @Volatile private var count = -1
    @Volatile private var index: DictionaryIndex? = null
    @Volatile private var pictured: IntArray? = null
    @Volatile var isReady: Boolean = false
        private set

    /** Dùng khi không mở được từ điển đầy đủ: các từ có tranh của ứng dụng. */
    private val spare: List<DictEntry> by lazy {
        CurriculumRepository.getAllDictionary().sortedWith { a, b -> DictionaryIndex.compareKeys(CurriculumRepository.foldVi(a.en), CurriculumRepository.foldVi(b.en)) }
    }

    @Synchronized
    fun ensureOpen(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        return PackedDatabase.open(context, ASSET_NAME, "SELECT id FROM pictured LIMIT 1")?.also { db = it; isReady = true }
    }

    fun getTotalWordCount(context: Context): Int {
        if (count > 0) return count
        val d = ensureOpen(context) ?: return spare.size
        val n = try { d.rawQuery("SELECT MAX(id) FROM entries", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 } } catch (_: Throwable) { 0 }
        if (n > 0) count = n
        return if (n > 0) n else spare.size
    }

    /** Các từ theo đúng thứ tự của [ids]. */
    fun entries(context: Context, ids: IntArray): List<DictEntry> {
        if (ids.isEmpty()) return emptyList()
        val d = ensureOpen(context) ?: return ids.toList().mapNotNull { spare.getOrNull(it - 1) }
        return try {
            val found = HashMap<Int, DictEntry>(ids.size * 2)
            val inRow = ids.last() - ids.first() == ids.size - 1 && (1 until ids.size).all { ids[it] == ids[it - 1] + 1 }
            val where = if (inRow) "id BETWEEN ${ids.first()} AND ${ids.last()}" else "id IN (${ids.joinToString(",")})"
            d.rawQuery("SELECT $COLUMNS FROM entries WHERE $where", null).use { c -> while (c.moveToNext()) found[c.getInt(0)] = read(c) }
            ids.toList().mapNotNull { found[it] }
        } catch (_: Throwable) { emptyList() }
    }

    /** Id của mọi từ có tranh riêng, theo bảng chữ cái. */
    fun picturedIds(context: Context): IntArray = pictured ?: run {
        val d = ensureOpen(context)
        val out = ArrayList<Int>(6000)
        if (d == null) spare.forEachIndexed { i, w -> if (PictureNames.canShow(w.visualSpec)) out.add(i + 1) }
        else try { d.rawQuery("SELECT id FROM pictured ORDER BY id", null).use { c -> while (c.moveToNext()) out.add(c.getInt(0)) } } catch (_: Throwable) {}
        out.toIntArray().also { pictured = it }
    }

    /** Lập danh mục tìm kiếm, mất chừng nửa giây ở lần đầu. Gọi ở luồng nền. */
    @Synchronized
    fun prepareIndex(context: Context): DictionaryIndex {
        index?.let { return it }
        val d = ensureOpen(context)
        val total = getTotalWordCount(context)
        val withPicture = picturedIds(context).toHashSet()
        val builder = DictionaryIndex.Builder(total)
        if (d == null) spare.forEachIndexed { i, w -> builder.add(w.en, w.vi, (i + 1) in withPicture, true) }
        else {
            var from = 1
            while (from <= total) {
                d.rawQuery("SELECT id,en,vi,tier FROM entries WHERE id BETWEEN $from AND ${from + BATCH - 1} ORDER BY id", null).use { c ->
                    while (c.moveToNext()) builder.add(c.getString(1), c.getString(2), c.getInt(0) in withPicture, c.getInt(3) == 1)
                }
                from += BATCH
            }
        }
        return builder.build().also { index = it }
    }

    /**
     * Id của mọi từ khớp với [query], từ nên xem trước đứng đầu. Gọi ở luồng nền.
     * Gõ có dấu ("bò") thì những từ có đúng dấu đó đứng trên, rồi mới tới các từ chỉ giống khi bỏ dấu.
     */
    fun search(context: Context, query: String): IntArray {
        val hits = prepareIndex(context).search(query)
        // Từ điển ghi từ gốc, nên gõ "dogs" thì đưa "dog" lên đầu
        val bases = if (hits.word > 0) emptyList() else DictionaryIndex.baseForms(query).mapNotNull { exactId(context, it) }
        if (bases.isNotEmpty()) return (bases + hits.ids.toList()).distinct().toIntArray()
        if (hits.ids.isEmpty()) return hits.ids
        val typed = java.text.Normalizer.normalize(query.trim().lowercase(), java.text.Normalizer.Form.NFC).replace(Regex("\\s+"), " ")
        val exact = HashSet<Int>()
        val d = ensureOpen(context)
        if (d == null) spare.forEachIndexed { i, w -> if (w.vi.lowercase().contains(typed)) exact.add(i + 1) }
        else try {
            d.rawQuery("SELECT id FROM entries WHERE instr(vi, ?) > 0 OR instr(vi, ?) > 0", arrayOf(typed, typed.replaceFirstChar { it.uppercase() })).use { c -> while (c.moveToNext()) exact.add(c.getInt(0)) }
        } catch (_: Throwable) {}
        // Gõ không dấu thì chỉ xếp lại nhóm khớp đúng nghĩa: "cam" ra "quả cam" trước "cằm", mà "con meo" vẫn ra "con mèo"
        val accents = DictionaryIndex.hasAccents(query)
        val within = if (accents) hits.ids.size else hits.exact
        // Gõ "run" thì từ "run" (chạy) luôn đứng đầu, trước những từ có nghĩa tiếng Việt là "run"
        val head = if (accents) 0 else hits.word
        val (same, others) = hits.ids.slice(head until within).partition { it in exact }
        return (hits.ids.take(head) + same + others + hits.ids.drop(within)).toIntArray()
    }

    /** Vị trí (từ 0) của từ đầu tiên bắt đầu bằng [letter]; '#' là phần cuối, gồm các từ không bắt đầu bằng chữ cái. */
    fun letterStart(context: Context, letter: Char): Int {
        val key = if (letter == '#') "zzzzzzzzzzzz" else letter.lowercaseChar().toString()
        return DictionaryIndex.lowerBound(getTotalWordCount(context), key) { keyAt(context, it) }
    }

    /** Id của đúng từ [en], hoặc null nếu từ điển không có. */
    fun exactId(context: Context, en: String): Int? {
        val word = en.trim()
        val key = CurriculumRepository.foldVi(word)
        if (key.isEmpty()) return null
        val total = getTotalWordCount(context)
        val at = DictionaryIndex.lowerBound(total, key) { keyAt(context, it) }
        // Vài từ chỉ khác nhau ở chữ hoa hay dấu, ví dụ "polish" và "Polish"
        val near = IntArray(minOf(6, total - at).coerceAtLeast(0)) { at + it + 1 }
        val same = near.toList().zip(entries(context, near)).filter { CurriculumRepository.foldVi(it.second.en) == key }
        return (same.firstOrNull { it.second.en == word } ?: same.firstOrNull { it.second.topic.isNotBlank() }
            ?: same.firstOrNull { it.second.en == it.second.en.lowercase() } ?: same.firstOrNull())?.first
    }

    fun findExactWord(context: Context, en: String): DictEntry? = exactId(context, en)?.let { entries(context, intArrayOf(it)).firstOrNull() }

    private fun keyAt(context: Context, position: Int): String {
        val d = ensureOpen(context) ?: return CurriculumRepository.foldVi(spare[position].en)
        return d.rawQuery("SELECT en FROM entries WHERE id=${position + 1}", null).use { c -> if (c.moveToFirst()) CurriculumRepository.foldVi(c.getString(0)) else "" }
    }

    private fun read(c: android.database.Cursor) = DictEntry(
        c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getString(7), c.getString(8),
        c.getString(9), c.getString(10), VisualType.fromString(c.getString(11)), c.getString(12)
    )
}
