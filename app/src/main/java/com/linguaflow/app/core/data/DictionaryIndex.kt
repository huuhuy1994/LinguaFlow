package com.linguaflow.app.core.data

/**
 * Danh mục cả cuốn từ điển, giữ trong bộ nhớ để tìm tức thì, có dấu hay không dấu đều được.
 * Không dùng lớp Android nên kiểm thử được.
 *
 * Từ thứ i (tính từ 0) là mục có id = i + 1 trong cơ sở dữ liệu, xếp theo [compareKeys].
 * Chữ đã bỏ dấu của mọi từ và nghĩa nằm liền nhau trong một mảng byte, khoảng 6 MB cho 102.683 từ.
 */
class DictionaryIndex private constructor(
    private val text: ByteArray,
    /** Vị trí bắt đầu của từng từ; phần tử cuối là độ dài của [text]. */
    private val starts: IntArray,
    /** Vị trí bắt đầu phần nghĩa của từng từ. */
    private val meanings: IntArray,
    private val pictured: BooleanArray,
    private val curated: BooleanArray
) {
    val size: Int get() = meanings.size

    class Builder(capacity: Int) {
        private var text = ByteArray(capacity * 64 + 64)
        private var length = 0
        private val starts = IntArray(capacity + 1)
        private val meanings = IntArray(capacity)
        private val pictured = BooleanArray(capacity)
        private val curated = BooleanArray(capacity)
        private var count = 0

        fun add(en: String, vi: String, hasPicture: Boolean, isCurated: Boolean) {
            starts[count] = length
            write(en)
            byte(SEPARATOR)
            meanings[count] = length
            write(vi)
            byte(SEPARATOR)
            pictured[count] = hasPicture; curated[count] = isCurated
            count++
        }

        private fun byte(b: Byte) {
            if (length == text.size) text = text.copyOf(text.size * 3 / 2 + 16)
            text[length++] = b
        }

        private fun write(s: String) {
            for (c in s) {
                if (c < '\u0080') byte(c.lowercaseChar().code.toByte())
                else foldChar(c).forEach { byte(it) }
            }
        }

        fun build(): DictionaryIndex {
            starts[count] = length
            return DictionaryIndex(text.copyOf(length), starts.copyOf(count + 1), meanings.copyOf(count), pictured.copyOf(count), curated.copyOf(count))
        }
    }

    /** [word]: số kết quả đầu tiên là đúng từ tiếng Anh đang gõ. [exact]: tính cả những từ đúng nghĩa đang gõ. */
    class Hits(val ids: IntArray, val word: Int, val exact: Int)

    /**
     * Tìm trong tiếng Anh lẫn nghĩa tiếng Việt, trả về id theo thứ tự nên xem trước:
     * đúng từ hoặc đúng nghĩa, rồi từ bắt đầu bằng chữ đang gõ, rồi các chỗ khác. Không giới hạn số kết quả.
     */
    fun search(query: String): Hits {
        val q = foldQuery(query)
        if (q.isEmpty()) return Hits(IntArray(0), 0, 0)
        val hits = LongList()
        val pattern = q.toByteArray(Charsets.UTF_8)
        scan(pattern) { entry, rank -> hits.add(sortKey(entry, rank)) }
        if (hits.size == 0 && q.contains(' ')) allWords(q.split(' ')) { entry -> hits.add(sortKey(entry, 0)) }
        // Ít kết quả quá thì có thể là gõ sai: thêm các từ gần giống ở phía sau
        if (hits.size < FEW && q.length >= 4 && q.all { it in 'a'..'z' || it == ' ' }) {
            val already = HashSet<Int>().apply { hits.sortedIds().forEach { add(it - 1) } }
            similar(q) { entry, distance -> if (entry !in already) hits.add(sortKey(entry, 20 + distance)) }
        }
        return Hits(hits.sortedIds(), hits.countBelow(1L shl 40), hits.countBelow(2L shl 40))
    }

    private fun sortKey(entry: Int, rank: Int): Long {
        val letters = (meanings[entry] - starts[entry]).coerceAtMost(255)
        val plain = if (curated[entry]) 0 else if (pictured[entry]) 1 else 2
        return (rank.toLong() shl 40) or (plain.toLong() shl 36) or (letters.toLong() shl 24) or entry.toLong()
    }

    /** Duyệt một lượt cả mảng chữ, báo hạng tốt nhất của mỗi từ có chứa [p]. */
    private inline fun scan(p: ByteArray, onHit: (Int, Int) -> Unit) {
        val last = text.size - p.size
        val first = p[0]
        var entry = 0
        var best = NONE
        var i = 0
        while (i <= last) {
            if (text[i] == first && matches(i, p)) {
                if (i >= starts[entry + 1]) {
                    if (best != NONE) onHit(entry, best)
                    best = NONE
                    while (i >= starts[entry + 1]) entry++
                }
                val rank = rankOf(entry, i, i + p.size, p.size)
                if (rank < best) best = rank
            }
            i++
        }
        if (best != NONE) onHit(entry, best)
    }

    private fun matches(at: Int, p: ByteArray): Boolean {
        for (k in 1 until p.size) if (text[at + k] != p[k]) return false
        return true
    }

    private fun rankOf(entry: Int, from: Int, to: Int, length: Int): Int {
        val before = from == starts[entry] || from == meanings[entry] || !isWordByte(text[from - 1])
        val after = !isWordByte(text[to])
        if (from < meanings[entry]) {
            val end = to == meanings[entry] - 1
            return when {
                from == starts[entry] && end -> 0
                from == starts[entry] && after -> 2
                from == starts[entry] -> 3
                before -> 5
                length >= 3 -> 8
                else -> NONE
            }
        }
        if (!before) return NONE
        // Chữ nằm trong ngoặc chỉ là ghi chú: "chuồng (trâu, bò, ngựa)" không phải nghĩa "bò"
        if (inNote(entry, from)) return if (after) 7 else NONE
        val opens = from == meanings[entry] || startsMeaning(entry, from)
        val closes = after && endsMeaning(to)
        return when {
            opens && closes -> 1
            opens && after -> 4
            after -> 6
            length >= 2 -> 8
            else -> NONE
        }
    }

    private fun inNote(entry: Int, at: Int): Boolean {
        for (i in at - 1 downTo meanings[entry]) {
            if (text[i] == OPEN) return true
            if (text[i] == CLOSE) return false
        }
        return false
    }

    /** "con", "quả", "cái"… đứng trước vẫn tính là đầu nghĩa, để gõ "bò" ra ngay "cow: con bò". */
    private fun startsMeaning(entry: Int, at: Int): Boolean {
        val first = meanings[entry]
        var i = at
        while (true) {
            i--
            while (i >= first && text[i] == SPACE) i--
            if (i < first || text[i] == COMMA || text[i] == SEMICOLON || text[i] == CLOSE) return true
            var start = i
            while (start > first && isWordByte(text[start - 1])) start--
            if (CLASSIFIERS.none { it.size == i - start + 1 && matches(start, it) && text[start] == it[0] }) return false
            i = start
        }
    }

    private fun endsMeaning(at: Int): Boolean {
        var i = at
        while (text[i] == SPACE) i++
        return text[i] == SEPARATOR || text[i] == COMMA || text[i] == SEMICOLON || text[i] == OPEN
    }

    /** Gõ nhiều chữ không liền nhau: từ nào có đủ các chữ đó (tính từ đầu mỗi chữ) thì nhận. */
    private inline fun allWords(words: List<String>, onHit: (Int) -> Unit) {
        val parts = words.filter { it.isNotEmpty() }.map { it.toByteArray(Charsets.UTF_8) }
        if (parts.isEmpty()) return
        for (e in 0 until size) if (parts.all { hasWord(e, it) }) onHit(e)
    }

    private fun hasWord(entry: Int, p: ByteArray): Boolean {
        val end = starts[entry + 1] - p.size
        for (i in starts[entry]..end) {
            if (text[i] == p[0] && matches(i, p) && (i == starts[entry] || !isWordByte(text[i - 1]))) return true
        }
        return false
    }

    /** Gõ sai một chữ ("rabit"): tìm từ tiếng Anh gần giống nhất. */
    private inline fun similar(q: String, onHit: (Int, Int) -> Unit) {
        val p = q.toByteArray(Charsets.UTF_8)
        val allowed = if (p.size >= 7) 2 else 1
        val row = IntArray(p.size + 1)
        for (e in 0 until size) {
            val length = meanings[e] - 1 - starts[e]
            if (length < p.size - allowed || length > p.size + allowed) continue
            val d = distance(starts[e], length, p, row)
            if (d <= allowed) onHit(e, d)
        }
    }

    private fun distance(from: Int, length: Int, p: ByteArray, row: IntArray): Int {
        for (j in row.indices) row[j] = j
        for (i in 1..length) {
            var diagonal = row[0]
            row[0] = i
            for (j in 1..p.size) {
                val above = row[j]
                row[j] = minOf(above + 1, row[j - 1] + 1, diagonal + if (text[from + i - 1] == p[j - 1]) 0 else 1)
                diagonal = above
            }
        }
        return row[p.size]
    }

    private class LongList {
        private var data = LongArray(256)
        var size = 0; private set
        fun add(v: Long) { if (size == data.size) data = data.copyOf(size * 2); data[size++] = v }
        fun countBelow(limit: Long): Int = (0 until size).count { data[it] < limit }
        fun sortedIds(): IntArray { java.util.Arrays.sort(data, 0, size); return IntArray(size) { (data[it] and 0xFFFFFF).toInt() + 1 } }
    }

    companion object {
        private const val NONE = 99
        private const val FEW = 5
        private const val SEPARATOR: Byte = 1
        private const val SPACE = ' '.code.toByte()
        private const val COMMA = ','.code.toByte()
        private const val SEMICOLON = ';'.code.toByte()
        private const val OPEN = '('.code.toByte()
        private const val CLOSE = ')'.code.toByte()

        private val CLASSIFIERS = listOf("con", "qua", "trai", "cai", "cay", "cu", "chiec", "mau", "hoa", "bong", "su", "loai", "mon").map { it.toByteArray() }

        private fun isWordByte(b: Byte): Boolean = b < 0 || b in 'a'.code..'z'.code || b in '0'.code..'9'.code

        private val folded = arrayOfNulls<ByteArray>(0x2000)
        private fun foldChar(c: Char): ByteArray {
            if (c.code >= folded.size) return CurriculumRepository.foldVi(c.toString()).toByteArray(Charsets.UTF_8)
            return folded[c.code] ?: CurriculumRepository.foldVi(c.toString()).toByteArray(Charsets.UTF_8).also { folded[c.code] = it }
        }

        fun foldQuery(query: String): String = CurriculumRepository.foldVi(query).trim().replace(SPACES, " ")
        private val SPACES = Regex("\\s+")

        /**
         * Từ gốc của dạng đã biến đổi, để gõ "dogs", "played", "running" vẫn ra "dog", "play", "run".
         * Có thể trả về vài khả năng; nơi gọi chỉ giữ những từ có thật trong từ điển.
         */
        fun baseForms(query: String): List<String> {
            val q = foldQuery(query)
            if (q.length < 4 || q.any { it !in 'a'..'z' }) return emptyList()
            val out = linkedSetOf<String>()
            fun stem(s: String) {
                if (s.length < 2) return
                if (s.length > 2 && s.last() == s[s.length - 2] && s.last() !in "aeiou") { out += s.dropLast(1); out += s } else { out += s; out += s + "e" }
            }
            if (q.endsWith("ies") || q.endsWith("ied")) out += q.dropLast(3) + "y"
            if (q.endsWith("ing")) stem(q.dropLast(3))
            if (q.endsWith("ed")) stem(q.dropLast(2))
            if (q.endsWith("es")) { out += q.dropLast(1); out += q.dropLast(2) }
            if (q.endsWith("s") && !q.endsWith("ss")) out += q.dropLast(1)
            return out.toList()
        }

        /** Có gõ dấu tiếng Việt ("bò") hay không ("bo"). */
        fun hasAccents(query: String): Boolean = query.any { it > '\u007f' }

        /** Từ bắt đầu bằng chữ cái đứng trước, còn lại ('em, 3-D) xuống cuối. Giống hàm alphabetical trong scripts/build_dict_100k_db.py. */
        fun compareKeys(a: String, b: String): Int {
            val ca = if (a.firstOrNull() in 'a'..'z') 0 else 1
            val cb = if (b.firstOrNull() in 'a'..'z') 0 else 1
            return if (ca != cb) ca - cb else a.compareTo(b)
        }

        private operator fun CharRange.contains(c: Char?): Boolean = c != null && c >= first && c <= last

        /** Vị trí đầu tiên (từ 0) có khóa không nhỏ hơn [key]. [keyAt] trả về từ đã bỏ dấu ở vị trí đó. */
        inline fun lowerBound(size: Int, key: String, keyAt: (Int) -> String): Int {
            var low = 0
            var high = size
            while (low < high) {
                val mid = (low + high) ushr 1
                if (compareKeys(keyAt(mid), key) < 0) low = mid + 1 else high = mid
            }
            return low
        }
    }
}
