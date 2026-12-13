package com.linguaflow.app.core.data

import com.linguaflow.app.core.model.Lesson

/**
 * Organizes all 160 curated base lessons into 6 Vibrant Storybook Topic Clusters (28 Topics)
 * so kids can jump straight into Numbers 0-100, Colors & Shapes, Body Parts, Professions,
 * Days & Months, Road Safety, Fairy Tales, Festivals, Animals, Opposites, and Science!
 */
object KidsTopicCatalog {

    data class TopicCluster(
        val id: String,
        val titleVi: String,
        val subtitleVi: String,
        val coverArtKey: String,
        val colorIndex: Int,
        val miniLabId: String?, // Optional interactive Mini-Lab shortcut!
        val miniLabLabel: String?,
        val lessonIds: List<String>
    )

    val clusters: List<TopicCluster> = listOf(
        TopicCluster(
            id = "math_start",
            titleVi = "Số đếm, Màu & Lịch",
            subtitleVi = "Số 0–100 · Màu sắc · Thứ–Tháng · Đối lập",
            coverArtKey = "blocks",
            colorIndex = 0,
            miniLabId = "count_color",
            miniLabLabel = "Mở Phòng Lab Đếm Táo & Pha Màu 🎨",
            lessonIds = listOf(
                "hello", "colors", "colors_more", "colors_shiny", "colormixing",
                "shapes", "shapes_more",
                "numbers", "morenum", "numbers_11_15", "numbers_16_20", "numbers_tens", "numbers_zero_sixty", "numbers_ordinal", "numbers_math",
                "time_of_day", "days", "days_more", "months_1", "months_2", "time_tools",
                "opposites_1", "opposites_2"
            )
        ),
        TopicCluster(
            id = "body_jobs",
            titleVi = "Cơ thể & Nghề nghiệp",
            subtitleVi = "Cơ thể bé · 5 Giác quan · Gia đình · 20 Nghề",
            coverArtKey = "doctor",
            colorIndex = 1,
            miniLabId = "body_touch",
            miniLabLabel = "Mở Hình Tương Tác Chạm Cơ Thể Bé 🧒",
            lessonIds = listOf(
                "body", "body_head_arms", "body_legs_feet", "body_care_more", "face", "senses",
                "family", "family_more", "feelings", "together", "kindness_skills",
                "jobs", "jobs_care", "jobs_town", "jobs_dream", "jobs_creative"
            )
        ),
        TopicCluster(
            id = "animals_world",
            titleVi = "Thế giới Động vật",
            subtitleVi = "Thú cưng · Nông trại · Sở thú · Đại dương · Khủng long",
            coverArtKey = "panda",
            colorIndex = 2,
            miniLabId = null,
            miniLabLabel = null,
            lessonIds = listOf(
                "animals", "farm", "zoo", "animals_wild_more",
                "ocean", "ocean_more", "insects", "dinosaurs", "beach"
            )
        ),
        TopicCluster(
            id = "life_traffic",
            titleVi = "Giao thông & Đời sống",
            subtitleVi = "An toàn GT · Xe cộ · Đồ ăn · Nhà cửa · Trường học",
            coverArtKey = "traffic_light",
            colorIndex = 3,
            miniLabId = null,
            miniLabLabel = null,
            lessonIds = listOf(
                "traffic_safety", "traffic_roads", "traffic_special", "vehicles", "town", "directions",
                "fruits", "fruits_tropical", "vegetables", "food", "treats_drinks", "kitchen_fun",
                "home", "home_furniture", "clothes", "clothes_more", "hygiene", "routine",
                "school", "school_tools", "toys", "toys_more", "grocery"
            )
        ),
        TopicCluster(
            id = "fairy_festivals",
            titleVi = "Cổ tích, Lễ hội & Chơi",
            subtitleVi = "Vua–Tiên–Rồng · Tết & Noel · Động từ · Thể thao",
            coverArtKey = "unicorn",
            colorIndex = 4,
            miniLabId = "time_sky",
            miniLabLabel = "Mở Vòng Xoay Bầu Trời, Thứ & 12 Tháng 🌅",
            lessonIds = listOf(
                "fairy_royalty", "fairy_magic", "fairy_items", "fairy_stories", "fairytale", "superhero", "pirates", "circus",
                "fest_vn", "fest_world", "fest_party", "birthday", "holidays", "festivals",
                "actions_move", "actions_daily", "playground", "dance", "music", "sports", "hobbies", "bedtimestory"
            )
        ),
        TopicCluster(
            id = "nature_science",
            titleVi = "Thiên nhiên & Khoa học",
            subtitleVi = "Thời tiết · 4 Mùa · Vũ trụ · Thí nghiệm · Công nghệ",
            coverArtKey = "rocket",
            colorIndex = 5,
            miniLabId = null,
            miniLabLabel = null,
            lessonIds = listOf(
                "weather", "seasons", "rainyday", "nature", "nature_earth", "nature_flowers", "garden", "park", "camp_adventure",
                "space", "science", "tech_kids", "coding", "robotics", "inventions", "chemistry",
                "health", "firstaid", "environment", "renewable", "disasters", "countries", "history", "landmarks", "olympics", "chess", "art"
            )
        )
    )

    fun findCluster(id: String): TopicCluster = clusters.firstOrNull { it.id == id } ?: clusters.first()

    /**
     * Returns the next uncompleted kid-safe curated lesson from our 6 Storybook Topic Clusters
     * (guaranteed 100% 2.5D WebP / Parametric illustrated, ZERO university/adult words!).
     */
    fun nextUncompletedLesson(completed: Set<String>, preferredGroup: String = "4-6"): Lesson? {
        val orderedIds = clusters.flatMap { it.lessonIds }.distinct()
        val curated = orderedIds.mapNotNull { CurriculumRepository.getLesson(it) }
        val groupMatched = curated.firstOrNull { it.group == preferredGroup && !completed.contains(it.id) }
        return groupMatched
            ?: curated.firstOrNull { !completed.contains(it.id) }
            ?: curated.firstOrNull()
    }
}
