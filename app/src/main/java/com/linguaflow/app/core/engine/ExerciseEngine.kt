package com.linguaflow.app.core.engine

import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem

object ExerciseEngine {

    enum class Mode(val id: String, val emoji: String, val titleVi: String, val descVi: String) {
        MIX("mix", "🎲", "Hỗn hợp 10 câu", "10 câu tổng hợp đa dạng có tranh vẽ"),
        PIC("pic", "🖼️", "Nhìn hình chọn từ", "Chạm đúng từ khớp tranh minh họa"),
        SITUATION("situation", "🧭", "Phản xạ tình huống", "Chọn từ khớp tình huống giao tiếp"),
        LISTEN("listen", "🎧", "Nghe & Chọn tranh", "Nghe phát âm, chọn đúng hình vẽ"),
        MEAN("mean", "📘", "Chọn nghĩa Việt", "Chọn nghĩa tiếng Việt chính xác"),
        MATCH("match", "🔗", "Ghép cặp hình–từ", "Nối từ tiếng Anh với hình hoặc nghĩa"),
        SPELL("spell", "🔤", "Xếp chữ Phonics", "Nguyên âm cam · Phụ âm xanh"),
        SENTENCE_BUILD("sentence_build", "🧩", "Ghép câu có tranh", "Xếp các khối từ thành câu hoàn chỉnh"),
        ODD_ONE_OUT("odd_one_out", "🔍", "Tìm hình khác biệt", "3 hình cùng chủ đề, 1 hình khác loại"),
        CLOZE("cloze", "✍️", "Điền vào chỗ trống", "Hoàn thành câu mẫu trong bài"),
        DICTATION("dictation", "⌨️", "Nghe chép chính tả", "Nghe câu hoàn chỉnh rồi gõ lại"),
        TF("tf", "✅", "Đúng hay Sai", "Hình và từ có khớp nhau không?"),
        SPEAK("speak", "🎤", "Bé luyện nói", "Nói vào micro, chấm điểm từng từ"),
        SPEED("speed", "⏱️", "Tốc độ 8 giây", "Phản xạ nhanh 8 giây mỗi câu"),
        PHONICS_AZ("phonics_az", "🅰️", "Phonics A–Z (104 câu)", "Nhìn tranh chọn âm chữ cái đầu tiên"),
        COUNT_COLOR("count_color", "🎨", "Đếm & Pha màu", "Đếm số hình vẽ và pha màu trực quan"),
        CATEGORY_SORT("category_sort", "🗂️", "Phân loại chủ đề", "Đưa tranh vào đúng giỏ chủ đề"),
        STORY_COMP("story_comp", "📖", "Truyện tranh mini", "Đọc & nghe truyện tranh rồi trả lời câu hỏi"),
        MEGA_MIX("mega_mix", "🚀", "Đấu trường 20 câu", "20 câu minh họa tổng hợp nhiều chủ đề"),
        PREPOSITION("preposition", "📦", "Vị trí in/on/under", "Nhìn tranh chọn giới từ vị trí đúng"),
        STORY_SEQ("story_seq", "🎞️", "Xếp chuỗi 3 tranh", "Sắp xếp 3 khung tranh kể chuyện đúng thứ tự"),
        HOMEWORK("homework", "📝", "Bài tập Phụ huynh giao", "Bộ câu hỏi tạo riêng từ danh sách từ ở trường"),
        PATHTEST("pathtest", "🏆", "Kiểm tra tổng kết", "16 câu tổng hợp toàn bộ lộ trình")
    }

    enum class QKind {
        PIC, SITUATION, LISTEN, MEAN, MATCH, SPELL, SENTENCE_BUILD, ODD_ONE_OUT,
        CLOZE, DICTATION, TF, SPEAK, PHONICS_AZ, COUNT_COLOR, CATEGORY_SORT, STORY_Q, PREPOSITION, STORY_SEQ
    }

    data class Question(
        val kind: QKind,
        val target: VocabItem,
        val options: List<VocabItem> = emptyList(),
        val clozeText: String = "",
        val clozeAnswer: String = "",
        val clozeHintVi: String = "",
        val clozeOptions: List<String> = emptyList(),
        val fullSentence: String = "",
        val tfShown: VocabItem? = null,
        val tfTruth: Boolean = true,
        val spellLetters: List<Char> = emptyList(),
        val matchLeft: List<VocabItem> = emptyList(),
        val matchRight: List<VocabItem> = emptyList(),
        val matchByMeaning: Boolean = false,
        // v2.0 Rich Visual Fields
        val promptEn: String = "",
        val promptVi: String = "",
        val customVisualSpec: String = "",
        val textOptions: List<String> = emptyList(),
        val textAnswer: String = "",
        val sentenceWords: List<String> = emptyList(),
        val shuffledSentenceWords: List<String> = emptyList(),
        val oddCategoryHint: String = "",
        val bucketLeftTitle: String = "",
        val bucketRightTitle: String = "",
        val correctBucketIsLeft: Boolean = true,
        val storyId: String = "",
        val seqFrames: List<String> = emptyList(),
        val seqShuffled: List<String> = emptyList()
    )

    fun isVisualQuizSafe(word: VocabItem): Boolean = word.visualType != VisualType.SITUATION

    fun effectiveKindForLesson(lesson: Lesson, requested: QKind): QKind =
        if (lesson.isAbstractLesson && requested == QKind.PIC) QKind.SITUATION else requested

    fun isVowel(c: Char): Boolean = c.lowercaseChar() in setOf('a', 'e', 'i', 'o', 'u')
    fun cleanLetters(word: String): String = word.lowercase().filter { it in 'a'..'z' }

    fun availableModesFor(lesson: Lesson, isKidsMode: Boolean): List<Mode> {
        val list = mutableListOf(Mode.MIX)
        list.add(if (lesson.isAbstractLesson) Mode.SITUATION else Mode.PIC)
        list.add(Mode.LISTEN)
        list.add(Mode.ODD_ONE_OUT)
        list.add(Mode.SENTENCE_BUILD)
        list.add(Mode.MEAN)
        list.add(Mode.MATCH)
        if (spellableWords(lesson).size >= 2) list.add(Mode.SPELL)
        if (buildClozeCandidates(lesson).size >= 2) list.add(Mode.CLOZE)
        if (!isKidsMode || lesson.group != "4-6") list.add(Mode.DICTATION)
        list.add(Mode.TF)
        list.add(Mode.SPEAK)
        list.add(Mode.SPEED)
        return list
    }

    fun buildSession(lesson: Lesson, mode: Mode, allLessons: List<Lesson> = CurriculumRepository.getAllLessons()): List<Question> {
        val v = lesson.vocab
        if (v.isEmpty()) return emptyList()
        return when (mode) {
            Mode.PIC -> (v.shuffled() + v.shuffled().take(3)).map { makeVisualOrSituation(lesson, it, v) }
            Mode.SITUATION -> (v.shuffled() + v.shuffled().take(3)).map { makeSituation(it, v) }
            Mode.LISTEN -> (v.shuffled() + v.shuffled().take(3)).map { makeListen(it, v) }
            Mode.MEAN -> (v.shuffled() + v.shuffled().take(3)).map { makeMean(it, v) }
            Mode.TF -> (v.shuffled() + v.shuffled().take(3)).map { makeTf(it, v) }
            Mode.SPELL -> spellableWords(lesson).shuffled().take(6).map { makeSpell(it) }
            Mode.SENTENCE_BUILD -> buildSentenceQuestions(lesson)
            Mode.ODD_ONE_OUT -> buildOddOneOutQuestions(lesson, allLessons, count = 8)
            Mode.CLOZE -> buildClozeCandidates(lesson).shuffled().take(6)
            Mode.DICTATION -> buildDictation(lesson)
            Mode.SPEAK -> v.shuffled().take(5).map { Question(QKind.SPEAK, target = it, fullSentence = it.en) }
            Mode.MATCH -> listOf(
                Question(QKind.MATCH, v.first(), matchLeft = v, matchRight = v.shuffled(), matchByMeaning = lesson.isAbstractLesson),
                Question(QKind.MATCH, v.first(), matchLeft = v, matchRight = v.shuffled(), matchByMeaning = true)
            )
            Mode.SPEED -> {
                val baseKinds = listOf(effectiveKindForLesson(lesson, QKind.PIC), QKind.LISTEN, QKind.MEAN, QKind.TF)
                (0 until 10).map { idx ->
                    val w = v[idx % v.size]
                    when (baseKinds[idx % baseKinds.size]) {
                        QKind.PIC -> makeVisualOrSituation(lesson, w, v)
                        QKind.SITUATION -> makeSituation(w, v)
                        QKind.LISTEN -> makeListen(w, v)
                        QKind.MEAN -> makeMean(w, v)
                        else -> makeTf(w, v)
                    }
                }.shuffled()
            }
            Mode.MIX -> {
                val qs = mutableListOf<Question>()
                val sh = v.shuffled()
                qs.add(makeVisualOrSituation(lesson, sh[0], v))
                qs.add(makeListen(sh[1 % sh.size], v))
                buildOddOneOutQuestions(lesson, allLessons, 1).firstOrNull()?.let { qs.add(it) }
                qs.add(makeMean(sh[2 % sh.size], v))
                qs.add(makeTf(sh[3 % sh.size], v))
                qs.add(Question(QKind.MATCH, sh[0], matchLeft = v, matchRight = v.shuffled(), matchByMeaning = lesson.isAbstractLesson))
                spellableWords(lesson).shuffled().firstOrNull()?.let { qs.add(makeSpell(it)) }
                buildSentenceQuestions(lesson).firstOrNull()?.let { qs.add(it) }
                buildClozeCandidates(lesson).shuffled().firstOrNull()?.let { qs.add(it) }
                if (lesson.isAbstractLesson) {
                    buildDictation(lesson).firstOrNull()?.let { qs.add(it) }
                } else {
                    qs.add(makeVisualOrSituation(lesson, sh[4 % sh.size], v))
                }
                qs.take(10)
            }
            Mode.PHONICS_AZ -> buildPhonicsSession(12)
            Mode.COUNT_COLOR -> buildCountColorSession(10)
            Mode.CATEGORY_SORT -> buildCategorySortSession(12)
            Mode.MEGA_MIX -> buildMegaArena(lesson.group, allLessons)
            Mode.PREPOSITION -> buildPrepositionSession(10)
            Mode.STORY_SEQ -> buildStorySeqSession(6)
            Mode.HOMEWORK -> emptyList()
            Mode.STORY_COMP -> emptyList()
            Mode.PATHTEST -> emptyList()
        }
    }

    fun buildPrepositionSession(count: Int = 10): List<Question> {
        val bank = ExerciseBankRepository.getAllPrepositions(); if (bank.isEmpty()) return emptyList()
        val allPreps = listOf("on", "in", "under", "next to")
        return bank.shuffled().take(count).map { p ->
            Question(QKind.PREPOSITION, VocabItem(p.answer, "", p.vi, "📦", visualSpec = "PREPOSITION:${p.obj}|${p.ref}|${p.prep}"),
                promptEn = p.sentence, promptVi = p.vi, customVisualSpec = "PREPOSITION:${p.obj}|${p.ref}|${p.prep}",
                textOptions = allPreps.shuffled(), textAnswer = p.answer, fullSentence = p.sentence.replace("___", p.answer))
        }
    }

    fun buildStorySeqSession(count: Int = 6): List<Question> {
        val bank = ExerciseBankRepository.getAllStorySequences(); if (bank.isEmpty()) return emptyList()
        return bank.shuffled().take(count).map { s ->
            var shuf = s.frames.shuffled(); if (shuf == s.frames) shuf = s.frames.reversed()
            Question(QKind.STORY_SEQ, VocabItem(s.titleVi, "", s.summaryVi, "🎞️"),
                promptEn = "Put the 3 story frames in order!", promptVi = "🎞️ ${s.titleVi}: Chạm 3 bức tranh theo đúng thứ tự!",
                fullSentence = s.summaryVi, seqFrames = s.frames, seqShuffled = shuf)
        }
    }

    fun buildHomeworkSession(words: List<VocabItem>): List<Question> {
        if (words.size < 4) return emptyList()
        return words.mapIndexed { i, w ->
            when (i % 3) { 0 -> Question(QKind.PIC, w, optionsFor(w, words)); 1 -> Question(QKind.LISTEN, w, optionsFor(w, words)); else -> Question(QKind.MEAN, w, optionsFor(w, words)) }
        }.shuffled()
    }

    fun buildPhonicsSession(count: Int = 12): List<Question> {
        val bank = ExerciseBankRepository.getAllPhonics()
        if (bank.isEmpty()) return emptyList()
        val alphabet = ('A'..'Z').map { it.toString() }
        return bank.shuffled().take(count).map { item ->
            val distractors = alphabet.filter { it != item.letter }.shuffled().take(3)
            val opts = (distractors + item.letter).shuffled()
            Question(
                kind = QKind.PHONICS_AZ,
                target = VocabItem(item.en, item.ipa, item.vi, item.emoji, visualSpec = item.visualSpec),
                promptEn = "Which letter starts '${item.en.replaceFirstChar { it.lowercase() }}'?",
                promptVi = "Từ “${item.vi}” bắt đầu bằng chữ cái nào?",
                customVisualSpec = item.visualSpec,
                textOptions = opts,
                textAnswer = item.letter,
                fullSentence = "${item.letter}. ${item.en}"
            )
        }
    }

    fun buildCountColorSession(count: Int = 10): List<Question> {
        val bank = ExerciseBankRepository.getAllCountColor()
        if (bank.isEmpty()) return emptyList()
        return bank.shuffled().take(count).map { item ->
            Question(
                kind = QKind.COUNT_COLOR,
                target = VocabItem(item.answer, "", item.promptVi, "🎨", visualSpec = item.visualSpec),
                promptEn = item.promptEn,
                promptVi = item.promptVi,
                customVisualSpec = item.visualSpec,
                textOptions = item.options.shuffled(),
                textAnswer = item.answer,
                fullSentence = item.speakAfter
            )
        }
    }

    fun buildCategorySortSession(count: Int = 12, packId: String? = null): List<Question> {
        val packs = ExerciseBankRepository.getAllCategoryPacks()
        if (packs.isEmpty()) return emptyList()
        val chosenPack = if (!packId.isNullOrBlank()) packs.firstOrNull { it.id == packId } ?: packs.random()
        else packs.random()

        val combined = mutableListOf<Pair<ExerciseBankRepository.SortItem, Boolean>>()
        chosenPack.left.forEach { combined.add(it to true) }
        chosenPack.right.forEach { combined.add(it to false) }

        return combined.shuffled().take(count).map { (item, isLeft) ->
            Question(
                kind = QKind.CATEGORY_SORT,
                target = VocabItem(item.en, "", item.vi, "🗂️", visualSpec = item.visualSpec),
                promptEn = "Where does '${item.en}' belong?",
                promptVi = "Bé hãy chọn đúng giỏ cho “${item.vi}” nhé!",
                customVisualSpec = item.visualSpec,
                bucketLeftTitle = chosenPack.leftTitle,
                bucketRightTitle = chosenPack.rightTitle,
                correctBucketIsLeft = isLeft,
                fullSentence = item.en
            )
        }
    }

    fun buildStorySession(story: ExerciseBankRepository.MiniStory): List<Question> {
        return story.questions.map { sq ->
            Question(
                kind = QKind.STORY_Q,
                target = VocabItem(sq.answer, "", sq.promptVi, "📖", visualSpec = sq.visualSpec),
                promptEn = sq.promptEn,
                promptVi = sq.promptVi,
                customVisualSpec = sq.visualSpec,
                textOptions = sq.options.shuffled(),
                textAnswer = sq.answer,
                fullSentence = sq.answer,
                storyId = story.id
            )
        }
    }

    fun buildOddOneOutQuestions(lesson: Lesson, allLessons: List<Lesson>, count: Int = 6): List<Question> {
        val same = lesson.vocab.filter { isVisualQuizSafe(it) }.ifEmpty { lesson.vocab }
        if (same.size < 3) return emptyList()
        val otherLessons = allLessons.filter { it.id != lesson.id && it.sceneTheme != lesson.sceneTheme }
            .ifEmpty { allLessons.filter { it.id != lesson.id } }
        val otherPool = otherLessons.flatMap { it.vocab }.filter { w ->
            isVisualQuizSafe(w) && same.none { it.en.equals(w.en, ignoreCase = true) }
        }.distinctBy { it.en.lowercase() }
        if (otherPool.isEmpty()) return emptyList()

        return (0 until count).map {
            val threeSame = same.shuffled().take(3)
            val oddOne = otherPool.random()
            Question(
                kind = QKind.ODD_ONE_OUT,
                target = oddOne,
                options = (threeSame + oddOne).shuffled(),
                promptEn = "Find the odd one out!",
                promptVi = "Tìm 1 hình KHÁC LOẠI với 3 hình chủ đề “${lesson.vi}”!",
                oddCategoryHint = "3 hình kia thuộc chủ đề ${lesson.vi}, còn ${oddOne.en} (${oddOne.vi}) thuộc chủ đề khác!",
                fullSentence = oddOne.en
            )
        }
    }

    fun buildSentenceQuestions(lesson: Lesson): List<Question> {
        val raw = mutableListOf<Pair<String, String>>()
        raw.add(lesson.practiceSentence to lesson.subtitle)
        lesson.dialogue.forEach { raw.add(it.en to it.vi) }
        lesson.extraSentences.forEach { raw.add(it.en to it.vi) }

        val out = mutableListOf<Question>()
        val seen = mutableSetOf<String>()
        for ((idx, pair) in raw.withIndex()) {
            val clean = pair.first.trim().trimEnd('.', '!', '?')
            if (!seen.add(clean.lowercase())) continue
            val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size !in 3..7) continue
            var shuf = words.shuffled()
            if (shuf == words) shuf = words.reversed()
            val matchWord = lesson.vocab.firstOrNull { clean.contains(it.en, ignoreCase = true) }
                ?: lesson.vocab[idx % lesson.vocab.size]
            out.add(
                Question(
                    kind = QKind.SENTENCE_BUILD,
                    target = matchWord,
                    promptEn = "Build the sentence!",
                    promptVi = pair.second,
                    customVisualSpec = matchWord.visualSpec,
                    fullSentence = pair.first,
                    sentenceWords = words,
                    shuffledSentenceWords = shuf
                )
            )
        }
        return out.take(6)
    }

    fun buildMegaArena(group: String, allLessons: List<Lesson>): List<Question> {
        val groupLs = allLessons.filter { it.group == group }.ifEmpty { allLessons }.shuffled()
        val qs = mutableListOf<Question>()
        qs.addAll(buildPhonicsSession(4))
        qs.addAll(buildCountColorSession(4))
        qs.addAll(buildCategorySortSession(4))
        groupLs.take(4).forEach { l ->
            buildOddOneOutQuestions(l, allLessons, 1).firstOrNull()?.let { qs.add(it) }
            buildSentenceQuestions(l).firstOrNull()?.let { qs.add(it) }
        }
        return qs.shuffled().take(20)
    }

    fun buildPathTest(lessonsInGroup: List<Lesson>): List<Question> {
        val pool = lessonsInGroup.flatMap { it.vocab }.distinctBy { it.en.lowercase() }
        if (pool.size < 4) return emptyList()
        return pool.shuffled().take(16).mapIndexed { idx, w ->
            when (idx % 4) {
                0 -> if (isVisualQuizSafe(w)) Question(QKind.PIC, w, optionsFor(w, pool)) else makeSituation(w, pool)
                1 -> makeMean(w, pool)
                2 -> makeListen(w, pool)
                else -> makeTf(w, pool)
            }
        }
    }

    private fun optionsFor(target: VocabItem, pool: List<VocabItem>): List<VocabItem> =
        (pool.filter { it.en != target.en }.shuffled().take(3) + target).shuffled()

    private fun makeVisualOrSituation(lesson: Lesson, w: VocabItem, pool: List<VocabItem>): Question =
        if (lesson.isAbstractLesson || !isVisualQuizSafe(w)) makeSituation(w, pool)
        else Question(QKind.PIC, target = w, options = optionsFor(w, pool))

    private fun makeSituation(w: VocabItem, pool: List<VocabItem>) = Question(QKind.SITUATION, w, optionsFor(w, pool))
    private fun makeListen(w: VocabItem, pool: List<VocabItem>) = Question(QKind.LISTEN, w, optionsFor(w, pool))
    private fun makeMean(w: VocabItem, pool: List<VocabItem>) = Question(QKind.MEAN, w, optionsFor(w, pool))

    private fun makeTf(w: VocabItem, pool: List<VocabItem>): Question {
        val truth = Math.random() < 0.5
        val shown = if (truth) w else pool.filter { it.en != w.en }.randomOrNull() ?: w
        return Question(QKind.TF, target = w, tfShown = shown, tfTruth = truth)
    }

    private fun spellableWords(lesson: Lesson): List<VocabItem> =
        lesson.vocab.filter { cleanLetters(it.en).length in 2..9 }

    private fun makeSpell(w: VocabItem): Question {
        val chars = cleanLetters(w.en).toList()
        var shuffled = chars.shuffled()
        if (chars.size > 1 && shuffled == chars) shuffled = chars.reversed()
        return Question(QKind.SPELL, target = w, spellLetters = shuffled)
    }

    private fun buildClozeCandidates(lesson: Lesson): List<Question> {
        val lines = mutableListOf<Pair<String, String>>()
        lesson.dialogue.forEach { lines.add(it.en to it.vi) }
        lines.add(lesson.practiceSentence to "")
        lesson.extraSentences.forEach { lines.add(it.en to it.vi) }
        val seen = mutableSetOf<String>()
        val out = mutableListOf<Question>()
        for ((en, vi) in lines) {
            if (!seen.add(en)) continue
            for (w in lesson.vocab) {
                val regex = Regex("\\b${Regex.escape(w.en)}(s?)\\b", RegexOption.IGNORE_CASE)
                val match = regex.find(en) ?: continue
                val matchedForm = match.value
                val text = en.replaceRange(match.range, "_____")
                val distractors = lesson.vocab.filter { it.en != w.en }.shuffled().take(3).map { it.en }
                out.add(Question(QKind.CLOZE, w, clozeText = text, clozeAnswer = matchedForm, clozeHintVi = vi, clozeOptions = (distractors + matchedForm).shuffled(), fullSentence = en))
                break
            }
        }
        return out
    }

    private fun buildDictation(lesson: Lesson): List<Question> {
        val sentences = mutableListOf(lesson.practiceSentence to lesson.subtitle)
        lesson.dialogue.forEach { sentences.add(it.en to it.vi) }
        lesson.extraSentences.forEach { sentences.add(it.en to it.vi) }
        return sentences.distinctBy { it.first }.take(5).mapIndexed { idx, (en, vi) ->
            Question(QKind.DICTATION, lesson.vocab[idx % lesson.vocab.size], fullSentence = en, clozeHintVi = vi)
        }
    }
}
