package com.linguaflow.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

/**
 * LinguaFlow Kids v9.1 — Real MP3 / OGG / M4A / WAV Dual-Track Karaoke Audio Manager:
 * - Supports 2 independent real audio tracks per song:
 *   1. VOCAL (Ca sĩ hát mẫu): custom imported file in `filesDir/custom_songs/<id>_vocal.audio`
 *      OR bundled `assets/songs/<id>_vocal.ogg/.mp3`
 *   2. BEAT (Nhạc nền không lời): custom imported file in `filesDir/custom_songs/<id>_beat.audio`
 *      OR bundled `assets/songs/<id>_beat.ogg/.mp3`
 * - Supports optional `.lrc` synced lyric timestamps per song (`<id>.lrc`), plus smooth proportional
 *   karaoke timeline tracking when playing any standard MP3/OGG without `.lrc`.
 * - Supports pitch-preserved slow speed (0.78x) via Android PlaybackParams (API 23+) and volume ducking
 *   during child singing / replay!
 */
object SongAudioManager {

    enum class TrackKind(val suffix: String, val labelVi: String) {
        VOCAL("vocal", "Ca sĩ hát (MP3/OGG)"),
        BEAT("beat", "Nhạc nền Beat (MP3/OGG)")
    }

    data class LrcLine(val timeMs: Long, val text: String)

    data class TrackStatus(
        val hasCustomVocal: Boolean,
        val hasBundledVocal: Boolean,
        val hasCustomBeat: Boolean,
        val hasBundledBeat: Boolean,
        val hasCustomLrc: Boolean,
        val vocalName: String,
        val beatName: String
    ) {
        val hasAnyVocal: Boolean get() = hasCustomVocal || hasBundledVocal
        val hasAnyBeat: Boolean get() = hasCustomBeat || hasBundledBeat
    }

    private const val DIR_NAME = "custom_songs"
    private var mediaPlayer: MediaPlayer? = null
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var pollRunnable: Runnable? = null
    @Volatile private var activePlaying = false

    private fun songDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun customAudioFile(context: Context, songId: String, kind: TrackKind): File =
        File(songDir(context), "${songId}_${kind.suffix}.audio")

    private fun customMetaFile(context: Context, songId: String, kind: TrackKind): File =
        File(songDir(context), "${songId}_${kind.suffix}.name")

    private fun customLrcFile(context: Context, songId: String): File =
        File(songDir(context), "${songId}.lrc")

    private fun findBundledAssetPath(context: Context, songId: String, kind: TrackKind): String? {
        val candidates = listOf(
            "songs/${songId}_${kind.suffix}.ogg",
            "songs/${songId}_${kind.suffix}.mp3",
            "songs/${songId}_${kind.suffix}.m4a"
        )
        return try {
            val list = context.assets.list("songs")?.toSet() ?: return null
            candidates.firstOrNull { list.contains(it.removePrefix("songs/")) }
        } catch (_: Throwable) {
            null
        }
    }

    fun getTrackStatus(context: Context, songId: String): TrackStatus {
        val cv = customAudioFile(context, songId, TrackKind.VOCAL)
        val cb = customAudioFile(context, songId, TrackKind.BEAT)
        val cl = customLrcFile(context, songId)
        val bv = findBundledAssetPath(context, songId, TrackKind.VOCAL) != null
        val bb = findBundledAssetPath(context, songId, TrackKind.BEAT) != null
        val vName = try { customMetaFile(context, songId, TrackKind.VOCAL).takeIf { it.exists() }?.readText()?.trim().orEmpty() } catch (_: Throwable) { "" }
        val bName = try { customMetaFile(context, songId, TrackKind.BEAT).takeIf { it.exists() }?.readText()?.trim().orEmpty() } catch (_: Throwable) { "" }
        return TrackStatus(
            hasCustomVocal = cv.exists() && cv.length() > 1024L,
            hasBundledVocal = bv,
            hasCustomBeat = cb.exists() && cb.length() > 1024L,
            hasBundledBeat = bb,
            hasCustomLrc = cl.exists() && cl.length() > 10L,
            vocalName = vName,
            beatName = bName
        )
    }

    fun importTrackFromUri(context: Context, songId: String, kind: TrackKind, uri: Uri): Pair<Boolean, String> {
        val tmp = File(songDir(context), "${songId}_${kind.suffix}.tmp")
        val target = customAudioFile(context, songId, kind)
        return try {
            val displayName = resolveDisplayName(context, uri) ?: "${songId}_${kind.suffix}.mp3"
            val input = context.contentResolver.openInputStream(uri)
                ?: return false to "Không mở được tệp âm thanh đã chọn."
            input.use { ins ->
                FileOutputStream(tmp).use { out ->
                    val buf = ByteArray(16384)
                    var total = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        total += n
                        if (total > 35L * 1024L * 1024L) {
                            tmp.delete()
                            return false to "Tệp quá lớn (tối đa 35 MB cho mỗi bài hát)."
                        }
                    }
                }
            }
            if (!tmp.exists() || tmp.length() < 1024L) {
                tmp.delete()
                return false to "Tệp âm thanh trống hoặc bị lỗi."
            }

            var durMs = 0
            val probe = MediaPlayer()
            try {
                probe.setDataSource(tmp.absolutePath)
                probe.prepare()
                durMs = probe.duration
            } finally {
                try { probe.release() } catch (_: Throwable) {}
            }
            if (durMs < 1500) {
                tmp.delete()
                return false to "Tệp không phải âm thanh hợp lệ hoặc quá ngắn."
            }

            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            customMetaFile(context, songId, kind).writeText(displayName)
            val sec = durMs / 1000
            true to "Đã nạp ${kind.labelVi}: $displayName (${sec / 60}:%02d)".format(sec % 60)
        } catch (_: Throwable) {
            try { tmp.delete() } catch (_: Throwable) {}
            false to "Không đọc được định dạng tệp này. Hãy chọn file MP3, OGG, M4A hoặc WAV nhé!"
        }
    }

    fun importLrcFromUri(context: Context, songId: String, uri: Uri): Pair<Boolean, String> {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: return false to "Không đọc được file lời .LRC."
            val parsed = parseLrcText(text)
            if (parsed.isEmpty()) return false to "File .LRC không có mốc thời gian hợp lệ (dạng [00:12.30] Lời bài hát)."
            customLrcFile(context, songId).writeText(text, Charsets.UTF_8)
            true to "Đã nạp file lời Karaoke .LRC (${parsed.size} dòng)!"
        } catch (_: Throwable) {
            false to "Lỗi đọc file .LRC."
        }
    }

    fun deleteCustomTrack(context: Context, songId: String, kind: TrackKind) {
        try { customAudioFile(context, songId, kind).delete() } catch (_: Throwable) {}
        try { customMetaFile(context, songId, kind).delete() } catch (_: Throwable) {}
    }

    fun deleteCustomLrc(context: Context, songId: String) {
        try { customLrcFile(context, songId).delete() } catch (_: Throwable) {}
    }

    fun loadCustomLrc(context: Context, songId: String): List<LrcLine> {
        val f = customLrcFile(context, songId)
        if (!f.exists()) return emptyList()
        return try { parseLrcText(f.readText(Charsets.UTF_8)) } catch (_: Throwable) { emptyList() }
    }

    fun parseLrcText(raw: String): List<LrcLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val out = mutableListOf<LrcLine>()
        for (line in raw.lines()) {
            val matches = regex.findAll(line).toList()
            if (matches.isEmpty()) continue
            val lyric = line.replace(regex, "").trim()
            if (lyric.isBlank()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = m.groupValues[3]
                val fracMs = when (fracStr.length) {
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    3 -> (fracStr.toLongOrNull() ?: 0L)
                    else -> 0L
                }
                out.add(LrcLine(min * 60_000L + sec * 1000L + fracMs, lyric))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    fun playRealTrack(
        context: Context,
        songId: String,
        kind: TrackKind,
        slowMode: Boolean = false,
        volume: Float = 1.0f,
        onProgress: (posMs: Int, durationMs: Int) -> Unit,
        onComplete: () -> Unit
    ): Boolean {
        stop()
        val custom = customAudioFile(context, songId, kind)
        val bundledPath = findBundledAssetPath(context, songId, kind)
        if ((!custom.exists() || custom.length() < 1024L) && bundledPath == null) return false

        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            }
            if (custom.exists() && custom.length() >= 1024L) {
                mp.setDataSource(custom.absolutePath)
            } else if (bundledPath != null) {
                context.assets.openFd(bundledPath).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
            mp.prepare()
            val vol = volume.coerceIn(0.05f, 1.0f)
            mp.setVolume(vol, vol)
            if (slowMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    mp.playbackParams = PlaybackParams().setSpeed(0.78f).setPitch(1.0f)
                } catch (_: Throwable) {}
            }
            mp.setOnCompletionListener {
                activePlaying = false
                stopPolling()
                mainHandler.post { onComplete() }
            }
            mediaPlayer = mp
            activePlaying = true
            mp.start()

            val dur = mp.duration.coerceAtLeast(1000)
            val ticker = object : Runnable {
                override fun run() {
                    val p = mediaPlayer
                    if (!activePlaying || p == null) return
                    try {
                        if (p.isPlaying) {
                            onProgress(p.currentPosition.coerceIn(0, dur), dur)
                            mainHandler.postDelayed(this, 80L)
                        }
                    } catch (_: Throwable) {}
                }
            }
            pollRunnable = ticker
            mainHandler.post(ticker)
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    fun isPlaying(): Boolean = activePlaying && (try { mediaPlayer?.isPlaying == true } catch (_: Throwable) { false })

    fun stop() {
        activePlaying = false
        stopPolling()
        val mp = mediaPlayer
        mediaPlayer = null
        try {
            if (mp != null) {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Throwable) {}
    }

    private fun stopPolling() {
        pollRunnable?.let { mainHandler.removeCallbacks(it) }
        pollRunnable = null
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Throwable) { null }
}
