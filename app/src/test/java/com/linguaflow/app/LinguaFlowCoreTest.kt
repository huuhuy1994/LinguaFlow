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
        assertEquals(160, CurriculumRepository.getAllLessons().size)
        assertEquals(83, CurriculumRepository.getLessonsByGroup("4-6").size)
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

        assertEquals(70000, InAppUpdateManager.parseVersionCodeFromTag("v7.0.0"))
        val helloLesson = CurriculumRepository.getLesson("hello")!!
        assertFalse("Hello lesson should now have full picture art", helloLesson.isAbstractLesson)
        assertEquals("ART:hello", helloLesson.vocab.first { it.en == "hello" }.visualSpec)
        assertNotNull(CurriculumRepository.findDictWord("butterfly"))
    }

    @Test
    fun semanticArtGuardV70Ensures499ArtPackZeroDuplicatesAnd160Lessons() {
        val packFile = File(assetsDir, "linguaflow_art_25d_v70.zip")
        assertTrue("Single 499-art WebP pack must exist", packFile.exists() && packFile.length() > 3_500_000L)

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
        assertEquals("Must bundle all 499 verified 2.5D Storybook WebP illustrations", 499, bundledKeys.size)

        // Verify 100% of all 25 mini-stories artKeys are covered by the 499 WebP pack!
        val missingStoryKeys = ExerciseBankRepository.getAllStories().flatMap { st ->
            st.artKeys.filter { raw -> !bundledKeys.contains(raw.lowercase().replace(" ", "_")) }
        }
        assertEquals("All 25 mini-stories artKeys must have real 2.5D WebP art: $missingStoryKeys", 0, missingStoryKeys.size)

        // Verify ZERO raw DIRECT:<emoji> AND ZERO duplicate visualSpecs inside any of the 160 core lessons!
        for (l in CurriculumRepository.getAllLessons()) {
            val rawEmojis = l.vocab.filter { it.visualType == VisualType.DIRECT && !it.visualSpec.startsWith("ART:") }
            assertEquals("Lesson ${l.id} has raw emoji specs", 0, rawEmojis.size)
            val specs = l.vocab.map { it.visualSpec }
            assertEquals("Lesson ${l.id} has duplicate visuals: $specs", specs.size, specs.toSet().size)
        }

        // Verify key v7.0 lessons exist (Numbers 11-100, Months, Body Parts, Professions, Traffic, Fairy Tales, Opposites)
        listOf("numbers_11_15", "numbers_tens", "body_head_arms", "jobs_care", "months_1", "traffic_safety", "fairy_royalty", "fest_vn", "opposites_1").forEach { id ->
            assertNotNull("Missing v7.0 lesson: $id", CurriculumRepository.getLesson(id))
        }
    }
}
