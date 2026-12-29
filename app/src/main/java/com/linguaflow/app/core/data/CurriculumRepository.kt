package com.linguaflow.app.core.data

import android.content.Context
import com.linguaflow.app.core.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Calendar

object CurriculumRepository {

    val groupNames = mapOf(
        "4-6" to "Bé 4–6 tuổi",
        "7-10" to "Bé 7–10 tuổi",
        "basic" to "Giao tiếp mở rộng"
    )

    val accessories = listOf(
        AccessoryItem("none", "Nguyên bản", "🤖", 0, "Robot Lingua thân thiện"),
        AccessoryItem("headphones", "Tai nghe Neon", "🎧", 5, "Nghe phát âm chuẩn xịn"),
        AccessoryItem("astronaut", "Mũ Phi hành gia", "👩‍🚀", 10, "Thám hiểm vũ trụ"),
        AccessoryItem("goggles", "Kính lặn Đại dương", "🤿", 12, "Bơi cùng cá heo và san hô"),
        AccessoryItem("crown", "Vương miện Sao vàng", "👑", 18, "Siêu sao chăm học"),
        AccessoryItem("wings", "Cánh Thiên thần 3D", "🪽", 15, "Đôi cánh bay vào vũ trụ"),
        AccessoryItem("wizard", "Mũ Phù thủy Cổ tích", "🧙", 20, "Phép màu từ vựng"),
        AccessoryItem("cape", "Áo choàng Siêu anh hùng", "🦸", 25, "Siêu anh hùng tiếng Anh")
    )

    val badges = listOf(
        BadgeDef("first", "🌱", "Bước đầu tiên", "Hoàn thành 1 bài học", 1),
        BadgeDef("streak3", "🔥", "Chuỗi 3 ngày", "Học liên tiếp 3 ngày", 3),
        BadgeDef("streak7", "🌟", "Chuỗi 7 ngày", "Học liên tiếp 7 ngày", 7),
        BadgeDef("quiz10", "🧠", "Nhà thông thái nhí", "Trả lời đúng 10 câu bài tập", 10),
        BadgeDef("talk5", "🎤", "Bé nói tự tin", "Luyện nói chuẩn 5 lần", 5),
        BadgeDef("ex5", "🏆", "Chăm chỉ luyện tập", "Hoàn thành 5 lượt bài tập", 5),
        BadgeDef("dict10", "🔎", "Thám tử từ vựng", "Tra 10 từ khác nhau", 10),
        BadgeDef("lv5", "🚀", "Lên Level 5", "Đạt cấp độ Level 5", 5),
        BadgeDef("maker3", "🎨", "Nhà sáng tạo nhí", "Tạo 3 thẻ từ trong Studio", 3),
        BadgeDef("pathtest", "🎓", "Chinh phục đảo học", "Vượt qua bài kiểm tra tổng kết", 1)
    )

    private var lessonsList: List<Lesson> = emptyList()
    private var lessonsById: Map<String, Lesson> = emptyMap()
    private var roadmapsMap: Map<String, List<RoadmapWeek>> = emptyMap()
    private var dailyList: List<DailyItem> = emptyList()
    private var dictList: List<DictEntry> = emptyList()
    private var dictByLower: Map<String, DictEntry> = emptyMap()
    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val curJson = context.assets.open("linguaflow_curriculum.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val dictJson = context.assets.open("linguaflow_dictionary.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            loadFromJsonStrings(curJson, dictJson)
            initialized = true
        }
    }

    fun loadFromJsonStrings(curriculumJson: String, dictionaryJson: String) {
        val root = JSONObject(curriculumJson)
        val arr = root.getJSONArray("lessons")
        val parsedLessons = ArrayList<Lesson>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val vArr = o.getJSONArray("vocab")
            val vocabs = ArrayList<VocabItem>(vArr.length())
            for (j in 0 until vArr.length()) {
                val vo = vArr.getJSONObject(j)
                val altsArr = vo.optJSONArray("alts")
                val alts = mutableListOf<String>()
                if (altsArr != null) {
                    for (k in 0 until altsArr.length()) alts.add(altsArr.getString(k))
                }
                vocabs.add(
                    VocabItem(
                        en = vo.getString("en"),
                        ipa = vo.getString("ipa"),
                        vi = vo.getString("vi"),
                        emoji = vo.optString("emoji", "📘"),
                        alts = alts,
                        visualType = VisualType.fromString(vo.optString("visualType")),
                        visualSpec = vo.optString("visualSpec", "")
                    ).illustrated()
                )
            }
            val dArr = o.getJSONArray("dialogue")
            val dlgs = ArrayList<DialogueLine>(dArr.length())
            for (j in 0 until dArr.length()) {
                val d = dArr.getJSONObject(j)
                dlgs.add(
                    DialogueLine(
                        role = d.optString("role", "KID"),
                        roleLabel = d.optString("roleLabel", "Bạn"),
                        avatar = d.optString("avatar", "👧"),
                        en = d.getString("en"),
                        vi = d.getString("vi")
                    )
                )
            }
            val exArr = o.optJSONArray("extraSentences")
            val extras = mutableListOf<ExtraSentence>()
            if (exArr != null) {
                for (j in 0 until exArr.length()) {
                    val eo = exArr.getJSONObject(j)
                    extras.add(ExtraSentence(eo.getString("en"), eo.getString("vi")))
                }
            }
            val gArr = o.getJSONArray("goals")
            val goals = ArrayList<String>(gArr.length())
            for (j in 0 until gArr.length()) goals.add(gArr.getString(j))

            parsedLessons.add(
                Lesson(
                    id = o.getString("id"),
                    group = o.getString("group"),
                    no = o.getInt("no"),
                    title = o.getString("title"),
                    vi = o.getString("vi"),
                    emoji = o.optString("emoji", "📘"),
                    durationMin = o.optInt("durationMin", 8),
                    slogan = o.optString("slogan", ""),
                    subtitle = o.optString("subtitle", ""),
                    sceneTheme = SceneTheme.fromString(o.optString("sceneTheme")),
                    grammarNote = o.optString("grammarNote", ""),
                    isAbstractLesson = o.optBoolean("isAbstractLesson", false),
                    vocab = vocabs,
                    dialogue = dlgs,
                    extraSentences = extras,
                    practiceSentence = o.getString("practiceSentence"),
                    goals = goals,
                    challenge = o.optString("challenge", "")
                )
            )
        }
        lessonsList = parsedLessons
        lessonsById = parsedLessons.associateBy { it.id }

        val rObj = root.getJSONObject("roadmaps")
        val rMap = mutableMapOf<String, List<RoadmapWeek>>()
        for (g in listOf("4-6", "7-10", "basic")) {
            val wArr = rObj.optJSONArray(g) ?: continue
            val weeks = ArrayList<RoadmapWeek>(wArr.length())
            for (i in 0 until wArr.length()) {
                val wo = wArr.getJSONObject(i)
                val idsArr = wo.getJSONArray("lessonIds")
                val ids = ArrayList<String>(idsArr.length())
                for (k in 0 until idsArr.length()) ids.add(idsArr.getString(k))
                weeks.add(RoadmapWeek(wo.getString("week"), wo.getString("title"), wo.getString("subtitle"), ids))
            }
            rMap[g] = weeks
        }
        roadmapsMap = rMap

        val dayArr = root.getJSONArray("daily")
        val days = ArrayList<DailyItem>(dayArr.length())
        for (i in 0 until dayArr.length()) {
            val d = dayArr.getJSONObject(i)
            days.add(DailyItem(d.getString("emoji"), d.getString("en"), d.getString("ipa"), d.getString("vi"), d.getString("phrase"), d.getString("phraseVi")))
        }
        dailyList = days

        val dictArr = JSONArray(dictionaryJson)
        val parsedDict = ArrayList<DictEntry>(dictArr.length())
        for (i in 0 until dictArr.length()) {
            val o = dictArr.getJSONObject(i)
            parsedDict.add(
                DictEntry(
                    en = o.getString("en"),
                    ipa = o.optString("ipa", ""),
                    vi = o.getString("vi"),
                    pos = o.optString("pos", ""),
                    emoji = o.optString("emoji", "📖"),
                    topic = o.optString("topic", "Từ thông dụng"),
                    exampleEn = o.optString("exampleEn", ""),
                    exampleVi = o.optString("exampleVi", ""),
                    lessonId = o.optString("lessonId", ""),
                    antonym = o.optString("antonym", ""),
                    visualType = VisualType.fromString(o.optString("visualType")),
                    visualSpec = PictureNames.bestSpec(o.getString("en"), o.optString("visualSpec", ""))
                )
            )
        }
        dictList = parsedDict
        dictByLower = parsedDict.associateBy { it.en.lowercase() }
    }

    fun getAllLessons(): List<Lesson> = lessonsList
    fun getLesson(id: String): Lesson? = lessonsById[id]
    fun getLessonsByGroup(group: String): List<Lesson> = lessonsList.filter { it.group == group }.sortedBy { it.no }
    fun getRoadmap(group: String): List<RoadmapWeek> = roadmapsMap[group].orEmpty()
    fun getDailyItems(): List<DailyItem> = dailyList
    fun getAllDictionary(): List<DictEntry> = dictList
    fun findDictWord(en: String): DictEntry? = dictByLower[en.lowercase()]

    fun getWordOfDay(offsetDays: Int = 0): DailyItem {
        if (dailyList.isEmpty()) {
            return DailyItem("🌞", "sunny", "/ˈsʌni/", "có nắng", "It is a sunny day.", "Hôm nay trời nắng.")
        }
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) + offsetDays
        val idx = ((dayOfYear % dailyList.size) + dailyList.size) % dailyList.size
        return dailyList[idx]
    }

    fun searchDictionary(query: String, topic: String = "", extraCustom: List<DictEntry> = emptyList()): List<DictEntry> {
        val combined = if (extraCustom.isEmpty()) dictList else (dictList + extraCustom).sortedBy { it.en.lowercase() }
        val filteredTopic = if (topic.isBlank()) combined else combined.filter { it.topic == topic }
        val q = foldVi(query.trim())
        if (q.isEmpty()) return filteredTopic
        return filteredTopic.mapNotNull { entry ->
            val a = foldVi(entry.en)
            val b = foldVi(entry.vi)
            val rank = when {
                a == q -> 0
                a.startsWith(q) -> 1
                b == q || b.split(" ", ",").contains(q) -> 2
                a.contains(q) -> 3
                b.contains(q) -> 4
                else -> -1
            }
            if (rank >= 0) rank to entry else null
        }.sortedWith(compareBy<Pair<Int, DictEntry>> { it.first }.thenBy { it.second.en.lowercase() })
            .map { it.second }
    }

    fun getTopics(): List<Pair<String, Int>> {
        val counts = mutableMapOf<String, Int>()
        for (d in dictList) counts[d.topic] = (counts[d.topic] ?: 0) + 1
        return counts.entries.sortedBy { it.key }.map { it.key to it.value }
    }

    fun foldVi(input: String): String {
        val lower = input.lowercase().replace('đ', 'd')
        val norm = Normalizer.normalize(lower, Normalizer.Form.NFD)
        return norm.replace(Regex("[\u0300-\u036f]"), "")
    }
}
