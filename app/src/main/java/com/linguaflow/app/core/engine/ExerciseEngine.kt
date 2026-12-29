package com.linguaflow.app.core.engine

import com.linguaflow.app.core.data.PictureDictionary
import com.linguaflow.app.core.data.PictureNames
import com.linguaflow.app.core.data.PictureWord
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.KidColors
import com.linguaflow.app.core.data.NumberWords
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.model.SrsCard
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
        PATHTEST("pathtest", "🏆", "Kiểm tra tổng kết", "16 câu tổng hợp toàn bộ lộ trình"),
        GUIDED("guided", "🌈", "Luyện tập", "Từ dễ đến khó, vừa sức với tuổi của bé"),
        REVIEW("review", "🔁", "Ôn từ hay quên", "Ôn lại đúng những từ bé sắp quên hoặc hay nhầm"),
        NUMBER_HUNT("number_hunt", "🔢", "Nghe và tìm số", "Nghe đọc số rồi chọn đúng số"),
        COLOR_HUNT("color_hunt", "🌈", "Nghe và tìm màu", "Nghe tên màu rồi chọn đúng màu"),
        PICTURE_HUNT("picture_hunt", "🖼️", "Nghe và tìm tranh", "Nghe từ rồi chọn đúng tranh trong từ điển tranh")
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
        val seqShuffled: List<String> = emptyList(),
        /** Câu được hỏi lại ở cuối buổi vì lần đầu bé chưa trả lời đúng ngay. */
        val isRetry: Boolean = false
    )

    /** Trả lại câu đã sai ở cuối buổi, đảo lại vị trí đáp án để bé không chọn theo trí nhớ vị trí. */
    fun asRetry(q: Question): Question = q.copy(
        isRetry = true,
        options = q.options.shuffled(),
        clozeOptions = q.clozeOptions.shuffled(),
        textOptions = q.textOptions.shuffled()
    )

    /**
     * Buổi luyện ngay sau khi học từ. Thứ tự đi từ nhận biết (nghe, nhìn) đến tự nhớ lại (nói, đánh vần, ghép câu).
     * Bé 4–6 tuổi chưa biết đọc nên chỉ dùng câu hỏi có tranh và tiếng.
     */
    fun buildGuidedSession(lesson: Lesson, ageGroup: String, canSpeak: Boolean, allLessons: List<Lesson> = CurriculumRepository.getAllLessons()): List<Question> {
        val v = lesson.vocab.shuffled()
        if (v.isEmpty()) return emptyList()
        fun w(i: Int) = v[i % v.size]
        val pool = lesson.vocab
        val qs = mutableListOf<Question>()
        if (ageGroup == "4-6" || ageGroup == "3-5") {
            for (i in 0 until minOf(4, v.size)) qs.add(makeListen(w(i), pool))
            qs.add(makeVisualOrSituation(lesson, w(4), pool))
            if (!lesson.isAbstractLesson) buildOddOneOutQuestions(lesson, allLessons, 1).firstOrNull()?.let { qs.add(it) }
            qs.add(makeTf(w(0), pool))
            if (canSpeak) qs.add(Question(QKind.SPEAK, target = w(1), fullSentence = w(1).en))
        } else {
            qs.add(makeListen(w(0), pool))
            qs.add(makeListen(w(1), pool))
            qs.add(makeVisualOrSituation(lesson, w(2), pool))
            qs.add(makeMean(w(3), pool))
            qs.add(Question(QKind.MATCH, w(0), matchLeft = pool.take(5), matchRight = pool.take(5).shuffled(), matchByMeaning = matchByMeaning(lesson, pool.take(5))))
            spellableWords(lesson).shuffled().firstOrNull()?.let { qs.add(makeSpell(it)) }
            buildClozeCandidates(lesson).shuffled().firstOrNull()?.let { qs.add(it) }
            buildSentenceQuestions(lesson).firstOrNull()?.let { qs.add(it) }
            if (canSpeak) qs.add(Question(QKind.SPEAK, target = w(4), fullSentence = w(4).en))
        }
        return qs
    }

    /** Ôn tập giãn cách: từ càng được nhớ lâu thì câu hỏi càng khó. */
    fun buildReviewSession(cards: List<SrsCard>, ageGroup: String, allLessons: List<Lesson> = CurriculumRepository.getAllLessons()): List<Question> {
        if (cards.isEmpty()) return emptyList()
        val young = ageGroup == "4-6" || ageGroup == "3-5"
        val pictures = allLessons.filter { it.group == ageGroup }.ifEmpty { allLessons }
            .flatMap { it.vocab }.filter { isVisualQuizSafe(it) }.distinctBy { it.en.lowercase() }
        return cards.mapNotNull { c ->
            val home = allLessons.firstOrNull { l -> l.vocab.any { it.en.equals(c.word, ignoreCase = true) } }
            val word = home?.vocab?.first { it.en.equals(c.word, ignoreCase = true) }
                ?: VocabItem(c.word, c.ipa, c.vi, c.emoji, visualType = c.visualType, visualSpec = c.visualSpec)
            // Đáp án nhiễu lấy từ chính bài đó để đủ khó, thiếu thì lấy thêm từ có tranh cùng độ tuổi.
            val pool = ((home?.vocab ?: emptyList()) + pictures.shuffled().take(6) + word).distinctBy { it.en.lowercase() }
            if (pool.size < 2) return@mapNotNull null
            val hasPicture = isVisualQuizSafe(word)
            when {
                !hasPicture -> makeSituation(word, pool)
                c.repetitions == 0 || (young && c.repetitions % 2 == 0) -> makeListen(word, pool)
                young -> Question(QKind.PIC, target = word, options = optionsFor(word, pool))
                c.repetitions == 1 -> Question(QKind.PIC, target = word, options = optionsFor(word, pool))
                cleanLetters(word.en).length in 3..8 && !word.en.trim().contains(' ') -> makeSpell(word)
                else -> makeMean(word, pool)
            }
        }
    }

    /** Từ hỏi được bằng hình: phải có tranh thật, không phải ô chữ cái thay tranh. */
    fun isVisualQuizSafe(word: VocabItem): Boolean = word.visualType != VisualType.SITUATION && PictureNames.canName(word.visualSpec)

    fun effectiveKindForLesson(lesson: Lesson, requested: QKind): QKind =
        if (lesson.isAbstractLesson && requested == QKind.PIC) QKind.SITUATION else requested

    fun isVowel(c: Char): Boolean = c.lowercaseChar() in setOf('a', 'e', 'i', 'o', 'u')
    fun cleanLetters(word: String): String = word.lowercase().filter { it in 'a'..'z' }

    fun availableModesFor(lesson: Lesson, isKidsMode: Boolean): List<Mode> {
        val list = mutableListOf(Mode.MIX)
        list.add(if (lesson.isAbstractLesson) Mode.SITUATION else Mode.PIC)
        list.add(Mode.LISTEN)
        if (clearPictures(lesson).size >= 3) list.add(Mode.ODD_ONE_OUT)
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
                Question(QKind.MATCH, v.first(), matchLeft = v, matchRight = v.shuffled(), matchByMeaning = matchByMeaning(lesson, v)),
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
                qs.add(Question(QKind.MATCH, sh[0], matchLeft = v, matchRight = v.shuffled(), matchByMeaning = matchByMeaning(lesson, v)))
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
            Mode.NUMBER_HUNT -> buildNumberHunt(100)
            Mode.COLOR_HUNT -> buildColorHunt()
            Mode.PICTURE_HUNT -> buildPictureHunt(null)
            Mode.PATHTEST -> emptyList()
            Mode.GUIDED -> buildGuidedSession(lesson, lesson.group, canSpeak = false, allLessons = allLessons)
            Mode.REVIEW -> emptyList()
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
            // Từ không có tranh riêng chỉ hiện hình quyển sách chung, nên không thể hỏi "đây là gì".
            val hasPicture = isVisualQuizSafe(w)
            when {
                hasPicture && i % 3 == 0 -> Question(QKind.PIC, w, optionsFor(w, words))
                hasPicture && i % 3 == 1 -> Question(QKind.LISTEN, w, optionsFor(w, words))
                else -> Question(QKind.MEAN, w, optionsFor(w, words))
            }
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

    /** Những từ của bài có tranh gọi tên được, không từ nào trùng tranh nhau. */
    private fun clearPictures(lesson: Lesson): List<VocabItem> = lesson.vocab.filter { isVisualQuizSafe(it) }.distinctBy { pictureId(it).ifEmpty { it.en } }

    fun buildOddOneOutQuestions(lesson: Lesson, allLessons: List<Lesson>, count: Int = 6): List<Question> {
        val same = clearPictures(lesson)
        if (same.size < 3) return emptyList()
        val otherLessons = allLessons.filter { it.id != lesson.id && it.sceneTheme != lesson.sceneTheme }
            .ifEmpty { allLessons.filter { it.id != lesson.id } }
        val strangers = otherLessons.flatMap { it.vocab }.filter { w ->
            // Tranh "debug" vẽ con bọ rùa, dễ bị hiểu là con vật
            isVisualQuizSafe(w) && w.visualSpec != "ART:debug" && same.none { it.en.equals(w.en, ignoreCase = true) || samePicture(it, w) }
        }.distinctBy { it.en.lowercase() }
        // Bài khác vẫn có thể cùng loại (sư tử ở bài "Sở thú", con bò ở bài "Nông trại"), hỏi vậy thì bé không thể đoán
        val sameKinds = same.mapNotNull { PictureDictionary.kindOf(pictureKey(it)) }.toSet()
        val otherPool = strangers.filter { w -> PictureDictionary.kindOf(pictureKey(w)).let { it != null && it !in sameKinds } }.ifEmpty { strangers }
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
        raw.add(lesson.practiceSentence to meaningOfPracticeSentence(lesson))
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
            // So cả từ, không so một phần: "cat" không được khớp vào "education"
            val matchWord = lesson.vocab.firstOrNull { Regex("\\b${Regex.escape(it.en)}(e?s)?\\b", RegexOption.IGNORE_CASE).containsMatchIn(clean) }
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

    private fun numberVocab(n: Int, british: Boolean) = VocabItem(
        NumberWords.english(n, british), "", NumberWords.vietnamese(n), n.toString(), visualType = VisualType.PARAMETRIC, visualSpec = "NUMBER:$n"
    )

    /** Các số dễ nghe nhầm với [n]: thirteen/thirty, đảo hai chữ số, lệch một hàng. */
    internal fun confusingNumbers(n: Int, max: Int): List<Int> {
        val out = linkedSetOf<Int>()
        if (n in 13..19) out += (n - 10) * 10
        if (n in 30..90 && n % 10 == 0) out += n / 10 + 10
        if (n in 10..99) out += n % 10 * 10 + n / 10
        if (n >= 100) { out += n / 100 * 100 + n % 10 * 10 + n / 10 % 10; out += n % 100; out += n + 100; out += n - 100 }
        out += listOf(n + 10, n - 10, n + 1, n - 1)
        return out.filter { it in 1..max && it != n }
    }

    /** Nghe đọc số rồi chọn đúng số trong 4 số gần giống nhau. */
    fun buildNumberHunt(max: Int, count: Int = 10, british: Boolean = false): List<Question> {
        val top = max.coerceIn(10, 999)
        val picked = linkedSetOf<Int>()
        // Một nửa câu lấy số nhỏ, để phạm vi 1–999 không toàn số có ba chữ số.
        while (picked.size < count.coerceAtMost(top)) picked += if (top > 100 && picked.size % 2 == 0) (11..99).random() else (1..top).random()
        return picked.shuffled().map { n ->
            val near = confusingNumbers(n, top).shuffled().take(2)
            val others = generateSequence { (1..top).random() }.filter { it != n && it !in near }.distinct().take(3 - near.size).toList()
            val target = numberVocab(n, british)
            Question(QKind.LISTEN, target, ((near + others).map { numberVocab(it, british) } + target).shuffled())
        }
    }

    /** Nghe tên màu rồi chọn đúng màu. Các màu trong một câu luôn khác nhau rõ ràng. */
    fun buildColorHunt(count: Int = 10, pool: List<KidColors.KidColor> = KidColors.all): List<Question> = pool.shuffled().take(count).map { c ->
        val picks = mutableListOf(c)
        KidColors.all.filter { it in pool || pool.size < 8 }.shuffled().forEach { o ->
            if (picks.size < 4 && picks.all { KidColors.distance(it, o) >= MIN_COLOR_DISTANCE }) picks += o
        }
        val options = picks.map { it.toVocab() }
        Question(QKind.LISTEN, options.first(), options.shuffled())
    }

    private const val MIN_COLOR_DISTANCE = 190.0

    private fun PictureWord.toVocab() = VocabItem(en, ipa, vi, "📘", visualSpec = "ART:$art")

    /** Đố bé trong từ điển tranh: ưu tiên hỏi những từ bé vừa nghe. */
    fun buildPictureHunt(groupId: String?, heard: Set<String> = emptySet(), count: Int = 8): List<Question> {
        val words = (PictureDictionary.group(groupId) ?: PictureDictionary.groups.random()).words
        val pool = words.map { it.toVocab() }
        val (known, fresh) = words.partition { it.art in heard }
        return (known.shuffled() + fresh.shuffled()).take(count).shuffled().map { makeListen(it.toVocab(), pool) }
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

    /**
     * Không bao giờ đưa hai đáp án cùng đúng: bỏ các từ trùng nghĩa hoặc trùng tranh với đáp án
     * (ví dụ hi / hello đều là "xin chào").
     */
    private fun optionsFor(target: VocabItem, pool: List<VocabItem>): List<VocabItem> =
        (distractorsFor(target, pool).take(3) + target).shuffled()

    private fun distractorsFor(target: VocabItem, pool: List<VocabItem>): List<VocabItem> = pool
        .filter { !it.en.equals(target.en, ignoreCase = true) && !sameMeaning(it, target) && !samePicture(it, target) }
        .shuffled()
        .distinctBy { it.vi.trim().lowercase() }

    /** "grandfather" và "grandpa" dùng chung một tranh, không được đứng cạnh nhau trong một câu hỏi. */
    private fun samePicture(a: VocabItem, b: VocabItem) = pictureId(a).let { it.isNotEmpty() && it == pictureId(b) }

    private fun pictureKey(w: VocabItem): String = if (w.visualSpec.startsWith("ART:")) PictureNames.normalizeKey(w.visualSpec) else ""

    private fun pictureId(w: VocabItem): String = when {
        w.visualSpec.startsWith("ART:") -> "ART:" + PictureNames.normalizeKey(w.visualSpec)
        w.visualSpec.startsWith("DIRECT:") -> ""
        else -> w.visualSpec
    }

    private fun sameMeaning(a: VocabItem, b: VocabItem) = a.vi.trim().equals(b.vi.trim(), ignoreCase = true)

    /** Câu mẫu của bài không có sẵn bản dịch riêng, nên tìm trong hội thoại; không có thì để trống. */
    private fun meaningOfPracticeSentence(lesson: Lesson): String {
        fun norm(s: String) = s.trim().trimEnd('.', '!', '?').lowercase()
        val key = norm(lesson.practiceSentence)
        return lesson.dialogue.firstOrNull { norm(it.en) == key }?.vi
            ?: lesson.extraSentences.firstOrNull { norm(it.en) == key }?.vi
            ?: ""
    }

    private fun makeVisualOrSituation(lesson: Lesson, w: VocabItem, pool: List<VocabItem>): Question =
        if (lesson.isAbstractLesson || !isVisualQuizSafe(w)) makeSituation(w, pool)
        else Question(QKind.PIC, target = w, options = optionsFor(w, pool))

    /** Nối với tranh chỉ khi mọi từ đều có tranh và không tranh nào trùng nhau. */
    private fun matchByMeaning(lesson: Lesson, words: List<VocabItem>): Boolean =
        lesson.isAbstractLesson || words.any { !isVisualQuizSafe(it) } || words.map { pictureId(it) }.distinct().size < words.size

    private fun makeSituation(w: VocabItem, pool: List<VocabItem>) = Question(QKind.SITUATION, w, optionsFor(w, pool))
    private fun makeListen(w: VocabItem, pool: List<VocabItem>) = Question(QKind.LISTEN, w, optionsFor(w, pool))
    private fun makeMean(w: VocabItem, pool: List<VocabItem>) = Question(QKind.MEAN, w, optionsFor(w, pool))

    private fun makeTf(w: VocabItem, pool: List<VocabItem>): Question {
        // Câu "tranh và từ có khớp không" cần có tranh thật; không có thì chuyển sang nghe rồi chọn
        if (!isVisualQuizSafe(w)) return makeListen(w, pool)
        val wrong = if (Math.random() < 0.5) null else distractorsFor(w, pool).firstOrNull()
        return Question(QKind.TF, target = w, tfShown = wrong ?: w, tfTruth = wrong == null)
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
        lines.add(lesson.practiceSentence to meaningOfPracticeSentence(lesson))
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
                // Chỗ trống ở đầu câu viết hoa thì mọi lựa chọn đều viết hoa, để bé không đoán nhờ chữ hoa
                val upper = matchedForm.first().isUpperCase() && w.en.first().isLowerCase()
                val distractors = distractorsFor(w, lesson.vocab).take(3).map { o -> if (upper) o.en.replaceFirstChar { it.uppercase() } else o.en }
                // Không có gợi ý nghĩa thì "This is a ___." đúng với mọi từ, nên luôn kèm nghĩa của từ cần điền.
                out.add(Question(QKind.CLOZE, w, clozeText = text, clozeAnswer = matchedForm, clozeHintVi = vi.ifBlank { "Gợi ý: ${w.vi}" }, clozeOptions = (distractors + matchedForm).shuffled(), fullSentence = en))
                break
            }
        }
        return out
    }

    private fun buildDictation(lesson: Lesson): List<Question> {
        val sentences = mutableListOf(lesson.practiceSentence to meaningOfPracticeSentence(lesson))
        lesson.dialogue.forEach { sentences.add(it.en to it.vi) }
        lesson.extraSentences.forEach { sentences.add(it.en to it.vi) }
        return sentences.distinctBy { it.first }.take(5).mapIndexed { idx, (en, vi) ->
            Question(QKind.DICTATION, lesson.vocab[idx % lesson.vocab.size], fullSentence = en, clozeHintVi = vi)
        }
    }
}
