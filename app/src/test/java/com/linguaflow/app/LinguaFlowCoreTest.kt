package com.linguaflow.app

import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.audio.PitchLockedVocalVocoder
import com.linguaflow.app.core.audio.SongAudioManager
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.engine.SrsSm2Engine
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

        assertEquals(90300, InAppUpdateManager.parseVersionCodeFromTag("v9.3.0"))
        val helloLesson = CurriculumRepository.getLesson("hello")!!
        assertFalse("Hello lesson should now have full picture art", helloLesson.isAbstractLesson)
        assertEquals("ART:hello", helloLesson.vocab.first { it.en == "hello" }.visualSpec)
        assertNotNull(CurriculumRepository.findDictWord("butterfly"))
    }

    @Test
    fun lrcParserHandlesStandardTimestamps() {
        val sample = """
            [00:02.50] Twinkle, twinkle, little star,
            [00:06.10] How I wonder what you are!
            [00:10.00] Up above the world so high,
        """.trimIndent()
        val parsed = SongAudioManager.parseLrcText(sample)
        assertEquals(3, parsed.size)
        assertEquals(2500L, parsed[0].timeMs)
        assertEquals("Twinkle, twinkle, little star,", parsed[0].text)
        assertEquals(6100L, parsed[1].timeMs)
        assertEquals(10000L, parsed[2].timeMs)
    }

    @Test
    fun vocoderPitchLockProducesValidSungAudio() {
        // Synthetic 160Hz flat spoken wave -> sing 3 syllables locked to C4 (60), G4 (67), C5 (72)
        val sr = PitchLockedVocalVocoder.TARGET_SR
        val spoken = FloatArray(sr) { i -> kotlin.math.sin(2.0 * Math.PI * 160.0 * i / sr).toFloat() * 0.6f }
        val notes = listOf(
            PitchLockedVocalVocoder.SyllableNote("Twin", 60, 1, 'i'),
            PitchLockedVocalVocoder.SyllableNote("kle", 67, 1, 'e'),
            PitchLockedVocalVocoder.SyllableNote("star", 72, 2, 'a')
        )
        val beatSamples = sr / 2
        val tuned = PitchLockedVocalVocoder.singSyllablesToMelody(spoken, notes, beatSamples)
        assertEquals(4 * beatSamples, tuned.size)
        val maxAmp = tuned.maxOf { kotlin.math.abs(it) }
        assertTrue("LPC sung vocal output must be audible and non-clipping ($maxAmp)", maxAmp in 0.2f..0.96f)

        // Also verify Pure Formant Singing fallback produces non-silent melodic output
        val formantSung = PitchLockedVocalVocoder.synthesizePureFormantSinging(notes, beatSamples)
        assertEquals(4 * beatSamples, formantSung.size)
        assertTrue(formantSung.maxOf { kotlin.math.abs(it) } > 0.08f)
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
}
