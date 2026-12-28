package com.linguaflow.app.core.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Một từ trong câu hát: vị trí chữ trong câu và lúc từ đó được hát, tính bằng mili giây từ đầu bài. */
data class SongWord(val from: Int, val to: Int, val startMs: Int, val endMs: Int)

data class SongLine(val en: String, val vi: String, val startMs: Int, val endMs: Int, val words: List<SongWord>)

data class Song(
    val id: String,
    val title: String,
    val shortTitle: String,
    val titleVi: String,
    val art: List<String>,
    val durationMs: Int,
    /** Lúc từng phách rơi xuống, để hình nhảy đúng nhịp. */
    val beats: IntArray,
    val lines: List<SongLine>,
    /** Bài do bố mẹ nạp vào, không có trong bộ cài. */
    val isFamily: Boolean = false
) {
    /** Câu đang hát. Giữa hai câu thì giữ câu cũ, và hiện câu mới sớm một chút để bé kịp chuẩn bị. */
    fun lineIndexAt(posMs: Int): Int {
        if (lines.isEmpty()) return -1
        var found = 0
        for (i in lines.indices) if (posMs >= lines[i].startMs - LINE_LEAD_MS) found = i else break
        return found
    }

    fun beatIndexAt(posMs: Int): Int {
        var lo = 0
        var hi = beats.size - 1
        var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (beats[mid] <= posMs) { found = mid; lo = mid + 1 } else hi = mid - 1
        }
        return found
    }

    /** Mỗi câu chỉ giữ lại lần đầu, dùng cho phần tập từng câu. */
    val uniqueLines: List<SongLine> by lazy { lines.distinctBy { it.en } }

    private companion object { const val LINE_LEAD_MS = 260 }
}

/** Từ đang hát, hoặc -1 khi câu chưa bắt đầu. Hát xong từ nào thì từ đó giữ nguyên cho tới từ kế tiếp. */
fun SongLine.wordIndexAt(posMs: Int): Int {
    var found = -1
    for (i in words.indices) if (posMs >= words[i].startMs) found = i else break
    return found
}

/**
 * Các bài hát thu sẵn trong assets/songs. Lời, nhịp và mốc thời gian nằm trong songs.json, được xuất ra cùng lúc với
 * file nhạc nên chữ luôn khớp với tiếng hát.
 */
object SongBook {
    private const val INDEX = "songs/songs.json"

    /** Tăng mỗi khi đổi nhạc, để bản thu cũ của bé không bị ghép với nhạc mới khác tông, khác nhịp. */
    const val MUSIC_VERSION = 2

    /** Ghi nguồn giọng hát theo điều khoản của CHiAKi. */
    const val VOCAL_CREDIT = "Giọng hát: CHiAKi (DiffSinger)"

    @Volatile private var cached: List<Song>? = null

    fun load(context: Context): List<Song> {
        cached?.let { return it }
        val parsed = try {
            parse(context.applicationContext.assets.open(INDEX).bufferedReader(Charsets.UTF_8).use { it.readText() })
        } catch (_: Exception) { emptyList() }
        if (parsed.isNotEmpty()) cached = parsed
        return parsed
    }

    fun parse(json: String): List<Song> {
        val items = JSONObject(json).getJSONArray("songs")
        return List(items.length()) { song(items.getJSONObject(it)) }
    }

    private fun song(o: JSONObject): Song {
        val lines = o.getJSONArray("lines")
        return Song(
            id = o.getString("id"),
            title = o.getString("title"),
            shortTitle = o.getString("short"),
            titleVi = o.getString("vi"),
            art = o.getJSONArray("art").let { a -> List(a.length()) { a.getString(it) } },
            durationMs = o.getInt("durationMs"),
            beats = o.getJSONArray("beats").let { a -> IntArray(a.length()) { a.getInt(it) } },
            lines = List(lines.length()) { line(lines.getJSONObject(it)) }
        )
    }

    private fun line(o: JSONObject): SongLine {
        val words = o.getJSONArray("words")
        return SongLine(o.getString("en"), o.getString("vi"), o.getInt("start"), o.getInt("end"), List(words.length()) { word(words.getJSONArray(it)) })
    }

    private fun word(a: JSONArray) = SongWord(a.getInt(0), a.getInt(1), a.getInt(2), a.getInt(3))
}
