package com.linguaflow.app

import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.audio.KaraokeStudioRecorder
import com.linguaflow.app.core.audio.SongClock
import com.linguaflow.app.core.data.FamilySongs
import com.linguaflow.app.core.data.SongBook
import com.linguaflow.app.core.data.SongLine
import com.linguaflow.app.core.data.wordIndexAt
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.data.LessonNames
import com.linguaflow.app.core.data.PictureDictionary
import com.linguaflow.app.core.data.DictionaryIndex
import com.linguaflow.app.core.data.PictureNames
import com.linguaflow.app.core.data.Riddles
import com.linguaflow.app.core.data.SongPictures
import com.linguaflow.app.core.model.Skill
import com.linguaflow.app.core.model.SkillReport
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.ExerciseScore
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.engine.SrsSm2Engine
import com.linguaflow.app.core.engine.TalkJudge
import com.linguaflow.app.core.engine.TreasureHuntEngine
import com.linguaflow.app.core.model.SrsCard
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.update.InAppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class LinguaFlowCoreTest {

    companion object {
        private lateinit var assetsDir: File

        @JvmStatic
        @BeforeClass
        fun loadCurriculumAssets() {
            val candidates = listOf(File("src/main/assets"), File("app/src/main/assets"))
            assetsDir = candidates.first { File(it, "linguaflow_curriculum.json").exists() }
            val cur = File(assetsDir, "linguaflow_curriculum.json").readText(Charsets.UTF_8)
            val dict = File(assetsDir, "linguaflow_dictionary.json").readText(Charsets.UTF_8)
            val bank = File(assetsDir, "linguaflow_exercise_bank.json").readText(Charsets.UTF_8)
            CurriculumRepository.loadFromJsonStrings(cur, dict)
            ExerciseBankRepository.loadFromJsonString(bank)
        }
    }

    @Test
    fun v3SqliteAssetsExistAndAreNonEmpty() {
        val lessonsGz = File(assetsDir, "linguaflow_lessons_1000.db.gz")
        val dictGz = File(assetsDir, "linguaflow_dict_100k.db.gz")
        assertTrue("1,000-lesson SQLite gzip must exist", lessonsGz.exists() && lessonsGz.length() > 100_000L)
        assertTrue("100k+ FTS5 dictionary SQLite gzip must exist", dictGz.exists() && dictGz.length() > 1_000_000L)
    }

    @Test
    fun curriculumLoadsAll110BaseLessonsAnd1400PlusKidsWords() {
        assertEquals(164, CurriculumRepository.getAllLessons().size)
        assertEquals(87, CurriculumRepository.getLessonsByGroup("4-6").size)
        assertEquals(48, CurriculumRepository.getLessonsByGroup("7-10").size)
        assertEquals(29, CurriculumRepository.getLessonsByGroup("basic").size)
        assertTrue(CurriculumRepository.getAllDictionary().size >= 1400)
    }

    @Test
    fun exerciseBankV3LoadsStoriesPhonicsCvcPrepositionsSequencesAndAiTalk() {
        assertEquals(25, ExerciseBankRepository.getAllStories().size)
        assertEquals(75, ExerciseBankRepository.getAllStories().sumOf { it.questions.size })
        assertEquals(104, ExerciseBankRepository.getAllPhonics().size)
        assertEquals(30, ExerciseBankRepository.getAllCvcWords().size)
        assertEquals(16, ExerciseBankRepository.getAllPrepositions().size)
        assertEquals(10, ExerciseBankRepository.getAllStorySequences().size)
        assertEquals(4, ExerciseBankRepository.getAllAiTalkTopics().size)

        val prepQs = ExerciseEngine.buildPrepositionSession(8)
        assertEquals(8, prepQs.size)
        assertTrue(prepQs.all { it.textOptions.contains(it.textAnswer) })

        val seqQs = ExerciseEngine.buildStorySeqSession(5)
        assertEquals(5, seqQs.size)
        assertTrue(seqQs.all { it.seqFrames.size == 3 })

        val hwWords = listOf(
            VocabItem("dog", "/dɒɡ/", "con chó", "🐶"),
            VocabItem("cat", "/kæt/", "con mèo", "🐱"),
            VocabItem("sun", "/sʌn/", "mặt trời", "☀️"),
            VocabItem("bus", "/bʌs/", "xe buýt", "🚌")
        )
        assertEquals(4, ExerciseEngine.buildHomeworkSession(hwWords).size)
    }

    @Test
    fun smartVisualFixAndExerciseGuardWorkCleanly() {
        val days = CurriculumRepository.getLesson("days")!!
        val monday = days.vocab.first { it.en == "Monday" }
        assertEquals(VisualType.PARAMETRIC, monday.visualType)
        assertTrue(monday.visualSpec.startsWith("CALENDAR:MON"))

        val plans = CurriculumRepository.getLesson("plans")!!
        assertTrue(plans.isAbstractLesson)
        val avail = ExerciseEngine.availableModesFor(plans, isKidsMode = false)
        assertTrue(avail.contains(ExerciseEngine.Mode.SITUATION))
        assertFalse(avail.contains(ExerciseEngine.Mode.PIC))
    }

    @Test
    fun srsSm2AndSpeechDiffAndVersionParserWork() {
        val base = SrsCard("rabbit", "/ˈræbɪt/", "con thỏ", "🐰", VisualType.DIRECT, "ART:rabbit")
        val r1 = SrsSm2Engine.review(base, SrsSm2Engine.Rating.GOOD, 1000L)
        val r2 = SrsSm2Engine.review(r1, SrsSm2Engine.Rating.GOOD, 2000L)
        assertEquals(1, r1.intervalDays)
        assertEquals(3, r2.intervalDays)

        val exact = SpeechDiffEvaluator.evaluate("This is a dog.", "this is a dog", kidFriendly = true)
        assertEquals(100, exact.accuracyPercent)
        assertTrue(exact.passed)

        assertEquals(90700, InAppUpdateManager.parseVersionCodeFromTag("v9.7.0"))
        val helloLesson = CurriculumRepository.getLesson("hello")!!
        assertFalse("Hello lesson should now have full picture art", helloLesson.isAbstractLesson)
        assertEquals("ART:hello", helloLesson.vocab.first { it.en == "hello" }.visualSpec)
        assertNotNull(CurriculumRepository.findDictWord("butterfly"))
    }

    @Test
    fun lrcParserHandlesStandardTimestamps() {
        val lines = FamilySongs.parseLrc("[ti:Twinkle]\n[00:01.20] Twinkle twinkle\n[00:03.5]little star\n[00:05]\n[01:02:250] <01:02.25>How <01:02.60>I wonder\n[00:08.00][00:20.00] Again")
        assertEquals(listOf("Twinkle twinkle", "little star", "Again", "Again", "How I wonder"), lines.map { it.en })
        assertEquals(listOf(1200, 3500, 8000, 20000, 62250), lines.map { it.startMs })
        assertEquals("Dòng trống đánh dấu câu trước đã hết", 5000, lines[1].endMs)
        for (l in lines) {
            assertEquals(l.startMs, l.words.first().startMs)
            assertTrue(l.words.zipWithNext().all { (a, b) -> a.endMs == b.startMs && a.to < b.from } && l.words.last().endMs == l.endMs)
        }
        assertTrue(FamilySongs.parseLrc("Hello\nkhông có mốc thời gian").isEmpty())
    }

    private fun bundledSongs() = SongBook.parse(File(assetsDir, "songs/songs.json").readText(Charsets.UTF_8))

    @Test
    fun everyBundledSongHasBothTracksAndWordTimingsInsideTheMusic() {
        val songs = bundledSongs()
        assertEquals(12, songs.size)
        assertEquals(12, songs.map { it.id }.toSet().size)
        val pictures = ZipFile(File(assetsDir, "linguaflow_art_25d_v90.zip")).use { zip -> zip.entries().toList().map { it.name.substringAfterLast('/').substringBeforeLast('.') }.toSet() }
        for (s in songs) {
            for (track in listOf("vocal", "beat")) assertTrue("${s.id} thiếu $track", File(assetsDir, "songs/${s.id}_$track.ogg").length() > 100_000)
            assertTrue("${s.id}: ${s.art} có tranh chưa tồn tại", s.art.size == 3 && s.art.all { it in pictures })
            assertTrue(s.lines.size >= 6)
            assertTrue("${s.id}: phách phải tăng dần", s.beats.toList().zipWithNext().all { (a, b) -> b > a } && s.beats.last() <= s.durationMs)
            assertTrue("${s.id}: có nhạc dạo để bé chuẩn bị", s.lines.first().startMs in 2000..6000)
            assertTrue("${s.id}: nhạc kết sau câu cuối", s.lines.last().endMs < s.durationMs)
            assertTrue("${s.id}: các câu không chồng lên nhau", s.lines.zipWithNext().all { (a, b) -> b.startMs >= a.endMs - 1 })
            for (l in s.lines) {
                assertTrue(l.vi.isNotBlank())
                assertTrue("${s.id}: ${l.en}", l.words.zipWithNext().all { (a, b) -> b.startMs >= a.endMs - 1 && b.from >= a.to })
                for (w in l.words) {
                    assertTrue("${s.id}: từ quá ngắn trong ${l.en}", w.endMs - w.startMs >= 90)
                    val text = l.en.substring(w.from, w.to)
                    assertTrue("'$text' trong '${l.en}'", text.isNotBlank() && text.none { it.isWhitespace() || it == ',' || it == '-' })
                }
            }
        }
    }

    @Test
    fun highlightFollowsTheMusic() {
        for (s in bundledSongs()) for ((i, l) in s.lines.withIndex()) for ((k, w) in l.words.withIndex()) {
            val middle = (w.startMs + w.endMs) / 2
            // Câu kế tiếp hiện sớm một chút, nên từ cuối câu có thể đã chuyển dòng
            if (s.lineIndexAt(middle) == i) assertEquals("${s.id}: ${l.en}", k, l.wordIndexAt(middle))
            else assertTrue("${s.id}: ${l.en}", k == l.words.lastIndex && s.lineIndexAt(middle) == i + 1)
        }
        val twinkle = bundledSongs().first()
        assertEquals(0, twinkle.lineIndexAt(0))
        assertEquals(-1, twinkle.lines[0].wordIndexAt(0))
        assertEquals(-1, twinkle.beatIndexAt(-5)); assertEquals(0, twinkle.beatIndexAt(0)); assertEquals(twinkle.beats.lastIndex, twinkle.beatIndexAt(9_999_999))
    }

    @Test
    fun songClockIsSmoothAndSurvivesSeeking() {
        val clock = SongClock()
        clock.reset(0)
        // Máy chỉ báo vị trí mỗi 200 ms, đồng hồ vẫn phải chạy đều và không lùi
        var previous = 0
        for (t in 0..4000 step 33) {
            val pos = clock.update(t / 200 * 200, 10_000L + t, 1f)
            assertTrue("lùi ở $t", pos >= previous); assertTrue("lệch ở $t: $pos", kotlin.math.abs(pos - t) <= 200)
            previous = pos
        }
        // Tua tới: máy còn báo vị trí cũ một lúc
        clock.reset(20_000)
        assertEquals(20_000, clock.update(4000, 14_100L, 1f))
        assertEquals(20_100, clock.update(20_100, 14_300L, 1f))
        // Tua lùi
        clock.reset(1000)
        assertEquals(1000, clock.update(20_300, 14_400L, 1f))
        assertTrue(clock.update(1200, 14_700L, 1f) in 1200..1300)
        // Hát chậm: thời gian bài trôi chậm hơn thời gian thật
        val slow = SongClock(); slow.reset(0); slow.update(0, 0L, 0.8f)
        assertEquals(240, slow.update(0, 300L, 0.8f))
    }

    @Test
    fun singingScoreCountsOnlyLinesTheChildReallySang() {
        fun line(from: Int, to: Int) = SongLine("la la", "", from, to, emptyList())
        val lines = listOf(line(1000, 3000), line(3000, 5000), line(5000, 7000), line(7000, 9000))
        fun take(songStart: Int, slow: Boolean, sings: (Int) -> Boolean) = KaraokeStudioRecorder.Take(
            true, FloatArray(200) { if (sings(it * KaraokeStudioRecorder.CHUNK_MS)) 0.09f else 0.004f }, songStart, slow
        )
        assertEquals("im lặng", 0, KaraokeStudioRecorder.sungLines(take(0, false) { false }, lines))
        assertEquals("hát câu 1 và 3", 2, KaraokeStudioRecorder.sungLines(take(0, false) { it in 1000..3000 || it in 5000..7000 }, lines))
        assertEquals("micro bật trước nhạc 500 ms", 2, KaraokeStudioRecorder.sungLines(take(500, false) { it in 1500..3500 || it in 5500..7500 }, lines))
        assertEquals("hát chậm thì câu dài ra", 1, KaraokeStudioRecorder.sungLines(take(0, true) { it in 8750..11250 }, lines))
        assertEquals("nhạc nền lọt đều vào micro không tính là hát", 0, KaraokeStudioRecorder.sungLines(KaraokeStudioRecorder.Take(true, FloatArray(200) { 0.03f }, 0, false), lines))
        assertEquals("dừng sớm thì câu chưa tới không được tính", 1, KaraokeStudioRecorder.sungLines(KaraokeStudioRecorder.Take(true, FloatArray(47) { if (it > 15) 0.09f else 0.004f }, 0, false), lines))
    }

    @Test
    fun kidReadinessAuditV71Ensures531ArtPackZeroRawEmojisZeroDupsAcrossAllKidsContent() {
        val packFile = File(assetsDir, "linguaflow_art_25d_v90.zip")
        assertTrue("Single 531-art WebP pack must exist", packFile.exists() && packFile.length() > 4_000_000L)

        val bundledKeys = mutableSetOf<String>()
        ZipFile(packFile).use { zf ->
            val entries = zf.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                if (!e.isDirectory && e.name.endsWith(".webp")) {
                    val bytes = zf.getInputStream(e).readBytes()
                    assertTrue("Invalid WebP header for ${e.name}", bytes.size > 1200 && bytes[0] == 'R'.code.toByte() && bytes[8] == 'W'.code.toByte())
                    bundledKeys.add(e.name.removeSuffix(".webp"))
                }
            }
        }
        assertEquals("Must bundle all 546 verified 2.5D/3D Storybook WebPs (531 art + 9 scenic + 6 3D robot poses)", 546, bundledKeys.size)

        // 1. Verify 100% of all 25 mini-stories artKeys are covered by the 531 WebP pack
        val missingStoryKeys = ExerciseBankRepository.getAllStories().flatMap { st ->
            st.artKeys.filter { raw -> !bundledKeys.contains(raw.lowercase().replace(" ", "_")) }
        }
        assertEquals("All 25 mini-stories artKeys must have real 2.5D WebP art: $missingStoryKeys", 0, missingStoryKeys.size)

        // 2. Verify ZERO raw emojis / text boxes across ALL 104 Phonics & 30 CVC words!
        val badPhonics = ExerciseBankRepository.getAllPhonics().filter {
            it.visualSpec.startsWith("DIRECT:") || it.visualSpec.startsWith("SITUATION:") || it.visualSpec.startsWith("CONTRAST:")
        }
        assertEquals("All 104 Phonics cards must use 2.5D art or parametric visuals", 0, badPhonics.size)
        val badCvc = ExerciseBankRepository.getAllCvcWords().filter { it.visualSpec.startsWith("DIRECT:") }
        assertEquals("All 30 CVC words must use 2.5D art or parametric visuals", 0, badCvc.size)

        // 3. Verify ZERO raw emojis AND ZERO duplicate visualSpecs inside all 160 core lessons!
        for (l in CurriculumRepository.getAllLessons()) {
            val rawEmojis = l.vocab.filter { it.visualType == VisualType.DIRECT && !it.visualSpec.startsWith("ART:") }
            assertEquals("Lesson ${l.id} has raw emoji specs", 0, rawEmojis.size)
            val specs = l.vocab.map { it.visualSpec }
            assertEquals("Lesson ${l.id} has duplicate visuals: $specs", specs.size, specs.toSet().size)
        }

        // 4. Verify all 120 lessons in KidsTopicCatalog exist and nextUncompletedLesson works cleanly
        val catalogIds = KidsTopicCatalog.clusters.flatMap { it.lessonIds }.distinct()
        assertEquals(134, catalogIds.size)
        catalogIds.forEach { id -> assertNotNull("Missing catalog lesson: $id", CurriculumRepository.getLesson(id)) }
        assertNotNull(KidsTopicCatalog.nextUncompletedLesson(emptySet(), "4-6"))
        assertNotNull(KidsTopicCatalog.randomOtherKidLesson("hello"))
        // Verify ZERO non-abstract 4-6 / 7-10 lessons are orphaned outside KidsTopicCatalog!
        val orphanedKidsLessons = CurriculumRepository.getAllLessons()
            .filter { (it.group == "4-6" || it.group == "7-10") && !it.isAbstractLesson && !catalogIds.contains(it.id) }
            .map { it.id }
        assertEquals("Orphaned kids lessons outside catalog: $orphanedKidsLessons", 0, orphanedKidsLessons.size)
    }

    // ----- v9.2: các lỗi đã sửa, giữ lại để không tái phát -----

    @Test
    fun answerOptionsNeverContainTwoCorrectAnswers() {
        val lessons = CurriculumRepository.getAllLessons()
        val modes = listOf(ExerciseEngine.Mode.PIC, ExerciseEngine.Mode.LISTEN, ExerciseEngine.Mode.MEAN, ExerciseEngine.Mode.MIX)
        for (l in lessons) for (m in modes) for (q in ExerciseEngine.buildSession(l, m)) {
            if (q.options.isEmpty() || q.kind == ExerciseEngine.QKind.ODD_ONE_OUT) continue
            val target = q.target
            assertEquals("${l.id}/${m.id}: phải có đúng một đáp án ${target.en}", 1, q.options.count { it.en == target.en })
            assertEquals("${l.id}/${m.id}: nghĩa trùng nhau ở ${target.en}", 1, q.options.count { it.vi.trim().equals(target.vi.trim(), ignoreCase = true) })
            assertTrue("${l.id}/${m.id}: cần ít nhất 2 lựa chọn", q.options.size >= 2)
        }
        for (g in listOf("4-6", "7-10", "basic")) for (q in ExerciseEngine.buildPathTest(CurriculumRepository.getLessonsByGroup(g))) {
            if (q.options.isNotEmpty()) assertEquals(1, q.options.count { it.vi.trim().equals(q.target.vi.trim(), ignoreCase = true) })
        }
    }

    @Test
    fun trueFalseQuestionIsConsistentWithWhatIsShown() {
        for (l in CurriculumRepository.getAllLessons()) for (q in ExerciseEngine.buildSession(l, ExerciseEngine.Mode.TF)) {
            if (q.kind != ExerciseEngine.QKind.TF) { assertEquals("${l.id}: ${q.target.en}", ExerciseEngine.QKind.LISTEN, q.kind); continue }
            assertEquals("${l.id}: ${q.target.en}", q.tfTruth, q.tfShown?.en == q.target.en)
        }
    }

    @Test
    fun guidedSessionForPreReadersNeverRequiresReading() {
        val needsReading = setOf(
            ExerciseEngine.QKind.SPELL, ExerciseEngine.QKind.CLOZE, ExerciseEngine.QKind.SENTENCE_BUILD,
            ExerciseEngine.QKind.DICTATION, ExerciseEngine.QKind.MEAN, ExerciseEngine.QKind.MATCH
        )
        for (l in CurriculumRepository.getLessonsByGroup("4-6")) {
            val qs = ExerciseEngine.buildGuidedSession(l, "4-6", canSpeak = true)
            assertTrue("${l.id} có quá ít câu: ${qs.size}", qs.size >= 6)
            assertTrue("${l.id} bắt bé 4-6 tuổi đọc chữ", qs.none { it.kind in needsReading })
        }
        for (l in CurriculumRepository.getLessonsByGroup("7-10")) {
            assertTrue(l.id, ExerciseEngine.buildGuidedSession(l, "7-10", canSpeak = false).none { it.kind == ExerciseEngine.QKind.SPEAK })
        }
    }

    @Test
    fun clozeAlwaysGivesAMeaningHintAndSentenceHintIsARealTranslation() {
        for (l in CurriculumRepository.getAllLessons()) {
            for (q in ExerciseEngine.buildSession(l, ExerciseEngine.Mode.CLOZE)) {
                assertTrue("${l.id}: thiếu gợi ý cho ${q.clozeText}", q.clozeHintVi.isNotBlank())
                assertEquals("${l.id}: ${q.clozeOptions}", 1, q.clozeOptions.count { it.equals(q.clozeAnswer, ignoreCase = true) })
            }
            for (q in ExerciseEngine.buildSession(l, ExerciseEngine.Mode.SENTENCE_BUILD)) {
                assertFalse("${l.id}: lấy khẩu hiệu bài học làm nghĩa của câu", l.subtitle.isNotBlank() && q.promptVi == l.subtitle)
                assertEquals(q.sentenceWords.sorted(), q.shuffledSentenceWords.sorted())
            }
        }
    }

    @Test
    fun reviewSessionUsesExactlyTheDueWords() {
        val lesson = CurriculumRepository.getLesson("animals")!!
        val cards = lesson.vocab.mapIndexed { i, v -> SrsCard(v.en, v.ipa, v.vi, v.emoji, v.visualType, v.visualSpec, repetitions = i) }
        for (age in listOf("4-6", "7-10")) {
            val qs = ExerciseEngine.buildReviewSession(cards, age)
            assertEquals(cards.map { it.word }, qs.map { it.target.en })
            assertTrue(qs.filter { it.options.isNotEmpty() }.all { q -> q.options.count { it.en == q.target.en } == 1 })
        }
        assertTrue(ExerciseEngine.buildReviewSession(emptyList(), "4-6").isEmpty())
    }

    @Test
    fun homeworkWordsWithoutPicturesAreNotAskedAsPictures() {
        val words = listOf("alpha", "beta", "gamma", "delta", "omega").map { VocabItem(it, "", "nghĩa $it", "📘", visualSpec = "DIRECT:📘") }
        val qs = ExerciseEngine.buildHomeworkSession(words)
        assertEquals(5, qs.size)
        assertTrue(qs.all { it.kind == ExerciseEngine.QKind.MEAN && it.options.size == 4 })
    }

    @Test
    fun retryKeepsTheSameQuestionAndMarksIt() {
        val q = ExerciseEngine.buildSession(CurriculumRepository.getLesson("animals")!!, ExerciseEngine.Mode.PIC).first()
        val again = ExerciseEngine.asRetry(q)
        assertTrue(again.isRetry)
        assertEquals(q.target, again.target)
        assertEquals(q.options.toSet(), again.options.toSet())
    }

    @Test
    fun sentenceMeaningIsNeverTheLessonDescription() {
        CurriculumRepository.getAllLessons().forEach { l ->
            (l.dialogue.map { it.en to it.vi } + l.extraSentences.map { it.en to it.vi }).forEach { (en, vi) ->
                assertNotEquals("${l.id}: nghĩa của câu \"$en\" đang là mô tả bài học", l.subtitle, vi)
            }
        }
    }

    @Test
    fun shortMeaningKeepsQuizAnswersShort() {
        assertEquals("con chuột sóc", com.linguaflow.app.core.data.shortMeaning("(động vật học) con chuột sóc; nghĩa khác"))
        assertEquals("xem thường, coi khinh", com.linguaflow.app.core.data.shortMeaning("xem thường, coi khinh, khinh miệt"))
        assertEquals("quá khứ của “go”: đi", com.linguaflow.app.core.data.shortMeaning("quá khứ của “go”: đi"))
        assertEquals("quả táo", com.linguaflow.app.core.data.shortMeaning("quả táo"))
    }

    @Test
    fun numbersAreReadCorrectlyInBothLanguages() {
        val nw = com.linguaflow.app.core.data.NumberWords
        assertEquals("zero", nw.english(0)); assertEquals("thirteen", nw.english(13)); assertEquals("forty", nw.english(40)); assertEquals("ninety-nine", nw.english(99))
        assertEquals("one hundred", nw.english(100)); assertEquals("one hundred five", nw.english(105)); assertEquals("one hundred and five", nw.english(105, british = true))
        assertEquals("nine hundred ninety-nine", nw.english(999)); assertEquals("three hundred and forty-two", nw.english(342, british = true))
        assertEquals("không", nw.vietnamese(0)); assertEquals("mười", nw.vietnamese(10)); assertEquals("mười một", nw.vietnamese(11)); assertEquals("mười lăm", nw.vietnamese(15))
        assertEquals("hai mươi mốt", nw.vietnamese(21)); assertEquals("năm mươi lăm", nw.vietnamese(55)); assertEquals("một trăm linh năm", nw.vietnamese(105))
        assertEquals("một trăm", nw.vietnamese(100)); assertEquals("một trăm mười một", nw.vietnamese(111)); assertEquals("chín trăm chín mươi chín", nw.vietnamese(999))
        assertEquals("Không số nào đọc trùng nhau", 1000, (0..999).map { nw.english(it) }.toSet().size)
        assertEquals(1000, (0..999).map { nw.vietnamese(it) }.toSet().size)
    }

    @Test
    fun numberAndColorHuntAlwaysHaveFourDifferentChoicesAndOneAnswer() {
        repeat(60) {
            for (max in listOf(20, 99, 100, 999)) {
                val qs = ExerciseEngine.buildNumberHunt(max)
                assertEquals(10, qs.size)
                assertEquals("Các câu không lặp số", 10, qs.map { it.target.en }.toSet().size)
                qs.forEach { q ->
                    assertEquals(4, q.options.map { it.visualSpec }.toSet().size)
                    assertEquals(1, q.options.count { it.en == q.target.en })
                    assertTrue(q.options.all { it.visualSpec.removePrefix("NUMBER:").toInt() in 1..max })
                }
            }
            for (pool in listOf(com.linguaflow.app.core.data.KidColors.all, com.linguaflow.app.core.data.KidColors.basic)) {
                ExerciseEngine.buildColorHunt(pool = pool).forEach { q ->
                    assertEquals("Câu hỏi màu ${q.target.en} thiếu lựa chọn", 4, q.options.map { it.en }.toSet().size)
                    assertEquals(1, q.options.count { it.en == q.target.en })
                }
            }
        }
        val names = com.linguaflow.app.core.data.KidColors.all
        assertEquals(names.size, names.map { it.en }.toSet().size); assertEquals(names.size, names.map { it.hex }.toSet().size)
    }

    // ----- v9.6 -----

    @Test
    fun pictureQuestionsOnlyUseWordsWithARealPicture() {
        val asksPicture = setOf(ExerciseEngine.QKind.PIC, ExerciseEngine.QKind.TF)
        for (l in CurriculumRepository.getAllLessons()) for (m in listOf(ExerciseEngine.Mode.PIC, ExerciseEngine.Mode.TF, ExerciseEngine.Mode.MIX, ExerciseEngine.Mode.SPEED)) {
            for (q in ExerciseEngine.buildSession(l, m)) {
                if (q.kind in asksPicture) assertTrue("${l.id}/${m.id}: ${q.target.en} không có tranh", PictureNames.canShow(q.target.visualSpec))
                if (q.kind == ExerciseEngine.QKind.MATCH && !q.matchByMeaning) assertTrue("${l.id}: nối tranh với từ không có tranh", q.matchLeft.all { PictureNames.canShow(it.visualSpec) })
                val arts = q.options.filter { it.visualSpec.startsWith("ART:") && PictureNames.hasPainting(it.visualSpec) }.map { PictureNames.normalizeKey(it.visualSpec) }
                if (q.kind != ExerciseEngine.QKind.ODD_ONE_OUT) assertEquals("${l.id}: hai đáp án chung một tranh $arts", arts.size, arts.toSet().size)
            }
        }
    }

    @Test
    fun pictureDictionaryIsComplete() {
        val packed = allPictures
        val all = PictureDictionary.groups.flatMap { it.words }
        assertEquals(15, PictureDictionary.groups.size)
        assertEquals(PictureDictionary.totalWords, all.size)
        assertEquals("Không từ nào lặp lại", all.size, all.map { it.art }.toSet().size)
        for (w in all) {
            assertTrue("${w.art} thiếu tranh", w.art in packed && PictureNames.isPainting(w.art))
            assertTrue("${w.art} thiếu chữ", w.en.isNotBlank() && w.vi.isNotBlank() && w.ipa.startsWith("/") && w.ipa.endsWith("/"))
        }
        for (g in PictureDictionary.groups) {
            assertTrue(g.id, PictureNames.isPainting(g.cover))
            assertEquals("${g.id}: hai từ trùng nghĩa sẽ thành hai đáp án đúng", g.words.size, g.words.map { it.vi.lowercase() }.toSet().size)
            repeat(20) {
                val qs = ExerciseEngine.buildPictureHunt(g.id, heard = g.words.take(3).map { it.art }.toSet())
                assertEquals(8, qs.size)
                assertTrue(qs.all { q -> q.options.size == 4 && q.options.count { it.en == q.target.en } == 1 })
                assertTrue("Ưu tiên từ bé đã nghe", g.words.take(3).all { w -> qs.any { it.target.en == w.en } })
            }
        }
    }

    @Test
    fun everySongHasPicturesForItsWords() {
        for (s in bundledSongs()) {
            val specs = s.lines.map { SongPictures.of(s.id, it) }
            s.lines.zip(specs).forEach { (l, p) -> assertEquals(l.words.size, p.size) }
            assertTrue("${s.id} không có tranh nào", specs.flatten().any { it != null })
            specs.flatten().filterNotNull().forEach { spec -> assertTrue("${s.id}: $spec", PictureNames.canShow(spec)) }
        }
        val abc = bundledSongs().first { it.id == "abc" }
        assertEquals(listOf("ART:apple", "ART:ball", "ART:cat", "ART:dog", "ART:elephant", "ART:fish", "ART:giraffe"), SongPictures.of("abc", abc.lines[0]))
        assertEquals("Chữ I trong Now I know không phải cây kem", null, SongPictures.of("abc", abc.lines[4])[1])
    }

    @Test
    fun lessonNamesDropTheInternalNumbering() {
        assertEquals("Pharaoh", LessonNames.title("Island 4 · Pharaoh"))
        assertEquals("Pha-ra-ông", LessonNames.meaning("Island 4 · Pharaoh", "Làm quen từ mới · Pha-ra-ông"))
        assertEquals("Việt Nam", LessonNames.meaning("Island 5 · Vietnam", "Thử thách Chinh phục Đảo · Việt nam"))
        assertEquals("Hello", LessonNames.title("Hello")); assertEquals("Xin chào", LessonNames.meaning("Hello", "Xin chào"))
    }

    @Test
    fun skillPercentNeedsEnoughAnswers() {
        assertEquals(null, SkillReport(Skill.LISTEN, 4, 4).percent)
        assertEquals(80, SkillReport(Skill.LISTEN, 4, 5).percent)
        assertEquals(0, SkillReport(Skill.SPEAK, 0, 9).percent)
    }

    // ----- v9.7 -----

    private fun pack(name: String) = ZipFile(File(assetsDir, name)).use { z -> z.entries().toList().map { it.name.removeSuffix(".webp") }.toSet() }
    private val allPictures by lazy { pack("linguaflow_art_25d_v90.zip") + pack("linguaflow_art_words_v97.zip") }

    @Test
    fun treasureMissionsHaveExactlyTheRightAnswers() {
        for (t in TreasureHuntEngine.things) assertTrue("${t.art} thiếu tranh", t.art in allPictures)
        assertEquals("Không món nào lặp lại", TreasureHuntEngine.things.size, TreasureHuntEngine.things.map { it.art }.toSet().size)
        for (c in TreasureHuntEngine.clues) assertTrue("${c.tag} thiếu món đúng", TreasureHuntEngine.things.count { c.tag in it.tags } >= 3)
        for (young in listOf(true, false)) repeat(2000) { seed ->
            val m = TreasureHuntEngine.mission(young, random = kotlin.random.Random(seed))
            assertEquals(if (young) 6 else 9, m.tiles.size)
            assertEquals(if (young) 2 else 3, m.targets.size)
            assertEquals("Tranh trong một nhiệm vụ phải khác nhau", m.tiles.size, m.tiles.map { it.art }.toSet().size)
            assertEquals("Mọi món đúng đều phải là đáp án", m.targets.map { it.art }.toSet(), m.tiles.filter { m.clue.tag in it.tags }.map { it.art }.toSet())
            assertTrue("Món sai không được mập mờ", m.tiles.filter { it !in m.targets }.none { m.clue.tag in it.maybe })
        }
    }

    @Test
    fun treasureCountsOnlyWhenEveryItemIsFound() {
        val m = TreasureHuntEngine.mission(young = false, random = kotlin.random.Random(7))
        val wrong = m.tiles.filter { it !in m.targets }.map { it.art }
        val right = m.targets.map { it.art }

        val clean = TreasureHuntEngine.Play(m)
        assertEquals(TreasureHuntEngine.Tap.RIGHT, clean.tap(right[0])); assertEquals(TreasureHuntEngine.Tap.RIGHT, clean.tap(right[1]))
        assertFalse("Thiếu một món thì chưa xong", clean.complete); assertEquals(0, clean.stars)
        assertEquals("Chạm lại món đã tìm không được tính thêm", TreasureHuntEngine.Tap.IGNORED, clean.tap(right[1])); assertEquals(1, clean.left)
        assertEquals(TreasureHuntEngine.Tap.COMPLETE, clean.tap(right[2])); assertEquals(2, clean.stars)

        val slip = TreasureHuntEngine.Play(m)
        assertEquals(TreasureHuntEngine.Tap.WRONG, slip.tap(wrong[0])); assertEquals(2, slip.hearts)
        right.forEach { slip.tap(it) }
        assertTrue(slip.complete); assertEquals(1, slip.stars)

        val lost = TreasureHuntEngine.Play(m)
        lost.tap(right[0]); lost.tap(right[1]); lost.tap(wrong[0]); lost.tap(wrong[1])
        assertEquals(TreasureHuntEngine.Tap.FAILED, lost.tap(wrong[2]))
        assertEquals("Hết tim rồi thì chạm đúng cũng không cứu được", TreasureHuntEngine.Tap.IGNORED, lost.tap(right[2]))
        assertFalse(lost.complete); assertEquals(0, lost.stars)
    }

    @Test
    fun exerciseScoreCountsOnlyWhatIsRight() {
        fun score(right: Int, wrong: Int, fixed: Int = 0) = ExerciseScore().apply {
            repeat(right) { add(ok = true) }; repeat(wrong) { add(ok = false) }; repeat(fixed) { add(ok = true, retry = true) }
        }
        assertEquals(0, score(0, 10).stars(10)); assertFalse(score(5, 5).passed(10)); assertTrue(score(6, 4).passed(10))
        assertEquals(1, score(6, 4).stars(10)); assertEquals(2, score(7, 3).stars(10)); assertEquals(3, score(10, 0).stars(10))
        assertTrue("Sửa lại được câu sai thì gỡ nửa điểm", score(4, 6, fixed = 4).passed(10))
        assertFalse("Chỉ đúng ở lượt hỏi lại thì chưa đủ", score(0, 10, fixed = 10).passed(10))
        val s = ExerciseScore()
        assertEquals("Chọn sai rồi mới đúng: không có điểm", 0, s.add(ok = true, mistakes = 1))
        assertEquals("Nối 5 cặp, sai 2 lần", 3, s.add(ok = true, weight = 5, mistakes = 2))
        assertEquals(6, ExerciseScore().needed(10)); assertEquals(5, ExerciseScore().needed(7)); assertEquals(0.0, ExerciseScore().ratio(0), 0.0)
    }

    @Test
    fun wrongOrMissingWordsDoNotPassSpeaking() {
        fun ok(target: String, said: String) = SpeechDiffEvaluator.evaluate(target, said).passed
        assertTrue(ok("cat", "cat")); assertTrue(ok("cat", "a cat")); assertTrue(ok("cat", "it is a cat")); assertTrue(ok("cat", "cats")); assertTrue(ok("sea", "see")); assertTrue(ok("four", "4"))
        assertFalse("Từ khác", ok("cat", "car")); assertFalse(ok("sheep", "ship")); assertFalse(ok("three", "tree")); assertFalse(ok("cat", ""))
        assertFalse("Đọc một tràng cho trúng", ok("cat", "dog car cat bird"))
        assertTrue(ok("I like to eat apples.", "I like to eat apples")); assertTrue(ok("This is a dog.", "this is dog"))
        assertFalse("Thiếu từ chính", ok("I like to eat apples.", "I like to eat")); assertFalse(ok("I like to eat apples.", "I like apples"))
        assertFalse("Sai thứ tự", ok("The cat is on the box.", "box on is cat"))
        assertTrue(SpeechDiffEvaluator.sameWords("It's a big dog.", "it is a big dog")); assertFalse(SpeechDiffEvaluator.sameWords("It is a big dog.", "it is a dog")); assertFalse(SpeechDiffEvaluator.sameWords("It is a big dog.", "it is a big bog"))
    }

    @Test
    fun linguaOnlyAcceptsAnswersThatFitTheQuestion() {
        val topic = { w: String -> CurriculumRepository.findDictWord(w)?.topic }
        val pets = listOf("I like dogs!", "I like cats!", "I like rabbits!")
        for (good in listOf("I like dogs", "dogs", "cat", "I like cats very much")) assertNotNull(good, TalkJudge.match(good, pets, topic))
        for (bad in listOf("", "hello", "I like", "blue", "one two three four five six")) assertEquals(bad, null, TalkJudge.match(bad, pets, topic))
        for (t in ExerciseBankRepository.getAllAiTalkTopics()) for (turn in t.turns) for (h in turn.hints) {
            assertEquals("Đọc đúng câu gợi ý phải được nhận: ${h.en}", h.en, TalkJudge.match(h.en, turn.hints.map { it.en }, topic))
            assertTrue("${h.en}: ${h.visualSpec}", PictureNames.canShow(h.visualSpec))
        }
        for (r in Riddles.all) { assertEquals(r.en, 3, r.pictures.toSet().size); assertTrue(r.en, r.pictures.all { it in allPictures }) }
    }

    @Test
    fun dictionarySearchPutsTheBestWordFirst() {
        val rows = listOf(
            Triple("barbecue", "lợn (bò, cừu) nướng cả con", true), Triple("blue", "màu xanh dương", true), Triple("cat", "con mèo", true), Triple("catalogue", "bản liệt kê", false),
            Triple("chin", "cằm", true), Triple("copycat", "người hay bắt chước", false), Triple("cow", "con bò", true), Triple("creep", "bò, trườn", false), Triple("ice cream", "kem", true),
            Triple("orange", "quả cam", true), Triple("rabbit", "con thỏ", true), Triple("rainbow", "cầu vồng", true), Triple("wild cat", "mèo rừng", false)
        )
        val index = DictionaryIndex.Builder(rows.size).apply { rows.forEach { (en, vi, common) -> add(en, vi, common, common) } }.build()
        fun find(q: String) = index.search(q).ids.map { rows[it - 1].first }
        assertEquals(rows.size, index.size)
        assertEquals("cat", find("cat").first()); assertEquals(listOf("cat", "catalogue", "wild cat", "copycat"), find("cat"))
        assertEquals("cow", find("bò").first()); assertEquals("cow", find("bo").first()); assertEquals("rainbow", find("cau vong").first()); assertEquals("cat", find("con meo").first())
        assertEquals("Gõ sai một chữ", "rabbit", find("rabit").first()); assertEquals("ice cream", find("iceream").first()); assertEquals("blue", find("mau xanh").first())
        assertTrue(find("zzzz").isEmpty()); assertTrue(find("  ").isEmpty())
        val keys = listOf("a", "a b c", "apple", "zebra", "'em", "3-d")
        assertEquals("Từ bắt đầu bằng chữ cái đứng trước", keys, keys.shuffled(kotlin.random.Random(3)).sortedWith(DictionaryIndex.Companion::compareKeys).let { it.take(4) + it.drop(4).sorted() })
        for ((i, k) in keys.take(4).withIndex()) assertEquals(i, DictionaryIndex.lowerBound(4, k) { keys[it] })
        assertEquals(4, DictionaryIndex.lowerBound(4, "zz") { keys[it] })
    }

    @Test
    fun everyLessonWordHasItsOwnPicture() {
        val declared = com.linguaflow.app.core.data.PictureWords.KEYS
        assertEquals("Danh sách tranh phải khớp gói tranh", pack("linguaflow_art_words_v97.zip"), declared.toSet())
        assertTrue(com.linguaflow.app.core.data.PictureWords.SAME.values.all { it in allPictures })
        val missing = CurriculumRepository.getAllLessons().flatMap { l -> l.vocab.filter { !PictureNames.canShow(it.visualSpec) }.map { "${l.id}/${it.en}" } }
        assertTrue("Từ trong bài học chưa có tranh: $missing", missing.isEmpty())
        val words = CurriculumRepository.getAllDictionary().filter { !PictureNames.canShow(it.visualSpec) }.map { it.en }
        assertTrue("Từ biên soạn chưa có tranh: $words", words.isEmpty())
        for (spec in listOf("KIN:dog", "TOPIC:music", "", "DIRECT:📘")) assertFalse(spec, PictureNames.canShow(spec))
        assertTrue(PictureNames.canName("ART:cat")); assertFalse("Tranh gợi ý nghĩa không đem ra đố", PictureNames.canName("ART:because"))
    }

    @Test fun changedFormsLeadBackToTheDictionaryWord() {
        fun has(typed: String, base: String) = assertTrue("$typed -> $base", base in com.linguaflow.app.core.data.DictionaryIndex.baseForms(typed))
        has("dogs", "dog"); has("boxes", "box"); has("babies", "baby"); has("played", "play"); has("running", "run")
        has("making", "make"); has("liked", "like"); has("stopped", "stop"); has("falling", "fall"); has("cried", "cry")
        assertTrue(com.linguaflow.app.core.data.DictionaryIndex.baseForms("glass").isEmpty())
        assertTrue(com.linguaflow.app.core.data.DictionaryIndex.baseForms("cầu vồng").isEmpty())
    }
}
