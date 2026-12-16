package com.linguaflow.app.core.profile

import android.content.Context
import android.content.SharedPreferences
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

object ProfileManager {

    private const val PREFS_NAME = "linguaflow_kids_v1_store"
    private const val KEY_STATE_JSON = "state_json"

    private lateinit var prefs: SharedPreferences
    private var profiles: MutableList<UserProfile> = mutableListOf()
    private var activeProfileId: String = "kid_4_6"

    var themeMode: Int = 0
    var glassPreset: Int = 0
    var glassOpacityPct: Int = 72
    var borderGlowPct: Int = 82
    var soundEnabled: Boolean = true
    var kidVoiceGuideEnabled: Boolean = true
    var reminderEnabled: Boolean = true
    var reminderHour: Int = 19
    var reminderMinute: Int = 30
    var eyeBreakMinutes: Int = 15
    var githubRepo: String = "Huuhuy1994/LinguaFlow"
    var appIconStyle: String = "fresh"
    var hapticEnabled: Boolean = true
    var v61DaylightMigrated: Boolean = false
    var v70DaylightMigrated: Boolean = false
    var v71DaylightMigrated: Boolean = false
    var v81DaylightMigrated: Boolean = false
    var v83DaylightMigrated: Boolean = false
    var v90DaylightMigrated: Boolean = false
    var geminiApiKey: String = ""
    var dailyScreenCapMinutes: Int = 0 // 0 = Off, 15 / 20 / 30 min cap
    var bedtimeLockEnabled: Boolean = false
    var bedtimeStartHour: Int = 21
    var bedtimeEndHour: Int = 6
    val parentHomeworkWords: MutableList<VocabItem> = mutableListOf()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            load()
            initialized = true
        }
    }

    fun getProfiles(): List<UserProfile> = profiles.toList()
    fun getActiveProfile(): UserProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

    fun switchProfile(profileId: String) {
        if (profiles.any { it.id == profileId }) {
            activeProfileId = profileId
            save()
        }
    }

    fun createProfile(name: String, ageGroup: String, avatarEmoji: String): UserProfile {
        val id = "p_" + UUID.randomUUID().toString().take(8)
        val isKids = ageGroup != "basic"
        val p = UserProfile(id, name.ifBlank { "Bé Học Giỏi" }, ageGroup, avatarEmoji.ifBlank { if (isKids) "🐣" else "🌟" }, isKids)
        profiles.add(p)
        activeProfileId = id
        save()
        return p
    }

    fun deleteProfile(profileId: String): Boolean {
        if (profiles.size <= 1) return false
        val removed = profiles.removeAll { it.id == profileId }
        if (removed && activeProfileId == profileId) activeProfileId = profiles.first().id
        save()
        return removed
    }

    fun todayKey(offsetDays: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun touchToday() {
        val p = getActiveProfile()
        p.activeDays.add(todayKey())
        checkBadges(p)
        save()
    }

    fun addStudyMinute(mins: Int = 1) {
        val p = getActiveProfile()
        val k = todayKey()
        p.minutesByDay[k] = (p.minutesByDay[k] ?: 0) + mins
        p.activeDays.add(k)
        save()
    }

    fun getTodayMinutes(p: UserProfile = getActiveProfile()): Int = p.minutesByDay[todayKey()] ?: 0

    fun getStreak(p: UserProfile = getActiveProfile()): Int {
        var offset = if (p.activeDays.contains(todayKey(0))) 0 else -1
        var count = 0
        while (p.activeDays.contains(todayKey(offset))) {
            count++; offset--
        }
        return count
    }

    fun getLessonPct(lessonId: String, p: UserProfile = getActiveProfile()): Int {
        val goals = p.lessonGoals[lessonId] ?: return 0
        return ((goals.count { it } * 100) / 4).coerceIn(0, 100)
    }

    fun setLessonGoal(lessonId: String, idx: Int, checked: Boolean): Boolean {
        val p = getActiveProfile()
        val goals = p.lessonGoals.getOrPut(lessonId) { mutableListOf(false, false, false, false) }
        if (idx in 0..3) goals[idx] = checked
        var justCompleted = false
        if (goals.all { it } && !p.completedLessons.contains(lessonId)) {
            p.completedLessons.add(lessonId)
            p.unlockedStickers.add(lessonId)
            p.starsBank += 5
            addXp(50)
            justCompleted = true
        }
        touchToday()
        checkBadges(p)
        save()
        return justCompleted
    }

    fun enrollLessonVocabToSrs(lesson: Lesson) {
        val p = getActiveProfile()
        val now = System.currentTimeMillis()
        for (v in lesson.vocab) {
            val k = v.en.lowercase()
            if (!p.srsDeck.containsKey(k)) {
                p.srsDeck[k] = SrsCard(v.en, v.ipa, v.vi, v.emoji, v.visualType, v.visualSpec, lesson.practiceSentence, nextReviewEpochMs = now)
            }
        }
        save()
    }

    fun enrollWordToSrs(v: VocabItem, example: String = "") {
        val p = getActiveProfile()
        val k = v.en.lowercase()
        if (!p.srsDeck.containsKey(k)) {
            p.srsDeck[k] = SrsCard(v.en, v.ipa, v.vi, v.emoji, v.visualType, v.visualSpec, example, nextReviewEpochMs = System.currentTimeMillis())
            save()
        }
    }

    fun recordMissedPronunciation(words: List<String>) {
        if (words.isEmpty()) return
        val p = getActiveProfile()
        for (w in words) {
            val k = w.lowercase()
            p.weakPronunciationWords[k] = (p.weakPronunciationWords[k] ?: 0) + 1
        }
        save()
    }

    fun addXp(amount: Int): Boolean {
        val p = getActiveProfile()
        p.xp += amount
        var leveledUp = false
        while (p.xp >= 500) {
            p.xp -= 500; p.level += 1; p.starsBank += 8; leveledUp = true
        }
        p.activeDays.add(todayKey())
        checkBadges(p)
        save()
        return leveledUp
    }

    fun checkBadges(p: UserProfile = getActiveProfile()): List<String> {
        val newlyEarned = mutableListOf<String>()
        for (b in CurriculumRepository.badges) {
            if (p.earnedBadges.contains(b.id)) continue
            if (badgeProgress(b.id, p) >= b.max) {
                p.earnedBadges.add(b.id); p.starsBank += 3; newlyEarned.add(b.title)
            }
        }
        return newlyEarned
    }

    fun badgeProgress(badgeId: String, p: UserProfile = getActiveProfile()): Int = when (badgeId) {
        "first" -> p.completedLessons.size
        "streak3", "streak7" -> getStreak(p)
        "quiz10" -> p.quizCorrectTotal
        "talk5" -> p.speakSuccessTotal
        "ex5" -> p.exercisesDoneTotal
        "dict10" -> p.lookedUpWords.size
        "lv5" -> p.level
        "maker3" -> p.customCards.size
        "pathtest" -> p.pathTestPassed
        else -> 0
    }

    fun unlockOrEquipAccessory(accessoryId: String): Pair<Boolean, String> {
        val item = CurriculumRepository.accessories.firstOrNull { it.id == accessoryId }
            ?: return false to "Không tìm thấy phụ kiện."
        val p = getActiveProfile()
        if (p.unlockedAccessories.contains(accessoryId)) {
            p.equippedAccessory = accessoryId; save()
            return true to "Đã mặc ${item.nameVi} cho Robot Lingua!"
        }
        if (p.starsBank < item.starCost) {
            return false to "Cần ${item.starCost} ⭐ (bé đang có ${p.starsBank} ⭐)."
        }
        p.starsBank -= item.starCost
        p.unlockedAccessories.add(accessoryId)
        p.equippedAccessory = accessoryId
        save()
        return true to "Mở khóa & mặc ${item.nameVi} thành công!"
    }

    fun nextRecommendedLesson(p: UserProfile = getActiveProfile()): Lesson {
        val pool = CurriculumRepository.getLessonsByGroup(p.ageGroup).ifEmpty { CurriculumRepository.getAllLessons() }
        return pool.firstOrNull { getLessonPct(it.id, p) < 100 } ?: pool.first()
    }

    fun resetActiveProfileProgress() {
        val cur = getActiveProfile()
        val idx = profiles.indexOfFirst { it.id == cur.id }
        if (idx >= 0) {
            profiles[idx] = UserProfile(cur.id, cur.name, cur.ageGroup, cur.avatarEmoji, cur.kidsUiEnabled)
            save()
        }
    }


    fun ensureTodayDailyQuest(p: UserProfile = getActiveProfile()) {
        val today = todayKey()
        if (p.dailyQuestDate != today) {
            p.dailyQuestDate = today
            p.dailyQuestDone.clear()
            p.dailyQuestDone.addAll(listOf(false, false, false))
            p.dailyChestClaimed = false
        }
    }

    fun markDailyQuestStep(stepIdx: Int) {
        val p = getActiveProfile()
        ensureTodayDailyQuest(p)
        if (stepIdx in 0..2 && !p.dailyQuestDone[stepIdx]) {
            p.dailyQuestDone[stepIdx] = true; save()
        }
    }

    fun claimDailyTreasureChest(): Pair<Boolean, String> {
        val p = getActiveProfile()
        ensureTodayDailyQuest(p)
        if (p.dailyChestClaimed) return false to "Bé đã mở Rương Kho Báu hôm nay rồi!"
        if (!p.dailyQuestDone.all { it }) return false to "Hãy hoàn thành đủ 3 bước Nhiệm vụ hôm nay để mở Rương nhé!"
        p.dailyChestClaimed = true; p.starsBank += 10; p.petXp += 25; addXp(40); save()
        return true to "🎉 Mở Rương Kho Báu thành công! +10 ⭐ +40 XP +25 XP thú cưng!"
    }

    fun feedVirtualPet(starCost: Int = 3): Pair<Boolean, String> {
        val p = getActiveProfile()
        if (p.starsBank < starCost) return false to "Cần $starCost ⭐ để cho thú cưng ăn (hiện có ${p.starsBank} ⭐)."
        p.starsBank -= starCost; p.petXp += 20; save()
        return true to "😋 Thú cưng thích lắm! Cấp hiện tại: ${petEvolutionStage(p.petXp)} (${p.petXp} XP)"
    }

    fun petEvolutionStage(xp: Int): String = when {
        xp >= 120 -> "Siêu Cấp (Lv.3 ✨)"
        xp >= 50 -> "Thiếu Niên (Lv.2 🌟)"
        else -> "Bé Con (Lv.1 🥚)"
    }

    fun recordSkillProgress(listen: Int = 0, speak: Int = 0, read: Int = 0, vocab: Int = 0) {
        val p = getActiveProfile()
        p.skillListen = (p.skillListen + listen).coerceIn(10, 100)
        p.skillSpeak = (p.skillSpeak + speak).coerceIn(10, 100)
        p.skillRead = (p.skillRead + read).coerceIn(10, 100)
        p.skillVocab = (p.skillVocab + vocab).coerceIn(10, 100)
        save()
    }

    fun isBedtimeLockedNow(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
        val p = getActiveProfile()
        if (!p.kidsUiEnabled || !bedtimeLockEnabled) return false
        if (p.screenCapOverrideDate == todayKey()) return false
        return if (bedtimeStartHour > bedtimeEndHour) {
            hourOfDay >= bedtimeStartHour || hourOfDay < bedtimeEndHour
        } else {
            hourOfDay in bedtimeStartHour until bedtimeEndHour
        }
    }

    fun isDailyScreenCapReached(p: UserProfile = getActiveProfile()): Boolean {
        if (!p.kidsUiEnabled || dailyScreenCapMinutes <= 0) return false
        if (p.screenCapOverrideDate == todayKey()) return false
        return getTodayMinutes(p) >= dailyScreenCapMinutes
    }

    fun grantParentOverrideToday() {
        val p = getActiveProfile()
        p.screenCapOverrideDate = todayKey()
        save()
    }

    fun exportAllToJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
        root.put("activeProfileId", activeProfileId)
        root.put("themeMode", themeMode)
        root.put("glassPreset", glassPreset)
        root.put("glassOpacityPct", glassOpacityPct)
        root.put("borderGlowPct", borderGlowPct)
        root.put("soundEnabled", soundEnabled)
        root.put("kidVoiceGuideEnabled", kidVoiceGuideEnabled)
        root.put("reminderEnabled", reminderEnabled)
        root.put("reminderHour", reminderHour)
        root.put("reminderMinute", reminderMinute)
        root.put("eyeBreakMinutes", eyeBreakMinutes)
        root.put("githubRepo", githubRepo); root.put("appIconStyle", appIconStyle); root.put("hapticEnabled", hapticEnabled); root.put("v61DaylightMigrated", v61DaylightMigrated); root.put("v70DaylightMigrated", v70DaylightMigrated); root.put("v71DaylightMigrated", v71DaylightMigrated); root.put("v81DaylightMigrated", v81DaylightMigrated); root.put("v83DaylightMigrated", v83DaylightMigrated); root.put("v90DaylightMigrated", v90DaylightMigrated); root.put("geminiApiKey", geminiApiKey); root.put("dailyScreenCapMinutes", dailyScreenCapMinutes); root.put("bedtimeLockEnabled", bedtimeLockEnabled); root.put("bedtimeStartHour", bedtimeStartHour); root.put("bedtimeEndHour", bedtimeEndHour)
        val arr = JSONArray()
        profiles.forEach { arr.put(serializeProfile(it)) }
        root.put("profiles", arr)
        return root.toString(2)
    }

    fun importAllFromJson(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            val arr = root.getJSONArray("profiles")
            val loaded = mutableListOf<UserProfile>()
            for (i in 0 until arr.length()) loaded.add(deserializeProfile(arr.getJSONObject(i)))
            if (loaded.isEmpty()) return false
            profiles = loaded
            activeProfileId = root.optString("activeProfileId", loaded.first().id)
            themeMode = root.optInt("themeMode", themeMode)
            glassPreset = root.optInt("glassPreset", glassPreset)
            glassOpacityPct = root.optInt("glassOpacityPct", glassOpacityPct)
            borderGlowPct = root.optInt("borderGlowPct", borderGlowPct)
            soundEnabled = root.optBoolean("soundEnabled", soundEnabled)
            kidVoiceGuideEnabled = root.optBoolean("kidVoiceGuideEnabled", kidVoiceGuideEnabled)
            reminderEnabled = root.optBoolean("reminderEnabled", reminderEnabled)
            reminderHour = root.optInt("reminderHour", reminderHour)
            reminderMinute = root.optInt("reminderMinute", reminderMinute)
            eyeBreakMinutes = root.optInt("eyeBreakMinutes", eyeBreakMinutes)
            githubRepo = root.optString("githubRepo", githubRepo); appIconStyle = root.optString("appIconStyle", appIconStyle); hapticEnabled = root.optBoolean("hapticEnabled", hapticEnabled); v61DaylightMigrated = root.optBoolean("v61DaylightMigrated", false); v70DaylightMigrated = root.optBoolean("v70DaylightMigrated", false); v71DaylightMigrated = root.optBoolean("v71DaylightMigrated", false); v81DaylightMigrated = root.optBoolean("v81DaylightMigrated", false); v83DaylightMigrated = root.optBoolean("v83DaylightMigrated", false); v90DaylightMigrated = root.optBoolean("v90DaylightMigrated", false); geminiApiKey = root.optString("geminiApiKey", geminiApiKey); dailyScreenCapMinutes = root.optInt("dailyScreenCapMinutes", dailyScreenCapMinutes); bedtimeLockEnabled = root.optBoolean("bedtimeLockEnabled", bedtimeLockEnabled); bedtimeStartHour = root.optInt("bedtimeStartHour", bedtimeStartHour); bedtimeEndHour = root.optInt("bedtimeEndHour", bedtimeEndHour)
            save()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun save() {
        if (!::prefs.isInitialized) return
        prefs.edit().putString(KEY_STATE_JSON, exportAllToJson()).apply()
    }

    private fun load() {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        if (!raw.isNullOrBlank() && importAllFromJson(raw)) {
            if (!v90DaylightMigrated) {
                v61DaylightMigrated = true
                v70DaylightMigrated = true
                v71DaylightMigrated = true
                v81DaylightMigrated = true
                v83DaylightMigrated = true
                v90DaylightMigrated = true
                themeMode = 1
                glassPreset = 0
                save()
            }
            return
        }
        v61DaylightMigrated = true
        v70DaylightMigrated = true
        v71DaylightMigrated = true
        v81DaylightMigrated = true
        v83DaylightMigrated = true
        v90DaylightMigrated = true
        themeMode = 1
        glassPreset = 0

        val kidYoung = UserProfile(
            id = "kid_4_6",
            name = "Bé 4–6 tuổi",
            ageGroup = "4-6",
            avatarEmoji = "🐣",
            kidsUiEnabled = true,
            xp = 120,
            level = 2,
            starsBank = 20,
            lessonGoals = mutableMapOf(
                "hello" to mutableListOf(true, true, true, true),
                "colors" to mutableListOf(true, true, true, true),
                "animals" to mutableListOf(true, true, false, false)
            ),
            completedLessons = mutableSetOf("hello", "colors"),
            unlockedStickers = mutableSetOf("hello", "colors"),
            lessonStars = mutableMapOf("hello" to 3, "colors" to 3),
            activeDays = mutableSetOf(todayKey(-2), todayKey(-1)),
            minutesByDay = mutableMapOf(todayKey(-2) to 10, todayKey(-1) to 12),
            earnedBadges = mutableSetOf("first")
        )
        val kidMid = UserProfile(
            id = "kid_7_10",
            name = "Bé 7–10 tuổi",
            ageGroup = "7-10",
            avatarEmoji = "🚀",
            kidsUiEnabled = true,
            xp = 80,
            level = 1,
            starsBank = 15
        )
        val extraTrack = UserProfile(
            id = "basic_plus",
            name = "Luyện Giao tiếp",
            ageGroup = "basic",
            avatarEmoji = "🌟",
            kidsUiEnabled = false,
            xp = 100,
            level = 1,
            starsBank = 20
        )
        profiles = mutableListOf(kidYoung, kidMid, extraTrack)
        activeProfileId = kidYoung.id
        save()
    }

    private fun serializeProfile(p: UserProfile): JSONObject {
        val o = JSONObject()
        o.put("id", p.id); o.put("name", p.name); o.put("ageGroup", p.ageGroup)
        o.put("avatarEmoji", p.avatarEmoji); o.put("kidsUiEnabled", p.kidsUiEnabled)
        o.put("xp", p.xp); o.put("level", p.level); o.put("starsBank", p.starsBank)
        o.put("goalMinutes", p.goalMinutes); o.put("speechRate", p.speechRate.toDouble())
        o.put("accentUk", p.accentUk); o.put("equippedAccessory", p.equippedAccessory); o.put("robotColorId", p.robotColorId)
        o.put("unlockedAccessories", JSONArray(p.unlockedAccessories.toList()))
        o.put("unlockedStickers", JSONArray(p.unlockedStickers.toList()))
        o.put("completedLessons", JSONArray(p.completedLessons.toList()))
        o.put("activeDays", JSONArray(p.activeDays.toList()))
        o.put("reviewWords", JSONArray(p.reviewWords.toList()))
        o.put("savedDictWords", JSONArray(p.savedDictWords.toList()))
        o.put("lookedUpWords", JSONArray(p.lookedUpWords.toList()))
        o.put("earnedBadges", JSONArray(p.earnedBadges.toList()))
        o.put("quizCorrectTotal", p.quizCorrectTotal); o.put("speakSuccessTotal", p.speakSuccessTotal)
        o.put("exercisesDoneTotal", p.exercisesDoneTotal); o.put("pathTestPassed", p.pathTestPassed); o.put("selectedPetId", p.selectedPetId); o.put("petXp", p.petXp); o.put("skillListen", p.skillListen); o.put("skillSpeak", p.skillSpeak); o.put("skillRead", p.skillRead); o.put("skillVocab", p.skillVocab); o.put("dailyQuestDate", p.dailyQuestDate); o.put("dailyChestClaimed", p.dailyChestClaimed); o.put("dailyQuestDone", JSONArray(p.dailyQuestDone)); o.put("placementStage", p.placementStage); o.put("screenCapOverrideDate", p.screenCapOverrideDate); o.put("lastLuckyWheelDate", p.lastLuckyWheelDate)

        o.put("lessonGoals", JSONObject().apply { p.lessonGoals.forEach { (k, l) -> put(k, JSONArray(l)) } })
        o.put("lessonStars", JSONObject().apply { p.lessonStars.forEach { (k, v) -> put(k, v) } })
        o.put("exerciseStars", JSONObject().apply { p.exerciseStars.forEach { (k, v) -> put(k, v) } })
        o.put("minutesByDay", JSONObject().apply { p.minutesByDay.forEach { (k, v) -> put(k, v) } })
        o.put("weakPronunciationWords", JSONObject().apply { p.weakPronunciationWords.forEach { (k, v) -> put(k, v) } })
        o.put("heardWordsByLesson", JSONObject().apply { p.heardWordsByLesson.forEach { (k, s) -> put(k, JSONArray(s.toList())) } })
        o.put("customCards", JSONArray().apply { p.customCards.forEach { c -> put(JSONObject().put("en", c.en).put("vi", c.vi).put("emoji", c.emoji)) } })
        o.put("srsDeck", JSONArray().apply {
            p.srsDeck.values.forEach { c ->
                put(JSONObject().put("word", c.word).put("ipa", c.ipa).put("vi", c.vi).put("emoji", c.emoji)
                    .put("visualType", c.visualType.name).put("visualSpec", c.visualSpec).put("exampleEn", c.exampleEn)
                    .put("repetitions", c.repetitions).put("intervalDays", c.intervalDays).put("easeFactor", c.easeFactor)
                    .put("nextReviewEpochMs", c.nextReviewEpochMs).put("lapses", c.lapses))
            }
        })
        return o
    }

    private fun deserializeProfile(o: JSONObject): UserProfile {
        fun strSet(key: String): MutableSet<String> {
            val s = mutableSetOf<String>()
            val a = o.optJSONArray(key) ?: return s
            for (i in 0 until a.length()) s.add(a.getString(i))
            return s
        }
        val p = UserProfile(
            id = o.getString("id"), name = o.getString("name"),
            ageGroup = o.optString("ageGroup", "4-6"), avatarEmoji = o.optString("avatarEmoji", "🐣"),
            kidsUiEnabled = o.optBoolean("kidsUiEnabled", true),
            xp = o.optInt("xp", 0), level = o.optInt("level", 1), starsBank = o.optInt("starsBank", 20),
            goalMinutes = o.optInt("goalMinutes", 10), speechRate = o.optDouble("speechRate", 0.85).toFloat(),
            accentUk = o.optBoolean("accentUk", false), equippedAccessory = o.optString("equippedAccessory", "none"), robotColorId = o.optString("robotColorId", "sky_white"),
            unlockedAccessories = strSet("unlockedAccessories").apply { add("none") },
            unlockedStickers = strSet("unlockedStickers"), completedLessons = strSet("completedLessons"),
            activeDays = strSet("activeDays"), reviewWords = strSet("reviewWords"),
            savedDictWords = strSet("savedDictWords"), lookedUpWords = strSet("lookedUpWords"),
            earnedBadges = strSet("earnedBadges"),
            quizCorrectTotal = o.optInt("quizCorrectTotal", 0), speakSuccessTotal = o.optInt("speakSuccessTotal", 0),
            exercisesDoneTotal = o.optInt("exercisesDoneTotal", 0), pathTestPassed = o.optInt("pathTestPassed", 0), selectedPetId = o.optString("selectedPetId", "cloud_cat"), petXp = o.optInt("petXp", 20), skillListen = o.optInt("skillListen", 48), skillSpeak = o.optInt("skillSpeak", 42), skillRead = o.optInt("skillRead", 45), skillVocab = o.optInt("skillVocab", 55), dailyQuestDate = o.optString("dailyQuestDate", ""), dailyChestClaimed = o.optBoolean("dailyChestClaimed", false), placementStage = o.optString("placementStage", ""), screenCapOverrideDate = o.optString("screenCapOverrideDate", ""), lastLuckyWheelDate = o.optString("lastLuckyWheelDate", "")
        )
        o.optJSONObject("lessonGoals")?.let { lg ->
            lg.keys().forEach { k ->
                val arr = lg.getJSONArray(k)
                val list = mutableListOf(false, false, false, false)
                for (i in 0 until minOf(4, arr.length())) list[i] = arr.getBoolean(i)
                p.lessonGoals[k] = list
            }
        }
        o.optJSONObject("lessonStars")?.let { obj -> obj.keys().forEach { k -> p.lessonStars[k] = obj.getInt(k) } }
        o.optJSONObject("exerciseStars")?.let { obj -> obj.keys().forEach { k -> p.exerciseStars[k] = obj.getInt(k) } }
        o.optJSONObject("minutesByDay")?.let { obj -> obj.keys().forEach { k -> p.minutesByDay[k] = obj.getInt(k) } }
        o.optJSONObject("weakPronunciationWords")?.let { obj -> obj.keys().forEach { k -> p.weakPronunciationWords[k] = obj.getInt(k) } }
        o.optJSONObject("heardWordsByLesson")?.let { obj ->
            obj.keys().forEach { k ->
                val arr = obj.getJSONArray(k)
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) set.add(arr.getString(i))
                p.heardWordsByLesson[k] = set
            }
        }
        o.optJSONArray("customCards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                p.customCards.add(CustomCard(c.getString("en"), c.getString("vi"), c.optString("emoji", "📘")))
            }
        }
        o.optJSONArray("srsDeck")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                val card = SrsCard(
                    c.getString("word"), c.optString("ipa", ""), c.optString("vi", ""), c.optString("emoji", "📘"),
                    VisualType.fromString(c.optString("visualType")), c.optString("visualSpec", ""),
                    c.optString("exampleEn", ""), c.optInt("repetitions", 0), c.optInt("intervalDays", 0),
                    c.optDouble("easeFactor", 2.5), c.optLong("nextReviewEpochMs", 0L), c.optInt("lapses", 0)
                )
                p.srsDeck[card.word.lowercase()] = card
            }
        }
        return p
    }
}
