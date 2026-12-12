package com.linguaflow.app

import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.engine.SrsSm2Engine
import com.linguaflow.app.core.model.SrsCard
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.update.InAppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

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
        assertEquals(110, CurriculumRepository.getAllLessons().size)
        assertEquals(44, CurriculumRepository.getLessonsByGroup("4-6").size)
        assertEquals(37, CurriculumRepository.getLessonsByGroup("7-10").size)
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

        assertEquals(60000, InAppUpdateManager.parseVersionCodeFromTag("v6.0.0"))
        val helloLesson = CurriculumRepository.getLesson("hello")!!
        assertFalse("Hello lesson should now have full picture art", helloLesson.isAbstractLesson)
        assertEquals("ART:hello", helloLesson.vocab.first { it.en == "hello" }.visualSpec)
        assertNotNull(CurriculumRepository.findDictWord("butterfly"))
    }

    @Test
    fun semanticArtGuardV5Ensures195WebpAssetsAndZeroRawEmojisInCoreLessons() {
        val artDir = File(assetsDir, "art_25d")
        assertTrue("assets/art_25d must exist", artDir.exists() && artDir.isDirectory)
        val webps = artDir.listFiles { f -> f.name.endsWith(".webp") }?.toList().orEmpty()
        assertEquals("Must bundle all 195 2.5D Storybook WebP illustrations", 195, webps.size)

        // Verify ZERO raw DIRECT:<emoji> left in all 110 core lessons!
        val rawEmojiSpecs = CurriculumRepository.getAllLessons().flatMap { l ->
            l.vocab.filter { it.visualType == VisualType.DIRECT && !it.visualSpec.startsWith("ART:") }
        }
        assertEquals("Core 110 lessons must have 0 raw emoji fallback specs", 0, rawEmojiSpecs.size)
    }
}
