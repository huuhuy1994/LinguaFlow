package com.linguaflow.app.core.model

enum class VisualType {
    DIRECT, PARAMETRIC, CONTRAST, SITUATION;

    companion object {
        fun fromString(raw: String?): VisualType = when (raw?.uppercase()) {
            "PARAMETRIC" -> PARAMETRIC
            "CONTRAST" -> CONTRAST
            "SITUATION" -> SITUATION
            else -> DIRECT
        }
    }
}

enum class SceneTheme(val titleVi: String) {
    FARM_NATURE("Thiên nhiên & Nông trại"),
    OCEAN_BEACH("Đại dương & Bãi biển"),
    SPACE_COSMOS("Vũ trụ & Hành tinh"),
    SCHOOL_STUDY("Trường học & Tri thức"),
    SCIENCE_TECH("Khoa học & Công nghệ"),
    HOME_FAMILY("Gia đình & Ngôi nhà"),
    NIGHT_TIME("Ban đêm & Thời gian"),
    FOOD_DINING("Ẩm thực & Nhà hàng"),
    CITY_TRANSIT("Thành phố & Giao thông"),
    TRAVEL_WORLD("Du lịch & Thế giới"),
    PARK_SPORTS("Công viên & Thể thao"),
    WEATHER_EARTH("Thời tiết & Trái đất"),
    FANTASY_PARTY("Cổ tích & Lễ hội"),
    HEALTH_RESCUE("Sức khỏe & Cứu hộ"),
    SHOP_STYLE("Mua sắm & Phong cách"),
    OFFICE_SOCIAL("Giao tiếp & Kết bạn");

    companion object {
        fun fromString(raw: String?): SceneTheme =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FARM_NATURE
    }
}

data class VocabItem(
    val en: String,
    val ipa: String,
    val vi: String,
    val emoji: String,
    val alts: List<String> = emptyList(),
    val visualType: VisualType = VisualType.DIRECT,
    val visualSpec: String = ""
)

data class DialogueLine(
    val role: String,
    val roleLabel: String,
    val avatar: String,
    val en: String,
    val vi: String
)

data class ExtraSentence(val en: String, val vi: String)

data class Lesson(
    val id: String,
    val group: String,
    val no: Int,
    val title: String,
    val vi: String,
    val emoji: String,
    val durationMin: Int,
    val slogan: String,
    val subtitle: String,
    val sceneTheme: SceneTheme,
    val grammarNote: String,
    val isAbstractLesson: Boolean,
    val vocab: List<VocabItem>,
    val dialogue: List<DialogueLine>,
    val extraSentences: List<ExtraSentence>,
    val practiceSentence: String,
    val goals: List<String>,
    val challenge: String
)

data class RoadmapWeek(
    val week: String,
    val title: String,
    val subtitle: String,
    val lessonIds: List<String>
)

data class DailyItem(
    val emoji: String,
    val en: String,
    val ipa: String,
    val vi: String,
    val phrase: String,
    val phraseVi: String
)

data class DictEntry(
    val en: String,
    val ipa: String,
    val vi: String,
    val pos: String,
    val emoji: String,
    val topic: String,
    val exampleEn: String,
    val exampleVi: String,
    val lessonId: String,
    val antonym: String,
    val visualType: VisualType,
    val visualSpec: String,
    val isCustom: Boolean = false
)

data class CustomCard(val en: String, val vi: String, val emoji: String)

data class SrsCard(
    val word: String,
    val ipa: String,
    val vi: String,
    val emoji: String,
    val visualType: VisualType,
    val visualSpec: String,
    val exampleEn: String = "",
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val nextReviewEpochMs: Long = 0L,
    val lapses: Int = 0
)

data class AccessoryItem(
    val id: String,
    val nameVi: String,
    val emoji: String,
    val starCost: Int,
    val description: String
)

data class BadgeDef(
    val id: String,
    val emoji: String,
    val title: String,
    val desc: String,
    val max: Int
)

data class UserProfile(
    val id: String,
    var name: String,
    var ageGroup: String,
    var avatarEmoji: String,
    var kidsUiEnabled: Boolean,
    var xp: Int = 0,
    var level: Int = 1,
    var starsBank: Int = 20,
    var goalMinutes: Int = 10,
    var speechRate: Float = 0.85f,
    var accentUk: Boolean = false,
    var equippedAccessory: String = "none",
    var robotColorId: String = "sky_white",
    val unlockedAccessories: MutableSet<String> = mutableSetOf("none"),
    val unlockedStickers: MutableSet<String> = mutableSetOf(),
    val lessonGoals: MutableMap<String, MutableList<Boolean>> = mutableMapOf(),
    val completedLessons: MutableSet<String> = mutableSetOf(),
    val lessonStars: MutableMap<String, Int> = mutableMapOf(),
    val exerciseStars: MutableMap<String, Int> = mutableMapOf(),
    val heardWordsByLesson: MutableMap<String, MutableSet<String>> = mutableMapOf(),
    val activeDays: MutableSet<String> = mutableSetOf(),
    val minutesByDay: MutableMap<String, Int> = mutableMapOf(),
    val reviewWords: MutableSet<String> = mutableSetOf(),
    val savedDictWords: MutableSet<String> = mutableSetOf(),
    val lookedUpWords: MutableSet<String> = mutableSetOf(),
    val weakPronunciationWords: MutableMap<String, Int> = mutableMapOf(),
    val customCards: MutableList<CustomCard> = mutableListOf(),
    val srsDeck: MutableMap<String, SrsCard> = mutableMapOf(),
    val earnedBadges: MutableSet<String> = mutableSetOf(),
    var quizCorrectTotal: Int = 0,
    var speakSuccessTotal: Int = 0,
    var exercisesDoneTotal: Int = 0,
    var pathTestPassed: Int = 0,
    var selectedPetId: String = "cloud_cat",
    var petXp: Int = 20,
    var dailyQuestDate: String = "",
    val dailyQuestDone: MutableList<Boolean> = mutableListOf(false, false, false),
    var dailyChestClaimed: Boolean = false,
    /** Số câu bé đã trả lời và số câu đúng ngay lần đầu, theo từng kỹ năng ([Skill.key]). */
    val skillTries: MutableMap<String, Int> = mutableMapOf(),
    val skillRight: MutableMap<String, Int> = mutableMapOf(),
    var placementStage: String = "",
    var screenCapOverrideDate: String = "",
    var lastLuckyWheelDate: String = ""
)

/** Kỹ năng trong báo cáo cho bố mẹ. */
enum class Skill(val key: String, val labelVi: String) {
    LISTEN("listen", "Nghe"), SPEAK("speak", "Nói"), READ("read", "Đọc và ghép chữ"), WORDS("words", "Nhớ nghĩa từ")
}

data class SkillReport(val skill: Skill, val right: Int, val tries: Int) {
    /** Dưới 5 câu thì chưa đủ để nói lên điều gì. */
    val percent: Int? get() = if (tries >= 5) right * 100 / tries else null
}
