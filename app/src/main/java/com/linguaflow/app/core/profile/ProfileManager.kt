package com.linguaflow.app.core.profile

import android.content.Context
import android.content.SharedPreferences
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.illustrated
import com.linguaflow.app.core.engine.SrsSm2Engine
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
    private const val FIRST_REVIEW_DELAY_MS = 16L * 60L * 60L * 1000L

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
    /** false ở lần mở đầu tiên: hiện màn hình chào để chọn tên, tuổi và bạn đồng hành cho bé. */
    var onboardingDone: Boolean = true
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

    /** Lưu lựa chọn ở màn hình chào vào hồ sơ đầu tiên. */
    fun finishOnboarding(name: String, ageGroup: String, avatarEmoji: String) {
        val p = getActiveProfile()
        p.name = name.trim().ifBlank { "Bé yêu" }
        p.ageGroup = ageGroup
        p.avatarEmoji = avatarEmoji
        onboardingDone = true
        save()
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
        // Hàm này được gọi mỗi lần đọc một từ, nên chỉ lưu khi có thay đổi thật.
        val newDay = p.activeDays.add(todayKey())
        val newBadges = checkBadges(p)
        if (newDay || newBadges.isNotEmpty()) save()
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
        if (p.completedLessons.contains(lessonId)) return 100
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

    /**
     * Đánh dấu bài đã học xong. Trước đây chỉ 2/4 mục tiêu được ghi nên bài học xong vẫn hiện 50%
     * và mục "bài tiếp theo" không bao giờ chuyển đi.
     */
    fun completeLesson(lessonId: String, stars: Int, p: UserProfile = getActiveProfile()): Boolean {
        val firstTime = p.completedLessons.add(lessonId)
        p.unlockedStickers.add(lessonId)
        p.lessonGoals[lessonId] = mutableListOf(true, true, true, true)
        p.lessonStars[lessonId] = maxOf(p.lessonStars[lessonId] ?: 0, stars.coerceIn(1, 3))
        checkBadges(p)
        save()
        return firstTime
    }

    fun recordSpeakSuccess() {
        val p = getActiveProfile()
        p.speakSuccessTotal++
        checkBadges(p)
        save()
    }

    /** Cập nhật lịch ôn tập giãn cách sau khi bé trả lời một từ. */
    fun recordReviewAnswer(word: String, correct: Boolean, nowMs: Long = System.currentTimeMillis()) {
        val p = getActiveProfile()
        val key = word.lowercase()
        val card = p.srsDeck[key] ?: return
        if (correct) {
            p.reviewWords.remove(word)
            // Trả lời đúng trước hạn thì giữ nguyên lịch, tránh đẩy khoảng cách ôn đi quá xa.
            if (card.nextReviewEpochMs <= nowMs) p.srsDeck[key] = SrsSm2Engine.review(card, SrsSm2Engine.Rating.GOOD, nowMs)
        } else {
            p.reviewWords.add(word)
            p.srsDeck[key] = SrsSm2Engine.review(card, SrsSm2Engine.Rating.AGAIN, nowMs)
        }
        save()
    }

    /** Các từ bé cần ôn hôm nay: từ hay sai trước, rồi tới từ đến hạn. Chỉ tính từ bé đã từng học xong bài. */
    fun wordsToReview(limit: Int = 8, p: UserProfile = getActiveProfile(), nowMs: Long = System.currentTimeMillis()): List<SrsCard> {
        val due = SrsSm2Engine.getDueCards(p.srsDeck.values, nowMs)
        val (weak, normal) = due.partition { it.lapses > 0 || p.reviewWords.contains(it.word) }
        return (weak + normal).take(limit)
    }

    fun enrollLessonVocabToSrs(lesson: Lesson) {
        val p = getActiveProfile()
        // Từ vừa học hôm nay thì ngày mai mới cần ôn.
        val now = System.currentTimeMillis() + FIRST_REVIEW_DELAY_MS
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

    /** Mỗi việc chỉ được tính khi bé làm xong thật, không phải chỉ mở màn hình. */
    private val QUEST_STEPS = listOf("làm bài luyện và đạt điểm", "chơi xong một trò", "nói chuyện hết một chủ đề với Lingua")

    fun claimDailyTreasureChest(): Pair<Boolean, String> {
        val p = getActiveProfile()
        ensureTodayDailyQuest(p)
        if (p.dailyChestClaimed) return false to "Hôm nay bé mở rương rồi. Mai lại có rương mới!"
        val missing = QUEST_STEPS.filterIndexed { i, _ -> !p.dailyQuestDone[i] }
        if (missing.isNotEmpty()) return false to "Còn thiếu ${missing.size} việc: ${missing.joinToString("; ")}."
        p.dailyChestClaimed = true; p.starsBank += 10; p.petXp += 25; addXp(40); save()
        return true to "Rương mở rồi! Bé được +10 ⭐"
    }

    fun feedVirtualPet(starCost: Int = 3): Pair<Boolean, String> {
        val p = getActiveProfile()
        if (p.starsBank < starCost) return false to "Cần $starCost ⭐ để cho thú cưng ăn (hiện có ${p.starsBank} ⭐)."
        p.starsBank -= starCost; p.petXp += 20; save()
        return true to "😋 Thú cưng thích lắm! Cấp hiện tại: ${petEvolutionStage(p.petXp)} (${p.petXp} XP)"
    }

    val PET_STAGES = listOf("Trứng", "Sơ sinh", "Bạn nhỏ", "Siêu thú")

    /** 0 là trứng, 3 là siêu thú. Mọi chỗ hiện cấp thú cưng đều dùng chung mốc này. */
    fun petStage(xp: Int): Int = if (xp >= 160) 3 else if (xp >= 80) 2 else if (xp >= 30) 1 else 0

    fun petEvolutionStage(xp: Int): String = PET_STAGES[petStage(xp)]

    /**
     * Ghi một câu trả lời. Phần trăm cho bố mẹ xem tính từ số câu đúng thật.
     * Quá [SKILL_WINDOW] câu thì giảm nửa số cũ, để kết quả phản ánh dạo gần đây của bé.
     */
    fun recordAnswer(skill: Skill, right: Boolean, p: UserProfile = getActiveProfile()) {
        val tries = (p.skillTries[skill.key] ?: 0) + 1
        val good = (p.skillRight[skill.key] ?: 0) + if (right) 1 else 0
        val old = tries > SKILL_WINDOW
        p.skillTries[skill.key] = if (old) tries / 2 else tries
        p.skillRight[skill.key] = if (old) good / 2 else good
        save()
    }

    fun skillReport(p: UserProfile = getActiveProfile()): List<SkillReport> =
        Skill.entries.map { SkillReport(it, p.skillRight[it.key] ?: 0, p.skillTries[it.key] ?: 0) }

    private const val SKILL_WINDOW = 80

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

    /** Bản sao lưu để chia sẻ ra ngoài: không kèm khóa API riêng của phụ huynh. */
    fun exportBackupJson(): String = JSONObject(exportAllToJson()).apply { remove("geminiApiKey") }.toString(2)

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
        root.put("githubRepo", githubRepo); root.put("appIconStyle", appIconStyle); root.put("hapticEnabled", hapticEnabled); root.put("v61DaylightMigrated", v61DaylightMigrated); root.put("v70DaylightMigrated", v70DaylightMigrated); root.put("v71DaylightMigrated", v71DaylightMigrated); root.put("v81DaylightMigrated", v81DaylightMigrated); root.put("v83DaylightMigrated", v83DaylightMigrated); root.put("v90DaylightMigrated", v90DaylightMigrated); root.put("geminiApiKey", geminiApiKey); root.put("dailyScreenCapMinutes", dailyScreenCapMinutes); root.put("bedtimeLockEnabled", bedtimeLockEnabled); root.put("bedtimeStartHour", bedtimeStartHour); root.put("bedtimeEndHour", bedtimeEndHour); root.put("onboardingDone", onboardingDone)
        root.put("parentHomework", JSONArray().apply {
            parentHomeworkWords.forEach { w ->
                put(JSONObject().put("en", w.en).put("ipa", w.ipa).put("vi", w.vi).put("emoji", w.emoji).put("visualType", w.visualType.name).put("visualSpec", w.visualSpec))
            }
        })
        val arr = JSONArray()
        profiles.forEach { arr.put(serializeProfile(it)) }
        root.put("profiles", arr)
        return root.toString()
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
            onboardingDone = root.optBoolean("onboardingDone", true)
            parentHomeworkWords.clear()
            root.optJSONArray("parentHomework")?.let { hw ->
                for (i in 0 until hw.length()) {
                    val w = hw.getJSONObject(i)
                    parentHomeworkWords.add(VocabItem(w.getString("en"), w.optString("ipa"), w.optString("vi"), w.optString("emoji", "📘"), visualType = VisualType.fromString(w.optString("visualType")), visualSpec = w.optString("visualSpec")).illustrated())
                }
            }
            if (profiles.none { it.id == activeProfileId }) activeProfileId = profiles.first().id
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

        // Cài mới: bắt đầu từ số 0 thật, không gài sẵn bài đã học hay chuỗi ngày giả.
        val firstKid = UserProfile(
            id = "kid_4_6",
            name = "Bé yêu",
            ageGroup = "4-6",
            avatarEmoji = "🐣",
            kidsUiEnabled = true,
            starsBank = 10
        )
        profiles = mutableListOf(firstKid)
        activeProfileId = firstKid.id
        onboardingDone = false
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
        o.put("exercisesDoneTotal", p.exercisesDoneTotal); o.put("pathTestPassed", p.pathTestPassed); o.put("selectedPetId", p.selectedPetId); o.put("petXp", p.petXp); o.put("dailyQuestDate", p.dailyQuestDate); o.put("dailyChestClaimed", p.dailyChestClaimed); o.put("dailyQuestDone", JSONArray(p.dailyQuestDone)); o.put("placementStage", p.placementStage); o.put("screenCapOverrideDate", p.screenCapOverrideDate); o.put("lastLuckyWheelDate", p.lastLuckyWheelDate)

        o.put("lessonGoals", JSONObject().apply { p.lessonGoals.forEach { (k, l) -> put(k, JSONArray(l)) } })
        o.put("lessonStars", JSONObject().apply { p.lessonStars.forEach { (k, v) -> put(k, v) } })
        o.put("exerciseStars", JSONObject().apply { p.exerciseStars.forEach { (k, v) -> put(k, v) } })
        o.put("skillTries", JSONObject().apply { p.skillTries.forEach { (k, v) -> put(k, v) } })
        o.put("skillRight", JSONObject().apply { p.skillRight.forEach { (k, v) -> put(k, v) } })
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
            exercisesDoneTotal = o.optInt("exercisesDoneTotal", 0), pathTestPassed = o.optInt("pathTestPassed", 0), selectedPetId = o.optString("selectedPetId", "cloud_cat"), petXp = o.optInt("petXp", 20), dailyQuestDate = o.optString("dailyQuestDate", ""), dailyChestClaimed = o.optBoolean("dailyChestClaimed", false), placementStage = o.optString("placementStage", ""), screenCapOverrideDate = o.optString("screenCapOverrideDate", ""), lastLuckyWheelDate = o.optString("lastLuckyWheelDate", "")
        )
        // Trước đây trường này được lưu nhưng không đọc lại, nên tắt app là mất tiến độ 3 nhiệm vụ trong ngày.
        o.optJSONArray("dailyQuestDone")?.let { arr ->
            for (i in 0 until minOf(3, arr.length())) p.dailyQuestDone[i] = arr.optBoolean(i, false)
        }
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
        o.optJSONObject("skillTries")?.let { obj -> obj.keys().forEach { k -> p.skillTries[k] = obj.optInt(k, 0) } }
        o.optJSONObject("skillRight")?.let { obj -> obj.keys().forEach { k -> p.skillRight[k] = obj.optInt(k, 0) } }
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
