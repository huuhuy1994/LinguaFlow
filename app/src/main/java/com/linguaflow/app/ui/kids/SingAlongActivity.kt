package com.linguaflow.app.ui.kids

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.KaraokeStudioRecorder
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.audio.SongPlayer
import com.linguaflow.app.core.data.FamilySongs
import com.linguaflow.app.core.data.Song
import com.linguaflow.app.core.data.SongBook
import com.linguaflow.app.core.data.SongLine
import com.linguaflow.app.core.data.SongPictures
import com.linguaflow.app.core.data.wordIndexAt
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.common.ParentGateDialog
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import com.linguaflow.app.ui.visual.SmilingStarProgressView
import com.linguaflow.app.ui.visual.SoundwaveVisualizerView
import com.linguaflow.app.ui.visual.TheaterStageView
import java.util.concurrent.Executors

/**
 * Hát tiếng Anh. Bé chọn bài bằng tranh, rồi nghe hát, tự hát theo nhạc, hoặc tập từng câu.
 * Nhạc là file thu sẵn trong assets/songs, chữ sáng theo mốc thời gian đi kèm từng bài.
 */
class SingAlongActivity : KidsActivity() {
    override val dockMain = listOf("Hát xong rồi!", "Dừng")


    private enum class Mode { IDLE, LISTEN, ONE_LINE, KID_SING, KID_REPLAY }

    private lateinit var ui: KidsUi
    private lateinit var player: SongPlayer
    private lateinit var speech: NativeSpeechEngine
    private lateinit var container: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val importer = Executors.newSingleThreadExecutor()
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)

    private var song: Song? = null
    private var mode = Mode.IDLE
    private var slow = false
    private var musicOnly = false
    private var status = ""
    private var positionMs = 0
    /** Phần bài đã thật sự phát ra, không tính những đoạn bé bấm nhảy qua. */
    private var heardMs = 0
    private var practisedLine: SongLine? = null
    /** Tăng lên mỗi khi dừng hoặc đổi bài, để kết quả của lần thu cũ không chen vào lần mới. */
    private var round = 0

    private var lyricNow: TextView? = null
    private var lyricVi: TextView? = null
    private var lyricNext: TextView? = null
    private var statusView: TextView? = null
    private var progress: SmilingStarProgressView? = null
    private var wave: SoundwaveVisualizerView? = null
    private var robot: RobotMascotView? = null
    private var confetti: ConfettiOverlayView? = null
    private val stageCards = mutableListOf<SmartVisualCardView>()
    private val stagePictures = mutableListOf<String>()
    private var linePictures: List<List<String?>> = emptyList()
    private var nextCard = 0
    private val lineRows = mutableMapOf<SongLine, TextView>()
    private var shownLine = NOT_SHOWN
    private var shownWord = NOT_SHOWN
    private var shownBeat = NOT_SHOWN
    private var lyricsTarget: String? = null

    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) importAudio(uri) }
    private val pickLyrics = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) importLyrics(uri) }
    private val askMicrophone = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startKidSinging()
        else Toast.makeText(this, "Ứng dụng cần micro để thu giọng bé. Bố mẹ bật giúp trong Cài đặt máy nhé.", Toast.LENGTH_LONG).show()
    }
    private val backToList = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = closeSong() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        ui = KidsUi(this)
        player = SongPlayer(this)
        speech = NativeSpeechEngine(this)
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { if (song != null) closeSong() else finish() }
        onBackPressedDispatcher.addCallback(this, backToList)
        lyricsTarget = savedInstanceState?.getString(KEY_LYRICS_TARGET)
        savedInstanceState?.getString(KEY_SONG)?.let { id -> song = allSongs().firstOrNull { it.id == id }?.also { preparePictures(it) } }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SONG, song?.id)
        outState.putString(KEY_LYRICS_TARGET, lyricsTarget)
    }

    override fun onPause() {
        super.onPause()
        speech.stopSpeaking()
        when (mode) {
            Mode.LISTEN -> if (player.isPlaying) { player.pause(); render() }
            Mode.IDLE -> Unit
            else -> { stopEverything(); render() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopEverything()
        importer.shutdown()
        speech.release()
    }

    // ---------------------------------------------------------------- phát nhạc

    private fun allSongs(): List<Song> = SongBook.load(this) + FamilySongs.list(this)

    private fun source(song: Song, beat: Boolean): SongPlayer.Source? =
        if (song.isFamily) (if (beat) FamilySongs.beatFile(this, song.id) else FamilySongs.vocalFile(this, song.id))?.let { SongPlayer.Source.LocalFile(it.absolutePath) }
        else SongPlayer.Source.Asset("songs/${song.id}_${if (beat) "beat" else "vocal"}.ogg")

    private fun stopEverything() {
        round++
        handler.removeCallbacksAndMessages(null)
        player.stop()
        KaraokeStudioRecorder.stopAll()
        mode = Mode.IDLE
        practisedLine = null
        positionMs = 0
    }

    private fun openSong(picked: Song) {
        stopEverything()
        song = picked
        preparePictures(picked)
        slow = false; musicOnly = false; status = ""
        startListening()
        scrollToTop()
    }

    private fun closeSong() {
        stopEverything()
        song = null
        render()
        scrollToTop()
    }

    private fun scrollToTop() { (container.parent as? ScrollView)?.scrollTo(0, 0) }

    private fun begin(newMode: Mode) {
        stopEverything()
        speech.stopSpeaking()
        mode = newMode
        status = ""
    }

    private fun startListening(fromMs: Int = 0) {
        val s = song ?: return
        begin(Mode.LISTEN)
        positionMs = fromMs
        if (fromMs == 0) heardMs = 0
        val ok = source(s, musicOnly)?.let { src ->
            player.play(src, fromMs = fromMs, slow = slow, tick = ::onTick, interrupted = { render() }, ended = { onListened(s) })
        } ?: false
        if (!ok) cannotPlay()
        render()
    }

    private fun cannotPlay() {
        stopEverything()
        status = "Máy chưa mở được bài này. Bé chọn bài khác nhé!"
    }

    private fun lengthOf(s: Song): Int = if (s.durationMs > 0) s.durationMs else player.durationMs()

    private fun onListened(s: Song) {
        val length = lengthOf(s)
        val whole = length <= 0 || heardMs >= length * 0.8
        stopEverything()
        if (!whole) {
            // Bấm nhảy câu cho mau hết bài thì chưa tính là đã nghe
            status = "Bé nghe trọn cả bài, không nhảy câu, để nhận sao nhé!"
            render()
            return
        }
        val first = stars(s.id) == 0
        saveStars(s.id, 1)
        reward(stars = if (first) 3 else 1, xp = 15)
        status = if (first) "Bé nghe hết bài rồi! +3 ⭐ Giờ bé hát thử nhé!" else "Hay quá! +1 ⭐ Bé hát thử nhé!"
        celebrate()
    }

    /** Nghe riêng một câu để bé tập. */
    private fun practise(line: SongLine) {
        val s = song ?: return
        begin(Mode.ONE_LINE)
        practisedLine = line
        positionMs = line.startMs
        val ok = source(s, beat = false)?.let { src ->
            player.play(
                src, fromMs = (line.startMs - 120).coerceAtLeast(0), untilMs = line.endMs + 160, slow = slow,
                tick = ::onTick, interrupted = { stopEverything(); render() }, ended = { stopEverything(); render() }
            )
        } ?: false
        if (!ok) cannotPlay()
        render()
    }

    private fun startKidSinging() {
        val s = song ?: return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        begin(Mode.KID_SING)
        val mine = round
        status = "Micro đang bật…"
        KaraokeStudioRecorder.start(
            this, s.id, slow,
            onReady = {
                if (mine == round) {
                    val ok = source(s, beat = true)?.let { src ->
                        player.play(src, slow = slow, volume = 0.75f, tick = ::onTick, interrupted = { KaraokeStudioRecorder.stopRecording() },
                            ended = { handler.postDelayed({ KaraokeStudioRecorder.stopRecording() }, 300L) })
                    } ?: false
                    if (ok) KaraokeStudioRecorder.markSongStarted() else KaraokeStudioRecorder.stopRecording()
                } else KaraokeStudioRecorder.stopRecording()
            },
            onLevel = { if (mine == round) wave?.setLiveMicLevel(it) },
            onStopped = { take -> if (mine == round && !isFinishing && !isDestroyed) onKidSang(s, take) }
        )
        render()
    }

    private fun onKidSang(s: Song, take: KaraokeStudioRecorder.Take) {
        val length = lengthOf(s)
        val reached = positionMs
        stopEverything()
        val sung = KaraokeStudioRecorder.sungLines(take, s.lines)
        val total = s.lines.size
        when {
            !take.saved -> { status = "Chưa thu được giọng bé. Bé bấm Bé hát để thử lại nhé!"; render(); return }
            total > 0 && sung == 0 -> { status = "Lingua chưa nghe rõ giọng bé. Lần sau bé hát to hơn nhé!"; render(); return }
            total > 0 && sung * 10 >= total * 7 -> {
                saveStars(s.id, 3)
                reward(stars = 5, xp = 25)
                status = "Tuyệt vời! Bé đã hát $sung/$total câu. +5 ⭐"
            }
            total > 0 && sung * 2 >= total -> {
                saveStars(s.id, 2)
                reward(stars = 2, xp = 15)
                status = "Bé đã hát $sung/$total câu. +2 ⭐ Thử lại để hát đủ bài nhé!"
            }
            // Bài bố mẹ thêm không có lời thì tính theo thời gian hát
            total == 0 && length > 0 && reached >= length * 0.6 -> {
                saveStars(s.id, 2)
                reward(stars = 2, xp = 15)
                status = "Đã thu giọng bé. +2 ⭐"
            }
            else -> {
                status = if (total > 0) "Bé mới hát $sung/$total câu. Hát được nửa bài là có sao nhé!" else "Đã thu giọng bé. Hát gần hết bài để có sao nhé!"
                render()
                return
            }
        }
        celebrate()
    }

    private fun replayKid() {
        val s = song ?: return
        begin(Mode.KID_REPLAY)
        val mine = round
        if (!KaraokeStudioRecorder.matchesMusic(this, s.id)) {
            KaraokeStudioRecorder.playTake(this, s.id, 0) { finishReplay(mine) }
            render()
            return
        }
        val takeSlow = KaraokeStudioRecorder.wasSlow(this, s.id)
        var voiceOn = false
        val ok = source(s, beat = true)?.let { src ->
            player.play(src, slow = takeSlow, volume = 0.5f, interrupted = { stopEverything(); render() }, ended = { finishReplay(mine) }, tick = { pos ->
                // Chờ nhạc thật sự chạy rồi mới bật giọng bé, để hai tiếng không lệch nhau
                if (!voiceOn && pos > 0) {
                    voiceOn = true
                    KaraokeStudioRecorder.playTake(this, s.id, pos) { finishReplay(mine) }
                }
                onTick(pos)
            })
        } ?: false
        if (!ok) cannotPlay()
        render()
    }

    private fun finishReplay(mine: Int) {
        if (mine != round || isFinishing || isDestroyed) return
        stopEverything()
        status = "Giọng hát của bé dễ thương quá!"
        render()
    }

    private fun togglePause() {
        if (player.isPlaying) player.pause() else player.resume()
        render()
    }

    private fun jump(step: Int) {
        val s = song ?: return
        val now = s.lineIndexAt(positionMs)
        // Đang ở câu cuối mà bấm tới thì sang bài sau, thay vì hát lại đúng câu đó
        if (step > 0 && now == s.lines.lastIndex) { openSong(songAfter(s)); return }
        // Bấm lùi khi câu đã hát được một lúc thì quay về đầu câu đó, giống máy nghe nhạc
        val restart = step < 0 && positionMs - s.lines[now].startMs > 1500
        val target = (if (restart) now else now + step).coerceIn(0, s.lines.lastIndex)
        player.seekTo((s.lines[target].startMs - 200).coerceAtLeast(0))
    }

    private fun songAfter(s: Song): Song {
        val songs = allSongs()
        return songs[(songs.indexOfFirst { it.id == s.id } + 1) % songs.size]
    }

    /** Biết trước mỗi từ có tranh gì và nạp sẵn tranh, để lúc hát tranh hiện ra ngay. */
    private fun preparePictures(s: Song) {
        linePictures = s.lines.map { SongPictures.of(s.id, it) }
        val names = linePictures.flatten().filterNotNull().filter { it.startsWith("ART:") }.distinct()
        val app = applicationContext
        if (names.isNotEmpty()) Thread { names.forEach { ArtBitmapCache.getWebpBitmap(app, it) } }.start()
    }

    private fun reward(stars: Int, xp: Int) {
        val p = ProfileManager.getActiveProfile()
        p.starsBank += stars
        p.petXp += xp
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.addXp(xp)
        ProfileManager.save()
    }

    private fun celebrate() {
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        render()
        confetti?.burst()
        robot?.bounceCheer()
    }

    // Sao của từng bài: 1 = đã nghe hết, 2 = đã hát, 3 = hát gần đủ bài
    private fun starPrefs() = getSharedPreferences("song_stars", Context.MODE_PRIVATE)
    private fun starKey(songId: String) = "${ProfileManager.getActiveProfile().id}/$songId"
    private fun stars(songId: String) = starPrefs().getInt(starKey(songId), 0)
    private fun saveStars(songId: String, value: Int) { if (value > stars(songId)) starPrefs().edit().putInt(starKey(songId), value).apply() }

    // ---------------------------------------------------------------- chữ chạy theo nhạc

    private fun onTick(pos: Int) {
        if (isFinishing || isDestroyed) return
        val s = song ?: return
        if (mode == Mode.LISTEN && pos - positionMs in 1..2000) heardMs += pos - positionMs
        positionMs = pos
        val length = lengthOf(s)
        if (length > 0) progress?.setProgressPct((pos * 100L / length).toInt())

        val beat = s.beatIndexAt(pos)
        if (beat != shownBeat && beat >= 0) {
            shownBeat = beat
            // Câu có tranh theo từ thì tranh nảy theo từ, không nảy theo nhịp nữa cho khỏi rối mắt
            if (linePictures.getOrNull(s.lineIndexAt(pos))?.any { it != null } != true || pos < (s.lines.firstOrNull()?.startMs ?: 0)) bounceStage(beat)
            showCountIn(s, beat)
        }

        if (s.lines.isEmpty()) return
        val one = practisedLine
        val index = if (one != null) s.lines.indexOf(one) else s.lineIndexAt(pos)
        val line = s.lines[index]
        val word = line.wordIndexAt(pos)
        if (index == shownLine && word == shownWord) return
        val newLine = index != shownLine
        shownLine = index; shownWord = word
        lyricNow?.text = paint(line, word, onDark = true)
        if (one != null) lineRows[one]?.text = paint(line, word, onDark = false)
        if (newLine) showLinePictures(s, index)
        linePictures.getOrNull(index)?.getOrNull(word)?.let { popPicture(it) }
        if (newLine) {
            lyricVi?.text = meaningOf(line)
            lyricNext?.text = if (one == null) s.lines.getOrNull(index + 1)?.en.orEmpty() else ""
        }
    }

    /** Từ đang hát nằm trong khung vàng, từ đã hát đổi màu. */
    private fun paint(line: SongLine, word: Int, onDark: Boolean): CharSequence {
        val text = SpannableString(line.en)
        val now = line.words.getOrNull(word) ?: return text
        val to = now.to.coerceAtMost(line.en.length)
        val from = now.from.coerceIn(0, to)
        if (from > 0) text.setSpan(ForegroundColorSpan(Color.parseColor(if (onDark) "#FDE68A" else "#D97706")), 0, from, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(BackgroundColorSpan(Color.parseColor("#FACC15")), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(ForegroundColorSpan(Color.parseColor("#1E293B")), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return text
    }

    /** Đếm lùi trong đoạn dạo đầu để bé biết lúc nào vào bài. */
    private fun showCountIn(s: Song, beat: Int) {
        if (mode != Mode.LISTEN && mode != Mode.KID_SING) return
        val first = s.lines.firstOrNull() ?: return
        val left = s.beatIndexAt(first.startMs + 60) - beat
        val text = when {
            left in 1..4 -> "Chuẩn bị… $left"
            left > 4 -> "Nghe nhạc dạo nhé"
            else -> "Hát theo chữ vàng nhé!"
        }
        if (statusView?.text?.toString() != text) statusView?.text = text
    }

    private fun bounceStage(beat: Int) {
        val card = stageCards.getOrNull(beat % stageCards.size.coerceAtLeast(1)) ?: return
        card.animate().cancel()
        card.scaleX = 1.1f; card.scaleY = 1.1f
        card.animate().scaleX(1f).scaleY(1f).setDuration(240L).start()
    }

    /** Đầu mỗi câu, bày sẵn tranh của những từ sắp hát. */
    private fun showLinePictures(s: Song, index: Int) {
        val coming = linePictures.getOrNull(index)?.filterNotNull()?.distinct().orEmpty()
        val defaults = s.art.map { "ART:$it" }.filter { it !in coming }
        (coming + defaults).take(stageCards.size).forEachIndexed { i, spec -> setCard(i, spec) }
        nextCard = 0
    }

    private fun setCard(i: Int, spec: String) {
        if (stagePictures.getOrNull(i) == spec) return
        stagePictures[i] = spec
        stageCards[i].bindSpec(spec, "🎵", false)
    }

    private fun popPicture(spec: String) {
        if (stageCards.isEmpty()) return
        var at = stagePictures.indexOf(spec)
        if (at < 0) { at = nextCard % stageCards.size; setCard(at, spec) }
        nextCard = at + 1
        val card = stageCards[at]
        card.animate().cancel()
        card.scaleX = 1.24f; card.scaleY = 1.24f
        card.animate().scaleX(1f).scaleY(1f).setDuration(420L).start()
    }

    /** Bài bảng chữ cái có nghĩa tiếng Việt y hệt câu hát, viết lại lần nữa chỉ thừa. */
    private fun meaningOf(line: SongLine): String = if (line.vi.filter { it.isLetter() }.equals(line.en.filter { it.isLetter() }, ignoreCase = true)) "" else line.vi

    // ---------------------------------------------------------------- giao diện

    private fun render() {
        if (isDestroyed) return
        val palette = GlassThemeEngine.buildPalette(this)
        val opened = song
        backToList.isEnabled = opened != null
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = when { opened == null -> "Hát tiếng Anh"; opened.title.length > 24 -> opened.shortTitle; else -> opened.title }; setTextColor(palette.textPrimary) }
        findViewById<LinearLayout>(R.id.shell_top_bar).apply {
            background = GlassThemeEngine.topBar(palette, density)
            findViewWithTag<View>(TAG_STARS)?.let { removeView(it) }
            addView(ui.text("⭐ ${ProfileManager.getActiveProfile().starsBank}", 16f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#92400E")).apply {
                tag = TAG_STARS
                background = GlassThemeEngine.candyCard(2, palette, density, 14f)
                setPadding(dp(12), dp(6), dp(12), dp(9))
            })
        }
        if (player.isPlaying) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        container.removeAllViews()
        stageCards.clear(); stagePictures.clear(); lineRows.clear()
        lyricNow = null; lyricVi = null; lyricNext = null; statusView = null; progress = null; wave = null; robot = null; confetti = null
        shownLine = NOT_SHOWN; shownWord = NOT_SHOWN; shownBeat = NOT_SHOWN
        if (opened == null) renderList(palette) else renderSong(opened, palette)
    }

    private fun renderList(palette: GlassThemeEngine.Palette) {
        container.addView(ui.robotPrompt("Bé muốn hát bài nào?", "Chạm vào tranh để nghe nhé", ProfileManager.getActiveProfile().look, RobotMascotView.Mood.SINGING, palette) {
            speech.speakKidPromptVi("Bé muốn hát bài nào? Chạm vào tranh để nghe nhé!")
        })
        val songs = allSongs()
        val columns = ui.columns + 1
        songs.chunked(columns).forEachIndexed { r, group ->
            val row = ui.equalRow(bottom = dp(10))
            for (c in 0 until columns) {
                val last = c == columns - 1
                val s = group.getOrNull(c)
                row.addView(if (s != null) songTile(s, r * columns + c, palette) else ui.emptyTile(last, dp(10)), ui.tileLp(last, dp(10)))
            }
            container.addView(row)
        }
        container.addView(ui.text("Bố mẹ: thêm nhạc từ máy", 15.5f, palette.textPrimary).apply {
            background = GlassThemeEngine.glassCard(palette, density, 18f)
            minimumHeight = dp(52)
            setPadding(dp(14), dp(8), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { ParentGateDialog.requireGate(this@SingAlongActivity, "thêm nhạc từ máy") { showFamilySongs() } }
        })
        container.addView(ui.text(SongBook.VOCAL_CREDIT, 14f, palette.textSecondary, bold = false).apply { setPadding(0, dp(10), 0, 0) })
    }

    private fun songTile(s: Song, index: Int, palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        val candy = GlassThemeEngine.candyPalette(index, palette.isDark)
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = GlassThemeEngine.candyCard(index, palette, density, 20f)
        setPadding(dp(8), dp(10), dp(8), dp(13))
        contentDescription = "${s.title}, ${s.titleVi}"
        GlassTouchHelper.attachSpring(this)
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(72), ui.sized(72))
            bindSpec("ART:${s.art.first()}", "🎵", palette.isDark)
        })
        addView(ui.text(s.shortTitle, if (s.shortTitle.split(' ').any { it.length > 8 }) 14f else 15.5f, candy.titleInk).apply { maxLines = 2; setPadding(0, dp(6), 0, dp(2)) })
        val got = stars(s.id)
        addView(ui.text(if (got > 0) "⭐".repeat(got) else s.titleVi, 14f, candy.subInk, bold = false).apply { maxLines = 2 })
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); openSong(s) }
    }

    private fun renderSong(s: Song, palette: GlassThemeEngine.Palette) {
        container.addView(stage(s))
        container.addView(FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            addView(lyricCard(s), FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(ConfettiOverlayView(context).also { confetti = it }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        })
        when (mode) {
            Mode.IDLE, Mode.ONE_LINE -> idleControls(s, palette)
            Mode.LISTEN -> listenControls(s, palette)
            Mode.KID_SING -> container.addView(ui.iconButton("stop", "Hát xong rồi!", GlassThemeEngine.warmButton(density, 24f), weight = 0f, sp = 20f) { player.pause(); KaraokeStudioRecorder.stopRecording() })
            Mode.KID_REPLAY -> container.addView(ui.iconButton("stop", "Dừng", GlassThemeEngine.warmButton(density, 24f), weight = 0f, sp = 20f) { stopEverything(); render() })
        }
        if (s.lines.isNotEmpty() && mode != Mode.KID_SING && mode != Mode.KID_REPLAY) linePractice(s, palette)
        if (mode != Mode.IDLE) onTick(positionMs)
    }

    private fun stage(s: Song): View = FrameLayout(this).apply {
        val height = ui.artSize(176, reservedDp = 560, min = 120)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply { bottomMargin = dp(10) }
        addView(TheaterStageView(context), FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val cast = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            clipChildren = false
            setPadding(dp(8), 0, dp(8), dp(10))
        }
        val look = ProfileManager.getActiveProfile().look
        robot = RobotMascotView(context).apply {
            layoutParams = LinearLayout.LayoutParams((height * 0.60f).toInt(), (height * 0.66f).toInt()).apply { marginEnd = dp(6) }
            setAccessory(look.accessory); setRobotColor(look.color); setShowPedestal(false)
            setMood(
                when {
                    mode == Mode.KID_SING -> RobotMascotView.Mood.LISTENING
                    mode == Mode.KID_REPLAY -> RobotMascotView.Mood.STAR_EYES
                    player.isPlaying -> RobotMascotView.Mood.SINGING
                    else -> RobotMascotView.Mood.HAPPY
                }
            )
            setOnClickListener { bounceCheer() }
        }
        cast.addView(robot)
        s.art.forEachIndexed { i, art ->
            cast.addView(SmartVisualCardView(context).apply {
                val size = minOf((height * 0.42f).toInt(), (resources.displayMetrics.widthPixels * 0.19f).toInt())
                layoutParams = LinearLayout.LayoutParams(size, size).apply { marginStart = dp(6); bottomMargin = if (i == 1) dp(16) else dp(4) }
                bindSpec("ART:$art", "🎵", false)
                stagePictures.add("ART:$art")
                stageCards.add(this)
                setOnClickListener {
                    val now = stagePictures.getOrNull(i).orEmpty()
                    if (!player.isPlaying && !s.isFamily && now.startsWith("ART:")) speech.speakEnglish(now.removePrefix("ART:").replace('_', ' '))
                }
            })
        }
        addView(cast, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    /** Số dòng mà câu dài nhất cần. Giữ chỗ sẵn để thẻ không giật lên xuống khi đổi câu. */
    private fun linesFor(s: Song, view: TextView): Int {
        val room = resources.displayMetrics.widthPixels - 2 * ui.sidePadding(12, 720) - dp(32)
        return s.lines.maxOfOrNull { kotlin.math.ceil(view.paint.measureText(it.en) * 1.06f / room).toInt() }?.coerceIn(1, 3) ?: 1
    }

    private fun lyricCard(s: Song): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#1E2952"), Color.parseColor("#2B1F54"))).apply {
            cornerRadius = 24f * density
            setStroke(dp(2), Color.parseColor("#A78BFA"))
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
        if (mode == Mode.KID_SING) addView(SoundwaveVisualizerView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34))
            setPlaying(true)
            wave = this
        })
        val first = practisedLine ?: s.lines.firstOrNull()
        lyricNow = ui.text(first?.en ?: "Bé nghe và hát theo nhé!", 25f, Color.WHITE).apply {
            minLines = linesFor(s, this)
            setLineSpacing(0f, 1.05f)
        }
        addView(lyricNow)
        lyricVi = ui.text(first?.let { meaningOf(it) } ?: "", 16f, Color.parseColor("#CBD5E1"), bold = false).apply { setPadding(0, dp(4), 0, 0); visibility = if (s.isFamily) View.GONE else View.VISIBLE }
        addView(lyricVi)
        lyricNext = ui.text(if (mode == Mode.LISTEN || mode == Mode.KID_SING) s.lines.getOrNull(1)?.en.orEmpty() else "", 15.5f, Color.parseColor("#A5B4FC"), bold = false).apply {
            minLines = linesFor(s, this)
            setPadding(0, dp(8), 0, 0)
            visibility = if (s.lines.isNotEmpty() && mode != Mode.IDLE && mode != Mode.ONE_LINE) View.VISIBLE else View.GONE
        }
        addView(lyricNext)
        if (mode != Mode.IDLE && mode != Mode.ONE_LINE) addView(SmilingStarProgressView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)).apply { topMargin = dp(6) }
            progress = this
        })
        statusView = ui.text(status, 16.5f, Color.parseColor("#FDE047")).apply {
            setPadding(0, dp(6), 0, 0)
            visibility = if (mode == Mode.LISTEN || mode == Mode.KID_SING || status.isNotEmpty()) View.VISIBLE else View.GONE
        }
        addView(statusView)
    }

    private fun idleControls(s: Song, palette: GlassThemeEngine.Palette) {
        val row = ui.equalRow(bottom = dp(10))
        row.addView(bigChoice("start", "Nghe hát", GlassThemeEngine.greenButton(density, 24f)) { musicOnly = false; startListening() }, ui.tileLp(false, dp(12)))
        row.addView(bigChoice("mic", "Bé hát", GlassThemeEngine.accentButton(palette, density, 24f)) { startKidSinging() }, ui.tileLp(true))
        container.addView(row)
        if (KaraokeStudioRecorder.hasSavedTake(this, s.id)) container.addView(ui.iconButton("headphones", "Nghe lại giọng bé", GlassThemeEngine.pinkButton(density, 22f), weight = 0f) { replayKid() })
        container.addView(optionRow(s, palette))
        if (status.isNotEmpty() && mode == Mode.IDLE) {
            val after = songAfter(s)
            container.addView(ui.iconButton("next", "Bài tiếp: ${after.shortTitle}", GlassThemeEngine.warmButton(density, 24f), weight = 0f, sp = 18f) { openSong(after) }
                .apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(12) })
        }
    }

    private fun listenControls(s: Song, palette: GlassThemeEngine.Palette) {
        val row = ui.row(bottom = dp(4))
        if (s.lines.isNotEmpty()) row.addView(roundButton("previous", "Câu trước", 62, "#6366F1") { jump(-1) })
        row.addView(roundButton(if (player.isPlaying) "pause" else "start", if (player.isPlaying) "Tạm dừng" else "Hát tiếp", 84, "#16A34A") { togglePause() })
        if (s.lines.isNotEmpty()) row.addView(roundButton("next", "Câu sau", 62, "#6366F1") { jump(1) })
        container.addView(row)
        container.addView(optionRow(s, palette))
    }

    /** Hai công tắc: hát chậm, và tắt giọng hát chỉ để nhạc. */
    private fun optionRow(s: Song, palette: GlassThemeEngine.Palette) = ui.equalRow(bottom = dp(12)).apply {
        (layoutParams as LinearLayout.LayoutParams).topMargin = dp(10)
        val listening = mode == Mode.LISTEN
        val canMute = listening && (!s.isFamily || FamilySongs.vocalFile(context, s.id) != FamilySongs.beatFile(context, s.id))
        addView(switchChip("Hát chậm", slow, palette) {
            slow = !slow
            player.setSlow(slow)
            render()
        }, ui.tileLp(isLast = !canMute, gap = dp(10)))
        if (canMute) addView(switchChip("Chỉ có nhạc", musicOnly, palette) {
            musicOnly = !musicOnly
            startListening(fromMs = positionMs)
        }, ui.tileLp(isLast = true))
    }

    private fun switchChip(label: String, on: Boolean, palette: GlassThemeEngine.Palette, onTap: () -> Unit) =
        ui.text(if (on) "✓ $label" else label, 16f, if (on) Color.WHITE else palette.textPrimary).apply {
            background = GlassThemeEngine.chipBg(palette, on, density)
            minimumHeight = dp(52)
            setPadding(dp(8), dp(8), dp(8), dp(12))
            contentDescription = "$label, ${if (on) "đang bật" else "đang tắt"}"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onTap() }
        }

    private fun bigChoice(icon: String, label: String, bg: android.graphics.drawable.Drawable, onTap: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = bg
        minimumHeight = ui.sized(104)
        setPadding(dp(10), dp(12), dp(10), dp(16))
        contentDescription = label
        GlassTouchHelper.attachSpring(this)
        addView(KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(46), ui.sized(46))
            setIcon(icon, Color.TRANSPARENT, Color.WHITE, showBadge = false)
        })
        addView(ui.text(label, 20f, Color.WHITE).apply { setPadding(0, dp(4), 0, 0) })
        setOnClickListener { onTap() }
    }

    private fun roundButton(icon: String, label: String, sizeDp: Int, color: String, onTap: () -> Unit) = KidsUiIconView(this).apply {
        layoutParams = LinearLayout.LayoutParams(ui.sized(sizeDp), ui.sized(sizeDp)).apply { marginStart = dp(12); marginEnd = dp(12) }
        setIcon(icon, Color.parseColor(color), Color.WHITE, showBadge = true)
        contentDescription = label
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap() }
    }

    private fun linePractice(s: Song, palette: GlassThemeEngine.Palette) {
        container.addView(ui.text("Tập từng câu", 18.5f, palette.textPrimary).apply { gravity = Gravity.START; setPadding(dp(6), dp(4), 0, dp(8)) })
        s.uniqueLines.forEach { line ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 18f)
                minimumHeight = dp(64)
                setPadding(dp(10), dp(8), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                contentDescription = line.en
                GlassTouchHelper.attachSpring(this)
                addView(KidsUiIconView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(10) }
                    setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
                })
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    addView(ui.text(line.en, 17f, palette.textPrimary).apply { gravity = Gravity.START; lineRows[line] = this })
                    if (meaningOf(line).isNotEmpty()) addView(ui.text(line.vi, 14.5f, palette.textSecondary, bold = false).apply { gravity = Gravity.START })
                })
                setOnClickListener { practise(line) }
            })
        }
    }

    // ---------------------------------------------------------------- nhạc của nhà mình (chỉ bố mẹ)

    private fun showFamilySongs() {
        stopEverything()
        val palette = GlassThemeEngine.buildPalette(this)
        val songs = FamilySongs.list(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(ui.text(
            "Chọn file MP3, M4A, OGG hoặc WAV có sẵn trong máy. Muốn chữ chạy theo nhạc, bố mẹ thêm file lời .LRC cho bài đó.",
            15f, palette.textSecondary, bold = false
        ).apply { gravity = Gravity.START; setPadding(0, 0, 0, dp(10)) })
        var dialog: Dialog? = null
        songs.forEach { s ->
            body.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 16f)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                addView(ui.text(s.title, 16f, palette.textPrimary).apply { gravity = Gravity.START; maxLines = 2; setPadding(0, 0, 0, dp(6)) })
                val actions = ui.equalRow()
                actions.addView(dialogAction(if (s.lines.isEmpty()) "Thêm lời" else "Đổi lời", GlassThemeEngine.accentButton(palette, density, 14f)) {
                    dialog?.dismiss(); lyricsTarget = s.id; launchPicker { pickLyrics.launch(arrayOf("*/*")) }
                }, ui.tileLp(false, dp(8)))
                actions.addView(dialogAction("Xóa", GlassThemeEngine.warmButton(density, 14f)) { dialog?.dismiss(); confirmDelete(s) }, ui.tileLp(true))
                addView(actions)
            })
        }
        dialog = StorybookDialog.showCustom(
            context = this, title = "Nhạc của nhà mình", iconName = "sing", badgeColorHex = "#8B5CF6", bodyView = body,
            primaryLabel = "Thêm bài hát", onPrimary = { launchPicker { pickAudio.launch(arrayOf("audio/*", "application/ogg")) } }
        )
    }

    private fun confirmDelete(s: Song) {
        val palette = GlassThemeEngine.buildPalette(this)
        StorybookDialog.showCustom(
            context = this, title = "Xóa bài này?", iconName = "sing", badgeColorHex = "#EF4444",
            bodyView = ui.text("\"${s.title}\" sẽ bị xóa khỏi ứng dụng. File gốc trong máy vẫn còn.", 16f, palette.textPrimary, bold = false),
            primaryLabel = "Xóa", secondaryLabel = "Giữ lại"
        ) {
            FamilySongs.delete(this, s.id)
            render()
        }
    }

    private fun dialogAction(label: String, bg: android.graphics.drawable.Drawable, onTap: () -> Unit) = ui.text(label, 15f, Color.WHITE).apply {
        background = bg
        minimumHeight = dp(46)
        setPadding(dp(8), dp(8), dp(8), dp(11))
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap() }
    }

    private fun launchPicker(open: () -> Unit) {
        try { open() } catch (_: android.content.ActivityNotFoundException) { Toast.makeText(this, "Máy không có ứng dụng chọn file.", Toast.LENGTH_LONG).show() }
    }

    private fun importAudio(uri: Uri) {
        Toast.makeText(this, "Đang thêm bài hát…", Toast.LENGTH_SHORT).show()
        val app = applicationContext
        inBackground({ "Đã thêm \"${FamilySongs.add(app, uri)}\"" })
    }

    private fun importLyrics(uri: Uri) {
        val id = lyricsTarget ?: return
        lyricsTarget = null
        val app = applicationContext
        inBackground({ "Đã thêm ${FamilySongs.setLyrics(app, id, uri)} câu lời" })
    }

    private fun inBackground(work: () -> String) {
        importer.execute {
            val message = try { work() } catch (e: FamilySongs.ImportError) { e.message.orEmpty() }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                if (song == null) render()
            }
        }
    }

    private companion object {
        const val NOT_SHOWN = -2
        const val TAG_STARS = "sing_stars"
        const val KEY_SONG = "song"
        const val KEY_LYRICS_TARGET = "lyrics_target"
    }
}
