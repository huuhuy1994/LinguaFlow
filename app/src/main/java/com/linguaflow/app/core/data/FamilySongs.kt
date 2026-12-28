package com.linguaflow.app.core.data

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException

/**
 * Bài hát bố mẹ tự nạp từ máy (MP3, M4A, OGG, WAV), có thể kèm lời .LRC.
 * File nhạc đã nạp ở các bản 9.1–9.3 nằm cùng thư mục này nên vẫn hiện ra đầy đủ.
 */
object FamilySongs {

    class ImportError(message: String) : Exception(message)

    private const val DIR = "custom_songs"
    private const val MAX_BYTES = 35L * 1024 * 1024
    private const val MIN_BYTES = 1024L
    private val AUDIO_NAME = Regex("""(.+)_(vocal|beat)\.audio""")

    private fun dir(context: Context) = File(context.applicationContext.filesDir, DIR).apply { mkdirs() }
    private fun audio(context: Context, id: String, kind: String) = File(dir(context), "${id}_$kind.audio")
    private fun name(context: Context, id: String, kind: String) = File(dir(context), "${id}_$kind.name")
    private fun lyrics(context: Context, id: String) = File(dir(context), "$id.lrc")

    fun list(context: Context): List<Song> {
        val files = dir(context).listFiles().orEmpty().filter { it.length() >= MIN_BYTES }.sortedBy { it.lastModified() }
        return files.mapNotNull { AUDIO_NAME.matchEntire(it.name)?.groupValues?.get(1) }.distinct().map { id ->
            val title = titleOf(context, id)
            Song(id, title, title, "Bài của nhà mình", listOf("guitar"), 0, IntArray(0), readLyrics(context, id), isFamily = true)
        }
    }

    /** File để nghe hát; bài chỉ có nhạc nền thì dùng luôn nhạc nền. */
    fun vocalFile(context: Context, id: String): File? = listOf("vocal", "beat").map { audio(context, id, it) }.firstOrNull { it.length() >= MIN_BYTES }

    /** File để bé hát theo: ưu tiên nhạc nền không lời. */
    fun beatFile(context: Context, id: String): File? = listOf("beat", "vocal").map { audio(context, id, it) }.firstOrNull { it.length() >= MIN_BYTES }

    fun hasLyrics(context: Context, id: String) = lyrics(context, id).length() > 0

    private fun titleOf(context: Context, id: String): String = try {
        listOf("vocal", "beat").map { name(context, id, it) }.firstOrNull { it.exists() }?.readText()?.trim()
            ?.substringBeforeLast('.')?.replace('_', ' ')?.trim()?.ifBlank { null }
    } catch (_: IOException) { null } ?: "Bài hát của bé"

    /** Chép và kiểm tra file, chạy ở luồng nền. Trả về tên bài, hoặc ném [ImportError] với lời giải thích cho bố mẹ. */
    fun add(context: Context, uri: Uri): String {
        val id = "family_${System.currentTimeMillis()}"
        val target = audio(context, id, "vocal")
        val tmp = File(dir(context), "$id.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw ImportError("Không mở được file này.")
            input.use { source ->
                tmp.outputStream().use { out ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) throw ImportError("File lớn hơn 35 MB. Hãy chọn file nhỏ hơn.")
                        out.write(buffer, 0, n)
                    }
                }
            }
            if (!isPlayable(tmp)) throw ImportError("Máy không phát được file này. Hãy chọn file MP3, M4A, OGG hoặc WAV.")
            if (!tmp.renameTo(target)) { tmp.copyTo(target, overwrite = true) }
            name(context, id, "vocal").writeText(displayName(context, uri) ?: "Bài hát của bé")
            return titleOf(context, id)
        } catch (e: IOException) {
            target.delete()
            throw ImportError("Không đọc được file này.")
        } catch (e: SecurityException) {
            throw ImportError("Ứng dụng không được phép mở file này.")
        } finally {
            tmp.delete()
        }
    }

    private fun isPlayable(file: File): Boolean {
        val probe = MediaPlayer()
        return try {
            probe.setDataSource(file.absolutePath)
            probe.prepare()
            probe.duration >= 1500
        } catch (_: Exception) { false } finally { probe.release() }
    }

    fun setLyrics(context: Context, id: String, uri: Uri): Int {
        val text = try {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Exception) { null } ?: throw ImportError("Không đọc được file lời.")
        val lines = parseLrc(text)
        if (lines.isEmpty()) throw ImportError("File lời cần có mốc thời gian, ví dụ [00:12.30] Hello.")
        lyrics(context, id).writeText(text, Charsets.UTF_8)
        return lines.size
    }

    fun delete(context: Context, id: String) {
        for (kind in listOf("vocal", "beat")) { audio(context, id, kind).delete(); name(context, id, kind).delete() }
        lyrics(context, id).delete()
    }

    private fun readLyrics(context: Context, id: String): List<SongLine> = try {
        lyrics(context, id).takeIf { it.exists() }?.let { parseLrc(it.readText(Charsets.UTF_8)) }.orEmpty()
    } catch (_: IOException) { emptyList() }

    private fun displayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: Exception) { null }

    private val TIME = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val WORD_TIME = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private const val LAST_LINE_MS = 4000

    /** Lời .LRC chỉ có mốc theo câu, nên thời gian từng từ được chia theo độ dài chữ. Dòng trống đánh dấu câu trước đã hết. */
    fun parseLrc(raw: String): List<SongLine> {
        val stamps = raw.lines().flatMap { row ->
            val text = row.replace(TIME, "").replace(WORD_TIME, "").replace(Regex("\\s+"), " ").trim()
            TIME.findAll(row).map { m ->
                val fraction = m.groupValues[3].padEnd(3, '0').take(3).toInt()
                (m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()) * 1000 + fraction to text
            }.toList()
        }.sortedBy { it.first }
        return stamps.mapIndexedNotNull { i, (start, text) ->
            if (text.isEmpty()) return@mapIndexedNotNull null
            val end = maxOf(stamps.getOrNull(i + 1)?.first ?: (start + LAST_LINE_MS), start + 1)
            SongLine(text, "", start, end, spreadWords(text, start, end))
        }
    }

    private fun spreadWords(text: String, start: Int, end: Int): List<SongWord> {
        val spans = Regex("""\S+""").findAll(text).map { it.range.first to it.range.last + 1 }.toList()
        val total = spans.sumOf { (a, b) -> b - a + 1 }
        var passed = 0
        return spans.map { (a, b) ->
            val from = start + ((end - start).toLong() * passed / total).toInt()
            passed += b - a + 1
            SongWord(a, b, from, start + ((end - start).toLong() * passed / total).toInt())
        }
    }
}
